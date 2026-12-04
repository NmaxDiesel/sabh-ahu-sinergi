package id.go.ahu.sabh.bersama.event;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Relay outbox: pengganti Debezium + Kafka pada prototipe.
 *
 * <ul>
 *   <li>Membaca event berstatus BARU/COBA_ULANG sesuai urutan, lalu mengantarkannya ke setiap konsumen.</li>
 *   <li>Urutan event untuk satu berkas (kunci agregat) dijaga: event berikutnya menunggu sampai event
 *       sebelumnya berhasil, seperti partisi Kafka berdasarkan nomor permohonan.</li>
 *   <li>Konsumen yang gagal dicoba ulang dengan jeda bertambah (1, 2, 4, ... detik, maksimal 30 detik).
 *       Setelah batas percobaan, event dipindah ke DLQ dan dapat diproses ulang dari halaman admin.</li>
 *   <li>Setiap konsumen idempoten: pasangan (konsumen, event) dicatat di EVENT_DIPROSES dalam transaksi
 *       yang sama dengan pekerjaan konsumen.</li>
 * </ul>
 */
@Component
public class RelayOutbox {

    private static final Logger LOG = LoggerFactory.getLogger(RelayOutbox.class);
    private static final Duration JEDA_MAKS = Duration.ofSeconds(30);

    private final OutboxEventRepository repositori;
    private final List<PelangganEvent> pelanggan;
    private final TransactionTemplate transaksi;
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final Clock jam;
    private final int maksPercobaan;

    public RelayOutbox(OutboxEventRepository repositori, List<PelangganEvent> pelanggan,
            PlatformTransactionManager manajerTransaksi, JdbcTemplate jdbc, ObjectMapper json, Clock jam,
            @Value("${sabh.relay.maks-percobaan:10}") int maksPercobaan) {
        this.repositori = repositori;
        this.pelanggan = pelanggan;
        this.transaksi = new TransactionTemplate(manajerTransaksi);
        this.transaksi.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.jdbc = jdbc;
        this.json = json;
        this.jam = jam;
        this.maksPercobaan = maksPercobaan;
    }

    private volatile boolean ditahan;

    /** Menahan penjadwal otomatis (misalnya selama data contoh dimuat). Pemrosesan manual tetap berjalan. */
    public void tahan(boolean nilai) {
        ditahan = nilai;
    }

    public boolean isDitahan() {
        return ditahan;
    }

    /** Memproses event yang siap satu putaran. Mengembalikan jumlah event yang selesai. */
    public synchronized int prosesSekali() {
        List<OutboxEvent> antrean = transaksi.execute(s -> repositori.antrean(PageRequest.of(0, 200)));
        if (antrean == null || antrean.isEmpty()) {
            return 0;
        }
        Instant sekarang = Instant.now(jam);
        Set<String> tertahan = new HashSet<>();
        int selesai = 0;
        for (OutboxEvent e : antrean) {
            if (tertahan.contains(e.getKunciAgregat())) {
                continue;
            }
            if (e.getCobaLagiPada() != null && e.getCobaLagiPada().isAfter(sekarang)) {
                tertahan.add(e.getKunciAgregat());
                continue;
            }
            if (antarkan(e)) {
                selesai++;
            } else {
                tertahan.add(e.getKunciAgregat());
            }
        }
        return selesai;
    }

    /** Memproses berulang sampai tidak ada event yang siap. Dipakai pengujian dan pemuatan data contoh. */
    public synchronized int prosesSampaiTuntas() {
        int total = 0;
        for (int putaran = 0; putaran < 500; putaran++) {
            int n = prosesSekali();
            if (n == 0) {
                break;
            }
            total += n;
        }
        return total;
    }

    /** Memindahkan event DLQ kembali ke antrean (tombol "Proses ulang" di halaman admin). */
    public void prosesUlang(long idEvent) {
        transaksi.executeWithoutResult(s -> repositori.findById(idEvent).ifPresent(e -> {
            if (OutboxEvent.DLQ.equals(e.getStatus()) || OutboxEvent.COBA_ULANG.equals(e.getStatus())) {
                e.setStatus(OutboxEvent.COBA_ULANG);
                e.setJumlahPercobaan(0);
                e.setCobaLagiPada(null);
            }
        }));
    }

    private boolean antarkan(OutboxEvent e) {
        EventMasuk masuk = keEventMasuk(e);
        for (PelangganEvent p : pelanggan) {
            if (!p.minat(e.getJenisEvent())) {
                continue;
            }
            try {
                transaksi.executeWithoutResult(s -> {
                    int baru = jdbc.update("insert into event_diproses (pelanggan, id_event, diproses_pada) "
                            + "select ?, ?, ? where not exists (select 1 from event_diproses where pelanggan = ? and id_event = ?)",
                            p.nama(), e.getIdEvent(), java.sql.Timestamp.from(Instant.now(jam)), p.nama(), e.getIdEvent());
                    if (baru == 1) {
                        p.tangani(masuk);
                    }
                });
            } catch (RuntimeException galat) {
                catatGagal(e.getIdEvent(), p.nama(), galat);
                return false;
            }
        }
        transaksi.executeWithoutResult(s -> repositori.findById(e.getIdEvent()).ifPresent(x -> {
            x.setStatus(OutboxEvent.SELESAI);
            x.setDiprosesPada(Instant.now(jam));
            x.setCobaLagiPada(null);
        }));
        return true;
    }

    private void catatGagal(long idEvent, String namaPelanggan, RuntimeException galat) {
        String pesan = namaPelanggan + ": " + (galat.getMessage() == null ? galat.getClass().getSimpleName() : galat.getMessage());
        transaksi.executeWithoutResult(s -> repositori.findById(idEvent).ifPresent(x -> {
            int percobaan = x.getJumlahPercobaan() + 1;
            x.setJumlahPercobaan(percobaan);
            x.setGalatTerakhir(pesan.length() > 1000 ? pesan.substring(0, 1000) : pesan);
            if (percobaan >= maksPercobaan) {
                x.setStatus(OutboxEvent.DLQ);
                x.setCobaLagiPada(null);
                LOG.warn("Event {} ({}) dipindah ke DLQ setelah {} percobaan: {}", x.getIdEvent(), x.getJenisEvent(), percobaan, pesan);
            } else {
                long detik = Math.min(JEDA_MAKS.toSeconds(), 1L << Math.min(percobaan - 1, 5));
                x.setStatus(OutboxEvent.COBA_ULANG);
                x.setCobaLagiPada(Instant.now(jam).plusSeconds(detik));
                LOG.info("Event {} ({}) gagal, dicoba lagi dalam {} detik: {}", x.getIdEvent(), x.getJenisEvent(), detik, pesan);
            }
        }));
    }

    private EventMasuk keEventMasuk(OutboxEvent e) {
        try {
            JsonNode payload = json.readTree(e.getPayload());
            return new EventMasuk(e.getIdEvent(), e.getJenisEvent(), e.getKunciAgregat(), payload, e.getDibuatPada(),
                    e.getIdPenggunaPemicu(), e.getAlamatIp());
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Payload event " + e.getIdEvent() + " rusak", ex);
        }
    }
}
