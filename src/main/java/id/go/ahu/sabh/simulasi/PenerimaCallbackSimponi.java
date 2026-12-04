package id.go.ahu.sabh.simulasi;

import java.time.Instant;

/**
 * Titik masuk callback pelunasan dari SIMPONI/MPN G3. Diimplementasikan oleh Gateway Integrasi K/L,
 * sehingga simulator tidak bergantung pada kelas SABH (arah ketergantungan tetap SABH ke mitra).
 */
public interface PenerimaCallbackSimponi {

    void terima(String kodeBilling, String ntpn, Instant waktuBayar, String kunciIdempotensi);
}
