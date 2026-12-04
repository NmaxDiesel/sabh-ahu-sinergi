package id.go.ahu.sabh.audit;

import java.util.Set;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import id.go.ahu.sabh.bersama.event.EventMasuk;
import id.go.ahu.sabh.bersama.event.JenisEvent;
import id.go.ahu.sabh.bersama.event.PelangganEvent;

/** Layanan Audit mendengarkan semua event dan menuliskannya ke JEJAK_AUDIT. */
@Component
@Order(1000)
public class PelangganAudit implements PelangganEvent {

    private final LayananAudit audit;

    public PelangganAudit(LayananAudit audit) {
        this.audit = audit;
    }

    @Override
    public String nama() {
        return "audit.pencatat-event";
    }

    @Override
    public Set<String> jenisEvent() {
        return Set.of();
    }

    @Override
    public boolean minat(String jenis) {
        return true;
    }

    @Override
    public void tangani(EventMasuk event) {
        String nomor = event.kunciAgregat() != null && event.kunciAgregat().startsWith("PMH-") ? event.kunciAgregat() : null;
        audit.catatOleh(event.idPenggunaPemicu(), event.alamatIp(), "event",
                JenisEvent.uraian(event.jenis()) + " [" + event.jenis() + " #" + event.idEvent() + ", " + event.kunciAgregat() + "]",
                nomor, event.payload().toString());
    }
}
