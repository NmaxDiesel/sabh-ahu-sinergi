package id.go.ahu.sabh.akun;

import java.time.Instant;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Akun semua aktor SABH (FR-01). Kata sandi disimpan sebagai hash BCrypt.
 */
@Entity
@Table(name = "pengguna")
public class Pengguna {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pengguna")
    private Long idPengguna;

    @Column(name = "username", nullable = false, length = 50)
    private String username;

    @Column(name = "email", nullable = false, length = 100)
    private String email;

    @Column(name = "nik", length = 16)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String nik;

    @Column(name = "nama_lengkap", nullable = false, length = 150)
    private String namaLengkap;

    @Column(name = "peran", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private Peran peran;

    @Column(name = "unit_kerja", length = 100)
    private String unitKerja;

    @Column(name = "status_akun", nullable = false, length = 20)
    private String statusAkun;

    @Column(name = "tanggal_daftar", nullable = false)
    private Instant tanggalDaftar;

    @Column(name = "kata_sandi_hash", length = 100)
    private String kataSandiHash;

    @Column(name = "nomor_ponsel", length = 20)
    private String nomorPonsel;

    public Long getIdPengguna() {
        return idPengguna;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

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

    public Peran getPeran() {
        return peran;
    }

    public void setPeran(Peran peran) {
        this.peran = peran;
    }

    public String getUnitKerja() {
        return unitKerja;
    }

    public void setUnitKerja(String unitKerja) {
        this.unitKerja = unitKerja;
    }

    public String getStatusAkun() {
        return statusAkun;
    }

    public void setStatusAkun(String statusAkun) {
        this.statusAkun = statusAkun;
    }

    public Instant getTanggalDaftar() {
        return tanggalDaftar;
    }

    public void setTanggalDaftar(Instant tanggalDaftar) {
        this.tanggalDaftar = tanggalDaftar;
    }

    public String getKataSandiHash() {
        return kataSandiHash;
    }

    public void setKataSandiHash(String kataSandiHash) {
        this.kataSandiHash = kataSandiHash;
    }

    public String getNomorPonsel() {
        return nomorPonsel;
    }

    public void setNomorPonsel(String nomorPonsel) {
        this.nomorPonsel = nomorPonsel;
    }

    public boolean isAktif() {
        return "AKTIF".equals(statusAkun);
    }
}
