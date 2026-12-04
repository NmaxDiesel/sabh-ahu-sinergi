package id.go.ahu.sabh.notifikasi;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Notifikasi di dalam aplikasi (ikon lonceng).
 */
@Entity
@Table(name = "notifikasi")
public class Notifikasi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_notifikasi")
    private Long idNotifikasi;

    @Column(name = "id_pengguna", nullable = false)
    private Long idPengguna;

    @Column(name = "judul", nullable = false, length = 150)
    private String judul;

    @Column(name = "isi", nullable = false, length = 500)
    private String isi;

    @Column(name = "tautan", length = 255)
    private String tautan;

    @Column(name = "dibaca", nullable = false)
    private boolean dibaca;

    @Column(name = "dibuat_pada", nullable = false)
    private Instant dibuatPada;

    public Long getIdNotifikasi() {
        return idNotifikasi;
    }

    public Long getIdPengguna() {
        return idPengguna;
    }

    public void setIdPengguna(Long idPengguna) {
        this.idPengguna = idPengguna;
    }

    public String getJudul() {
        return judul;
    }

    public void setJudul(String judul) {
        this.judul = judul;
    }

    public String getIsi() {
        return isi;
    }

    public void setIsi(String isi) {
        this.isi = isi;
    }

    public String getTautan() {
        return tautan;
    }

    public void setTautan(String tautan) {
        this.tautan = tautan;
    }

    public boolean isDibaca() {
        return dibaca;
    }

    public void setDibaca(boolean dibaca) {
        this.dibaca = dibaca;
    }

    public Instant getDibuatPada() {
        return dibuatPada;
    }

    public void setDibuatPada(Instant dibuatPada) {
        this.dibuatPada = dibuatPada;
    }
}
