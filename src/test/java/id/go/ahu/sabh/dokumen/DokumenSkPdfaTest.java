package id.go.ahu.sabh.dokumen;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.image.BufferedImage;
import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.preflight.ValidationResult;
import org.apache.pdfbox.preflight.parser.PreflightParser;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;

import id.go.ahu.sabh.bersama.event.DataLegalitas;
import id.go.ahu.sabh.bersama.util.Format;

/** FR-04 dan RULE-04: SK berformat PDF/A, memuat QR yang dapat dipindai, dan bertanda simulasi. */
@DisplayName("Dokumen SK: PDF/A-1b, kode QR, dan teks SK")
class DokumenSkPdfaTest {

    private final PenyusunSk penyusun = new PenyusunSk(new Format());

    static DataLegalitas contoh(String jenis) {
        return new DataLegalitas("PMH-2611-0099", "PENDIRIAN_PT", "PRS-0099", "PT Uji Coba Nusantara", "UCN", jenis,
                "Jl. Rasuna Said Kav. 6", "Kuningan Timur", "Setiabudi", "Kota Jakarta Selatan", "DKI Jakarta", "12950",
                new BigDecimal("500000000"), new BigDecimal("125000000"), new BigDecimal("250000"),
                "Ratna Dewi Kusuma, S.H., M.Kn.", "Kota Jakarta Selatan", "12", LocalDate.of(2026, 11, 9),
                List.of(new DataLegalitas.Pengurus("3171011203850001", "Budi Santoso", "Direktur Utama", "DIREKSI"),
                        new DataLegalitas.Pengurus("3175024507900002", "Siti Aminah", "Komisaris", "DEWAN_KOMISARIS")),
                List.of(new DataLegalitas.Saham("3171011203850001", "Budi Santoso", 300, new BigDecimal("75000000"), new BigDecimal("60")),
                        new DataLegalitas.Saham("3175024507900002", "Siti Aminah", 200, new BigDecimal("50000000"), new BigDecimal("40"))),
                List.of(new DataLegalitas.PemilikManfaat("3171011203850001", "Budi Santoso", List.of("SAHAM_LEBIH_25"))),
                List.of(new DataLegalitas.Kegiatan("62019", "Aktivitas Pemrograman Komputer Lainnya")),
                2L, "Ratna Dewi Kusuma", Instant.now());
    }

    @Test
    void skPtPersekutuanModalLolosValidasiPdfA1bDanQrTerbaca() throws Exception {
        String url = "http://localhost:8080/verifikasi/sk?nomor=AHU-0093412.AH.01.01.TAHUN+2026";
        PenyusunSk.HasilSusun hasil = penyusun.susun(contoh("PERSEKUTUAN_MODAL"), "AHU-0093412.AH.01.01.TAHUN 2026",
                Instant.now(), url);
        File f = File.createTempFile("sk-uji", ".pdf");
        Files.write(f.toPath(), hasil.isi());
        ValidationResult v = PreflightParser.validate(f);
        if (!v.isValid()) {
            v.getErrorsList().forEach(e -> System.out.println("PDF/A: " + e.getErrorCode() + " " + e.getDetails()));
        }
        assertThat(v.isValid()).as("SK harus lolos validasi PDF/A-1b").isTrue();
        assertThat(hasil.halaman()).isEqualTo(2);
        try (PDDocument doc = Loader.loadPDF(hasil.isi())) {
            String teks = new PDFTextStripper().getText(doc);
            assertThat(teks).contains("AHU-0093412.AH.01.01.TAHUN 2026", "PT UJI COBA NUSANTARA", "SIMULASI");
            BufferedImage img = new PDFRenderer(doc).renderImageWithDPI(0, 150);
            int[] piksel = img.getRGB(0, 0, img.getWidth(), img.getHeight(), null, 0, img.getWidth());
            Result qr = new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(
                    new RGBLuminanceSource(img.getWidth(), img.getHeight(), piksel))));
            assertThat(qr.getText()).isEqualTo(url);
        }
        f.delete();
    }

    @Test
    void sertifikatPtPeroranganLolosValidasiPdfA1b() throws Exception {
        PenyusunSk.HasilSusun hasil = penyusun.susun(contoh("PERORANGAN"), "AHU-0071245.AH.01.30.TAHUN 2026",
                Instant.now(), "http://localhost:8080/verifikasi/sk?nomor=x");
        File f = File.createTempFile("sertifikat-uji", ".pdf");
        Files.write(f.toPath(), hasil.isi());
        ValidationResult v = PreflightParser.validate(f);
        v.getErrorsList().forEach(e -> System.out.println("PDF/A: " + e.getErrorCode() + " " + e.getDetails()));
        assertThat(v.isValid()).isTrue();
        assertThat(hasil.halaman()).isEqualTo(1);
        f.delete();
    }
}
