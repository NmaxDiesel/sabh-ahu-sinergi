package id.go.ahu.sabh.web;

import java.math.BigDecimal;

import id.go.ahu.sabh.bersama.util.PelanggaranAturan;

/** Membaca angka dari isian formulir berformat Indonesia (contoh: "Rp 500.000.000"). */
public final class Angka {

    private Angka() {
    }

    public static BigDecimal rupiah(String isian, String namaIsian) {
        String bersih = isian == null ? "" : isian.replaceAll("[^0-9]", "");
        if (bersih.isEmpty()) {
            throw new PelanggaranAturan(namaIsian + " wajib diisi dengan angka.");
        }
        if (bersih.length() > 15) {
            throw new PelanggaranAturan(namaIsian + " terlalu besar.");
        }
        return new BigDecimal(bersih);
    }

    public static Long bulat(String isian, String namaIsian) {
        return rupiah(isian, namaIsian).longValueExact();
    }
}
