package id.go.ahu.sabh.integrasi;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Circuit breaker per sistem mitra. Setelah sejumlah kegagalan beruntun, sirkuit terbuka dan panggilan
 * ditahan selama beberapa detik agar mitra yang terganggu tidak dibanjiri permintaan. Setelah itu satu
 * panggilan uji diizinkan (setengah terbuka); bila berhasil, sirkuit tertutup kembali.
 */
@Component
public class PemutusSirkuit {

    public enum Keadaan {
        TERTUTUP("Normal"),
        TERBUKA("Terbuka, panggilan ditahan"),
        SETENGAH_TERBUKA("Uji coba pemulihan");

        private final String label;

        Keadaan(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    /** Keadaan satu mitra. */
    public static class Status {
        private Keadaan keadaan = Keadaan.TERTUTUP;
        private int gagalBeruntun;
        private Instant dibukaPada;
        private Instant bermasalahSejak;
        private Instant panggilanTerakhir;
        private long latensiTerakhirMs;

        public Keadaan getKeadaan() {
            return keadaan;
        }

        public int getGagalBeruntun() {
            return gagalBeruntun;
        }

        public Instant getDibukaPada() {
            return dibukaPada;
        }

        public Instant getBermasalahSejak() {
            return bermasalahSejak;
        }

        public Instant getPanggilanTerakhir() {
            return panggilanTerakhir;
        }

        public long getLatensiTerakhirMs() {
            return latensiTerakhirMs;
        }
    }

    private static final long BATAS_LAMBAT_MS = 1000;

    private final Map<String, Status> status = new ConcurrentHashMap<>();
    private final int ambang;
    private final Duration lamaTerbuka;
    private final Clock jam;

    public PemutusSirkuit(@Value("${sabh.gateway.ambang-sirkuit:3}") int ambang,
            @Value("${sabh.gateway.sirkuit-terbuka-detik:20}") long detikTerbuka, Clock jam) {
        this.ambang = ambang;
        this.lamaTerbuka = Duration.ofSeconds(detikTerbuka);
        this.jam = jam;
    }

    public synchronized boolean izinkan(String kode) {
        Status s = status(kode);
        if (s.keadaan == Keadaan.TERBUKA) {
            if (Instant.now(jam).isAfter(s.dibukaPada.plus(lamaTerbuka))) {
                s.keadaan = Keadaan.SETENGAH_TERBUKA;
                return true;
            }
            return false;
        }
        return true;
    }

    public synchronized void sukses(String kode, long latensiMs) {
        Status s = status(kode);
        s.keadaan = Keadaan.TERTUTUP;
        s.gagalBeruntun = 0;
        s.dibukaPada = null;
        s.panggilanTerakhir = Instant.now(jam);
        s.latensiTerakhirMs = latensiMs;
        if (latensiMs >= BATAS_LAMBAT_MS) {
            if (s.bermasalahSejak == null) {
                s.bermasalahSejak = s.panggilanTerakhir;
            }
        } else {
            s.bermasalahSejak = null;
        }
    }

    public synchronized void gagal(String kode) {
        Status s = status(kode);
        Instant sekarang = Instant.now(jam);
        s.gagalBeruntun++;
        s.panggilanTerakhir = sekarang;
        if (s.bermasalahSejak == null) {
            s.bermasalahSejak = sekarang;
        }
        if (s.keadaan == Keadaan.SETENGAH_TERBUKA || s.gagalBeruntun >= ambang) {
            s.keadaan = Keadaan.TERBUKA;
            s.dibukaPada = sekarang;
        }
    }

    public synchronized void reset(String kode) {
        status.put(kode, new Status());
    }

    public Status status(String kode) {
        return status.computeIfAbsent(kode, k -> new Status());
    }

    /** Mitra dianggap bermasalah bila sirkuit tidak tertutup atau respons terakhir lambat. */
    public boolean bermasalah(String kode) {
        Status s = status(kode);
        return s.keadaan != Keadaan.TERTUTUP || s.bermasalahSejak != null;
    }
}
