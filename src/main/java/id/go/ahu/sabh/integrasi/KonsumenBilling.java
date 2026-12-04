package id.go.ahu.sabh.integrasi;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import id.go.ahu.sabh.bersama.event.EventMasuk;
import id.go.ahu.sabh.bersama.event.JenisEvent;
import id.go.ahu.sabh.bersama.event.PelangganEvent;
import id.go.ahu.sabh.bersama.event.PenerbitEvent;

/** Langkah 10 sampai 12 pada alur utama P12: meminta kode billing ke SIMPONI lalu mengirim BillingDibuat. */
@Component
@Order(11)
public class KonsumenBilling implements PelangganEvent {

    private final GatewayIntegrasi gateway;
    private final PenerbitEvent penerbit;

    public KonsumenBilling(GatewayIntegrasi gateway, PenerbitEvent penerbit) {
        this.gateway = gateway;
        this.penerbit = penerbit;
    }

    @Override
    public String nama() {
        return "integrasi.simponi-billing";
    }

    @Override
    public Set<String> jenisEvent() {
        return Set.of(JenisEvent.BUAT_BILLING);
    }

    @Override
    public void tangani(EventMasuk e) {
        GatewayIntegrasi.HasilBilling b = gateway.buatBilling(e.teks("kodeTarif"), e.desimal("nominal"),
                e.teks("wajibBayar"), e.teks("nomor"));
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("objek", e.teks("objek"));
        payload.put("nomor", e.teks("nomor"));
        payload.put("kodeBilling", b.kodeBilling());
        payload.put("kodeTarif", e.teks("kodeTarif"));
        payload.put("nominal", b.nominal());
        payload.put("terbit", b.terbit().toString());
        payload.put("kedaluwarsa", b.kedaluwarsa().toString());
        payload.put("idPemohon", e.angka("idPemohon"));
        penerbit.terbitkan(JenisEvent.BILLING_DIBUAT, e.kunciAgregat(), payload);
    }
}
