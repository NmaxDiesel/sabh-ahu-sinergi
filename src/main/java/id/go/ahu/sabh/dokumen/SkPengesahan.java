package id.go.ahu.sabh.dokumen;

import java.time.Instant;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * SK Pengesahan PDF/A ber-TTE BSrE dengan QR digital seal berbasis hash SHA-256 (RULE-04, FR-04).
 */
@Entity
@Table(name = "sk_pengesahan")
public class SkPengesahan {

    @Id
    @Column(name = "nomor_sk", length = 60)
    private String nomorSk;

    @Column(name = "jenis_sk", nullable = false, length = 40)
    private String jenisSk;

    @Column(name = "tanggal_sk", nullable = false)
    private Instant tanggalSk;

    @Column(name = "hash_dokumen", nullable = false, length = 64)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String hashDokumen;

    @Column(name = "kode_qr_segel", nullable = false, length = 255)
    private String kodeQrSegel;

    @Column(name = "nomor_seri_sertifikat_tte", nullable = false, length = 100)
    private String nomorSeriSertifikatTte;

    @Column(name = "status_sk", nullable = false, length = 20)
    private String statusSk;

    @Column(name = "nomor_permohonan", nullable = false, length = 20)
    private String nomorPermohonan;

    @Column(name = "lokasi_berkas", nullable = false, length = 255)
    private String lokasiBerkas;

    @Column(name = "tanda_tangan_tte", nullable = false, length = 1000)
    private String tandaTanganTte;

    public String getNomorSk() {
        return nomorSk;
    }

    public void setNomorSk(String nomorSk) {
        this.nomorSk = nomorSk;
    }

    public String getJenisSk() {
        return jenisSk;
    }

    public void setJenisSk(String jenisSk) {
        this.jenisSk = jenisSk;
    }

    public Instant getTanggalSk() {
        return tanggalSk;
    }

    public void setTanggalSk(Instant tanggalSk) {
        this.tanggalSk = tanggalSk;
    }

    public String getHashDokumen() {
        return hashDokumen;
    }

    public void setHashDokumen(String hashDokumen) {
        this.hashDokumen = hashDokumen;
    }

    public String getKodeQrSegel() {
        return kodeQrSegel;
    }

    public void setKodeQrSegel(String kodeQrSegel) {
        this.kodeQrSegel = kodeQrSegel;
    }

    public String getNomorSeriSertifikatTte() {
        return nomorSeriSertifikatTte;
    }

    public void setNomorSeriSertifikatTte(String nomorSeriSertifikatTte) {
        this.nomorSeriSertifikatTte = nomorSeriSertifikatTte;
    }

    public String getStatusSk() {
        return statusSk;
    }

    public void setStatusSk(String statusSk) {
        this.statusSk = statusSk;
    }

    public String getNomorPermohonan() {
        return nomorPermohonan;
    }

    public void setNomorPermohonan(String nomorPermohonan) {
        this.nomorPermohonan = nomorPermohonan;
    }

    public String getLokasiBerkas() {
        return lokasiBerkas;
    }

    public void setLokasiBerkas(String lokasiBerkas) {
        this.lokasiBerkas = lokasiBerkas;
    }

    public String getTandaTanganTte() {
        return tandaTanganTte;
    }

    public void setTandaTanganTte(String tandaTanganTte) {
        this.tandaTanganTte = tandaTanganTte;
    }
}
