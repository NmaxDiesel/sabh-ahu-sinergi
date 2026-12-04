package id.go.ahu.sabh.integrasi;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Sistem mitra K/L yang terhubung lewat Gateway Integrasi K/L.
 */
@Entity
@Table(name = "sistem_mitra")
public class SistemMitra {

    @Id
    @Column(name = "kode_sistem", length = 20)
    private String kodeSistem;

    @Column(name = "nama_sistem", nullable = false, length = 100)
    private String namaSistem;

    @Column(name = "instansi", nullable = false, length = 100)
    private String instansi;

    @Column(name = "url_endpoint", nullable = false, length = 255)
    private String urlEndpoint;

    public String getKodeSistem() {
        return kodeSistem;
    }

    public void setKodeSistem(String kodeSistem) {
        this.kodeSistem = kodeSistem;
    }

    public String getNamaSistem() {
        return namaSistem;
    }

    public void setNamaSistem(String namaSistem) {
        this.namaSistem = namaSistem;
    }

    public String getInstansi() {
        return instansi;
    }

    public void setInstansi(String instansi) {
        this.instansi = instansi;
    }

    public String getUrlEndpoint() {
        return urlEndpoint;
    }

    public void setUrlEndpoint(String urlEndpoint) {
        this.urlEndpoint = urlEndpoint;
    }
}
