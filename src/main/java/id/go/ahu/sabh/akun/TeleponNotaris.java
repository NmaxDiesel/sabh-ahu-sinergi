package id.go.ahu.sabh.akun;

import java.io.Serializable;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

/**
 * Nomor telepon notaris (atribut bernilai banyak, Tabel 10 Tugas 4).
 */
@Entity
@Table(name = "telepon_notaris")
@IdClass(TeleponNotaris.Kunci.class)
public class TeleponNotaris {

    @Id
    @Column(name = "nomor_sk_notaris", length = 50)
    private String nomorSkNotaris;

    @Id
    @Column(name = "nomor_telepon", length = 20)
    private String nomorTelepon;

    public String getNomorSkNotaris() {
        return nomorSkNotaris;
    }

    public void setNomorSkNotaris(String nomorSkNotaris) {
        this.nomorSkNotaris = nomorSkNotaris;
    }

    public String getNomorTelepon() {
        return nomorTelepon;
    }

    public void setNomorTelepon(String nomorTelepon) {
        this.nomorTelepon = nomorTelepon;
    }

    /** Kunci primer gabungan. */
    public static class Kunci implements Serializable {

        private static final long serialVersionUID = 1L;

        private String nomorSkNotaris;

        private String nomorTelepon;

        public Kunci() {
        }

        public Kunci(String nomorSkNotaris, String nomorTelepon) {
            this.nomorSkNotaris = nomorSkNotaris;
            this.nomorTelepon = nomorTelepon;
        }

        public String getNomorSkNotaris() {
            return nomorSkNotaris;
        }

        public String getNomorTelepon() {
            return nomorTelepon;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Kunci k)) {
                return false;
            }
            return Objects.equals(nomorSkNotaris, k.nomorSkNotaris) && Objects.equals(nomorTelepon, k.nomorTelepon);
        }

        @Override
        public int hashCode() {
            return Objects.hash(nomorSkNotaris, nomorTelepon);
        }
    }
}
