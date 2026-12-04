package id.go.ahu.sabh.pengajuan;

import java.io.Serializable;
import java.util.Objects;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

/**
 * Kepemilikan saham orang pada perseroan. Nilai dan persentase dihitung, tidak disimpan.
 */
@Entity
@Table(name = "kepemilikan_saham")
@IdClass(KepemilikanSaham.Kunci.class)
public class KepemilikanSaham {

    @Id
    @Column(name = "id_perseroan", length = 20)
    private String idPerseroan;

    @Id
    @Column(name = "nik", length = 16)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String nik;

    @Column(name = "jumlah_lembar", nullable = false)
    private Long jumlahLembar;

    @Column(name = "klasifikasi_saham", nullable = false, length = 30)
    private String klasifikasiSaham;

    public String getIdPerseroan() {
        return idPerseroan;
    }

    public void setIdPerseroan(String idPerseroan) {
        this.idPerseroan = idPerseroan;
    }

    public String getNik() {
        return nik;
    }

    public void setNik(String nik) {
        this.nik = nik;
    }

    public Long getJumlahLembar() {
        return jumlahLembar;
    }

    public void setJumlahLembar(Long jumlahLembar) {
        this.jumlahLembar = jumlahLembar;
    }

    public String getKlasifikasiSaham() {
        return klasifikasiSaham;
    }

    public void setKlasifikasiSaham(String klasifikasiSaham) {
        this.klasifikasiSaham = klasifikasiSaham;
    }

    /** Kunci primer gabungan. */
    public static class Kunci implements Serializable {

        private static final long serialVersionUID = 1L;

        private String idPerseroan;

        private String nik;

        public Kunci() {
        }

        public Kunci(String idPerseroan, String nik) {
            this.idPerseroan = idPerseroan;
            this.nik = nik;
        }

        public String getIdPerseroan() {
            return idPerseroan;
        }

        public String getNik() {
            return nik;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Kunci k)) {
                return false;
            }
            return Objects.equals(idPerseroan, k.idPerseroan) && Objects.equals(nik, k.nik);
        }

        @Override
        public int hashCode() {
            return Objects.hash(idPerseroan, nik);
        }
    }
}
