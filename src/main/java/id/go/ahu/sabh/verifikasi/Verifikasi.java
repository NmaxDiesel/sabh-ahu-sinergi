package id.go.ahu.sabh.verifikasi;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Satu putaran pemeriksaan permohonan oleh verifikator (atau SISTEM untuk persetujuan otomatis).
 * Satu permohonan dapat diperiksa lebih dari sekali; keputusan yang berlaku adalah yang terakhir (BR-19).
 */
@Entity
@Table(name = "verifikasi")
public class Verifikasi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_verifikasi")
    private Long idVerifikasi;

    @Column(name = "nomor_permohonan", nullable = false, length = 20)
    private String nomorPermohonan;

    @Column(name = "id_pengguna", nullable = false)
    private Long idPengguna;

    @Column(name = "waktu_mulai", nullable = false)
    private Instant waktuMulai;

    @Column(name = "waktu_selesai")
    private Instant waktuSelesai;

    @Column(name = "hasil", nullable = false, length = 20)
    private String hasil;

    @Column(name = "catatan", length = 1000)
    private String catatan;

    @Column(name = "periksa_substansi", length = 100)
    private String periksaSubstansi;

    public Long getIdVerifikasi() {
        return idVerifikasi;
    }

    public String getNomorPermohonan() {
        return nomorPermohonan;
    }

    public void setNomorPermohonan(String nomorPermohonan) {
        this.nomorPermohonan = nomorPermohonan;
    }

    public Long getIdPengguna() {
        return idPengguna;
    }

    public void setIdPengguna(Long idPengguna) {
        this.idPengguna = idPengguna;
    }

    public Instant getWaktuMulai() {
        return waktuMulai;
    }

    public void setWaktuMulai(Instant waktuMulai) {
        this.waktuMulai = waktuMulai;
    }

    public Instant getWaktuSelesai() {
        return waktuSelesai;
    }

    public void setWaktuSelesai(Instant waktuSelesai) {
        this.waktuSelesai = waktuSelesai;
    }

    public String getHasil() {
        return hasil;
    }

    public void setHasil(String hasil) {
        this.hasil = hasil;
    }

    public String getCatatan() {
        return catatan;
    }

    public void setCatatan(String catatan) {
        this.catatan = catatan;
    }

    public String getPeriksaSubstansi() {
        return periksaSubstansi;
    }

    public void setPeriksaSubstansi(String periksaSubstansi) {
        this.periksaSubstansi = periksaSubstansi;
    }

    public static final String DALAM_PEMERIKSAAN = "DALAM_PEMERIKSAAN";
    public static final String DISETUJUI = "DISETUJUI";
    public static final String DIKEMBALIKAN = "DIKEMBALIKAN";
    public static final String DITOLAK = "DITOLAK";

    public boolean isFinal() {
        return !DALAM_PEMERIKSAAN.equals(hasil);
    }
}
