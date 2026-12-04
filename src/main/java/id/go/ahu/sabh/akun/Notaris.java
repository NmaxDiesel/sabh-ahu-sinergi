package id.go.ahu.sabh.akun;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Profil notaris beserta status sertifikat elektronik BSrE (BR-18).
 */
@Entity
@Table(name = "notaris")
public class Notaris {

    @Id
    @Column(name = "nomor_sk_notaris", length = 50)
    private String nomorSkNotaris;

    @Column(name = "nama_notaris", nullable = false, length = 150)
    private String namaNotaris;

    @Column(name = "kedudukan", nullable = false, length = 100)
    private String kedudukan;

    @Column(name = "jalan", length = 200)
    private String jalan;

    @Column(name = "kab_kota", length = 100)
    private String kabKota;

    @Column(name = "provinsi", length = 100)
    private String provinsi;

    @Column(name = "status_sertifikat_tte", nullable = false, length = 20)
    private String statusSertifikatTte;

    @Column(name = "tanggal_akhir_sertifikat", nullable = false)
    private LocalDate tanggalAkhirSertifikat;

    @Column(name = "id_pengguna", nullable = false)
    private Long idPengguna;

    public String getNomorSkNotaris() {
        return nomorSkNotaris;
    }

    public void setNomorSkNotaris(String nomorSkNotaris) {
        this.nomorSkNotaris = nomorSkNotaris;
    }

    public String getNamaNotaris() {
        return namaNotaris;
    }

    public void setNamaNotaris(String namaNotaris) {
        this.namaNotaris = namaNotaris;
    }

    public String getKedudukan() {
        return kedudukan;
    }

    public void setKedudukan(String kedudukan) {
        this.kedudukan = kedudukan;
    }

    public String getJalan() {
        return jalan;
    }

    public void setJalan(String jalan) {
        this.jalan = jalan;
    }

    public String getKabKota() {
        return kabKota;
    }

    public void setKabKota(String kabKota) {
        this.kabKota = kabKota;
    }

    public String getProvinsi() {
        return provinsi;
    }

    public void setProvinsi(String provinsi) {
        this.provinsi = provinsi;
    }

    public String getStatusSertifikatTte() {
        return statusSertifikatTte;
    }

    public void setStatusSertifikatTte(String statusSertifikatTte) {
        this.statusSertifikatTte = statusSertifikatTte;
    }

    public LocalDate getTanggalAkhirSertifikat() {
        return tanggalAkhirSertifikat;
    }

    public void setTanggalAkhirSertifikat(LocalDate tanggalAkhirSertifikat) {
        this.tanggalAkhirSertifikat = tanggalAkhirSertifikat;
    }

    public Long getIdPengguna() {
        return idPengguna;
    }

    public void setIdPengguna(Long idPengguna) {
        this.idPengguna = idPengguna;
    }

    /** BR-18: notaris hanya dapat mengajukan bila sertifikat elektroniknya berlaku pada tanggal pengajuan. */
    public boolean sertifikatBerlaku(LocalDate tanggal) {
        return "AKTIF".equals(statusSertifikatTte) && !tanggalAkhirSertifikat.isBefore(tanggal);
    }
}
