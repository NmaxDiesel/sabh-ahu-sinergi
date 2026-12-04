package id.go.ahu.sabh.nama;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Pemesanan nama yang lewat 60 hari tanpa dipakai otomatis menjadi kedaluwarsa (BR-08). */
@Component
@ConditionalOnProperty(name = "sabh.penjadwal.aktif", havingValue = "true", matchIfMissing = true)
public class PenjadwalNama {

    private static final Logger LOG = LoggerFactory.getLogger(PenjadwalNama.class);
    private final LayananNama layananNama;

    public PenjadwalNama(LayananNama layananNama) {
        this.layananNama = layananNama;
    }

    @Scheduled(initialDelay = 60_000, fixedDelay = 60_000)
    public void jalankan() {
        int n = layananNama.kedaluwarsakan();
        if (n > 0) {
            LOG.info("{} pemesanan nama menjadi kedaluwarsa", n);
        }
    }
}
