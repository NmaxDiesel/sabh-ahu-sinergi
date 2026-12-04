package id.go.ahu.sabh.integrasi;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.JsonNode;

import id.go.ahu.sabh.bersama.event.EventMasuk;
import id.go.ahu.sabh.bersama.event.JenisEvent;
import id.go.ahu.sabh.bersama.event.PelangganEvent;
import id.go.ahu.sabh.bersama.event.PenerbitEvent;
import id.go.ahu.sabh.bersama.util.Nik;

/**
 * Langkah 6 sampai 8 pada alur utama P12: memadankan NIK ke Dukcapil serta NPWP/KSWP ke DJP.
 * Hasil pemadanan per orang dikirim sebagai OrangDipadankan; hasil keseluruhan permohonan dikirim sebagai
 * IdentitasDipadankan atau IdentitasTidakPadan. Bila mitra terganggu, pengecualian dilempar sehingga relay
 * mencoba ulang dan berkas tetap berstatus "validasi diantrekan".
 */
@Component
@Order(10)
public class KonsumenValidasiIdentitas implements PelangganEvent {

    private static final Duration MASA_PAKAI_HASIL = Duration.ofDays(30);

    private final GatewayIntegrasi gateway;
    private final PenerbitEvent penerbit;
    private final Clock jam;

    public KonsumenValidasiIdentitas(GatewayIntegrasi gateway, PenerbitEvent penerbit, Clock jam) {
        this.gateway = gateway;
        this.penerbit = penerbit;
        this.jam = jam;
    }

    @Override
    public String nama() {
        return "integrasi.validasi-identitas";
    }

    @Override
    public Set<String> jenisEvent() {
        return Set.of(JenisEvent.PEMADANAN_DIMINTA, JenisEvent.PERMOHONAN_DIAJUKAN);
    }

    @Override
    public void tangani(EventMasuk e) {
        if (JenisEvent.PEMADANAN_DIMINTA.equals(e.jenis())) {
            padankanSatu(e.teks("nik"), e.teks("nama"), e.teks("nomorPermohonan"), e.angka("idPemohon"));
            return;
        }
        String nomor = e.teks("nomorPermohonan");
        Long idPemohon = e.angka("idPemohon");
        List<String> tidakPadan = new ArrayList<>();
        List<String> kswpTidakValid = new ArrayList<>();
        List<String> nikBermasalah = new ArrayList<>();
        for (JsonNode o : e.node("orang")) {
            String nik = o.path("nik").asText();
            String namaOrang = o.path("nama").asText();
            boolean masihBerlaku = "PADAN".equals(o.path("statusPadan").asText()) && "VALID".equals(o.path("statusKswp").asText())
                    && !o.path("waktuPadan").isNull() && !o.path("waktuPadan").asText().isEmpty()
                    && Instant.parse(o.path("waktuPadan").asText()).isAfter(Instant.now(jam).minus(MASA_PAKAI_HASIL));
            Map<String, Object> hasil = masihBerlaku ? null : padankanSatu(nik, namaOrang, nomor, idPemohon);
            if (hasil != null && !Boolean.TRUE.equals(hasil.get("padan"))) {
                tidakPadan.add(namaOrang + " (NIK " + Nik.samarkan(nik) + "): " + hasil.get("alasan"));
                nikBermasalah.add(nik);
            } else if (hasil != null && "TIDAK_VALID".equals(hasil.get("kswp"))) {
                kswpTidakValid.add(namaOrang + " (NPWP " + Nik.samarkan(nik) + ")");
                nikBermasalah.add(nik);
            }
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("nomorPermohonan", nomor);
        payload.put("idPemohon", idPemohon);
        if (!tidakPadan.isEmpty()) {
            payload.put("jenis", "NIK");
            payload.put("alasan", "Pemadanan NIK ke Dukcapil tidak berhasil untuk " + String.join("; ", tidakPadan)
                    + ". Perbaiki data orang tersebut lalu ajukan kembali (RULE-01).");
            payload.put("nik", nikBermasalah);
            penerbit.terbitkan(JenisEvent.IDENTITAS_TIDAK_PADAN, nomor, payload);
        } else if (!kswpTidakValid.isEmpty()) {
            payload.put("jenis", "KSWP");
            payload.put("alasan", "Status KSWP pada DJP Coretax tidak valid untuk " + String.join(", ", kswpTidakValid)
                    + ". Pendaftaran ditolak sistem sesuai RULE-02.");
            payload.put("nik", nikBermasalah);
            penerbit.terbitkan(JenisEvent.IDENTITAS_TIDAK_PADAN, nomor, payload);
        } else {
            payload.put("jumlahOrang", e.node("orang").size());
            penerbit.terbitkan(JenisEvent.IDENTITAS_DIPADANKAN, nomor, payload);
        }
    }

    private Map<String, Object> padankanSatu(String nik, String nama, String nomorPermohonan, Long idPemohon) {
        GatewayIntegrasi.HasilPadan padan = gateway.padankanNik(nik, nama, nomorPermohonan);
        Map<String, Object> hasil = new LinkedHashMap<>();
        hasil.put("nik", nik);
        hasil.put("nama", padan.nama() != null ? padan.nama() : nama);
        hasil.put("padan", padan.padan());
        hasil.put("alasan", padan.alasan());
        hasil.put("waktu", Instant.now(jam).toString());
        hasil.put("nomorPermohonan", nomorPermohonan);
        hasil.put("idPemohon", idPemohon);
        if (padan.padan()) {
            GatewayIntegrasi.HasilKswp kswp = gateway.cekKswp(nik, nomorPermohonan);
            hasil.put("kswp", kswp.valid() ? "VALID" : "TIDAK_VALID");
            hasil.put("keteranganKswp", kswp.keterangan());
            hasil.put("tempatLahir", padan.tempatLahir());
            hasil.put("tanggalLahir", padan.tanggalLahir() == null ? null : padan.tanggalLahir().toString());
            hasil.put("jalan", padan.jalan());
            hasil.put("rtRw", padan.rtRw());
            hasil.put("kelurahan", padan.kelurahan());
            hasil.put("kecamatan", padan.kecamatan());
            hasil.put("kabKota", padan.kabKota());
            hasil.put("provinsi", padan.provinsi());
        }
        penerbit.terbitkan(JenisEvent.ORANG_DIPADANKAN, nomorPermohonan == null ? nik : nomorPermohonan, hasil);
        return hasil;
    }
}
