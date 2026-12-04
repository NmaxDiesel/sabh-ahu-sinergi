package id.go.ahu.sabh.pencarian;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import id.go.ahu.sabh.bersama.data.Zona2Jdbc;
import id.go.ahu.sabh.bersama.event.DataLegalitas;
import id.go.ahu.sabh.bersama.util.Hash;
import id.go.ahu.sabh.integrasi.GangguanMitra;
import id.go.ahu.sabh.integrasi.GatewayIntegrasi;
import id.go.ahu.sabh.nama.PencocokNama;

/**
 * Layanan Pencarian dan Profil Publik. Semua kueri hanya membaca Zona 2, sehingga lalu lintas publik
 * tidak membebani basis data transaksi (NFR-02). Pemeringkatan nama meniru pencarian OpenSearch yang
 * toleran salah ketik.
 */
@Service
public class LayananPencarian {

    public record HasilCari(String jenis, String id, String nama, String status, String nomorSk, Instant tanggalSk,
            String kabKota, Instant berlakuSampai, double skor) {

        public boolean isPerseroan() {
            return "PERSEROAN".equals(jenis);
        }
    }

    public record Profil(String idPerseroan, String nama, String singkatan, String jenisPerseroan, String status,
            String nomorSk, Instant tanggalSk, String kabKota, String provinsi, String alamat, BigDecimal modalDasar,
            BigDecimal modalDisetor, BigDecimal nilaiNominalSaham, String nib, String namaNotaris, List<Map<String, Object>> pengurus,
            List<Map<String, Object>> pemegangSaham, List<Map<String, Object>> kbli, long jumlahLembar, Instant pembaruan) {

        public boolean isPerorangan() {
            return "PERORANGAN".equals(jenisPerseroan);
        }
    }

    public record SkPublik(String nomorSk, String idPerseroan, String namaPerseroan, String jenisSk, Instant tanggalSk,
            String hashDokumen, String nomorSeri, String tandaTangan, String status) {
    }

    public record DataAph(DataLegalitas data, String nomorSk, String nib, String tanggalSk) {
    }

    private final Zona2Jdbc zona2;
    private final PenyandiData penyandi;
    private final GatewayIntegrasi gateway;
    private final ObjectMapper json;
    private final Clock jam;

    public LayananPencarian(Zona2Jdbc zona2, PenyandiData penyandi, GatewayIntegrasi gateway, ObjectMapper json, Clock jam) {
        this.zona2 = zona2;
        this.penyandi = penyandi;
        this.gateway = gateway;
        this.json = json;
        this.jam = jam;
    }

    public List<HasilCari> cari(String kataKunci, boolean termasukPemesanan) {
        String q = kataKunci == null ? "" : kataKunci.trim();
        if (q.length() < 2) {
            return List.of();
        }
        List<HasilCari> hasil = new ArrayList<>();
        String nomorSk = q.toUpperCase(Locale.ROOT);
        String qKunci = String.join(" ", PencocokNama.token(q));
        zona2.jdbc().query("select id_perseroan, nama_perseroan, nama_kunci, status_keaktifan, nomor_sk_terakhir, tanggal_sk, kab_kota "
                + "from profil_perseroan_public_view", rs -> {
                    double skor = skor(qKunci, rs.getString("nama_kunci"), rs.getString("nama_perseroan"));
                    if (nomorSk.equals(rs.getString("nomor_sk_terakhir"))) {
                        skor = 2;
                    }
                    if (skor >= 0.34) {
                        hasil.add(new HasilCari("PERSEROAN", rs.getString("id_perseroan"), rs.getString("nama_perseroan"),
                                rs.getString("status_keaktifan"), rs.getString("nomor_sk_terakhir"), waktu(rs, "tanggal_sk"),
                                rs.getString("kab_kota"), null, skor));
                    }
                });
        if (termasukPemesanan) {
            zona2.jdbc().query("select nomor_pemesanan, nama_diusulkan, nama_kunci, berlaku_sampai from pemesanan_nama_public_view "
                    + "where status = 'AKTIF' and berlaku_sampai > ?", rs -> {
                        double skor = skor(qKunci, rs.getString("nama_kunci"), rs.getString("nama_diusulkan"));
                        if (skor >= 0.34) {
                            hasil.add(new HasilCari("PEMESANAN", rs.getString("nomor_pemesanan"), rs.getString("nama_diusulkan"),
                                    "NAMA_DIPESAN", null, null, null, waktu(rs, "berlaku_sampai"), skor));
                        }
                    }, Timestamp.from(Instant.now(jam)));
        }
        hasil.sort(Comparator.comparingDouble(HasilCari::skor).reversed().thenComparing(HasilCari::nama));
        return hasil.size() > 20 ? hasil.subList(0, 20) : hasil;
    }

    public Optional<Profil> profil(String idPerseroan) {
        return zona2.jdbc().query("select * from profil_perseroan_public_view where id_perseroan = ?", (rs, i) -> {
            JsonNode d = baca(rs.getString("data_publik"));
            return new Profil(rs.getString("id_perseroan"), rs.getString("nama_perseroan"), rs.getString("singkatan"),
                    rs.getString("jenis_perseroan"), rs.getString("status_keaktifan"), rs.getString("nomor_sk_terakhir"),
                    waktu(rs, "tanggal_sk"), rs.getString("kab_kota"), rs.getString("provinsi"), rs.getString("alamat"),
                    rs.getBigDecimal("modal_dasar"), rs.getBigDecimal("modal_disetor"), rs.getBigDecimal("nilai_nominal_saham"),
                    rs.getString("nib"), rs.getString("nama_notaris"), daftar(d.get("pengurus")), daftar(d.get("pemegangSaham")),
                    daftar(d.get("kbli")), d.path("jumlahLembar").asLong(), waktu(rs, "last_sync_timestamp"));
        }, idPerseroan).stream().findFirst();
    }

    public Optional<SkPublik> sk(String nomorSk) {
        if (nomorSk == null || nomorSk.isBlank()) {
            return Optional.empty();
        }
        return zona2.jdbc().query("select * from sk_public_view where upper(nomor_sk) = upper(?)", this::keSk, nomorSk.trim())
                .stream().findFirst();
    }

    /** Pencocokan hash (digital seal): berkas yang diunggah dibandingkan dengan arsip SABH. */
    public Optional<SkPublik> skDenganBerkas(byte[] isi) {
        String hash = Hash.sha256Hex(isi);
        return zona2.jdbc().query("select * from sk_public_view where hash_dokumen = ?", this::keSk, hash).stream().findFirst();
    }

    /** Memeriksa nilai TTE pada arsip ke BSrE. Bila BSrE terganggu, hasilnya tidak diketahui (null). */
    public Boolean tteSah(SkPublik sk) {
        try {
            return gateway.verifikasiTte(sk.hashDokumen(), sk.tandaTangan());
        } catch (GangguanMitra e) {
            return null;
        }
    }

    public List<HasilCari> cariAph(String kataKunci) {
        return cari(kataKunci, false);
    }

    public Optional<DataAph> dataAph(String idPerseroan) {
        return zona2.jdbc().query("select encrypted_payload_data from stakeholder_read_view where id_perseroan = ? and view_type = 'APH'",
                (rs, i) -> rs.getString(1), idPerseroan).stream().findFirst().map(sandi -> {
                    try {
                        JsonNode n = json.readTree(penyandi.buka(sandi));
                        return new DataAph(json.treeToValue(n.get("data"), DataLegalitas.class), n.path("nomorSk").asText(),
                                n.path("nib").asText(), n.path("tanggalSk").asText());
                    } catch (JsonProcessingException e) {
                        throw new IllegalStateException(e);
                    }
                });
    }

    /** Contoh isi kolom terenkripsi untuk ditunjukkan di halaman admin basis data. */
    public Optional<String> contohDataTerenkripsi() {
        return zona2.jdbc().query("select encrypted_payload_data from stakeholder_read_view limit 1", (rs, i) -> rs.getString(1))
                .stream().findFirst();
    }

    public long jumlahProfil() {
        Long n = zona2.jdbc().queryForObject("select count(*) from profil_perseroan_public_view", Long.class);
        return n == null ? 0 : n;
    }

    public Instant pembaruanTerakhir() {
        Timestamp t = zona2.jdbc().queryForObject("select max(last_sync_timestamp) from profil_perseroan_public_view", Timestamp.class);
        return t == null ? null : t.toInstant();
    }

    private static double skor(String qKunci, String namaKunci, String nama) {
        if (qKunci.isEmpty()) {
            return 0;
        }
        if (namaKunci.contains(qKunci)) {
            return 1.5;
        }
        double s = PencocokNama.skorMirip(qKunci, nama);
        // setiap kata kueri yang muncul di nama menambah relevansi (mirip pencarian teks penuh)
        int cocok = 0;
        String[] kata = qKunci.split(" ");
        for (String k : kata) {
            if (namaKunci.contains(k)) {
                cocok++;
            }
        }
        return Math.max(s, (double) cocok / kata.length);
    }

    private SkPublik keSk(ResultSet rs, int i) throws SQLException {
        return new SkPublik(rs.getString("nomor_sk"), rs.getString("id_perseroan"), rs.getString("nama_perseroan"),
                rs.getString("jenis_sk"), waktu(rs, "tanggal_sk"), rs.getString("hash_dokumen"),
                rs.getString("nomor_seri_sertifikat_tte"), rs.getString("tanda_tangan_tte"), rs.getString("status_sk"));
    }

    private static Instant waktu(ResultSet rs, String kolom) throws SQLException {
        Timestamp t = rs.getTimestamp(kolom);
        return t == null ? null : t.toInstant();
    }

    private JsonNode baca(String s) {
        try {
            return json.readTree(s);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private List<Map<String, Object>> daftar(JsonNode n) {
        if (n == null) {
            return List.of();
        }
        return json.convertValue(n, new TypeReference<List<Map<String, Object>>>() {
        });
    }
}
