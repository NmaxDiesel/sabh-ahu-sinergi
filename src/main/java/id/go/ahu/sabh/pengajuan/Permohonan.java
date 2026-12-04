package id.go.ahu.sabh.pengajuan;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * Permohonan layanan atas satu perseroan; poros alur layanan (Tugas 4).
 */
@Entity
@Table(name = "permohonan")
public class Permohonan {

    @Id
    @Column(name = "nomor_permohonan", length = 20)
    private String nomorPermohonan;

    @Column(name = "jenis_layanan", nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    private JenisLayanan jenisLayanan;

    @Column(name = "tanggal_diajukan")
    private Instant tanggalDiajukan;

    @Column(name = "status_permohonan", nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    private StatusPermohonan statusPermohonan;

    @Column(name = "tanggal_selesai")
    private Instant tanggalSelesai;

    @Column(name = "id_perseroan", nullable = false, length = 20)
    private String idPerseroan;

    @Column(name = "id_pengguna", nullable = false)
    private Long idPengguna;

    @Column(name = "nomor_pemesanan", length = 20)
    private String nomorPemesanan;

    @Column(name = "dibuat_pada", nullable = false)
    private Instant dibuatPada;

    @Column(name = "diperbarui_pada", nullable = false)
    private Instant diperbaruiPada;

    @Column(name = "langkah_terakhir", nullable = false)
    private int langkahTerakhir;

    @Column(name = "id_tte_pengaju", length = 100)
    private String idTtePengaju;

    @Version
    @Column(name = "versi", nullable = false)
    private Long versi;

    public String getNomorPermohonan() {
        return nomorPermohonan;
    }

    public void setNomorPermohonan(String nomorPermohonan) {
        this.nomorPermohonan = nomorPermohonan;
    }

    public JenisLayanan getJenisLayanan() {
        return jenisLayanan;
    }

    public void setJenisLayanan(JenisLayanan jenisLayanan) {
        this.jenisLayanan = jenisLayanan;
    }

    public Instant getTanggalDiajukan() {
        return tanggalDiajukan;
    }

    public void setTanggalDiajukan(Instant tanggalDiajukan) {
        this.tanggalDiajukan = tanggalDiajukan;
    }

    public StatusPermohonan getStatusPermohonan() {
        return statusPermohonan;
    }

    public void setStatusPermohonan(StatusPermohonan statusPermohonan) {
        this.statusPermohonan = statusPermohonan;
    }

    public Instant getTanggalSelesai() {
        return tanggalSelesai;
    }

    public void setTanggalSelesai(Instant tanggalSelesai) {
        this.tanggalSelesai = tanggalSelesai;
    }

    public String getIdPerseroan() {
        return idPerseroan;
    }

    public void setIdPerseroan(String idPerseroan) {
        this.idPerseroan = idPerseroan;
    }

    public Long getIdPengguna() {
        return idPengguna;
    }

    public void setIdPengguna(Long idPengguna) {
        this.idPengguna = idPengguna;
    }

    public String getNomorPemesanan() {
        return nomorPemesanan;
    }

    public void setNomorPemesanan(String nomorPemesanan) {
        this.nomorPemesanan = nomorPemesanan;
    }

    public Instant getDibuatPada() {
        return dibuatPada;
    }

    public void setDibuatPada(Instant dibuatPada) {
        this.dibuatPada = dibuatPada;
    }

    public Instant getDiperbaruiPada() {
        return diperbaruiPada;
    }

    public void setDiperbaruiPada(Instant diperbaruiPada) {
        this.diperbaruiPada = diperbaruiPada;
    }

    public int getLangkahTerakhir() {
        return langkahTerakhir;
    }

    public void setLangkahTerakhir(int langkahTerakhir) {
        this.langkahTerakhir = langkahTerakhir;
    }

    public String getIdTtePengaju() {
        return idTtePengaju;
    }

    public void setIdTtePengaju(String idTtePengaju) {
        this.idTtePengaju = idTtePengaju;
    }

    public Long getVersi() {
        return versi;
    }

    public boolean bolehDiubah() {
        return statusPermohonan == StatusPermohonan.DRAF || statusPermohonan == StatusPermohonan.DIKEMBALIKAN;
    }
}
