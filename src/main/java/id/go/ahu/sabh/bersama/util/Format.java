package id.go.ahu.sabh.bersama.util;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

import org.springframework.stereotype.Component;

/**
 * Format tampilan berbahasa Indonesia (rupiah, tanggal, jam WIB, durasi).
 * Dipakai di template sebagai {@code ${@fmt.rupiah(nilai)}}.
 */
@Component("fmt")
public class Format {

    public static final ZoneId WIB = ZoneId.of("Asia/Jakarta");
    private static final Locale ID = Locale.forLanguageTag("id-ID");
    private static final String[] BULAN = {"Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli",
        "Agustus", "September", "Oktober", "November", "Desember"};
    private static final String[] BULAN_PENDEK = {"Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu",
        "Sep", "Okt", "Nov", "Des"};
    private static final String[] HARI = {"Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu"};
    private static final DateTimeFormatter JAM = DateTimeFormatter.ofPattern("HH.mm");

    public String rupiah(Number nilai) {
        if (nilai == null) {
            return "-";
        }
        return "Rp" + angka(nilai);
    }

    public String angka(Number nilai) {
        if (nilai == null) {
            return "-";
        }
        DecimalFormat df = new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(ID));
        return df.format(nilai instanceof BigDecimal b ? b : new BigDecimal(nilai.toString()));
    }

    public String persen(Number nilai) {
        if (nilai == null) {
            return "-";
        }
        BigDecimal b = new BigDecimal(nilai.toString());
        String s = b.stripTrailingZeros().scale() <= 0 ? b.toBigInteger().toString()
                : new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(ID)).format(b);
        return s + "%";
    }

    public String tanggal(LocalDate t) {
        return t == null ? "-" : t.getDayOfMonth() + " " + BULAN[t.getMonthValue() - 1] + " " + t.getYear();
    }

    public String tanggal(Instant t) {
        return t == null ? "-" : tanggal(t.atZone(WIB).toLocalDate());
    }

    public String tanggalPendek(LocalDate t) {
        return t == null ? "-" : t.getDayOfMonth() + " " + BULAN_PENDEK[t.getMonthValue() - 1] + " " + t.getYear();
    }

    public String tanggalPendek(Instant t) {
        return t == null ? "-" : tanggalPendek(t.atZone(WIB).toLocalDate());
    }

    public String tanggalTanpaTahun(Instant t) {
        if (t == null) {
            return "-";
        }
        LocalDate d = t.atZone(WIB).toLocalDate();
        return d.getDayOfMonth() + " " + BULAN_PENDEK[d.getMonthValue() - 1];
    }

    public String jam(Instant t) {
        return t == null ? "-" : t.atZone(WIB).format(JAM);
    }

    /** Contoh: 9 Nov 2026, 09.31 */
    public String waktu(Instant t) {
        return t == null ? "-" : tanggalPendek(t) + ", " + jam(t);
    }

    /** Contoh: 9 November 2026, 09.58 */
    public String waktuPanjang(Instant t) {
        return t == null ? "-" : tanggal(t) + ", " + jam(t);
    }

    /** Waktu singkat untuk riwayat: jam saja bila hari ini, selain itu tanggal dan jam. */
    public String waktuRingkas(Instant t) {
        if (t == null) {
            return "-";
        }
        LocalDate hariIni = LocalDate.now(WIB);
        return t.atZone(WIB).toLocalDate().equals(hariIni) ? jam(t) : tanggalTanpaTahun(t) + " " + jam(t);
    }

    public String hariTanggal(LocalDate t) {
        return HARI[t.getDayOfWeek().getValue() - 1] + ", " + tanggal(t);
    }

    /** Contoh: 6 j 40 m */
    public String durasi(Duration d) {
        if (d == null) {
            return "-";
        }
        long menit = Math.abs(d.toMinutes());
        String s = menit >= 60 ? (menit / 60) + " j " + String.format("%02d", menit % 60) + " m" : menit + " m";
        return d.isNegative() ? "lewat " + s : s;
    }

    /** Contoh: 3 jam 28 menit */
    public String durasiPanjang(Duration d) {
        if (d == null) {
            return "-";
        }
        long menit = Math.abs(d.toMinutes());
        long hari = menit / (60 * 24);
        long jam = (menit / 60) % 24;
        long m = menit % 60;
        StringBuilder sb = new StringBuilder();
        if (hari > 0) {
            sb.append(hari).append(" hari ");
        }
        if (jam > 0) {
            sb.append(jam).append(" jam ");
        }
        sb.append(m).append(" menit");
        return sb.toString();
    }

    public long sisaHari(Instant sampai) {
        if (sampai == null) {
            return 0;
        }
        return ChronoUnit.DAYS.between(LocalDate.now(WIB), sampai.atZone(WIB).toLocalDate());
    }

    public String sapaan() {
        int jam = ZonedDateTime.now(WIB).getHour();
        if (jam < 11) {
            return "Selamat pagi";
        } else if (jam < 15) {
            return "Selamat siang";
        } else if (jam < 18) {
            return "Selamat sore";
        }
        return "Selamat malam";
    }

    public String hariIni() {
        return hariTanggal(LocalDate.now(WIB));
    }

    public String nik(String nik) {
        return Nik.samarkan(nik);
    }

    /** Kode billing dikelompokkan per empat digit agar mudah dibaca: 8202 6110 9000 152 */
    public String kodeBilling(String kode) {
        if (kode == null) {
            return "-";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < kode.length(); i += 4) {
            if (i > 0) {
                sb.append(' ');
            }
            sb.append(kode, i, Math.min(i + 4, kode.length()));
        }
        return sb.toString();
    }

    public String inisial(String nama) {
        if (nama == null || nama.isBlank()) {
            return "?";
        }
        String[] p = nama.replaceAll("[,.].*$", "").trim().split("\\s+");
        String a = p[0].substring(0, 1);
        String b = p.length > 1 ? p[1].substring(0, 1) : "";
        return (a + b).toUpperCase(ID);
    }

    public String ukuranBerkas(long byteCount) {
        if (byteCount >= 1024 * 1024) {
            return String.format(ID, "%.1f MB", byteCount / (1024.0 * 1024.0));
        }
        return Math.max(1, byteCount / 1024) + " KB";
    }

    public String namaBulan(int bulan) {
        return BULAN[bulan - 1];
    }
}
