package id.go.ahu.sabh.integrasi;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;

import org.springframework.stereotype.Component;

/**
 * Kunci bersama untuk API callback mitra (pengganti mTLS pada prototipe). Dibuat acak setiap aplikasi
 * dijalankan sehingga tidak ada rahasia yang tersimpan di kode atau konfigurasi.
 */
@Component
public class KunciMitra {

    private final String nilai = UUID.randomUUID().toString();

    public String nilai() {
        return nilai;
    }

    public boolean cocok(String kandidat) {
        return kandidat != null && MessageDigest.isEqual(nilai.getBytes(StandardCharsets.UTF_8),
                kandidat.getBytes(StandardCharsets.UTF_8));
    }
}
