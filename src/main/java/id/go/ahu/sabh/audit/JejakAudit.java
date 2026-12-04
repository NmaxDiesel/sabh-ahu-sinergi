package id.go.ahu.sabh.audit;

import java.time.Instant;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Baris JEJAK_AUDIT. Hanya boleh ditambah; setiap baris terkait ke baris sebelumnya lewat hash. */
@Entity
@Table(name = "jejak_audit")
public class JejakAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_jejak")
    private Long idJejak;

    @Column(name = "id_pengguna", nullable = false)
    private Long idPengguna;

    @Column(name = "waktu_akses", nullable = false)
    private Instant waktuAkses;

    @Column(name = "alamat_ip", length = 45)
    private String alamatIp;

    @Column(name = "modul", nullable = false, length = 100)
    private String modul;

    @Column(name = "tindakan", nullable = false, length = 255)
    private String tindakan;

    @Column(name = "hash_payload", length = 64)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String hashPayload;

    @Column(name = "nomor_permohonan", length = 20)
    private String nomorPermohonan;

    @Column(name = "hash_sebelumnya", nullable = false, length = 64)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String hashSebelumnya;

    @Column(name = "hash_rantai", nullable = false, length = 64)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String hashRantai;

    public Long getIdJejak() {
        return idJejak;
    }

    public Long getIdPengguna() {
        return idPengguna;
    }

    public void setIdPengguna(Long idPengguna) {
        this.idPengguna = idPengguna;
    }

    public Instant getWaktuAkses() {
        return waktuAkses;
    }

    public void setWaktuAkses(Instant waktuAkses) {
        this.waktuAkses = waktuAkses;
    }

    public String getAlamatIp() {
        return alamatIp;
    }

    public void setAlamatIp(String alamatIp) {
        this.alamatIp = alamatIp;
    }

    public String getModul() {
        return modul;
    }

    public void setModul(String modul) {
        this.modul = modul;
    }

    public String getTindakan() {
        return tindakan;
    }

    public void setTindakan(String tindakan) {
        this.tindakan = tindakan;
    }

    public String getHashPayload() {
        return hashPayload;
    }

    public void setHashPayload(String hashPayload) {
        this.hashPayload = hashPayload;
    }

    public String getNomorPermohonan() {
        return nomorPermohonan;
    }

    public void setNomorPermohonan(String nomorPermohonan) {
        this.nomorPermohonan = nomorPermohonan;
    }

    public String getHashSebelumnya() {
        return hashSebelumnya;
    }

    public void setHashSebelumnya(String hashSebelumnya) {
        this.hashSebelumnya = hashSebelumnya;
    }

    public String getHashRantai() {
        return hashRantai;
    }

    public void setHashRantai(String hashRantai) {
        this.hashRantai = hashRantai;
    }

    /** Isi yang di-hash untuk membentuk rantai. Urutannya tidak boleh diubah. */
    public String isiRantai() {
        return String.join("|", hashSebelumnya, String.valueOf(idPengguna), String.valueOf(waktuAkses.toEpochMilli()),
                String.valueOf(alamatIp), modul, tindakan, String.valueOf(hashPayload), String.valueOf(nomorPermohonan));
    }
}
