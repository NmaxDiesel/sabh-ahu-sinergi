package id.go.ahu.sabh.simulasi;

/** Sistem mitra tiruan sedang tidak dapat dihubungi (setara HTTP 503). Bersifat sementara. */
public class MitraTidakTersedia extends RuntimeException {

    public MitraTidakTersedia(String pesan) {
        super(pesan);
    }
}
