package id.go.ahu.sabh.bersama.util;

/**
 * Pelanggaran aturan bisnis (RULE-xx atau BR-xx). Pesannya ditampilkan apa adanya kepada pengguna,
 * jadi harus ditulis dalam bahasa Indonesia yang jelas dan menyebutkan cara memperbaikinya.
 */
public class PelanggaranAturan extends RuntimeException {

    private final String kode;

    public PelanggaranAturan(String kode, String pesan) {
        super(pesan);
        this.kode = kode;
    }

    public PelanggaranAturan(String pesan) {
        this(null, pesan);
    }

    public String getKode() {
        return kode;
    }
}
