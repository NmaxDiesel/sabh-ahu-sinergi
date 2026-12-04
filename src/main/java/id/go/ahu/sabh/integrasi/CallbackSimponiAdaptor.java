package id.go.ahu.sabh.integrasi;

import java.time.Instant;

import org.springframework.stereotype.Component;

import id.go.ahu.sabh.simulasi.PenerimaCallbackSimponi;

/** Menghubungkan callback dari simulator SIMPONI ke Gateway Integrasi K/L (setara POST ke API callback). */
@Component
public class CallbackSimponiAdaptor implements PenerimaCallbackSimponi {

    private final GatewayIntegrasi gateway;

    public CallbackSimponiAdaptor(GatewayIntegrasi gateway) {
        this.gateway = gateway;
    }

    @Override
    public void terima(String kodeBilling, String ntpn, Instant waktuBayar, String kunciIdempotensi) {
        gateway.terimaCallbackSimponi(kodeBilling, ntpn, waktuBayar, kunciIdempotensi);
    }
}
