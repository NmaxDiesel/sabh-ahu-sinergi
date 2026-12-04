package id.go.ahu.sabh.simulasi;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Tiruan SIMPONI (penerbit kode billing 15 digit) dan MPN G3 (penerima setoran).
 * Setelah pembayaran di "bank", simulator mengirim callback pelunasan ke SABH. Callback yang gagal dikirim
 * dicoba lagi setiap 5 detik, seperti perilaku SIMPONI yang mengirim ulang notifikasi.
 */
@Component
public class SimulatorSimponi {

    private static final Logger LOG = LoggerFactory.getLogger(SimulatorSimponi.class);
    private static final DateTimeFormatter YYYYMMDD = DateTimeFormatter.ofPattern("yyyyMMdd");
    public static final Duration MASA_BERLAKU = Duration.ofDays(7);

    public record Billing(String kodeBilling, String kodeTarif, BigDecimal nominal, String wajibBayar,
            String referensi, Instant terbit, Instant kedaluwarsa, boolean lunas, String ntpn, Instant waktuBayar) {

        Billing lunasi(String ntpnBaru, Instant waktu) {
            return new Billing(kodeBilling, kodeTarif, nominal, wajibBayar, referensi, terbit, kedaluwarsa, true, ntpnBaru, waktu);
        }
    }

    private final Map<String, Billing> buku = new ConcurrentHashMap<>();
    private final Map<String, AtomicInteger> urutHarian = new ConcurrentHashMap<>();
    private final List<String> callbackTertunda = new CopyOnWriteArrayList<>();
    private final PengaturanSimulator pengaturan;
    private final ObjectProvider<PenerimaCallbackSimponi> penerima;
    private final Clock jam;

    public SimulatorSimponi(PengaturanSimulator pengaturan, ObjectProvider<PenerimaCallbackSimponi> penerima, Clock jam) {
        this.pengaturan = pengaturan;
        this.penerima = penerima;
        this.jam = jam;
    }

    public Billing buatBilling(String kodeTarif, BigDecimal nominal, String wajibBayar, String referensi) {
        pengaturan.terapkan("SIMPONI");
        Instant sekarang = Instant.now(jam);
        String tanggal = LocalDate.now(jam).format(YYYYMMDD);
        int urut = urutHarian.computeIfAbsent(tanggal, t -> new AtomicInteger(100)).incrementAndGet();
        String kode = "8" + tanggal + String.format("%06d", urut);
        Billing b = new Billing(kode, kodeTarif, nominal, wajibBayar, referensi, sekarang, sekarang.plus(MASA_BERLAKU),
                false, null, null);
        buku.put(kode, b);
        return b;
    }

    public Optional<Billing> cari(String kodeBilling) {
        return Optional.ofNullable(kodeBilling == null ? null : buku.get(kodeBilling.replaceAll("\\s", "")));
    }

    /** Pembayaran di teller, ATM, atau m-banking lewat MPN G3 (dipanggil halaman simulasi bank). */
    public Billing bayar(String kodeBilling) {
        String kode = kodeBilling == null ? "" : kodeBilling.replaceAll("\\s", "");
        Billing b = buku.get(kode);
        if (b == null) {
            throw new MitraMenolak("404", "Kode billing tidak dikenal oleh SIMPONI.");
        }
        if (b.lunas()) {
            throw new MitraMenolak("409", "Kode billing ini sudah dibayar dengan NTPN " + b.ntpn() + ".");
        }
        if (Instant.now(jam).isAfter(b.kedaluwarsa())) {
            throw new MitraMenolak("410", "Kode billing sudah kedaluwarsa. Minta kode billing baru.");
        }
        String ntpn = HexFormat.of().formatHex(acak(8)).toUpperCase();
        Billing lunas = b.lunasi(ntpn, Instant.now(jam));
        buku.put(kode, lunas);
        kirimCallback(lunas);
        return lunas;
    }

    /** Mengirim ulang callback yang sama (untuk menguji idempotensi di Gateway Integrasi K/L). */
    public void kirimUlangCallback(String kodeBilling) {
        Billing b = cari(kodeBilling).orElseThrow(() -> new MitraMenolak("404", "Kode billing tidak dikenal."));
        if (!b.lunas()) {
            throw new MitraMenolak("409", "Billing belum dibayar, belum ada callback yang dapat dikirim ulang.");
        }
        kirimCallback(b);
    }

    /** Mendaftarkan billing lama untuk data contoh (tanpa latensi dan tanpa callback). */
    public void daftarkanHistoris(Billing b) {
        buku.put(b.kodeBilling(), b);
    }

    public List<Billing> semuaBilling() {
        List<Billing> daftar = new ArrayList<>(buku.values());
        daftar.sort((a, b) -> b.terbit().compareTo(a.terbit()));
        return Collections.unmodifiableList(daftar);
    }

    public int jumlahCallbackTertunda() {
        return callbackTertunda.size();
    }

    @Scheduled(fixedDelay = 5000, initialDelay = 5000)
    public void kirimUlangTertunda() {
        for (String kode : List.copyOf(callbackTertunda)) {
            Billing b = buku.get(kode);
            if (b == null) {
                callbackTertunda.remove(kode);
                continue;
            }
            try {
                kirim(b);
                callbackTertunda.remove(kode);
            } catch (RuntimeException e) {
                LOG.info("Callback SIMPONI {} masih gagal: {}", kode, e.getMessage());
            }
        }
    }

    private void kirimCallback(Billing b) {
        try {
            kirim(b);
        } catch (RuntimeException e) {
            LOG.warn("Callback SIMPONI {} gagal dikirim, dijadwalkan ulang: {}", b.kodeBilling(), e.getMessage());
            if (!callbackTertunda.contains(b.kodeBilling())) {
                callbackTertunda.add(b.kodeBilling());
            }
        }
    }

    private void kirim(Billing b) {
        PenerimaCallbackSimponi p = penerima.getIfAvailable();
        if (p == null) {
            throw new IllegalStateException("Penerima callback belum siap");
        }
        p.terima(b.kodeBilling(), b.ntpn(), b.waktuBayar(), "MPNG3-" + b.kodeBilling() + "-" + b.ntpn());
    }

    private static byte[] acak(int n) {
        byte[] b = new byte[n];
        ThreadLocalRandom.current().nextBytes(b);
        return b;
    }
}
