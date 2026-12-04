package id.go.ahu.sabh.bersama;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import id.go.ahu.sabh.bersama.util.JamKerja;

@DisplayName("Perhitungan SLA dalam jam kerja (Senin-Jumat 08.00-16.00 WIB)")
class JamKerjaTest {

    private static final ZoneId WIB = ZoneId.of("Asia/Jakarta");

    private static ZonedDateTime t(int tgl, int jam, int menit) {
        return LocalDateTime.of(2026, 11, tgl, jam, menit).atZone(WIB);
    }

    @Test
    @DisplayName("Hanya jam kerja yang dihitung; akhir pekan dan malam hari tidak")
    void durasiKerja() {
        // Jumat 27 Nov 14.00 sampai Senin 30 Nov 10.00 = 2 jam (Jumat) + 2 jam (Senin)
        assertThat(JamKerja.durasiKerja(t(27, 14, 0), t(30, 10, 0))).isEqualTo(Duration.ofHours(4));
        // Sabtu tidak dihitung sama sekali
        assertThat(JamKerja.durasiKerja(t(28, 9, 0), t(28, 15, 0))).isEqualTo(Duration.ZERO);
        // Malam hari dihitung mulai 08.00 keesokan harinya
        assertThat(JamKerja.durasiKerja(t(26, 20, 0), t(27, 9, 30))).isEqualTo(Duration.ofMinutes(90));
    }

    @Test
    @DisplayName("Sisa SLA bernilai negatif bila melewati satu hari kerja")
    void sisa() {
        assertThat(JamKerja.sisa(t(27, 9, 0), t(27, 15, 0), JamKerja.SATU_HARI_KERJA)).isEqualTo(Duration.ofHours(2));
        assertThat(JamKerja.sisa(t(26, 9, 0), t(27, 10, 0), JamKerja.SATU_HARI_KERJA)).isEqualTo(Duration.ofHours(-1));
    }

    @Test
    @DisplayName("Mundur sejumlah jam kerja melompati akhir pekan")
    void mundur() {
        ZonedDateTime hasil = JamKerja.mundur(t(30, 9, 0), Duration.ofHours(3));
        assertThat(hasil).isEqualTo(t(27, 14, 0));
        assertThat(JamKerja.durasiKerja(hasil, t(30, 9, 0))).isEqualTo(Duration.ofHours(3));
    }
}
