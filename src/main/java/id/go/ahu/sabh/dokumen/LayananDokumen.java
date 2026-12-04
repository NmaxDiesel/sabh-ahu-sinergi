package id.go.ahu.sabh.dokumen;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import id.go.ahu.sabh.bersama.event.DataLegalitas;
import id.go.ahu.sabh.bersama.event.EventMasuk;
import id.go.ahu.sabh.bersama.event.JenisEvent;
import id.go.ahu.sabh.bersama.event.PelangganEvent;
import id.go.ahu.sabh.bersama.event.PenerbitEvent;
import id.go.ahu.sabh.bersama.penomoran.LayananPenomoran;
import id.go.ahu.sabh.bersama.util.TautanPublik;

/**
 * Layanan Dokumen dan TTE: pipeline penerbitan SK (langkah 19 sampai 24 alur utama P12).
 * Susun SK PDF/A dengan QR digital seal, simpan ke repositori dokumen, minta segel TTE BSrE,
 * lalu catat SK_PENGESAHAN beserta hash SHA-256 dan umumkan SkDiterbitkan.
 */
@Service
@Order(20)
public class LayananDokumen implements PelangganEvent {

    public static final String JENIS_SK_PT = "PENGESAHAN_PENDIRIAN_PT";
    public static final String JENIS_SK_PERORANGAN = "SERTIFIKAT_PENDAFTARAN_PT_PERORANGAN";

    private final SkPengesahanRepository skRepo;
    private final RepositoriDokumen repositori;
    private final PenyusunSk penyusun;
    private final LayananPenomoran penomoran;
    private final PenerbitEvent penerbit;
    private final ObjectMapper json;
    private final Clock jam;
    private final TautanPublik tautan;

    public LayananDokumen(SkPengesahanRepository skRepo, RepositoriDokumen repositori, PenyusunSk penyusun,
            LayananPenomoran penomoran, PenerbitEvent penerbit, ObjectMapper json, Clock jam, TautanPublik tautan) {
        this.skRepo = skRepo;
        this.repositori = repositori;
        this.penyusun = penyusun;
        this.penomoran = penomoran;
        this.penerbit = penerbit;
        this.json = json;
        this.jam = jam;
        this.tautan = tautan;
    }

    @Override
    public String nama() {
        return "dokumen.penerbitan-sk";
    }

    @Override
    public Set<String> jenisEvent() {
        return Set.of(JenisEvent.PERMOHONAN_DISETUJUI, JenisEvent.TTE_SELESAI);
    }

    @Override
    public void tangani(EventMasuk e) {
        if (JenisEvent.PERMOHONAN_DISETUJUI.equals(e.jenis())) {
            susunSk(e);
        } else {
            catatSk(e);
        }
    }

    public Optional<SkPengesahan> skUntukPermohonan(String nomorPermohonan) {
        return skRepo.findByNomorPermohonan(nomorPermohonan);
    }

    public Optional<SkPengesahan> sk(String nomorSk) {
        return skRepo.findById(nomorSk);
    }

    public Optional<byte[]> isiSk(String nomorPermohonan) {
        return skUntukPermohonan(nomorPermohonan).flatMap(sk -> repositori.isi(sk.getLokasiBerkas()));
    }

    public String urlVerifikasi(String nomorSk) {
        return tautan.verifikasiSk(nomorSk);
    }

    private void susunSk(EventMasuk e) {
        String nomor = e.teks("nomorPermohonan");
        if (skRepo.findByNomorPermohonan(nomor).isPresent()) {
            return;
        }
        DataLegalitas d;
        try {
            d = json.treeToValue(e.node("data"), DataLegalitas.class);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Data legalitas pada event tidak terbaca", ex);
        }
        Instant tanggalSk = Instant.now(jam);
        String nomorSk = penomoran.nomorSk(d.perorangan(), LocalDate.now(jam));
        String urlQr = urlVerifikasi(nomorSk);
        PenyusunSk.HasilSusun hasil = penyusun.susun(d, nomorSk, tanggalSk, urlQr);
        String namaBerkas = (d.perorangan() ? "Sertifikat_" : "SK_") + nomorSk.replaceAll("[^A-Za-z0-9.]+", "_") + ".pdf";
        RepositoriDokumen.Berkas berkas = repositori.simpan("SK", namaBerkas, "application/pdf", hasil.isi(), hasil.halaman());
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("nomorPermohonan", nomor);
        payload.put("nomorSk", nomorSk);
        payload.put("jenisSk", d.perorangan() ? JENIS_SK_PERORANGAN : JENIS_SK_PT);
        payload.put("tanggalSk", tanggalSk.toString());
        payload.put("idBerkas", berkas.id());
        payload.put("lokasi", berkas.lokasi());
        payload.put("hash", berkas.hash());
        payload.put("qr", urlQr);
        payload.put("idPemohon", e.angka("idPemohon"));
        payload.put("idPerseroan", d.idPerseroan());
        payload.put("namaPerseroan", d.namaPerseroan());
        penerbit.terbitkan(JenisEvent.MINTA_TTE, nomor, payload);
    }

    private void catatSk(EventMasuk e) {
        String nomor = e.teks("nomorPermohonan");
        if (skRepo.findByNomorPermohonan(nomor).isPresent()) {
            return;
        }
        SkPengesahan sk = new SkPengesahan();
        sk.setNomorSk(e.teks("nomorSk"));
        sk.setJenisSk(e.teks("jenisSk"));
        sk.setTanggalSk(Instant.parse(e.teks("tanggalSk")));
        sk.setHashDokumen(e.teks("hash"));
        sk.setKodeQrSegel(e.teks("qr"));
        sk.setNomorSeriSertifikatTte(e.teks("nomorSeri"));
        sk.setStatusSk("BERLAKU");
        sk.setNomorPermohonan(nomor);
        sk.setLokasiBerkas(e.teks("lokasi"));
        sk.setTandaTanganTte(e.teks("tandaTangan"));
        skRepo.save(sk);
        Map<String, Object> payload = new LinkedHashMap<>();
        for (String k : new String[] {"nomorPermohonan", "nomorSk", "jenisSk", "tanggalSk", "hash", "qr", "nomorSeri",
            "tandaTangan", "lokasi", "waktuTte", "idPerseroan", "namaPerseroan"}) {
            payload.put(k, e.teks(k));
        }
        payload.put("idPemohon", e.angka("idPemohon"));
        penerbit.terbitkan(JenisEvent.SK_DITERBITKAN, nomor, payload);
    }
}
