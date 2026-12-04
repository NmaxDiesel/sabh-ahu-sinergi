package id.go.ahu.sabh.simulasi;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.security.crypto.bcrypt.BCrypt;
import org.springframework.stereotype.Component;

/**
 * Tiruan BSrE BSSN: menyimpan sertifikat elektronik notaris dan segel elektronik Ditjen AHU, lalu membubuhkan
 * tanda tangan RSA SHA-256 atas hash dokumen. Pasangan kunci dibuat baru setiap aplikasi dijalankan.
 */
@Component
public class SimulatorBsre {

    public static final String ID_SEGEL_AHU = "SEGEL-DITJEN-AHU";

    public record Sertifikat(String id, String nomorSeri, String pemilik, String jenis, LocalDate berlakuSampai,
            String hashPassphrase, boolean dicabut) {
    }

    public record JawabanTte(String idTte, String nomorSeri, String tandaTangan, Instant waktu) {
    }

    private final Map<String, Sertifikat> sertifikat = new ConcurrentHashMap<>();
    private final KeyPair kunci;
    private final PengaturanSimulator pengaturan;
    private final Clock jam;

    public SimulatorBsre(PengaturanSimulator pengaturan, Clock jam) throws GeneralSecurityException {
        this.pengaturan = pengaturan;
        this.jam = jam;
        KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
        gen.initialize(2048);
        this.kunci = gen.generateKeyPair();
        sertifikat.put(ID_SEGEL_AHU, new Sertifikat(ID_SEGEL_AHU, "BSRE-SIM-AHU-2026-0001",
                "Direktorat Jenderal Administrasi Hukum Umum (segel elektronik, simulasi)", "SEGEL",
                LocalDate.now(jam).plusYears(2), null, false));
    }

    public void daftarkanSertifikat(String id, String nomorSeri, String pemilik, LocalDate berlakuSampai, String passphrase) {
        sertifikat.put(id, new Sertifikat(id, nomorSeri, pemilik, "PERORANGAN", berlakuSampai,
                BCrypt.hashpw(passphrase, BCrypt.gensalt(6)), false));
    }

    public Optional<Sertifikat> sertifikat(String id) {
        return Optional.ofNullable(sertifikat.get(id));
    }

    public JawabanTte tandaTangani(String idSertifikat, String passphrase, String hashDokumen) {
        pengaturan.terapkan("BSRE");
        Sertifikat s = sertifikat.get(idSertifikat);
        if (s == null) {
            throw new MitraMenolak("404", "Sertifikat elektronik tidak terdaftar di BSrE.");
        }
        if (s.dicabut() || s.berlakuSampai().isBefore(LocalDate.now(jam))) {
            throw new MitraMenolak("403", "Sertifikat elektronik sudah tidak berlaku.");
        }
        if ("PERORANGAN".equals(s.jenis()) && (passphrase == null || !BCrypt.checkpw(passphrase, s.hashPassphrase()))) {
            throw new MitraMenolak("401", "Passphrase TTE salah.");
        }
        try {
            Signature sig = Signature.getInstance("SHA256withRSA");
            sig.initSign(kunci.getPrivate());
            sig.update(hashDokumen.getBytes(StandardCharsets.US_ASCII));
            String nilai = Base64.getEncoder().encodeToString(sig.sign());
            return new JawabanTte("TTE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(), s.nomorSeri(),
                    nilai, Instant.now(jam));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Gagal membubuhkan TTE simulasi", e);
        }
    }

    public boolean verifikasi(String hashDokumen, String tandaTanganBase64) {
        pengaturan.terapkan("BSRE");
        try {
            Signature sig = Signature.getInstance("SHA256withRSA");
            sig.initVerify(kunci.getPublic());
            sig.update(hashDokumen.getBytes(StandardCharsets.US_ASCII));
            return sig.verify(Base64.getDecoder().decode(tandaTanganBase64));
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            return false;
        }
    }
}
