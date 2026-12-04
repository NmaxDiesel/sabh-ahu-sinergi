package id.go.ahu.sabh.integrasi;

import java.util.Set;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.node.ObjectNode;

import id.go.ahu.sabh.bersama.event.EventMasuk;
import id.go.ahu.sabh.bersama.event.JenisEvent;
import id.go.ahu.sabh.bersama.event.PelangganEvent;
import id.go.ahu.sabh.bersama.event.PenerbitEvent;

/** Langkah 20 sampai 22 pada alur utama P12: meminta segel TTE BSrE atas hash SK. */
@Component
@Order(12)
public class KonsumenTte implements PelangganEvent {

    private final GatewayIntegrasi gateway;
    private final PenerbitEvent penerbit;

    public KonsumenTte(GatewayIntegrasi gateway, PenerbitEvent penerbit) {
        this.gateway = gateway;
        this.penerbit = penerbit;
    }

    @Override
    public String nama() {
        return "integrasi.bsre-tte";
    }

    @Override
    public Set<String> jenisEvent() {
        return Set.of(JenisEvent.MINTA_TTE);
    }

    @Override
    public void tangani(EventMasuk e) {
        GatewayIntegrasi.HasilTte tte = gateway.segelSk(e.teks("hash"), e.teks("nomorPermohonan"));
        ObjectNode payload = e.payload().deepCopy();
        payload.put("idTte", tte.idTte());
        payload.put("nomorSeri", tte.nomorSeri());
        payload.put("tandaTangan", tte.tandaTangan());
        payload.put("waktuTte", tte.waktu().toString());
        penerbit.terbitkan(JenisEvent.TTE_SELESAI, e.kunciAgregat(), payload);
    }
}
