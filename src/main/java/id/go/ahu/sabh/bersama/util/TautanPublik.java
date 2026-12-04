package id.go.ahu.sabh.bersama.util;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Pembentuk tautan publik, misalnya alamat verifikasi SK yang dicetak pada kode QR. */
@Component
public class TautanPublik {

    private final String urlPublik;

    public TautanPublik(@Value("${sabh.url-publik:http://localhost:8080}") String urlPublik) {
        this.urlPublik = urlPublik.endsWith("/") ? urlPublik.substring(0, urlPublik.length() - 1) : urlPublik;
    }

    public String verifikasiSk(String nomorSk) {
        return urlPublik + "/verifikasi/sk?nomor=" + URLEncoder.encode(nomorSk, StandardCharsets.UTF_8);
    }

    public String dasar() {
        return urlPublik;
    }
}
