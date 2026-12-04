package id.go.ahu.sabh.integrasi.web;

import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import id.go.ahu.sabh.integrasi.GatewayIntegrasi;
import id.go.ahu.sabh.integrasi.KunciMitra;

/**
 * API callback pelunasan untuk SIMPONI/MPN G3. Di arsitektur target endpoint ini dilindungi mTLS di Kong;
 * di prototipe dilindungi kunci bersama pada header X-Kunci-Mitra.
 */
@RestController
@RequestMapping("/api/integrasi/simponi")
public class CallbackSimponiController {

    public record PermintaanCallback(String kodeBilling, String ntpn, String waktuBayar, String kunciIdempotensi) {
    }

    private final GatewayIntegrasi gateway;
    private final KunciMitra kunci;
    private final Clock jam;

    public CallbackSimponiController(GatewayIntegrasi gateway, KunciMitra kunci, Clock jam) {
        this.jam = jam;
        this.gateway = gateway;
        this.kunci = kunci;
    }

    @PostMapping("/callback")
    public ResponseEntity<Map<String, String>> callback(@RequestHeader(value = "X-Kunci-Mitra", required = false) String header,
            @RequestBody PermintaanCallback isi) {
        if (!kunci.cocok(header)) {
            return ResponseEntity.status(401).body(Map.of("status", "DITOLAK", "pesan", "Kunci mitra tidak valid"));
        }
        if (isi.kodeBilling() == null || !isi.kodeBilling().matches("\\d{15}") || isi.ntpn() == null
                || !isi.ntpn().matches("[0-9A-F]{16}") || isi.kunciIdempotensi() == null || isi.kunciIdempotensi().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("status", "DITOLAK",
                    "pesan", "Format kodeBilling (15 digit), ntpn (16 heksadesimal), atau kunciIdempotensi tidak valid"));
        }
        Instant waktu;
        try {
            waktu = isi.waktuBayar() == null ? Instant.now(jam) : Instant.parse(isi.waktuBayar());
        } catch (DateTimeParseException e) {
            return ResponseEntity.badRequest().body(Map.of("status", "DITOLAK", "pesan", "waktuBayar harus ISO-8601"));
        }
        boolean baru = gateway.terimaCallbackSimponi(isi.kodeBilling(), isi.ntpn(), waktu, isi.kunciIdempotensi());
        return ResponseEntity.ok(Map.of("status", baru ? "DITERIMA" : "DUPLIKAT"));
    }
}
