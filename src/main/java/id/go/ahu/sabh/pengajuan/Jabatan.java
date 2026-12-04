package id.go.ahu.sabh.pengajuan;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Jabatan dalam organ perseroan (Direksi atau Dewan Komisaris).
 */
@Entity
@Table(name = "jabatan")
public class Jabatan {

    @Id
    @Column(name = "kode_jabatan", length = 10)
    private String kodeJabatan;

    @Column(name = "nama_jabatan", nullable = false, length = 50)
    private String namaJabatan;

    @Column(name = "organ", nullable = false, length = 20)
    private String organ;

    public String getKodeJabatan() {
        return kodeJabatan;
    }

    public void setKodeJabatan(String kodeJabatan) {
        this.kodeJabatan = kodeJabatan;
    }

    public String getNamaJabatan() {
        return namaJabatan;
    }

    public void setNamaJabatan(String namaJabatan) {
        this.namaJabatan = namaJabatan;
    }

    public String getOrgan() {
        return organ;
    }

    public void setOrgan(String organ) {
        this.organ = organ;
    }

    public boolean isDireksi() {
        return "DIREKSI".equals(organ);
    }
}
