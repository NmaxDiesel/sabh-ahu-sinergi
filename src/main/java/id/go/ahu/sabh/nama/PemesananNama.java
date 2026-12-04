package id.go.ahu.sabh.nama;

import java.time.Duration;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Pemesanan nama perseroan. Berlaku 60 hari sejak dipesan (BR-08).
 */
@Entity
@Table(name = "pemesanan_nama")
public class PemesananNama {

    @Id
    @Column(name = "nomor_pemesanan", length = 20)
    private String nomorPemesanan;

    @Column(name = "nama_diusulkan", nullable = false, length = 150)
    private String namaDiusulkan;

    @Column(name = "singkatan", length = 50)
    private String singkatan;

    @Column(name = "tanggal_pesan", nullable = false)
    private Instant tanggalPesan;

    @Column(name = "status_pemesanan", nullable = false, length = 20)
    private String statusPemesanan;

    @Column(name = "id_pengguna", nullable = false)
    private Long idPengguna;

    public String getNomorPemesanan() {
        return nomorPemesanan;
    }

    public void setNomorPemesanan(String nomorPemesanan) {
        this.nomorPemesanan = nomorPemesanan;
    }

    public String getNamaDiusulkan() {
        return namaDiusulkan;
    }

    public void setNamaDiusulkan(String namaDiusulkan) {
        this.namaDiusulkan = namaDiusulkan;
    }

    public String getSingkatan() {
        return singkatan;
    }

    public void setSingkatan(String singkatan) {
        this.singkatan = singkatan;
    }

    public Instant getTanggalPesan() {
        return tanggalPesan;
    }

    public void setTanggalPesan(Instant tanggalPesan) {
        this.tanggalPesan = tanggalPesan;
    }

    public String getStatusPemesanan() {
        return statusPemesanan;
    }

    public void setStatusPemesanan(String statusPemesanan) {
        this.statusPemesanan = statusPemesanan;
    }

    public Long getIdPengguna() {
        return idPengguna;
    }

    public void setIdPengguna(Long idPengguna) {
        this.idPengguna = idPengguna;
    }

    public static final Duration MASA_BERLAKU = Duration.ofDays(60);

    /** Atribut turunan [Tanggal_Kedaluwarsa] = Tanggal_Pesan + 60 hari (tidak disimpan). */
    public Instant getBerlakuSampai() {
        return tanggalPesan.plus(MASA_BERLAKU);
    }

    public boolean isAktif() {
        return "AKTIF".equals(statusPemesanan);
    }
}
