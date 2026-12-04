package id.go.ahu.sabh.integrasi;

/**
 * Sistem mitra tidak dapat dihubungi, terlalu lambat, atau sirkuitnya sedang terbuka.
 * Bersifat sementara: event yang memicunya dicoba ulang otomatis oleh relay.
 */
public class GangguanMitra extends RuntimeException {

    private final String kodeSistem;

    public GangguanMitra(String kodeSistem, String pesan) {
        super(pesan);
        this.kodeSistem = kodeSistem;
    }

    public String getKodeSistem() {
        return kodeSistem;
    }
}
