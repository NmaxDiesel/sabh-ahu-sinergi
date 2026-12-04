package id.go.ahu.sabh.nama;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Pemeriksaan nama perseroan (BR-07)")
class PencocokNamaTest {

    @Test
    @DisplayName("Nama dirapikan menjadi format PT dengan huruf kapital")
    void rapikan() {
        assertThat(PencocokNama.rapikan("  pt   sinar   lestari nusantara ")).isEqualTo("PT Sinar Lestari Nusantara");
        assertThat(PencocokNama.rapikan("P.T. Kopi Lereng Merapi")).isEqualTo("PT Kopi Lereng Merapi");
    }

    @Test
    @DisplayName("Nama yang sama pada pokoknya terdeteksi walau urutan kata atau spasi berbeda")
    void samaPadaPokoknya() {
        assertThat(PencocokNama.samaPadaPokoknya("PT Sinar Lestari Nusantara", "PT Nusantara Sinar Lestari")).isTrue();
        assertThat(PencocokNama.samaPadaPokoknya("PT Sinar Lestari Nusantara", "PT SinarLestari Nusantara")).isTrue();
        assertThat(PencocokNama.samaPadaPokoknya("PT Sinar Lestari Nusantara", "PT Sinar Lestari Jaya")).isFalse();
    }

    @Test
    @DisplayName("Nama mirip diberi skor sebagai pembanding")
    void skor() {
        assertThat(PencocokNama.skorMirip("PT Sinergi Data Nusantara", "PT Sinergi Nusa Teknik")).isGreaterThan(0.1);
        assertThat(PencocokNama.skorMirip("PT Sinergi Data Nusantara", "PT Kopi Lereng Merapi")).isLessThan(0.1);
    }

    @Test
    @DisplayName("PT persekutuan modal minimal tiga kata; pesan galat berbahasa Indonesia")
    void format() {
        assertThat(PencocokNama.periksaFormat("PT Maju", false)).isPresent();
        assertThat(PencocokNama.periksaFormat("PT Maju Jaya Bersama", false)).isEmpty();
        assertThat(PencocokNama.periksaFormat("PT", false)).contains("Nama perseroan wajib diisi.");
        assertThat(PencocokNama.periksaFormat("PT Maju", false).orElse("")).containsIgnoringCase("kata");
    }
}
