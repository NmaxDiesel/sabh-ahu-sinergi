package id.go.ahu.sabh.pengajuan;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Badan hukum perseroan terbatas, baik persekutuan modal maupun perorangan.
 */
@Entity
@Table(name = "perseroan")
public class Perseroan {

    @Id
    @Column(name = "id_perseroan", length = 20)
    private String idPerseroan;

    @Column(name = "nama_perseroan", nullable = false, length = 150)
    private String namaPerseroan;

    @Column(name = "singkatan", length = 50)
    private String singkatan;

    @Column(name = "jenis_perseroan", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private JenisPerseroan jenisPerseroan;

    @Column(name = "status_badan_hukum", nullable = false, length = 20)
    private String statusBadanHukum;

    @Column(name = "jalan", length = 200)
    private String jalan;

    @Column(name = "kelurahan", length = 100)
    private String kelurahan;

    @Column(name = "kecamatan", length = 100)
    private String kecamatan;

    @Column(name = "kab_kota", length = 100)
    private String kabKota;

    @Column(name = "provinsi", length = 100)
    private String provinsi;

    @Column(name = "kode_pos", length = 5)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String kodePos;

    @Column(name = "modal_dasar")
    private BigDecimal modalDasar;

    @Column(name = "modal_disetor")
    private BigDecimal modalDisetor;

    @Column(name = "nilai_nominal_saham")
    private BigDecimal nilaiNominalSaham;

    @Column(name = "npwp_badan", length = 16)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String npwpBadan;

    @Column(name = "nib", length = 13)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String nib;

    public String getIdPerseroan() {
        return idPerseroan;
    }

    public void setIdPerseroan(String idPerseroan) {
        this.idPerseroan = idPerseroan;
    }

    public String getNamaPerseroan() {
        return namaPerseroan;
    }

    public void setNamaPerseroan(String namaPerseroan) {
        this.namaPerseroan = namaPerseroan;
    }

    public String getSingkatan() {
        return singkatan;
    }

    public void setSingkatan(String singkatan) {
        this.singkatan = singkatan;
    }

    public JenisPerseroan getJenisPerseroan() {
        return jenisPerseroan;
    }

    public void setJenisPerseroan(JenisPerseroan jenisPerseroan) {
        this.jenisPerseroan = jenisPerseroan;
    }

    public String getStatusBadanHukum() {
        return statusBadanHukum;
    }

    public void setStatusBadanHukum(String statusBadanHukum) {
        this.statusBadanHukum = statusBadanHukum;
    }

    public String getJalan() {
        return jalan;
    }

    public void setJalan(String jalan) {
        this.jalan = jalan;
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

    public String getKodePos() {
        return kodePos;
    }

    public void setKodePos(String kodePos) {
        this.kodePos = kodePos;
    }

    public BigDecimal getModalDasar() {
        return modalDasar;
    }

    public void setModalDasar(BigDecimal modalDasar) {
        this.modalDasar = modalDasar;
    }

    public BigDecimal getModalDisetor() {
        return modalDisetor;
    }

    public void setModalDisetor(BigDecimal modalDisetor) {
        this.modalDisetor = modalDisetor;
    }

    public BigDecimal getNilaiNominalSaham() {
        return nilaiNominalSaham;
    }

    public void setNilaiNominalSaham(BigDecimal nilaiNominalSaham) {
        this.nilaiNominalSaham = nilaiNominalSaham;
    }

    public String getNpwpBadan() {
        return npwpBadan;
    }

    public void setNpwpBadan(String npwpBadan) {
        this.npwpBadan = npwpBadan;
    }

    public String getNib() {
        return nib;
    }

    public void setNib(String nib) {
        this.nib = nib;
    }

    /** Atribut turunan [Persen_Modal_Disetor] (BR-13). */
    public BigDecimal getPersenModalDisetor() {
        if (modalDasar == null || modalDisetor == null || modalDasar.signum() == 0) {
            return null;
        }
        return modalDisetor.multiply(BigDecimal.valueOf(100)).divide(modalDasar, 2, RoundingMode.HALF_UP);
    }

    public String getAlamatLengkap() {
        StringBuilder sb = new StringBuilder();
        for (String bagian : new String[] {jalan, kelurahan == null ? null : "Kel. " + kelurahan,
            kecamatan == null ? null : "Kec. " + kecamatan, kabKota, provinsi, kodePos}) {
            if (bagian != null && !bagian.isBlank()) {
                if (sb.length() > 0) {
                    sb.append(", ");
                }
                sb.append(bagian.trim());
            }
        }
        return sb.toString();
    }

    public boolean isPerorangan() {
        return jenisPerseroan == JenisPerseroan.PERORANGAN;
    }
}
