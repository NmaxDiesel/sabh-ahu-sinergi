package id.go.ahu.sabh.bersama.util;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Daftar kabupaten/kota yang dipakai prototipe untuk kedudukan perseroan, alamat contoh, dan pembagian
 * antrean ke Kanwil. Kode mengikuti dua digit provinsi dan dua digit kabupaten/kota pada NIK.
 */
public final class Wilayah {

    public record KabKota(String kode, String nama, String provinsi) {
    }

    public static final List<KabKota> DAFTAR = List.of(
            new KabKota("3171", "Kota Jakarta Selatan", "DKI Jakarta"),
            new KabKota("3172", "Kota Jakarta Timur", "DKI Jakarta"),
            new KabKota("3173", "Kota Jakarta Pusat", "DKI Jakarta"),
            new KabKota("3174", "Kota Jakarta Barat", "DKI Jakarta"),
            new KabKota("3175", "Kota Jakarta Utara", "DKI Jakarta"),
            new KabKota("3201", "Kabupaten Bogor", "Jawa Barat"),
            new KabKota("3273", "Kota Bandung", "Jawa Barat"),
            new KabKota("3275", "Kota Bekasi", "Jawa Barat"),
            new KabKota("3374", "Kota Semarang", "Jawa Tengah"),
            new KabKota("3372", "Kota Surakarta", "Jawa Tengah"),
            new KabKota("3404", "Kabupaten Sleman", "DI Yogyakarta"),
            new KabKota("3471", "Kota Yogyakarta", "DI Yogyakarta"),
            new KabKota("3515", "Kabupaten Sidoarjo", "Jawa Timur"),
            new KabKota("3573", "Kota Malang", "Jawa Timur"),
            new KabKota("3578", "Kota Surabaya", "Jawa Timur"),
            new KabKota("3671", "Kota Tangerang", "Banten"),
            new KabKota("1275", "Kota Medan", "Sumatera Utara"),
            new KabKota("5171", "Kota Denpasar", "Bali"),
            new KabKota("7371", "Kota Makassar", "Sulawesi Selatan"));

    private Wilayah() {
    }

    public static List<KabKota> urutNama() {
        return DAFTAR.stream().sorted(Comparator.comparing(KabKota::provinsi).thenComparing(KabKota::nama)).toList();
    }

    public static Optional<KabKota> berdasarkanNama(String nama) {
        return DAFTAR.stream().filter(k -> k.nama().equalsIgnoreCase(nama)).findFirst();
    }

    public static Optional<KabKota> berdasarkanKode(String kode) {
        return DAFTAR.stream().filter(k -> k.kode().equals(kode)).findFirst();
    }

    /** Nama unit Kanwil yang berwenang atas suatu provinsi, misalnya "Kanwil DKI Jakarta". */
    public static String kanwil(String provinsi) {
        return "Kanwil " + provinsi;
    }
}
