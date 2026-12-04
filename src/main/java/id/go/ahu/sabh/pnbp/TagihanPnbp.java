package id.go.ahu.sabh.pnbp;

import java.math.BigDecimal;
import java.time.Instant;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Kode billing SIMPONI 15 digit atas tepat satu objek: permohonan atau pemesanan nama (BR-10).
 */
@Entity
@Table(name = "tagihan_pnbp")
public class TagihanPnbp {

    @Id
    @Column(name = "kode_billing", length = 15)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String kodeBilling;

    @Column(name = "kode_tarif", nullable = false, length = 30)
    private String kodeTarif;

    @Column(name = "nominal", nullable = false)
    private BigDecimal nominal;

    @Column(name = "tanggal_terbit", nullable = false)
    private Instant tanggalTerbit;

    @Column(name = "tanggal_kedaluwarsa", nullable = false)
    private Instant tanggalKedaluwarsa;

    @Column(name = "status_bayar", nullable = false, length = 20)
    private String statusBayar;

    @Column(name = "ntpn", length = 16)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String ntpn;

    @Column(name = "tanggal_bayar")
    private Instant tanggalBayar;

    @Column(name = "nomor_permohonan", length = 20)
    private String nomorPermohonan;

    @Column(name = "nomor_pemesanan", length = 20)
    private String nomorPemesanan;

    public String getKodeBilling() {
        return kodeBilling;
    }

    public void setKodeBilling(String kodeBilling) {
        this.kodeBilling = kodeBilling;
    }

    public String getKodeTarif() {
        return kodeTarif;
    }

    public void setKodeTarif(String kodeTarif) {
        this.kodeTarif = kodeTarif;
    }

    public BigDecimal getNominal() {
        return nominal;
    }

    public void setNominal(BigDecimal nominal) {
        this.nominal = nominal;
    }

    public Instant getTanggalTerbit() {
        return tanggalTerbit;
    }

    public void setTanggalTerbit(Instant tanggalTerbit) {
        this.tanggalTerbit = tanggalTerbit;
    }

    public Instant getTanggalKedaluwarsa() {
        return tanggalKedaluwarsa;
    }

    public void setTanggalKedaluwarsa(Instant tanggalKedaluwarsa) {
        this.tanggalKedaluwarsa = tanggalKedaluwarsa;
    }

    public String getStatusBayar() {
        return statusBayar;
    }

    public void setStatusBayar(String statusBayar) {
        this.statusBayar = statusBayar;
    }

    public String getNtpn() {
        return ntpn;
    }

    public void setNtpn(String ntpn) {
        this.ntpn = ntpn;
    }

    public Instant getTanggalBayar() {
        return tanggalBayar;
    }

    public void setTanggalBayar(Instant tanggalBayar) {
        this.tanggalBayar = tanggalBayar;
    }

    public String getNomorPermohonan() {
        return nomorPermohonan;
    }

    public void setNomorPermohonan(String nomorPermohonan) {
        this.nomorPermohonan = nomorPermohonan;
    }

    public String getNomorPemesanan() {
        return nomorPemesanan;
    }

    public void setNomorPemesanan(String nomorPemesanan) {
        this.nomorPemesanan = nomorPemesanan;
    }

    public static final String BELUM_BAYAR = "BELUM_BAYAR";
    public static final String LUNAS = "LUNAS";
    public static final String KEDALUWARSA = "KEDALUWARSA";

    public boolean isLunas() {
        return LUNAS.equals(statusBayar);
    }

    public boolean isBelumBayar() {
        return BELUM_BAYAR.equals(statusBayar);
    }
}
