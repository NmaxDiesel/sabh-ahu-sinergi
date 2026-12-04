package id.go.ahu.sabh.alur;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import id.go.ahu.sabh.UjiIntegrasi;
import id.go.ahu.sabh.akun.Pengguna;
import id.go.ahu.sabh.bersama.util.PelanggaranAturan;
import id.go.ahu.sabh.pengajuan.LayananPengajuan;
import id.go.ahu.sabh.pengajuan.MesinAturanBisnis;
import id.go.ahu.sabh.pengajuan.Permohonan;

@DisplayName("Aturan bisnis dan pesan galat berbahasa Indonesia")
class AturanBisnisTest extends UjiIntegrasi {

    private static boolean lulus(List<MesinAturanBisnis.Hasil> cek, String kode) {
        return cek.stream().filter(h -> h.kode().equals(kode)).allMatch(MesinAturanBisnis.Hasil::lulus);
    }

    @Test
    @DisplayName("BR-07: nama yang sama pada pokoknya dengan PT aktif ditolak")
    void namaSama() {
        Pengguna ratna = akun("ratna.kusuma");
        sebagai(ratna);
        assertThatThrownBy(() -> pengajuan.mulaiPendirian(ratna.getIdPengguna(), "Nusantara Sinar Lestari", null))
                .isInstanceOf(PelanggaranAturan.class).hasMessageContaining("sama pada pokoknya").hasMessageContaining("BR-07");
        assertThatThrownBy(() -> pengajuan.mulaiPendirian(ratna.getIdPengguna(), "Maju", null))
                .isInstanceOf(PelanggaranAturan.class);
    }

    @Test
    @DisplayName("BR-13: modal disetor kurang dari 25% modal dasar ditolak dengan pesan jelas")
    void modalDisetor() {
        Pengguna ratna = akun("ratna.kusuma");
        sebagai(ratna);
        Permohonan p = pengajuan.mulaiPendirian(ratna.getIdPengguna(), namaUnik(), null);
        assertThatThrownBy(() -> pengajuan.simpanDataPerseroan(p.getNomorPermohonan(), ratna.getIdPengguna(),
                new LayananPengajuan.DataPerseroanMasukan("Kota Jakarta Selatan", "Jl. A No. 1", "Bangka", "Mampang Prapatan", "12730",
                        new BigDecimal("1000000000"), new BigDecimal("100000000"), new BigDecimal("1000000"))))
                .isInstanceOf(PelanggaranAturan.class).hasMessageContaining("minimal 25%");
    }

    @Test
    @DisplayName("BR-12, BR-15, BR-16, BR-17, RULE-03: draf belum lengkap tidak dapat diajukan")
    void drafBelumLengkap() {
        Pengguna ratna = akun("ratna.kusuma");
        sebagai(ratna);
        Permohonan p = pengajuan.mulaiPendirian(ratna.getIdPengguna(), namaUnik(), null);
        tuntas();
        List<MesinAturanBisnis.Hasil> cek = pengajuan.periksaKesiapan(p.getNomorPermohonan());
        assertThat(lulus(cek, "BR-12")).isFalse();
        assertThat(lulus(cek, "BR-15")).isFalse();
        assertThat(lulus(cek, "BR-16")).isFalse();
        assertThat(lulus(cek, "BR-17")).isFalse();
        assertThat(lulus(cek, "RULE-03")).isFalse();
        assertThatThrownBy(() -> pengajuan.ajukan(p.getNomorPermohonan(), ratna.getIdPengguna(), "tte2026", true))
                .isInstanceOf(PelanggaranAturan.class).hasMessageStartingWith("Permohonan belum dapat diajukan");
    }

    @Test
    @DisplayName("RULE-01 dan RULE-02: NIK tidak padan atau KSWP tidak valid menghalangi pengajuan")
    void identitas() {
        Pengguna ratna = akun("ratna.kusuma");
        String n = drafSiap(ratna, namaUnik(), 1_000_000_000L, 250_000_000L);
        sebagai(ratna);
        pengajuan.tambahPengurus(n, ratna.getIdPengguna(), "3171051203859999", "Orang Tidak Terdaftar", "KOM");
        pengajuan.tambahPengurus(n, ratna.getIdPengguna(), "3171111006848888", "Johan Prakoso", "DIR");
        tuntas();
        List<MesinAturanBisnis.Hasil> cek = pengajuan.periksaKesiapan(n);
        assertThat(lulus(cek, "RULE-01")).isFalse();
        assertThat(lulus(cek, "RULE-02")).isFalse();
    }

    @Test
    @DisplayName("BR-18: notaris dengan sertifikat elektronik kedaluwarsa tidak dapat mengajukan")
    void sertifikatKedaluwarsa() {
        Pengguna fitri = akun("fitri.handayani");
        String n = drafSiap(fitri, namaUnik(), 1_000_000_000L, 250_000_000L);
        sebagai(fitri);
        assertThatThrownBy(() -> pengajuan.ajukan(n, fitri.getIdPengguna(), "tte2026", true))
                .isInstanceOf(PelanggaranAturan.class).hasMessageContaining("BR-18");
    }

    @Test
    @DisplayName("BSrE menolak passphrase yang salah; data tetap draf")
    void passphraseSalah() {
        Pengguna ratna = akun("ratna.kusuma");
        String n = drafSiap(ratna, namaUnik(), 1_000_000_000L, 250_000_000L);
        sebagai(ratna);
        assertThatThrownBy(() -> pengajuan.ajukan(n, ratna.getIdPengguna(), "salah", true))
                .isInstanceOf(PelanggaranAturan.class).hasMessageContaining("Passphrase");
        assertThat(kueri.permohonan(n).getStatusPermohonan().name()).isEqualTo("DRAF");
    }

    @Test
    @DisplayName("BR-11: tarif PNBP pengesahan mengikuti rentang modal dasar")
    void tarif() {
        assertThat(pnbp.tarifUntuk("PENGESAHAN_PT", new BigDecimal("25000000")).getTarif()).isEqualByComparingTo("200000");
        assertThat(pnbp.tarifUntuk("PENGESAHAN_PT", new BigDecimal("25000001")).getTarif()).isEqualByComparingTo("500000");
        assertThat(pnbp.tarifUntuk("PENGESAHAN_PT", new BigDecimal("1000000000")).getTarif()).isEqualByComparingTo("500000");
        assertThat(pnbp.tarifUntuk("PENGESAHAN_PT", new BigDecimal("1000000001")).getTarif()).isEqualByComparingTo("1000000");
        assertThat(pnbp.tarifTunggal("PT_PERORANGAN").getTarif()).isEqualByComparingTo("50000");
    }
}
