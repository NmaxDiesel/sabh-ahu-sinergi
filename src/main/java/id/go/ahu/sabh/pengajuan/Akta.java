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
 * Akta notaris (entitas lemah milik NOTARIS). Nomor akta unik di dalam protokol satu notaris.
 */
@Entity
@Table(name = "akta")
@IdClass(Akta.Kunci.class)
public class Akta {

    @Id
    @Column(name = "nomor_sk_notaris", length = 50)
    private String nomorSkNotaris;

    @Id
    @Column(name = "nomor_akta", length = 50)
    private String nomorAkta;

    @Id
    @Column(name = "tanggal_akta")
    private LocalDate tanggalAkta;

    @Column(name = "jenis_akta", nullable = false, length = 20)
    private String jenisAkta;

    @Column(name = "hash_berkas", nullable = false, length = 64)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String hashBerkas;

    @Column(name = "lokasi_berkas", nullable = false, length = 255)
    private String lokasiBerkas;

    @Column(name = "nomor_permohonan", nullable = false, length = 20)
    private String nomorPermohonan;

    public String getNomorSkNotaris() {
        return nomorSkNotaris;
    }

    public void setNomorSkNotaris(String nomorSkNotaris) {
        this.nomorSkNotaris = nomorSkNotaris;
    }

    public String getNomorAkta() {
        return nomorAkta;
    }

    public void setNomorAkta(String nomorAkta) {
        this.nomorAkta = nomorAkta;
    }

    public LocalDate getTanggalAkta() {
        return tanggalAkta;
    }

    public void setTanggalAkta(LocalDate tanggalAkta) {
        this.tanggalAkta = tanggalAkta;
    }

    public String getJenisAkta() {
        return jenisAkta;
    }

    public void setJenisAkta(String jenisAkta) {
        this.jenisAkta = jenisAkta;
    }

    public String getHashBerkas() {
        return hashBerkas;
    }

    public void setHashBerkas(String hashBerkas) {
        this.hashBerkas = hashBerkas;
    }

    public String getLokasiBerkas() {
        return lokasiBerkas;
    }

    public void setLokasiBerkas(String lokasiBerkas) {
        this.lokasiBerkas = lokasiBerkas;
    }

    public String getNomorPermohonan() {
        return nomorPermohonan;
    }

    public void setNomorPermohonan(String nomorPermohonan) {
        this.nomorPermohonan = nomorPermohonan;
    }

    /** Kunci primer gabungan. */
    public static class Kunci implements Serializable {

        private static final long serialVersionUID = 1L;

        private String nomorSkNotaris;

        private String nomorAkta;

        private LocalDate tanggalAkta;

        public Kunci() {
        }

        public Kunci(String nomorSkNotaris, String nomorAkta, LocalDate tanggalAkta) {
            this.nomorSkNotaris = nomorSkNotaris;
            this.nomorAkta = nomorAkta;
            this.tanggalAkta = tanggalAkta;
        }

        public String getNomorSkNotaris() {
            return nomorSkNotaris;
        }

        public String getNomorAkta() {
            return nomorAkta;
        }

        public LocalDate getTanggalAkta() {
            return tanggalAkta;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Kunci k)) {
                return false;
            }
            return Objects.equals(nomorSkNotaris, k.nomorSkNotaris) && Objects.equals(nomorAkta, k.nomorAkta) && Objects.equals(tanggalAkta, k.tanggalAkta);
        }

        @Override
        public int hashCode() {
            return Objects.hash(nomorSkNotaris, nomorAkta, tanggalAkta);
        }
    }
}
