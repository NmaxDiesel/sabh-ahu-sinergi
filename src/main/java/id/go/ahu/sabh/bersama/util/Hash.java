package id.go.ahu.sabh.bersama.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Fungsi hash SHA-256 untuk digital seal dokumen, rantai jejak audit, dan hash payload. */
public final class Hash {

    public static final String NOL = "0".repeat(64);

    private Hash() {
    }

    public static String sha256Hex(byte[] data) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(data));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 tidak tersedia", e);
        }
    }

    public static String sha256Hex(String teks) {
        return sha256Hex(teks == null ? new byte[0] : teks.getBytes(StandardCharsets.UTF_8));
    }
}
