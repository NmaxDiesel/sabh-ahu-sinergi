package id.go.ahu.sabh.simulasi;

/** Sistem mitra tiruan menolak permintaan karena isinya (setara HTTP 4xx). Tidak perlu dicoba ulang. */
public class MitraMenolak extends RuntimeException {

    private final String kodeRespons;

    public MitraMenolak(String kodeRespons, String pesan) {
        super(pesan);
        this.kodeRespons = kodeRespons;
    }

    public String getKodeRespons() {
        return kodeRespons;
    }
}
