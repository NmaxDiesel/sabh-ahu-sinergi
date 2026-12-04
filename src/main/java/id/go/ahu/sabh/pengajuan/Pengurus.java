package id.go.ahu.sabh.pengajuan;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

/**
 * Asosiatif ternary ORANG x PERSEROAN x JABATAN.
 */
@Entity
@Table(name = "pengurus")
@IdClass(Pengurus.Kunci.class)
public class Pengurus {

    @Id
    @Column(name = "id_perseroan", length = 20)
    private String idPerseroan;

    @Id
    @Column(name = "nik", length = 16)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String nik;

    @Id
    @Column(name = "kode_jabatan", length = 10)
    private String kodeJabatan;

    @Column(name = "tanggal_mulai", nullable = false)
    private LocalDate tanggalMulai;

    @Column(name = "tanggal_berakhir")
    private LocalDate tanggalBerakhir;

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

    public String getKodeJabatan() {
        return kodeJabatan;
    }

    public void setKodeJabatan(String kodeJabatan) {
        this.kodeJabatan = kodeJabatan;
    }

    public LocalDate getTanggalMulai() {
        return tanggalMulai;
    }

    public void setTanggalMulai(LocalDate tanggalMulai) {
        this.tanggalMulai = tanggalMulai;
    }

    public LocalDate getTanggalBerakhir() {
        return tanggalBerakhir;
    }

    public void setTanggalBerakhir(LocalDate tanggalBerakhir) {
        this.tanggalBerakhir = tanggalBerakhir;
    }

    /** Kunci primer gabungan. */
    public static class Kunci implements Serializable {

        private static final long serialVersionUID = 1L;

        private String idPerseroan;

        private String nik;

        private String kodeJabatan;

        public Kunci() {
        }

        public Kunci(String idPerseroan, String nik, String kodeJabatan) {
            this.idPerseroan = idPerseroan;
            this.nik = nik;
            this.kodeJabatan = kodeJabatan;
        }

        public String getIdPerseroan() {
            return idPerseroan;
        }

        public String getNik() {
            return nik;
        }

        public String getKodeJabatan() {
            return kodeJabatan;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Kunci k)) {
                return false;
            }
            return Objects.equals(idPerseroan, k.idPerseroan) && Objects.equals(nik, k.nik) && Objects.equals(kodeJabatan, k.kodeJabatan);
        }

        @Override
        public int hashCode() {
            return Objects.hash(idPerseroan, nik, kodeJabatan);
        }
    }
}
