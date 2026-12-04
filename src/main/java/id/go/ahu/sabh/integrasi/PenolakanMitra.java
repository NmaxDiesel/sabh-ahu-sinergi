package id.go.ahu.sabh.integrasi;

/** Sistem mitra menjawab tetapi menolak permintaan (misalnya passphrase TTE salah). Tidak dicoba ulang. */
public class PenolakanMitra extends RuntimeException {

    private final String kodeSistem;
    private final String kodeRespons;

    public PenolakanMitra(String kodeSistem, String kodeRespons, String pesan) {
        super(pesan);
        this.kodeSistem = kodeSistem;
        this.kodeRespons = kodeRespons;
    }

    public String getKodeSistem() {
        return kodeSistem;
    }

    public String getKodeRespons() {
        return kodeRespons;
    }
}
