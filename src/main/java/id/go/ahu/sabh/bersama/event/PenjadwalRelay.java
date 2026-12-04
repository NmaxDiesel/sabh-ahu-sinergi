package id.go.ahu.sabh.bersama.event;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Menjalankan relay outbox secara berkala (aktif bila sabh.relay.aktif=true). */
@Component
@ConditionalOnProperty(name = "sabh.relay.aktif", havingValue = "true", matchIfMissing = true)
public class PenjadwalRelay {

    private final RelayOutbox relay;

    public PenjadwalRelay(RelayOutbox relay) {
        this.relay = relay;
    }

    @Scheduled(initialDelayString = "${sabh.relay.jeda-ms:400}", fixedDelayString = "${sabh.relay.jeda-ms:400}")
    public void jalankan() {
        if (relay.isDitahan()) {
            return;
        }
        for (int i = 0; i < 20; i++) {
            if (relay.prosesSekali() == 0) {
                return;
            }
        }
    }
}
