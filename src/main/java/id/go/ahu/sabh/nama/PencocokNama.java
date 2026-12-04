package id.go.ahu.sabh.nama;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/**
 * Aturan nama perseroan (BR-07): nama usulan tidak boleh sama atau sama pada pokoknya dengan nama PT aktif
 * maupun pemesanan aktif. "Sama pada pokoknya" di prototipe berarti susunan kata intinya sama walaupun
 * urutan, huruf besar-kecil, tanda baca, atau spasinya berbeda. Kata bentuk badan usaha (PT, Tbk) diabaikan.
 */
public final class PencocokNama {

    private static final Set<String> KATA_BENTUK = Set.of("PT", "PERSEROAN", "TERBATAS", "TBK", "PERSERO", "PERORANGAN");
    private static final Locale ID = Locale.forLanguageTag("id");

    private PencocokNama() {
    }

    /** Merapikan masukan menjadi bentuk baku "PT Nama Perseroan". */
    public static String rapikan(String masukan) {
        if (masukan == null) {
            return "";
        }
        String s = masukan.trim().replaceAll("\\s+", " ");
        s = s.replaceFirst("(?i)^(p\\.?\\s?t\\.?)(\\s+|$)", "").trim();
        StringBuilder hasil = new StringBuilder("PT");
        for (String kata : s.split(" ")) {
            if (kata.isEmpty()) {
                continue;
            }
            hasil.append(' ');
            if (kata.equals(kata.toLowerCase(ID))) {
                hasil.append(kata.substring(0, 1).toUpperCase(ID)).append(kata.substring(1));
            } else {
                hasil.append(kata);
            }
        }
        return hasil.toString();
    }

    /** Kata inti nama dalam huruf besar, tanpa tanda baca dan tanpa kata bentuk badan usaha. */
    public static List<String> token(String nama) {
        List<String> hasil = new ArrayList<>();
        if (nama == null) {
            return hasil;
        }
        for (String t : nama.toUpperCase(ID).replaceAll("[^A-Z0-9]+", " ").trim().split(" ")) {
            if (!t.isEmpty() && !KATA_BENTUK.contains(t)) {
                hasil.add(t);
            }
        }
        return hasil;
    }

    public static boolean samaPadaPokoknya(String a, String b) {
        List<String> ta = token(a);
        List<String> tb = token(b);
        if (ta.isEmpty() || tb.isEmpty()) {
            return false;
        }
        boolean kataSama = new TreeSet<>(ta).equals(new TreeSet<>(tb)) && ta.size() == tb.size();
        boolean rangkaianSama = String.join("", ta).equals(String.join("", tb));
        return kataSama || rangkaianSama;
    }

    /** Skor kemiripan 0..1 untuk menampilkan nama pembanding (bukan penghalang). */
    public static double skorMirip(String a, String b) {
        Set<String> sa = new HashSet<>(token(a));
        Set<String> sb = new HashSet<>(token(b));
        if (sa.isEmpty() || sb.isEmpty()) {
            return 0;
        }
        Set<String> irisan = new HashSet<>(sa);
        irisan.retainAll(sb);
        Set<String> gabungan = new HashSet<>(sa);
        gabungan.addAll(sb);
        double jaccard = (double) irisan.size() / gabungan.size();
        String ra = String.join("", token(a));
        String rb = String.join("", token(b));
        double levenshtein = 1.0 - (double) jarak(ra, rb) / Math.max(ra.length(), rb.length());
        return Math.max(jaccard, levenshtein >= 0.75 ? levenshtein : 0);
    }

    /** Memeriksa format nama; mengembalikan pesan galat bila tidak sesuai. */
    public static Optional<String> periksaFormat(String namaRapi, boolean perorangan) {
        String inti = namaRapi.replaceFirst("^PT ?", "");
        if (inti.isBlank()) {
            return Optional.of("Nama perseroan wajib diisi.");
        }
        if (namaRapi.length() > 150) {
            return Optional.of("Nama perseroan paling panjang 150 karakter.");
        }
        if (!inti.matches("[A-Za-z0-9 .,&'-]+")) {
            return Optional.of("Nama hanya boleh berisi huruf latin, angka, spasi, dan tanda baca . , & ' -");
        }
        if (!perorangan && token(namaRapi).size() < 3) {
            return Optional.of("Nama PT persekutuan modal terdiri atas paling sedikit 3 kata, tidak termasuk kata \"PT\".");
        }
        if (token(namaRapi).isEmpty()) {
            return Optional.of("Nama perseroan wajib memuat paling sedikit satu kata.");
        }
        return Optional.empty();
    }

    private static int jarak(String a, String b) {
        int[] sebelumnya = new int[b.length() + 1];
        int[] sekarang = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            sebelumnya[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            sekarang[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int biaya = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                sekarang[j] = Math.min(Math.min(sekarang[j - 1] + 1, sebelumnya[j] + 1), sebelumnya[j - 1] + biaya);
            }
            int[] t = sebelumnya;
            sebelumnya = sekarang;
            sekarang = t;
        }
        return sebelumnya[b.length()];
    }
}
