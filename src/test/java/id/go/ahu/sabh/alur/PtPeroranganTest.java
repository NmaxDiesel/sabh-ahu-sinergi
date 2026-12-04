package id.go.ahu.sabh.alur;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import id.go.ahu.sabh.UjiIntegrasi;
import id.go.ahu.sabh.akun.LayananAkun;
import id.go.ahu.sabh.akun.Pengguna;
import id.go.ahu.sabh.bersama.util.PelanggaranAturan;
import id.go.ahu.sabh.dokumen.LayananDokumen;
import id.go.ahu.sabh.pengajuan.LayananPengajuan;
import id.go.ahu.sabh.pengajuan.Permohonan;
import id.go.ahu.sabh.pengajuan.StatusPermohonan;

@DisplayName("PT Perorangan oleh pelaku UMK: daftar dengan NIK, bayar, disahkan otomatis")
class PtPeroranganTest extends UjiIntegrasi {

    @Autowired LayananAkun layananAkun;
    @Autowired LayananDokumen dokumen;

    private static LayananPengajuan.DataUmkMasukan data(String nama, String modal) {
        return new LayananPengajuan.DataUmkMasukan(nama, new BigDecimal(modal), new BigDecimal(modal), "Jl. Pasar Baru No. 3", "Kenari",
                "Senen", "Kota Jakarta Pusat", "10430");
    }

    @Test
    @DisplayName("Pendaftaran akun dengan NIK, lalu PT Perorangan disahkan sistem tanpa verifikator")
    void alurUmk() {
        String nik = nikBaru();
        Pengguna u = layananAkun.daftarPelakuUsaha(new LayananAkun.DataPendaftaran(nik, "Rahmat Hidayat Uji", "rahmat." + nik + "@contoh.id",
                "081298765432", "rahasia123", "rahasia123"));
        sebagai(u);
        Permohonan p = pengajuan.buatPtPerorangan(u.getIdPengguna(), data(namaUnik(), "50000000"), List.of("56303"));
        tuntas();
        sebagai(u);
        pengajuan.ajukanPtPerorangan(p.getNomorPermohonan(), u.getIdPengguna());
        tuntas();
        assertThat(kueri.permohonan(p.getNomorPermohonan()).getStatusPermohonan()).isEqualTo(StatusPermohonan.MENUNGGU_PEMBAYARAN);
        assertThat(pnbp.tagihanAktif(pnbp.tagihanPermohonan(p.getNomorPermohonan())).orElseThrow().getNominal()).isEqualByComparingTo("50000");
        bayar(kode(pnbp.tagihanPermohonan(p.getNomorPermohonan())));
        assertThat(kueri.permohonan(p.getNomorPermohonan()).getStatusPermohonan()).isEqualTo(StatusPermohonan.DISAHKAN);
        assertThat(dokumen.skUntukPermohonan(p.getNomorPermohonan()).orElseThrow().getNomorSk()).contains("AH.01.30");

        // PP 8/2021: satu orang satu PT Perorangan per tahun
        sebagai(u);
        assertThatThrownBy(() -> pengajuan.buatPtPerorangan(u.getIdPengguna(), data(namaUnik(), "30000000"), List.of("56303")))
                .isInstanceOf(PelanggaranAturan.class).hasMessageContaining("satu PT Perorangan");
    }

    @Test
    @DisplayName("Modal dasar di atas Rp5 miliar bukan usaha mikro dan kecil")
    void modalUmk() {
        Pengguna sari = akun("sari.wulandari");
        sebagai(sari);
        assertThatThrownBy(() -> pengajuan.buatPtPerorangan(sari.getIdPengguna(), data(namaUnik(), "6000000000"), List.of("56303")))
                .isInstanceOf(PelanggaranAturan.class).hasMessageContaining("Rp5.000.000.000");
    }

    @Test
    @DisplayName("Validasi pendaftaran akun memberi pesan berbahasa Indonesia")
    void validasiPendaftaran() {
        assertThatThrownBy(() -> layananAkun.daftarPelakuUsaha(new LayananAkun.DataPendaftaran("123", "Andi Uji", "a@contoh.id", "081234567890",
                "rahasia123", "rahasia123"))).hasMessage("NIK harus 16 digit angka.");
        assertThatThrownBy(() -> layananAkun.daftarPelakuUsaha(new LayananAkun.DataPendaftaran(nikBaru(), "Andi Uji", "bukan-email",
                "081234567890", "rahasia123", "rahasia123"))).hasMessage("Alamat email tidak valid.");
        assertThatThrownBy(() -> layananAkun.daftarPelakuUsaha(new LayananAkun.DataPendaftaran(nikBaru(), "Andi Uji", "b@contoh.id",
                "081234567890", "pendek", "pendek"))).hasMessageContaining("Kata sandi minimal 8 karakter");
        assertThatThrownBy(() -> layananAkun.daftarPelakuUsaha(new LayananAkun.DataPendaftaran("3171060807150101", "Anak Uji", "c@contoh.id",
                "081234567890", "rahasia123", "rahasia123"))).hasMessageContaining("17 tahun");
        assertThatThrownBy(() -> layananAkun.daftarPelakuUsaha(new LayananAkun.DataPendaftaran("3171060807909999", "Tidak Ada", "d@contoh.id",
                "081234567890", "rahasia123", "rahasia123"))).hasMessageContaining("tidak ditemukan");
        assertThatThrownBy(() -> layananAkun.daftarPelakuUsaha(new LayananAkun.DataPendaftaran("3171051203850001", "Nama Lain", "e@contoh.id",
                "081234567890", "rahasia123", "rahasia123"))).hasMessageContaining("tidak padan");
    }
}
