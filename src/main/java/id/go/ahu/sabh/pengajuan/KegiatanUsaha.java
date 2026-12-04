package id.go.ahu.sabh.pengajuan;

import java.io.Serializable;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

/**
 * Hubungan M:N PERSEROAN x KBLI (BR-16).
 */
@Entity
@Table(name = "kegiatan_usaha")
@IdClass(KegiatanUsaha.Kunci.class)
public class KegiatanUsaha {

    @Id
    @Column(name = "id_perseroan", length = 20)
    private String idPerseroan;

    @Id
    @Column(name = "kode_kbli", length = 5)
    private String kodeKbli;

    public String getIdPerseroan() {
        return idPerseroan;
    }

    public void setIdPerseroan(String idPerseroan) {
        this.idPerseroan = idPerseroan;
    }

    public String getKodeKbli() {
        return kodeKbli;
    }

    public void setKodeKbli(String kodeKbli) {
        this.kodeKbli = kodeKbli;
    }

    /** Kunci primer gabungan. */
    public static class Kunci implements Serializable {

        private static final long serialVersionUID = 1L;

        private String idPerseroan;

        private String kodeKbli;

        public Kunci() {
        }

        public Kunci(String idPerseroan, String kodeKbli) {
            this.idPerseroan = idPerseroan;
            this.kodeKbli = kodeKbli;
        }

        public String getIdPerseroan() {
            return idPerseroan;
        }

        public String getKodeKbli() {
            return kodeKbli;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Kunci k)) {
                return false;
            }
            return Objects.equals(idPerseroan, k.idPerseroan) && Objects.equals(kodeKbli, k.kodeKbli);
        }

        @Override
        public int hashCode() {
            return Objects.hash(idPerseroan, kodeKbli);
        }
    }
}
