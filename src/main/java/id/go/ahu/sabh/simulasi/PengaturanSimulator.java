package id.go.ahu.sabh.simulasi;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Pengaturan simulator sistem mitra. Simulator hanya ada di prototipe; di sistem sebenarnya
 * Gateway Integrasi K/L terhubung ke Dukcapil, DJP, SIMPONI, BSrE, dan OSS lewat jaringan antarinstansi.
 */
@Component
public class PengaturanSimulator {

    public static final String[] MITRA = {"DUKCAPIL", "DJP", "SIMPONI", "BSRE", "OSS"};

    private final Map<String, ModeMitra> mode = new ConcurrentHashMap<>();
    private final long latensiNormalMs;
    private final long latensiLambatMs;
    private volatile boolean tanpaLatensi;

    public PengaturanSimulator(@Value("${sabh.simulator.latensi-normal-ms:250}") long latensiNormalMs,
            @Value("${sabh.simulator.latensi-lambat-ms:1800}") long latensiLambatMs) {
        this.latensiNormalMs = latensiNormalMs;
        this.latensiLambatMs = latensiLambatMs;
        for (String m : MITRA) {
            mode.put(m, ModeMitra.NORMAL);
        }
    }

    public ModeMitra mode(String kodeSistem) {
        return mode.getOrDefault(kodeSistem, ModeMitra.NORMAL);
    }

    public void atur(String kodeSistem, ModeMitra modeBaru) {
        if (!mode.containsKey(kodeSistem)) {
            throw new IllegalArgumentException("Sistem mitra tidak dikenal: " + kodeSistem);
        }
        mode.put(kodeSistem, modeBaru);
    }

    public void normalkanSemua() {
        for (String m : MITRA) {
            mode.put(m, ModeMitra.NORMAL);
        }
    }

    public Map<String, ModeMitra> semua() {
        Map<String, ModeMitra> hasil = new LinkedHashMap<>();
        for (String m : MITRA) {
            hasil.put(m, mode(m));
        }
        return hasil;
    }

    /** Mematikan latensi tiruan sementara (dipakai saat memuat data contoh agar aplikasi cepat siap). */
    public void aturTanpaLatensi(boolean nilai) {
        tanpaLatensi = nilai;
    }

    /** Dipanggil di awal setiap layanan simulator untuk meniru latensi atau gangguan jaringan. */
    void terapkan(String kodeSistem) {
        if (tanpaLatensi && mode(kodeSistem) != ModeMitra.GANGGUAN) {
            return;
        }
        switch (mode(kodeSistem)) {
            case NORMAL -> tidur(latensiNormalMs <= 0 ? 0 : ThreadLocalRandom.current().nextLong(latensiNormalMs / 2, latensiNormalMs + 1));
            case LAMBAT -> tidur(latensiLambatMs);
            case GANGGUAN -> {
                tidur(Math.min(latensiNormalMs, 150));
                throw new MitraTidakTersedia("HTTP 503 Service Unavailable dari " + kodeSistem + " (simulasi gangguan)");
            }
            default -> {
            }
        }
    }

    private static void tidur(long ms) {
        if (ms <= 0) {
            return;
        }
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
