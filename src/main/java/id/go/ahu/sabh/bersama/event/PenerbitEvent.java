package id.go.ahu.sabh.bersama.event;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Menulis event ke tabel OUTBOX_EVENT. Wajib dipanggil di dalam transaksi pemanggil (MANDATORY),
 * sehingga perubahan data dan event tersimpan bersama atau tidak sama sekali (pola transactional outbox).
 */
@Service
public class PenerbitEvent {

    private final OutboxEventRepository repositori;
    private final ObjectMapper json;
    private final Clock jam;

    public PenerbitEvent(OutboxEventRepository repositori, ObjectMapper json, Clock jam) {
        this.repositori = repositori;
        this.json = json;
        this.jam = jam;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public OutboxEvent terbitkan(String jenis, String kunciAgregat, Object payload) {
        OutboxEvent e = new OutboxEvent();
        e.setIdUnik(UUID.randomUUID().toString());
        e.setJenisEvent(jenis);
        e.setKunciAgregat(kunciAgregat);
        try {
            e.setPayload(json.writeValueAsString(payload));
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Payload event tidak dapat diubah ke JSON", ex);
        }
        e.setDibuatPada(Instant.now(jam));
        e.setStatus(OutboxEvent.BARU);
        e.setIdPenggunaPemicu(KonteksPengguna.idPengguna());
        e.setAlamatIp(KonteksPengguna.alamatIp());
        return repositori.save(e);
    }
}
