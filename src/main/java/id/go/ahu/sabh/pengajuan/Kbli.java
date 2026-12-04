package id.go.ahu.sabh.pengajuan;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Klasifikasi Baku Lapangan Usaha Indonesia (hubungan unary ke induk).
 */
@Entity
@Table(name = "kbli")
public class Kbli {

    @Id
    @Column(name = "kode_kbli", length = 5)
    private String kodeKbli;

    @Column(name = "judul_kbli", nullable = false, length = 255)
    private String judulKbli;

    @Column(name = "tingkat", nullable = false, length = 20)
    private String tingkat;

    @Column(name = "uraian", length = 1000)
    private String uraian;

    @Column(name = "kode_induk", length = 5)
    private String kodeInduk;

    public String getKodeKbli() {
        return kodeKbli;
    }

    public void setKodeKbli(String kodeKbli) {
        this.kodeKbli = kodeKbli;
    }

    public String getJudulKbli() {
        return judulKbli;
    }

    public void setJudulKbli(String judulKbli) {
        this.judulKbli = judulKbli;
    }

    public String getTingkat() {
        return tingkat;
    }

    public void setTingkat(String tingkat) {
        this.tingkat = tingkat;
    }

    public String getUraian() {
        return uraian;
    }

    public void setUraian(String uraian) {
        this.uraian = uraian;
    }

    public String getKodeInduk() {
        return kodeInduk;
    }

    public void setKodeInduk(String kodeInduk) {
        this.kodeInduk = kodeInduk;
    }
}
