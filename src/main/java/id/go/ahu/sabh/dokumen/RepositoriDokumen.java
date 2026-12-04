package id.go.ahu.sabh.dokumen;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import id.go.ahu.sabh.bersama.data.DokumenJdbc;
import id.go.ahu.sabh.bersama.util.Hash;

/**
 * Repositori dokumen (pengganti object storage): menyimpan salinan akta dan SK.
 * Alamat berkas ditulis sebagai {@code repositori-dokumen://berkas/{id}} dan disimpan di kolom lokasi_berkas.
 */
@Service
public class RepositoriDokumen {

    public static final String AWALAN = "repositori-dokumen://berkas/";

    public record Berkas(String id, String kategori, String nama, String jenisKonten, long ukuran, String hash,
            Integer halaman, Instant dibuat) {

        public String lokasi() {
            return AWALAN + id;
        }
    }

    private final DokumenJdbc db;
    private final Clock jam;

    public RepositoriDokumen(DokumenJdbc db, Clock jam) {
        this.db = db;
        this.jam = jam;
    }

    public Berkas simpan(String kategori, String nama, String jenisKonten, byte[] isi, Integer halaman) {
        String id = UUID.randomUUID().toString();
        String hash = Hash.sha256Hex(isi);
        Instant sekarang = Instant.now(jam);
        db.jdbc().update("insert into berkas (id_berkas, kategori, nama_berkas, jenis_konten, ukuran_byte, hash_sha256, "
                + "jumlah_halaman, isi, dibuat_pada) values (?,?,?,?,?,?,?,?,?)",
                id, kategori, nama, jenisKonten, (long) isi.length, hash, halaman, isi, Timestamp.from(sekarang));
        return new Berkas(id, kategori, nama, jenisKonten, isi.length, hash, halaman, sekarang);
    }

    public Optional<byte[]> isi(String lokasiAtauId) {
        List<byte[]> hasil = db.jdbc().query("select isi from berkas where id_berkas = ?",
                (rs, i) -> rs.getBytes("isi"), idDari(lokasiAtauId));
        return hasil.stream().findFirst();
    }

    public Optional<Berkas> info(String lokasiAtauId) {
        List<Berkas> hasil = db.jdbc().query("select id_berkas, kategori, nama_berkas, jenis_konten, ukuran_byte, hash_sha256, "
                + "jumlah_halaman, dibuat_pada from berkas where id_berkas = ?",
                (rs, i) -> new Berkas(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getLong(5),
                        rs.getString(6), (Integer) rs.getObject(7), rs.getTimestamp(8).toInstant()), idDari(lokasiAtauId));
        return hasil.stream().findFirst();
    }

    public long jumlah() {
        Long n = db.jdbc().queryForObject("select count(*) from berkas", Long.class);
        return n == null ? 0 : n;
    }

    public long totalUkuran() {
        Long n = db.jdbc().queryForObject("select coalesce(sum(ukuran_byte), 0) from berkas", Long.class);
        return n == null ? 0 : n;
    }

    public static String idDari(String lokasiAtauId) {
        if (lokasiAtauId == null) {
            return "";
        }
        return lokasiAtauId.startsWith(AWALAN) ? lokasiAtauId.substring(AWALAN.length()) : lokasiAtauId;
    }
}
