package id.go.ahu.sabh.bersama.event;

import java.math.BigDecimal;
import java.time.Instant;

import com.fasterxml.jackson.databind.JsonNode;

/** Event yang diantarkan relay kepada konsumen. */
public record EventMasuk(long idEvent, String jenis, String kunciAgregat, JsonNode payload, Instant dibuatPada,
        Long idPenggunaPemicu, String alamatIp) {

    public String teks(String kunci) {
        JsonNode n = payload.get(kunci);
        return n == null || n.isNull() ? null : n.asText();
    }

    public Long angka(String kunci) {
        JsonNode n = payload.get(kunci);
        return n == null || n.isNull() ? null : n.asLong();
    }

    public BigDecimal desimal(String kunci) {
        JsonNode n = payload.get(kunci);
        return n == null || n.isNull() ? null : new BigDecimal(n.asText());
    }

    public boolean benar(String kunci) {
        JsonNode n = payload.get(kunci);
        return n != null && n.asBoolean(false);
    }

    public JsonNode node(String kunci) {
        return payload.get(kunci);
    }
}
