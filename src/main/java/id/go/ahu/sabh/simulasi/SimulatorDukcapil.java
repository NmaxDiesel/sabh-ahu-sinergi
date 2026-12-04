package id.go.ahu.sabh.simulasi;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

import id.go.ahu.sabh.bersama.util.Nik;
import id.go.ahu.sabh.bersama.util.Wilayah;

/**
 * Tiruan layanan pemadanan data kependudukan Dukcapil.
 * Aturan uji: NIK berakhiran 9999 dianggap tidak ditemukan; NIK yang sudah terdaftar harus cocok namanya;
 * NIK lain yang formatnya benar dianggap terdaftar atas nama yang dimasukkan.
 */
@Component
public class SimulatorDukcapil {

    public record Penduduk(String nik, String nama, String tempatLahir, LocalDate tanggalLahir, String jalan,
            String rtRw, String kelurahan, String kecamatan, String kabKota, String provinsi) {
    }

    public record JawabanPadan(boolean padan, String kodeRespons, String alasan, Penduduk data) {
    }

    private final Map<String, Penduduk> basisData = new ConcurrentHashMap<>();
    private final PengaturanSimulator pengaturan;

    public SimulatorDukcapil(PengaturanSimulator pengaturan) {
        this.pengaturan = pengaturan;
    }

    public void daftarkan(Penduduk p) {
        basisData.put(p.nik(), p);
    }

    public JawabanPadan padankan(String nik, String nama) {
        pengaturan.terapkan("DUKCAPIL");
        if (!Nik.formatValid(nik)) {
            return new JawabanPadan(false, "422", "Format NIK tidak valid", null);
        }
        if (nik.endsWith("9999")) {
            return new JawabanPadan(false, "404", "NIK tidak ditemukan pada data kependudukan", null);
        }
        Penduduk ada = basisData.get(nik);
        if (ada != null) {
            if (!samaNama(ada.nama(), nama)) {
                return new JawabanPadan(false, "409", "Nama tidak sesuai dengan data kependudukan", null);
            }
            return new JawabanPadan(true, "200", null, ada);
        }
        Wilayah.KabKota wilayah = Wilayah.berdasarkanKode(Nik.kodeKabKota(nik))
                .orElse(new Wilayah.KabKota(Nik.kodeKabKota(nik), "Kota Contoh", "Provinsi Contoh"));
        Penduduk baru = new Penduduk(nik, nama.trim(), wilayah.nama().replace("Kota ", "").replace("Kabupaten ", ""),
                Nik.tanggalLahir(nik).orElse(null), "Jl. Melati No. " + (Integer.parseInt(nik.substring(13)) % 90 + 1),
                "00" + (nik.charAt(12) % 9 + 1) + "/00" + (nik.charAt(13) % 9 + 1), "Kelurahan Contoh", "Kecamatan Contoh",
                wilayah.nama(), wilayah.provinsi());
        basisData.put(nik, baru);
        return new JawabanPadan(true, "200", null, baru);
    }

    private static boolean samaNama(String a, String b) {
        if (b == null) {
            return false;
        }
        String x = a.toUpperCase(Locale.ROOT).replaceAll("[^A-Z]", "");
        String y = b.toUpperCase(Locale.ROOT).replaceAll("[^A-Z]", "");
        return x.equals(y);
    }
}
