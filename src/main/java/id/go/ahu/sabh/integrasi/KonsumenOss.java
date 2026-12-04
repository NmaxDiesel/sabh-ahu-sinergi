package id.go.ahu.sabh.integrasi;

import java.util.Set;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.node.ObjectNode;

import id.go.ahu.sabh.bersama.event.EventMasuk;
import id.go.ahu.sabh.bersama.event.JenisEvent;
import id.go.ahu.sabh.bersama.event.PelangganEvent;
import id.go.ahu.sabh.bersama.event.PenerbitEvent;

/** Langkah 25 sampai 27 pada alur utama P12: mengirim data legalitas ke OSS dan menerima NIB (RULE-05). */
@Component
@Order(13)
public class KonsumenOss implements PelangganEvent {

    private final GatewayIntegrasi gateway;
    private final PenerbitEvent penerbit;

    public KonsumenOss(GatewayIntegrasi gateway, PenerbitEvent penerbit) {
        this.gateway = gateway;
        this.penerbit = penerbit;
    }

    @Override
    public String nama() {
        return "integrasi.oss-nib";
    }

    @Override
    public Set<String> jenisEvent() {
        return Set.of(JenisEvent.KIRIM_DATA_LEGALITAS);
    }

    @Override
    public void tangani(EventMasuk e) {
        String nib = gateway.terbitkanNib(e.teks("nomorSk"), e.teks("namaPerseroan"), e.teks("nomorPermohonan"));
        ObjectNode payload = e.payload().deepCopy();
        payload.put("nib", nib);
        penerbit.terbitkan(JenisEvent.NIB_DITERIMA, e.kunciAgregat(), payload);
    }
}
