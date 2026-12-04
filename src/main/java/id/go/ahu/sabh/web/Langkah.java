package id.go.ahu.sabh.web;

/** Satu langkah pada indikator proses (stepper). Kelas: selesai, aktif, menunggu, atau kosong (belum). */
public record Langkah(String judul, String keterangan, String kelas, String url) {
}
