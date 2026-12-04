package id.go.ahu.sabh.bersama.util;

/** Data yang diminta tidak ada atau bukan milik pengguna; ditampilkan sebagai halaman 404. */
public class DataTidakDitemukan extends RuntimeException {

    public DataTidakDitemukan(String pesan) {
        super(pesan);
    }
}
