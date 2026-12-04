package id.go.ahu.sabh.dokumen;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.imageio.ImageIO;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.stereotype.Component;

/** Gambar pratinjau halaman PDF (akta, SK) untuk layar verifikator, disimpan sementara di memori. */
@Component
public class PratinjauPdf {

    public record Halaman(byte[] png, int jumlahHalaman) {
    }

    private final Map<String, Halaman> simpanan = Collections.synchronizedMap(new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Halaman> tertua) {
            return size() > 40;
        }
    });

    public Halaman halaman(String kunci, byte[] pdf, int nomorHalaman) {
        return simpanan.computeIfAbsent(kunci + "#" + nomorHalaman, k -> buat(pdf, nomorHalaman));
    }

    private static Halaman buat(byte[] pdf, int nomorHalaman) {
        try (PDDocument d = Loader.loadPDF(pdf)) {
            int jumlah = d.getNumberOfPages();
            int indeks = Math.max(0, Math.min(jumlah, nomorHalaman) - 1);
            BufferedImage gambar = new PDFRenderer(d).renderImageWithDPI(indeks, 72, ImageType.RGB);
            ByteArrayOutputStream keluar = new ByteArrayOutputStream();
            ImageIO.write(gambar, "png", keluar);
            return new Halaman(keluar.toByteArray(), jumlah);
        } catch (IOException e) {
            throw new IllegalStateException("Pratinjau PDF tidak dapat dibuat", e);
        }
    }
}
