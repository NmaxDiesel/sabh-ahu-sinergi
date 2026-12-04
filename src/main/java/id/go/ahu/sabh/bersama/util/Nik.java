package id.go.ahu.sabh.bersama.util;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.Period;
import java.util.Optional;
import java.util.Set;

/**
 * Aturan format Nomor Induk Kependudukan (NIK): 16 digit dengan susunan
 * kode wilayah (6 digit), tanggal lahir DDMMYY (tanggal + 40 untuk perempuan), dan nomor urut (4 digit).
 * Pemeriksaan ini hanya memeriksa format; kebenaran data tetap dipadankan ke Dukcapil (RULE-01).
 */
public final class Nik {

    private static final Set<String> KODE_PROVINSI = Set.of(
            "11", "12", "13", "14", "15", "16", "17", "18", "19", "21",
            "31", "32", "33", "34", "35", "36", "51", "52", "53",
            "61", "62", "63", "64", "65", "71", "72", "73", "74", "75", "76",
            "81", "82", "91", "92", "93", "94", "95", "96", "97");

    private Nik() {
    }

    /** Mengembalikan pesan galat dalam bahasa Indonesia, atau kosong bila format NIK benar. */
    public static Optional<String> periksaFormat(String nik) {
        if (nik == null || !nik.matches("\\d{16}")) {
            return Optional.of("NIK harus 16 digit angka.");
        }
        if (!KODE_PROVINSI.contains(nik.substring(0, 2))) {
            return Optional.of("Kode wilayah pada NIK tidak dikenal.");
        }
        if (tanggalLahir(nik).isEmpty()) {
            return Optional.of("Tanggal lahir pada NIK tidak valid.");
        }
        if (nik.endsWith("0000")) {
            return Optional.of("Nomor urut pada NIK tidak valid.");
        }
        return Optional.empty();
    }

    public static boolean formatValid(String nik) {
        return periksaFormat(nik).isEmpty();
    }

    public static boolean perempuan(String nik) {
        return Integer.parseInt(nik.substring(6, 8)) > 40;
    }

    public static Optional<LocalDate> tanggalLahir(String nik) {
        if (nik == null || !nik.matches("\\d{16}")) {
            return Optional.empty();
        }
        int hari = Integer.parseInt(nik.substring(6, 8));
        if (hari > 40) {
            hari -= 40;
        }
        int bulan = Integer.parseInt(nik.substring(8, 10));
        int tahunDuaDigit = Integer.parseInt(nik.substring(10, 12));
        int tahunSekarang = LocalDate.now().getYear() % 100;
        int tahun = tahunDuaDigit <= tahunSekarang ? 2000 + tahunDuaDigit : 1900 + tahunDuaDigit;
        try {
            return Optional.of(LocalDate.of(tahun, bulan, hari));
        } catch (DateTimeException e) {
            return Optional.empty();
        }
    }

    public static int usia(String nik, LocalDate padaTanggal) {
        return tanggalLahir(nik).map(t -> Period.between(t, padaTanggal).getYears()).orElse(0);
    }

    /** Bentuk tampilan publik sesuai desain: 3171 •••• •••• 0001. */
    public static String samarkan(String nik) {
        if (nik == null || nik.length() != 16) {
            return "-";
        }
        return nik.substring(0, 4) + " •••• •••• " + nik.substring(12);
    }

    public static String kodeProvinsi(String nik) {
        return nik.substring(0, 2);
    }

    public static String kodeKabKota(String nik) {
        return nik.substring(0, 4);
    }
}
