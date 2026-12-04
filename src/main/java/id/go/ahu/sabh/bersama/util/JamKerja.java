package id.go.ahu.sabh.bersama.util;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;

/**
 * Perhitungan waktu layanan (SLA) dalam jam kerja: Senin sampai Jumat, pukul 08.00 sampai 16.00 WIB.
 * Satu hari kerja sama dengan 8 jam kerja. Hari libur nasional belum diperhitungkan di prototipe.
 */
public final class JamKerja {

    public static final LocalTime MULAI = LocalTime.of(8, 0);
    public static final LocalTime SELESAI = LocalTime.of(16, 0);
    public static final Duration SATU_HARI_KERJA = Duration.ofHours(8);

    private JamKerja() {
    }

    public static boolean hariKerja(LocalDate tanggal) {
        DayOfWeek h = tanggal.getDayOfWeek();
        return h != DayOfWeek.SATURDAY && h != DayOfWeek.SUNDAY;
    }

    /** Lama jam kerja yang terpakai di antara dua waktu. */
    public static Duration durasiKerja(ZonedDateTime dari, ZonedDateTime sampai) {
        if (dari == null || sampai == null || !sampai.isAfter(dari)) {
            return Duration.ZERO;
        }
        Duration total = Duration.ZERO;
        LocalDate tanggal = dari.toLocalDate();
        while (!tanggal.isAfter(sampai.toLocalDate())) {
            if (hariKerja(tanggal)) {
                ZonedDateTime awalHari = tanggal.atTime(MULAI).atZone(dari.getZone());
                ZonedDateTime akhirHari = tanggal.atTime(SELESAI).atZone(dari.getZone());
                ZonedDateTime a = dari.isAfter(awalHari) ? dari : awalHari;
                ZonedDateTime b = sampai.isBefore(akhirHari) ? sampai : akhirHari;
                if (b.isAfter(a)) {
                    total = total.plus(Duration.between(a, b));
                }
            }
            tanggal = tanggal.plusDays(1);
        }
        return total;
    }

    /** Sisa waktu terhadap target; bernilai negatif bila sudah melewati target. */
    public static Duration sisa(ZonedDateTime mulai, ZonedDateTime sekarang, Duration target) {
        return target.minus(durasiKerja(mulai, sekarang));
    }

    /**
     * Waktu yang berjarak sejumlah jam kerja sebelum {@code dari}. Dipakai data contoh agar sisa waktu
     * layanan di antrean tetap masuk akal kapan pun aplikasi dijalankan.
     */
    public static ZonedDateTime mundur(ZonedDateTime dari, Duration jamKerja) {
        ZonedDateTime t = dari;
        Duration sisa = jamKerja;
        // geser ke dalam jam kerja terakhir
        while (true) {
            LocalDate tgl = t.toLocalDate();
            ZonedDateTime awal = tgl.atTime(MULAI).atZone(t.getZone());
            ZonedDateTime akhir = tgl.atTime(SELESAI).atZone(t.getZone());
            if (!hariKerja(tgl) || !t.isAfter(awal)) {
                t = tgl.minusDays(1).atTime(SELESAI).atZone(t.getZone());
                continue;
            }
            if (t.isAfter(akhir)) {
                t = akhir;
            }
            Duration tersedia = Duration.between(awal, t);
            if (tersedia.compareTo(sisa) >= 0) {
                return t.minus(sisa);
            }
            sisa = sisa.minus(tersedia);
            t = tgl.minusDays(1).atTime(SELESAI).atZone(t.getZone());
        }
    }
}
