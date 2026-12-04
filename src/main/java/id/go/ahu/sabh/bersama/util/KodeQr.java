package id.go.ahu.sabh.bersama.util;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Map;

import javax.imageio.ImageIO;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

/** Pembuat kode QR untuk digital seal SK (tanpa kanal alfa agar sah untuk PDF/A-1b). */
public final class KodeQr {

    private KodeQr() {
    }

    public static BufferedImage gambar(String isi, int ukuranPiksel) {
        try {
            BitMatrix m = new QRCodeWriter().encode(isi, BarcodeFormat.QR_CODE, ukuranPiksel, ukuranPiksel,
                    Map.of(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M, EncodeHintType.MARGIN, 1));
            BufferedImage img = new BufferedImage(m.getWidth(), m.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
            for (int x = 0; x < m.getWidth(); x++) {
                for (int y = 0; y < m.getHeight(); y++) {
                    img.setRGB(x, y, m.get(x, y) ? 0xFF000000 : 0xFFFFFFFF);
                }
            }
            return img;
        } catch (WriterException e) {
            throw new IllegalArgumentException("Isi QR tidak dapat dikodekan", e);
        }
    }

    public static byte[] png(String isi, int ukuranPiksel) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ImageIO.write(gambar(isi, ukuranPiksel), "png", out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Gagal membuat PNG QR", e);
        }
    }
}
