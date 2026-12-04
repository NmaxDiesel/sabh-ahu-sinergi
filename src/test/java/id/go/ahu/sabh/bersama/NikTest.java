package id.go.ahu.sabh.bersama;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import id.go.ahu.sabh.bersama.util.Nik;

@DisplayName("Aturan NIK (format, tanggal lahir, penyamaran)")
class NikTest {

    @Test
    @DisplayName("NIK harus 16 digit dengan kode wilayah dan tanggal lahir yang sah")
    void formatNik() {
        assertThat(Nik.periksaFormat("12345")).contains("NIK harus 16 digit angka.");
        assertThat(Nik.periksaFormat("31710512038500a1")).contains("NIK harus 16 digit angka.");
        assertThat(Nik.periksaFormat("9971051203850001")).contains("Kode wilayah pada NIK tidak dikenal.");
        assertThat(Nik.periksaFormat("3171053203850001")).contains("Tanggal lahir pada NIK tidak valid.");
        assertThat(Nik.periksaFormat("3171051203850000")).contains("Nomor urut pada NIK tidak valid.");
        assertThat(Nik.periksaFormat("3171051203850001")).isEmpty();
    }

    @Test
    @DisplayName("Tanggal lahir perempuan ditambah 40 pada NIK")
    void tanggalLahirPerempuan() {
        assertThat(Nik.tanggalLahir("3171055807880002")).contains(LocalDate.of(1988, 7, 18));
        assertThat(Nik.perempuan("3171055807880002")).isTrue();
        assertThat(Nik.tanggalLahir("3171051203850001")).contains(LocalDate.of(1985, 3, 12));
        assertThat(Nik.usia("3171051203850001", LocalDate.of(2026, 3, 11))).isEqualTo(40);
        assertThat(Nik.usia("3171051203850001", LocalDate.of(2026, 3, 12))).isEqualTo(41);
    }

    @Test
    @DisplayName("NIK disamarkan untuk tampilan publik (UU PDP)")
    void penyamaran() {
        assertThat(Nik.samarkan("3171051203850001")).isEqualTo("3171 •••• •••• 0001");
        assertThat(Nik.samarkan("3171051203850001")).doesNotContain("120385");
    }
}
