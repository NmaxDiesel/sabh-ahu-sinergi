package id.go.ahu.sabh.alur;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.image.BufferedImage;
import java.util.Set;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.preflight.ValidationResult;
import org.apache.pdfbox.preflight.parser.PreflightParser;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;

import id.go.ahu.sabh.UjiIntegrasi;
import id.go.ahu.sabh.akun.Pengguna;
import id.go.ahu.sabh.audit.LayananAudit;
import id.go.ahu.sabh.bersama.util.Hash;
import id.go.ahu.sabh.dokumen.LayananDokumen;
import id.go.ahu.sabh.dokumen.SkPengesahan;
import id.go.ahu.sabh.pencarian.LayananPencarian;
import id.go.ahu.sabh.pengajuan.Permohonan;
import id.go.ahu.sabh.pengajuan.StatusPermohonan;
import id.go.ahu.sabh.verifikasi.LayananVerifikasi;

@DisplayName("Alur utama: pendirian PT oleh notaris sampai SK terbit dan tampil di pencarian publik")
class AlurPendirianPtTest extends UjiIntegrasi {

    @Autowired LayananVerifikasi verifikasi;
    @Autowired LayananDokumen dokumen;
    @Autowired LayananPencarian pencarian;
    @Autowired LayananAudit audit;

    @Test
    @DisplayName("Pengajuan, validasi identitas, PNBP, verifikasi, SK PDF/A ber-QR, NIB, dan publikasi berjalan berurutan")
    void alurLengkap() throws Exception {
        Pengguna ratna = akun("ratna.kusuma");
        Pengguna joko = akun("joko.susilo");
        String nama = namaUnik();
        String nomor = drafSiap(ratna, nama, 1_000_000_000L, 250_000_000L);

        sebagai(ratna);
        pengajuan.ajukan(nomor, ratna.getIdPengguna(), "tte2026", true);
        assertThat(kueri.permohonan(nomor).getStatusPermohonan()).isEqualTo(StatusPermohonan.DIAJUKAN);
        tuntas();
        Permohonan p = kueri.permohonan(nomor);
        assertThat(p.getStatusPermohonan()).isEqualTo(StatusPermohonan.MENUNGGU_PEMBAYARAN);
        // Modal dasar Rp1 miliar masuk rentang tarif B (di atas Rp25 juta sampai Rp1 miliar)
        assertThat(pnbp.tagihanAktif(pnbp.tagihanPermohonan(nomor)).orElseThrow().getNominal()).isEqualByComparingTo("500000");

        bayar(kode(pnbp.tagihanPermohonan(nomor)));
        assertThat(kueri.permohonan(nomor).getStatusPermohonan()).isEqualTo(StatusPermohonan.DALAM_VERIFIKASI);
        assertThat(verifikasi.antrean(joko, null, null)).anyMatch(i -> i.nomor().equals(nomor));

        sebagai(joko);
        verifikasi.mulai(nomor, joko);
        verifikasi.putuskan(nomor, joko, "SETUJUI", null, Set.of(1, 2, 3, 4));
        tuntas();

        p = kueri.permohonan(nomor);
        assertThat(p.getStatusPermohonan()).isEqualTo(StatusPermohonan.DISAHKAN);
        assertThat(kueri.perseroan(p.getIdPerseroan()).getNib()).isNotBlank();
        SkPengesahan sk = dokumen.skUntukPermohonan(nomor).orElseThrow();
        byte[] pdf = dokumen.isiSk(nomor).orElseThrow();
        assertThat(Hash.sha256Hex(pdf)).isEqualTo(sk.getHashDokumen());

        // SK lolos validasi PDF/A-1b dan QR berisi tautan verifikasi publik
        java.io.File berkas = java.io.File.createTempFile("sk-uji", ".pdf");
        berkas.deleteOnExit();
        java.nio.file.Files.write(berkas.toPath(), pdf);
        ValidationResult hasil = PreflightParser.validate(berkas);
        assertThat(hasil.isValid()).as(hasil.getErrorsList().toString()).isTrue();
        try (PDDocument d = Loader.loadPDF(pdf)) {
            BufferedImage gambar = new PDFRenderer(d).renderImageWithDPI(0, 200);
            int[] piksel = gambar.getRGB(0, 0, gambar.getWidth(), gambar.getHeight(), null, 0, gambar.getWidth());
            String isiQr = new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(
                    new RGBLuminanceSource(gambar.getWidth(), gambar.getHeight(), piksel))), java.util.Map.of(
                    com.google.zxing.DecodeHintType.TRY_HARDER, Boolean.TRUE)).getText();
            assertThat(isiQr).contains("/verifikasi/sk?nomor=").contains(sk.getNomorSk().substring(0, 12));
        }

        // Proyeksi baca publik (Zona 2): ditemukan, NIK disamarkan, TTE sah, hash berkas cocok
        assertThat(pencarian.cari(nama, false)).anyMatch(h -> h.nama().equals("PT " + nama) && h.isPerseroan());
        var profil = pencarian.profil(p.getIdPerseroan()).orElseThrow();
        assertThat(profil.pengurus()).allSatisfy(o -> assertThat(o.get("nik").toString()).contains("••••"));
        var skPublik = pencarian.sk(sk.getNomorSk()).orElseThrow();
        assertThat(pencarian.tteSah(skPublik)).isTrue();
        assertThat(pencarian.skDenganBerkas(pdf)).isPresent();
        byte[] diubah = pdf.clone();
        diubah[diubah.length / 2] ^= 0x01;
        assertThat(pencarian.skDenganBerkas(diubah)).isEmpty();

        // Jejak audit tetap utuh setelah seluruh alur
        assertThat(audit.periksaIntegritas().utuh()).isTrue();
    }

    @Test
    @DisplayName("Perbaikan setelah dikembalikan langsung kembali ke antrean tanpa tagihan PNBP baru (BR-19)")
    void dikembalikanLaluDiajukanUlang() {
        Pengguna ratna = akun("ratna.kusuma");
        Pengguna joko = akun("joko.susilo");
        String nomor = drafSiap(ratna, namaUnik(), 2_000_000_000L, 500_000_000L);
        sebagai(ratna);
        pengajuan.ajukan(nomor, ratna.getIdPengguna(), "tte2026", true);
        tuntas();
        bayar(kode(pnbp.tagihanPermohonan(nomor)));
        sebagai(joko);
        verifikasi.mulai(nomor, joko);
        verifikasi.putuskan(nomor, joko, "KEMBALIKAN", "KBLI belum sesuai dengan akta pendirian.", Set.of(1));
        tuntas();
        assertThat(kueri.permohonan(nomor).getStatusPermohonan()).isEqualTo(StatusPermohonan.DIKEMBALIKAN);

        sebagai(ratna);
        pengajuan.tambahKbli(nomor, ratna.getIdPengguna(), "62020");
        pengajuan.ajukan(nomor, ratna.getIdPengguna(), "tte2026", true);
        tuntas();
        assertThat(kueri.permohonan(nomor).getStatusPermohonan()).isEqualTo(StatusPermohonan.DALAM_VERIFIKASI);
        assertThat(pnbp.tagihanPermohonan(nomor)).hasSize(1);
    }
}
