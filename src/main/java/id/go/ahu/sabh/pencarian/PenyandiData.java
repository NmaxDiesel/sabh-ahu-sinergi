package id.go.ahu.sabh.pencarian;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

import org.springframework.stereotype.Component;

/**
 * Enkripsi AES-256-GCM untuk data sensitif di Zona 2 (NIK dan pemilik manfaat pada tampilan APH).
 * Kunci dibuat acak saat aplikasi dijalankan; di arsitektur target kunci disimpan di HSM atau Vault.
 */
@Component
public class PenyandiData {

    private static final int PANJANG_IV = 12;
    private final SecretKey kunci;
    private final SecureRandom acak = new SecureRandom();

    public PenyandiData() throws GeneralSecurityException {
        KeyGenerator gen = KeyGenerator.getInstance("AES");
        gen.init(256);
        this.kunci = gen.generateKey();
    }

    public String sandikan(String teks) {
        try {
            byte[] iv = new byte[PANJANG_IV];
            acak.nextBytes(iv);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, kunci, new GCMParameterSpec(128, iv));
            byte[] sandi = c.doFinal(teks.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(ByteBuffer.allocate(iv.length + sandi.length).put(iv).put(sandi).array());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Enkripsi gagal", e);
        }
    }

    public String buka(String teksTersandi) {
        try {
            byte[] semua = Base64.getDecoder().decode(teksTersandi);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, kunci, new GCMParameterSpec(128, semua, 0, PANJANG_IV));
            return new String(c.doFinal(semua, PANJANG_IV, semua.length - PANJANG_IV), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Dekripsi gagal", e);
        }
    }
}
