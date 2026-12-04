package id.go.ahu.sabh.notifikasi;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Pesan email atau WhatsApp yang dikirim lewat gateway (disimulasikan, tidak benar-benar terkirim).
 */
@Entity
@Table(name = "pesan_keluar")
public class PesanKeluar {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pesan")
    private Long idPesan;

    @Column(name = "kanal", nullable = false, length = 10)
    private String kanal;

    @Column(name = "tujuan", nullable = false, length = 150)
    private String tujuan;

    @Column(name = "subjek", nullable = false, length = 200)
    private String subjek;

    @Column(name = "isi", nullable = false, length = 1000)
    private String isi;

    @Column(name = "status", nullable = false, length = 30)
    private String status;

    @Column(name = "dibuat_pada", nullable = false)
    private Instant dibuatPada;

    @Column(name = "id_pengguna")
    private Long idPengguna;

    public Long getIdPesan() {
        return idPesan;
    }

    public String getKanal() {
        return kanal;
    }

    public void setKanal(String kanal) {
        this.kanal = kanal;
    }

    public String getTujuan() {
        return tujuan;
    }

    public void setTujuan(String tujuan) {
        this.tujuan = tujuan;
    }

    public String getSubjek() {
        return subjek;
    }

    public void setSubjek(String subjek) {
        this.subjek = subjek;
    }

    public String getIsi() {
        return isi;
    }

    public void setIsi(String isi) {
        this.isi = isi;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Instant getDibuatPada() {
        return dibuatPada;
    }

    public void setDibuatPada(Instant dibuatPada) {
        this.dibuatPada = dibuatPada;
    }

    public Long getIdPengguna() {
        return idPengguna;
    }

    public void setIdPengguna(Long idPengguna) {
        this.idPengguna = idPengguna;
    }
}
