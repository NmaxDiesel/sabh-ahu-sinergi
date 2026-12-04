package id.go.ahu.sabh.pengajuan;

import java.time.Instant;
import java.time.LocalDate;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Orang perseorangan (pendiri, pengurus, pemegang saham, pemilik manfaat).
 * Sejak 1 Juli 2024 NIK sekaligus berfungsi sebagai NPWP orang pribadi (PMK 136/2023).
 */
@Entity
@Table(name = "orang")
public class Orang {

    @Id
    @Column(name = "nik", length = 16)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String nik;

    @Column(name = "nama_lengkap", nullable = false, length = 150)
    private String namaLengkap;

    @Column(name = "tempat_lahir", length = 100)
    private String tempatLahir;

    @Column(name = "tanggal_lahir")
    private LocalDate tanggalLahir;

    @Column(name = "jalan", length = 200)
    private String jalan;

    @Column(name = "rt_rw", length = 10)
    private String rtRw;

    @Column(name = "kelurahan", length = 100)
    private String kelurahan;

    @Column(name = "kecamatan", length = 100)
    private String kecamatan;

    @Column(name = "kab_kota", length = 100)
    private String kabKota;

    @Column(name = "provinsi", length = 100)
    private String provinsi;

    @Column(name = "kewarganegaraan", nullable = false, length = 5)
    private String kewarganegaraan;

    @Column(name = "status_padan_dukcapil", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private StatusPadan statusPadanDukcapil;

    @Column(name = "status_kswp", length = 20)
    private String statusKswp;

    @Column(name = "waktu_padan_dukcapil")
    private Instant waktuPadanDukcapil;

    @Column(name = "waktu_cek_kswp")
    private Instant waktuCekKswp;

    public String getNik() {
        return nik;
    }

    public void setNik(String nik) {
        this.nik = nik;
    }

    public String getNamaLengkap() {
        return namaLengkap;
    }

    public void setNamaLengkap(String namaLengkap) {
        this.namaLengkap = namaLengkap;
    }

    public String getTempatLahir() {
        return tempatLahir;
    }

    public void setTempatLahir(String tempatLahir) {
        this.tempatLahir = tempatLahir;
    }

    public LocalDate getTanggalLahir() {
        return tanggalLahir;
    }

    public void setTanggalLahir(LocalDate tanggalLahir) {
        this.tanggalLahir = tanggalLahir;
    }

    public String getJalan() {
        return jalan;
    }

    public void setJalan(String jalan) {
        this.jalan = jalan;
    }

    public String getRtRw() {
        return rtRw;
    }

    public void setRtRw(String rtRw) {
        this.rtRw = rtRw;
    }

    public String getKelurahan() {
        return kelurahan;
    }

    public void setKelurahan(String kelurahan) {
        this.kelurahan = kelurahan;
    }

    public String getKecamatan() {
        return kecamatan;
    }

    public void setKecamatan(String kecamatan) {
        this.kecamatan = kecamatan;
    }

    public String getKabKota() {
        return kabKota;
    }

    public void setKabKota(String kabKota) {
        this.kabKota = kabKota;
    }

    public String getProvinsi() {
        return provinsi;
    }

    public void setProvinsi(String provinsi) {
        this.provinsi = provinsi;
    }

    public String getKewarganegaraan() {
        return kewarganegaraan;
    }

    public void setKewarganegaraan(String kewarganegaraan) {
        this.kewarganegaraan = kewarganegaraan;
    }

    public StatusPadan getStatusPadanDukcapil() {
        return statusPadanDukcapil;
    }

    public void setStatusPadanDukcapil(StatusPadan statusPadanDukcapil) {
        this.statusPadanDukcapil = statusPadanDukcapil;
    }

    public String getStatusKswp() {
        return statusKswp;
    }

    public void setStatusKswp(String statusKswp) {
        this.statusKswp = statusKswp;
    }

    public Instant getWaktuPadanDukcapil() {
        return waktuPadanDukcapil;
    }

    public void setWaktuPadanDukcapil(Instant waktuPadanDukcapil) {
        this.waktuPadanDukcapil = waktuPadanDukcapil;
    }

    public Instant getWaktuCekKswp() {
        return waktuCekKswp;
    }

    public void setWaktuCekKswp(Instant waktuCekKswp) {
        this.waktuCekKswp = waktuCekKswp;
    }

    public boolean isPadan() {
        return statusPadanDukcapil == StatusPadan.PADAN;
    }

    public boolean isKswpValid() {
        return "VALID".equals(statusKswp);
    }
}
