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
 * Kriteria pemilik manfaat yang dipenuhi (atribut bernilai banyak).
 */
@Entity
@Table(name = "kriteria_pemilik_manfaat")
@IdClass(KriteriaPemilikManfaat.Kunci.class)
public class KriteriaPemilikManfaat {

    @Id
    @Column(name = "id_perseroan", length = 20)
    private String idPerseroan;

    @Id
    @Column(name = "nik", length = 16)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String nik;

    @Id
    @Column(name = "kriteria_bo", length = 30)
    private String kriteriaBo;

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

    public String getKriteriaBo() {
        return kriteriaBo;
    }

    public void setKriteriaBo(String kriteriaBo) {
        this.kriteriaBo = kriteriaBo;
    }

    /** Kunci primer gabungan. */
    public static class Kunci implements Serializable {

        private static final long serialVersionUID = 1L;

        private String idPerseroan;

        private String nik;

        private String kriteriaBo;

        public Kunci() {
        }

        public Kunci(String idPerseroan, String nik, String kriteriaBo) {
            this.idPerseroan = idPerseroan;
            this.nik = nik;
            this.kriteriaBo = kriteriaBo;
        }

        public String getIdPerseroan() {
            return idPerseroan;
        }

        public String getNik() {
            return nik;
        }

        public String getKriteriaBo() {
            return kriteriaBo;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Kunci k)) {
                return false;
            }
            return Objects.equals(idPerseroan, k.idPerseroan) && Objects.equals(nik, k.nik) && Objects.equals(kriteriaBo, k.kriteriaBo);
        }

        @Override
        public int hashCode() {
            return Objects.hash(idPerseroan, nik, kriteriaBo);
        }
    }
}
