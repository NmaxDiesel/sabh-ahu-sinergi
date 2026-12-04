package id.go.ahu.sabh.pencarian;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import id.go.ahu.sabh.bersama.data.Zona2Jdbc;
import id.go.ahu.sabh.bersama.event.DataLegalitas;
import id.go.ahu.sabh.bersama.event.EventMasuk;
import id.go.ahu.sabh.bersama.event.JenisEvent;
import id.go.ahu.sabh.bersama.event.PelangganEvent;
import id.go.ahu.sabh.bersama.util.Nik;
import id.go.ahu.sabh.nama.PencocokNama;

/**
 * Proyeksi event ke model baca Zona 2 (ADR 002, CQRS). Layanan Pencarian Publik berlangganan
 * PerseroanDisahkan dan event pemesanan nama, lalu memperbarui tabel baca. NIK dimasking untuk jalur publik
 * dan data lengkap untuk APH disimpan terenkripsi.
 */
@Component
@Order(60)
public class ProyektorBaca implements PelangganEvent {

    private final Zona2Jdbc zona2;
    private final PenyandiData penyandi;
    private final ObjectMapper json;
    private final Clock jam;

    public ProyektorBaca(Zona2Jdbc zona2, PenyandiData penyandi, ObjectMapper json, Clock jam) {
        this.zona2 = zona2;
        this.penyandi = penyandi;
        this.json = json;
        this.jam = jam;
    }

    @Override
    public String nama() {
        return "pencarian.proyeksi-zona2";
    }

    @Override
    public Set<String> jenisEvent() {
        return Set.of(JenisEvent.PERSEROAN_DISAHKAN, JenisEvent.PEMESANAN_NAMA_DIBUAT, JenisEvent.PEMESANAN_NAMA_BERUBAH);
    }

    @Override
    public void tangani(EventMasuk e) {
        if (JenisEvent.PERSEROAN_DISAHKAN.equals(e.jenis())) {
            proyeksiPerseroan(e);
        } else {
            String status = JenisEvent.PEMESANAN_NAMA_DIBUAT.equals(e.jenis()) ? "AKTIF" : e.teks("status");
            String nomor = e.teks("nomorPemesanan");
            String nama = e.teks("nama");
            Instant berlaku = Instant.parse(e.teks("berlakuSampai"));
            zona2.dalamTransaksi(() -> {
                zona2.jdbc().update("delete from pemesanan_nama_public_view where nomor_pemesanan = ?", nomor);
                zona2.jdbc().update("insert into pemesanan_nama_public_view (nomor_pemesanan, nama_diusulkan, nama_kunci, status, "
                        + "berlaku_sampai, last_sync_timestamp) values (?,?,?,?,?,?)", nomor, nama,
                        String.join(" ", PencocokNama.token(nama)), status, Timestamp.from(berlaku), Timestamp.from(Instant.now(jam)));
            });
        }
    }

    private void proyeksiPerseroan(EventMasuk e) {
        DataLegalitas d;
        try {
            d = json.treeToValue(e.node("data"), DataLegalitas.class);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Data legalitas tidak terbaca", ex);
        }
        Instant sekarang = Instant.now(jam);
        Timestamp tanggalSk = Timestamp.from(Instant.parse(e.teks("tanggalSk")));
        String dataPublik = tulisJson(dataPublik(d));
        String dataAph = tulisJson(Map.of("data", d, "nomorSk", e.teks("nomorSk"), "nib", String.valueOf(e.teks("nib")),
                "tanggalSk", e.teks("tanggalSk")));
        zona2.dalamTransaksi(() -> {
            zona2.jdbc().update("delete from profil_perseroan_public_view where id_perseroan = ?", d.idPerseroan());
            zona2.jdbc().update("insert into profil_perseroan_public_view (id_perseroan, nama_perseroan, nama_kunci, singkatan, "
                    + "jenis_perseroan, status_keaktifan, nomor_sk_terakhir, tanggal_sk, kab_kota, provinsi, alamat, modal_dasar, "
                    + "modal_disetor, nilai_nominal_saham, nib, nama_notaris, data_publik, qr_digital_seal_url, last_sync_timestamp) "
                    + "values (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    d.idPerseroan(), d.namaPerseroan(), String.join(" ", PencocokNama.token(d.namaPerseroan())), d.singkatan(),
                    d.jenisPerseroan(), "AKTIF", e.teks("nomorSk"), tanggalSk, d.kabKota(), d.provinsi(), d.alamatLengkap(),
                    d.modalDasar(), d.modalDisetor(), d.nilaiNominalSaham(), e.teks("nib"), d.namaNotaris(), dataPublik,
                    e.teks("qr"), Timestamp.from(sekarang));
            zona2.jdbc().update("delete from stakeholder_read_view where id_perseroan = ? and view_type = 'APH'", d.idPerseroan());
            zona2.jdbc().update("insert into stakeholder_read_view (id_perseroan, view_type, encrypted_payload_data, access_level, "
                    + "last_cdc_sync) values (?,?,?,?,?)", d.idPerseroan(), "APH", penyandi.sandikan(dataAph), "TERBATAS_APH",
                    Timestamp.from(sekarang));
            zona2.jdbc().update("delete from sk_public_view where nomor_sk = ?", e.teks("nomorSk"));
            zona2.jdbc().update("insert into sk_public_view (nomor_sk, id_perseroan, nama_perseroan, jenis_sk, tanggal_sk, hash_dokumen, "
                    + "nomor_seri_sertifikat_tte, tanda_tangan_tte, status_sk, last_sync_timestamp) values (?,?,?,?,?,?,?,?,?,?)",
                    e.teks("nomorSk"), d.idPerseroan(), d.namaPerseroan(), e.teks("jenisSk"), tanggalSk, e.teks("hash"),
                    e.teks("nomorSeri"), e.teks("tandaTangan"), "BERLAKU", Timestamp.from(sekarang));
        });
    }

    /** Data untuk jalur publik: NIK dimasking, tanpa data pemilik manfaat (UU 27/2022). */
    private Map<String, Object> dataPublik(DataLegalitas d) {
        List<Map<String, Object>> pengurus = new ArrayList<>();
        for (DataLegalitas.Pengurus p : d.pengurus()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("nama", p.nama());
            m.put("nik", Nik.samarkan(p.nik()));
            m.put("jabatan", p.jabatan());
            m.put("organ", p.organ());
            pengurus.add(m);
        }
        List<Map<String, Object>> saham = new ArrayList<>();
        for (DataLegalitas.Saham s : d.pemegangSaham()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("nama", s.nama());
            m.put("nik", Nik.samarkan(s.nik()));
            m.put("lembar", s.lembar());
            m.put("nilai", s.nilai());
            m.put("persen", s.persen());
            saham.add(m);
        }
        List<Map<String, Object>> kbli = new ArrayList<>();
        for (DataLegalitas.Kegiatan k : d.kbli()) {
            kbli.add(Map.of("kode", k.kode(), "judul", k.judul()));
        }
        Map<String, Object> hasil = new LinkedHashMap<>();
        hasil.put("pengurus", pengurus);
        hasil.put("pemegangSaham", saham);
        hasil.put("kbli", kbli);
        hasil.put("jumlahLembar", d.jumlahLembar());
        return hasil;
    }

    private String tulisJson(Object o) {
        try {
            return json.writeValueAsString(o);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
