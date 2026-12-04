package id.go.ahu.sabh.pnbp;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Kode billing yang lewat masa berlaku (7 hari) otomatis ditandai kedaluwarsa. */
@Component
@ConditionalOnProperty(name = "sabh.penjadwal.aktif", havingValue = "true", matchIfMissing = true)
public class PenjadwalPnbp {

    private static final Logger LOG = LoggerFactory.getLogger(PenjadwalPnbp.class);
    private final LayananPnbp layananPnbp;

    public PenjadwalPnbp(LayananPnbp layananPnbp) {
        this.layananPnbp = layananPnbp;
    }

    @Scheduled(initialDelay = 60_000, fixedDelay = 60_000)
    public void jalankan() {
        int n = layananPnbp.kedaluwarsakanBilling();
        if (n > 0) {
            LOG.info("{} kode billing menjadi kedaluwarsa", n);
        }
    }
}
