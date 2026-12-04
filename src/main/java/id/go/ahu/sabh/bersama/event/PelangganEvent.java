package id.go.ahu.sabh.bersama.event;

import java.util.Set;

/**
 * Konsumen event. Di arsitektur target, setiap implementasi adalah consumer Kafka milik satu layanan.
 * Relay menjamin satu event diproses paling banyak sekali oleh setiap konsumen (tabel EVENT_DIPROSES).
 */
public interface PelangganEvent {

    /** Nama unik konsumen, misalnya "pnbp.penerbit-tagihan". */
    String nama();

    /** Jenis event yang didengarkan. */
    Set<String> jenisEvent();

    default boolean minat(String jenis) {
        return jenisEvent().contains(jenis);
    }

    void tangani(EventMasuk event);
}
