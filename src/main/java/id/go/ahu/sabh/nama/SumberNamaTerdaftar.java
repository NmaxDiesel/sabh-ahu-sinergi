package id.go.ahu.sabh.nama;

import java.util.List;

/**
 * Port baca nama perseroan yang sudah dipakai (aktif atau sedang diproses). Diimplementasikan oleh
 * Layanan Pengajuan, pemilik tabel PERSEROAN, agar Layanan Nama tidak bergantung langsung padanya.
 */
public interface SumberNamaTerdaftar {

    record NamaTerdaftar(String nama, String keterangan) {
    }

    List<NamaTerdaftar> namaTerpakai();
}
