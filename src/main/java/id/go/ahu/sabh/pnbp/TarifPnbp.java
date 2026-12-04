package id.go.ahu.sabh.pnbp;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Tarif PNBP Ditjen AHU (PP 28/2019, BR-11). Dapat diubah admin tanpa rilis ulang.
 */
@Entity
@Table(name = "tarif_pnbp")
public class TarifPnbp {

    @Id
    @Column(name = "kode_tarif", length = 30)
    private String kodeTarif;

    @Column(name = "uraian_tarif", nullable = false, length = 200)
    private String uraianTarif;

    @Column(name = "batas_modal_bawah")
    private BigDecimal batasModalBawah;

    @Column(name = "batas_modal_atas")
    private BigDecimal batasModalAtas;

    @Column(name = "tarif", nullable = false)
    private BigDecimal tarif;

    @Column(name = "dasar_hukum", length = 200)
    private String dasarHukum;

    @Column(name = "kelompok_layanan", nullable = false, length = 30)
    private String kelompokLayanan;

    public String getKodeTarif() {
        return kodeTarif;
    }

    public void setKodeTarif(String kodeTarif) {
        this.kodeTarif = kodeTarif;
    }

    public String getUraianTarif() {
        return uraianTarif;
    }

    public void setUraianTarif(String uraianTarif) {
        this.uraianTarif = uraianTarif;
    }

    public BigDecimal getBatasModalBawah() {
        return batasModalBawah;
    }

    public void setBatasModalBawah(BigDecimal batasModalBawah) {
        this.batasModalBawah = batasModalBawah;
    }

    public BigDecimal getBatasModalAtas() {
        return batasModalAtas;
    }

    public void setBatasModalAtas(BigDecimal batasModalAtas) {
        this.batasModalAtas = batasModalAtas;
    }

    public BigDecimal getTarif() {
        return tarif;
    }

    public void setTarif(BigDecimal tarif) {
        this.tarif = tarif;
    }

    public String getDasarHukum() {
        return dasarHukum;
    }

    public void setDasarHukum(String dasarHukum) {
        this.dasarHukum = dasarHukum;
    }

    public String getKelompokLayanan() {
        return kelompokLayanan;
    }

    public void setKelompokLayanan(String kelompokLayanan) {
        this.kelompokLayanan = kelompokLayanan;
    }
}
