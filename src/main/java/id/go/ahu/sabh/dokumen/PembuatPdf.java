package id.go.ahu.sabh.dokumen;

import java.awt.Color;
import java.awt.color.ColorSpace;
import java.awt.color.ICC_Profile;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

import org.apache.pdfbox.cos.COSArray;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.cos.COSString;
import org.apache.pdfbox.pdfwriter.compress.CompressParameters;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDMetadata;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.graphics.color.PDOutputIntent;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.util.Matrix;
import org.apache.xmpbox.XMPMetadata;
import org.apache.xmpbox.schema.AdobePDFSchema;
import org.apache.xmpbox.schema.DublinCoreSchema;
import org.apache.xmpbox.schema.PDFAIdentificationSchema;
import org.apache.xmpbox.schema.XMPBasicSchema;
import org.apache.xmpbox.xml.XmpSerializer;

import id.go.ahu.sabh.bersama.util.Hash;

/**
 * Penyusun dokumen PDF/A-1b sederhana: huruf tertanam (Liberation Sans), metadata XMP, output intent sRGB,
 * tanpa transparansi. Dipakai untuk SK Pengesahan dan akta contoh.
 */
public class PembuatPdf implements AutoCloseable {

    public static final float LEBAR = PDRectangle.A4.getWidth();
    public static final float TINGGI = PDRectangle.A4.getHeight();
    public static final float TEPI = 62f;
    public static final Color HITAM = new Color(15, 23, 42);
    public static final Color ABU = new Color(71, 85, 105);
    public static final Color GARIS = new Color(203, 213, 225);
    public static final Color MERAH = new Color(153, 27, 27);
    public static final Color NAVY = new Color(11, 31, 58);

    private final PDDocument doc;
    private final PDType0Font biasa;
    private final PDType0Font tebal;
    private final String tandaAir;
    private final List<PDPage> halaman = new ArrayList<>();
    private PDPageContentStream cs;
    private float y;

    public PembuatPdf(String judul, String penulis, String subjek, String tandaAir) throws IOException {
        this.doc = new PDDocument();
        this.doc.setVersion(1.4f);
        this.tandaAir = tandaAir;
        this.biasa = muatHuruf("/fonts/LiberationSans-Regular.ttf");
        this.tebal = muatHuruf("/fonts/LiberationSans-Bold.ttf");
        aturMetadata(judul, penulis, subjek);
        halamanBaru();
    }

    private PDType0Font muatHuruf(String jalur) throws IOException {
        try (InputStream in = PembuatPdf.class.getResourceAsStream(jalur)) {
            if (in == null) {
                throw new IOException("Huruf tidak ditemukan: " + jalur);
            }
            return PDType0Font.load(doc, in, true);
        }
    }

    private void aturMetadata(String judul, String penulis, String subjek) throws IOException {
        Calendar sekarang = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta"));
        sekarang.set(Calendar.MILLISECOND, 0);
        String produsen = "SABH / AHU-Sinergi";
        PDDocumentInformation info = doc.getDocumentInformation();
        info.setTitle(judul);
        info.setAuthor(penulis);
        info.setSubject(subjek);
        info.setCreator(produsen);
        info.setProducer(produsen);
        info.setCreationDate(sekarang);
        info.setModificationDate(sekarang);
        try {
            XMPMetadata xmp = XMPMetadata.createXMPMetadata();
            DublinCoreSchema dc = xmp.createAndAddDublinCoreSchema();
            dc.setTitle(judul);
            dc.addCreator(penulis);
            dc.setDescription(subjek);
            PDFAIdentificationSchema pdfa = xmp.createAndAddPDFAIdentificationSchema();
            pdfa.setPart(1);
            pdfa.setConformance("B");
            AdobePDFSchema pdf = xmp.createAndAddAdobePDFSchema();
            pdf.setProducer(produsen);
            XMPBasicSchema dasar = xmp.createAndAddXMPBasicSchema();
            dasar.setCreatorTool(produsen);
            dasar.setCreateDate(sekarang);
            dasar.setModifyDate(sekarang);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            new XmpSerializer().serialize(xmp, out, true);
            PDMetadata meta = new PDMetadata(doc);
            meta.importXMPMetadata(out.toByteArray());
            doc.getDocumentCatalog().setMetadata(meta);
        } catch (Exception e) {
            throw new IOException("Gagal menulis metadata XMP", e);
        }
        byte[] icc = ICC_Profile.getInstance(ColorSpace.CS_sRGB).getData();
        PDOutputIntent intent = new PDOutputIntent(doc, new ByteArrayInputStream(icc));
        intent.setInfo("sRGB IEC61966-2.1");
        intent.setOutputCondition("sRGB IEC61966-2.1");
        intent.setOutputConditionIdentifier("sRGB IEC61966-2.1");
        intent.setRegistryName("http://www.color.org");
        doc.getDocumentCatalog().addOutputIntent(intent);
        byte[] id = Hash.sha256Hex(judul + sekarang.getTimeInMillis()).substring(0, 32).getBytes(StandardCharsets.US_ASCII);
        COSArray ids = new COSArray();
        ids.add(new COSString(id));
        ids.add(new COSString(id));
        doc.getDocument().getTrailer().setItem(COSName.ID, ids);
    }

    public final void halamanBaru() throws IOException {
        if (cs != null) {
            cs.close();
        }
        PDPage p = new PDPage(PDRectangle.A4);
        doc.addPage(p);
        halaman.add(p);
        cs = new PDPageContentStream(doc, p);
        if (tandaAir != null) {
            cs.saveGraphicsState();
            cs.setNonStrokingColor(new Color(236, 239, 243));
            cs.beginText();
            cs.setFont(tebal, 34);
            cs.setTextMatrix(Matrix.getRotateInstance(Math.toRadians(40), 95, 210));
            cs.showText(tandaAir);
            cs.endText();
            cs.restoreGraphicsState();
        }
        y = TINGGI - 56;
    }

    public float sisaRuang() {
        return y - 70;
    }

    public void pastikanRuang(float tinggi) throws IOException {
        if (y - tinggi < 70) {
            halamanBaru();
        }
    }

    public void spasi(float pt) {
        y -= pt;
    }

    public float getY() {
        return y;
    }

    public void teksTengah(String teks, float ukuran, boolean isTebal, Color warna) throws IOException {
        PDType0Font f = isTebal ? tebal : biasa;
        for (String baris : pecah(teks, f, ukuran, LEBAR - 2 * TEPI)) {
            pastikanRuang(ukuran + 4);
            float w = lebarTeks(baris, f, ukuran);
            tulis(baris, (LEBAR - w) / 2, y - ukuran, f, ukuran, warna);
            y -= ukuran + 4;
        }
    }

    public void teksKiri(String teks, float ukuran, boolean isTebal, Color warna) throws IOException {
        paragraf(teks, TEPI, LEBAR - 2 * TEPI, ukuran, isTebal, warna);
    }

    /** Paragraf rata kiri dengan pemenggalan otomatis. */
    public void paragraf(String teks, float x, float lebar, float ukuran, boolean isTebal, Color warna) throws IOException {
        PDType0Font f = isTebal ? tebal : biasa;
        for (String baris : pecah(teks, f, ukuran, lebar)) {
            pastikanRuang(ukuran + 4);
            tulis(baris, x, y - ukuran, f, ukuran, warna);
            y -= ukuran + 4.5f;
        }
    }

    /** Baris berlabel: label di kolom kiri, isi dipenggal di kolom kanan. */
    public void barisBerlabel(String label, String isi, float lebarLabel, float ukuran) throws IOException {
        List<String> baris = pecah(isi == null || isi.isBlank() ? "-" : isi, biasa, ukuran, LEBAR - 2 * TEPI - lebarLabel);
        pastikanRuang((ukuran + 4.5f) * Math.min(baris.size(), 3));
        tulis(label, TEPI, y - ukuran, tebal, ukuran, ABU);
        for (String b : baris) {
            pastikanRuang(ukuran + 4.5f);
            tulis(b, TEPI + lebarLabel, y - ukuran, biasa, ukuran, HITAM);
            y -= ukuran + 4.5f;
        }
        y -= 2;
    }

    /** Butir berpenanda (huruf atau angka) dengan isi menggantung. */
    public void butir(String penanda, String isi, float x, float ukuran) throws IOException {
        float lebarPenanda = 18;
        List<String> baris = pecah(isi, biasa, ukuran, LEBAR - TEPI - x - lebarPenanda);
        boolean pertama = true;
        for (String b : baris) {
            pastikanRuang(ukuran + 4.5f);
            if (pertama) {
                tulis(penanda, x, y - ukuran, biasa, ukuran, HITAM);
                pertama = false;
            }
            tulis(b, x + lebarPenanda, y - ukuran, biasa, ukuran, HITAM);
            y -= ukuran + 4.5f;
        }
    }

    public void tabel(float[] lebarKolom, String[] judul, List<String[]> isi, float ukuran) throws IOException {
        float tinggiBaris = ukuran + 9;
        pastikanRuang(tinggiBaris * 2);
        barisTabel(lebarKolom, judul, ukuran, true);
        for (String[] r : isi) {
            pastikanRuang(tinggiBaris);
            barisTabel(lebarKolom, r, ukuran, false);
        }
        y -= 6;
    }

    private void barisTabel(float[] lebarKolom, String[] sel, float ukuran, boolean judul) throws IOException {
        float tinggi = ukuran + 9;
        float x = TEPI;
        if (judul) {
            cs.setNonStrokingColor(new Color(241, 245, 249));
            float total = 0;
            for (float l : lebarKolom) {
                total += l;
            }
            cs.addRect(TEPI, y - tinggi, total, tinggi);
            cs.fill();
        }
        for (int i = 0; i < lebarKolom.length; i++) {
            String s = i < sel.length && sel[i] != null ? sel[i] : "";
            String potong = potong(s, judul ? tebal : biasa, ukuran, lebarKolom[i] - 8);
            tulis(potong, x + 4, y - ukuran - 3, judul ? tebal : biasa, ukuran, judul ? ABU : HITAM);
            x += lebarKolom[i];
        }
        cs.setStrokingColor(GARIS);
        cs.setLineWidth(0.5f);
        cs.moveTo(TEPI, y - tinggi);
        cs.lineTo(x, y - tinggi);
        cs.stroke();
        y -= tinggi;
    }

    public void garis(Color warna, float tebalGaris) throws IOException {
        cs.setStrokingColor(warna);
        cs.setLineWidth(tebalGaris);
        cs.moveTo(TEPI, y);
        cs.lineTo(LEBAR - TEPI, y);
        cs.stroke();
        y -= 8;
    }

    public void kotak(float x, float atas, float lebar, float tinggi, Color warnaGaris) throws IOException {
        cs.setStrokingColor(warnaGaris);
        cs.setLineWidth(0.8f);
        cs.addRect(x, atas - tinggi, lebar, tinggi);
        cs.stroke();
    }

    public void gambar(BufferedImage img, float x, float atas, float ukuran) throws IOException {
        PDImageXObject obj = LosslessFactory.createFromImage(doc, img);
        cs.drawImage(obj, x, atas - ukuran, ukuran, ukuran);
    }

    public void tulisDi(String teks, float x, float garisDasar, float ukuran, boolean isTebal, Color warna) throws IOException {
        tulis(teks, x, garisDasar, isTebal ? tebal : biasa, ukuran, warna);
    }

    public List<String> pecahBaris(String teks, float ukuran, float lebar) throws IOException {
        return pecah(teks, biasa, ukuran, lebar);
    }

    public float lebar(String teks, float ukuran, boolean isTebal) throws IOException {
        return lebarTeks(teks, isTebal ? tebal : biasa, ukuran);
    }

    /** Menulis kepala dan kaki setiap halaman, lalu menyimpan dokumen. */
    public byte[] selesai(String kepalaKiri, String kepalaKanan, String kaki) throws IOException {
        cs.close();
        cs = null;
        int total = halaman.size();
        for (int i = 0; i < total; i++) {
            try (PDPageContentStream c = new PDPageContentStream(doc, halaman.get(i), PDPageContentStream.AppendMode.APPEND, true)) {
                tulisPada(c, kepalaKiri, TEPI, TINGGI - 30, biasa, 7.5f, ABU);
                float wKanan = lebarTeks(kepalaKanan, tebal, 7.5f);
                tulisPada(c, kepalaKanan, LEBAR - TEPI - wKanan, TINGGI - 30, tebal, 7.5f, MERAH);
                c.setStrokingColor(GARIS);
                c.setLineWidth(0.5f);
                c.moveTo(TEPI, 46);
                c.lineTo(LEBAR - TEPI, 46);
                c.stroke();
                tulisPada(c, kaki, TEPI, 34, biasa, 7f, ABU);
                String nomor = "Halaman " + (i + 1) + " dari " + total;
                tulisPada(c, nomor, LEBAR - TEPI - lebarTeks(nomor, biasa, 7f), 34, biasa, 7f, ABU);
            }
        }
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            // PDF/A-1 (PDF 1.4) tidak mengizinkan xref stream, jadi struktur tidak dikompresi
            doc.save(out, CompressParameters.NO_COMPRESSION);
            return out.toByteArray();
        }
    }

    public int jumlahHalaman() {
        return halaman.size();
    }

    @Override
    public void close() throws IOException {
        if (cs != null) {
            cs.close();
        }
        doc.close();
    }

    private void tulis(String teks, float x, float garisDasar, PDType0Font f, float ukuran, Color warna) throws IOException {
        tulisPada(cs, teks, x, garisDasar, f, ukuran, warna);
    }

    private static void tulisPada(PDPageContentStream c, String teks, float x, float garisDasar, PDType0Font f,
            float ukuran, Color warna) throws IOException {
        c.beginText();
        c.setFont(f, ukuran);
        c.setNonStrokingColor(warna);
        c.newLineAtOffset(x, garisDasar);
        c.showText(teks);
        c.endText();
    }

    private static float lebarTeks(String teks, PDType0Font f, float ukuran) throws IOException {
        return f.getStringWidth(teks) / 1000f * ukuran;
    }

    private static List<String> pecah(String teks, PDType0Font f, float ukuran, float lebarMaks) throws IOException {
        List<String> hasil = new ArrayList<>();
        for (String paragraf : teks.split("\n")) {
            StringBuilder baris = new StringBuilder();
            for (String kata : paragraf.split(" ")) {
                String calon = baris.length() == 0 ? kata : baris + " " + kata;
                if (lebarTeks(calon, f, ukuran) > lebarMaks && baris.length() > 0) {
                    hasil.add(baris.toString());
                    baris = new StringBuilder(kata);
                } else {
                    baris = new StringBuilder(calon);
                }
            }
            hasil.add(baris.toString());
        }
        return hasil;
    }

    private static String potong(String teks, PDType0Font f, float ukuran, float lebarMaks) throws IOException {
        if (lebarTeks(teks, f, ukuran) <= lebarMaks) {
            return teks;
        }
        String s = teks;
        while (s.length() > 1 && lebarTeks(s + "…", f, ukuran) > lebarMaks) {
            s = s.substring(0, s.length() - 1);
        }
        return s + "…";
    }
}
