package id.go.ahu.sabh.pengajuan;

/**
 * Status berkas yang dikelola orkestrator di Layanan Pengajuan:
 * DRAF, DIAJUKAN (validasi diantrekan), MENUNGGU_PEMBAYARAN, DALAM_VERIFIKASI, lalu DISETUJUI dan DISAHKAN.
 * Berkas dapat DIKEMBALIKAN untuk diperbaiki atau DITOLAK.
 */
public enum StatusPermohonan {
    DRAF("Draf", "netral", "circle-dashed"),
    DIAJUKAN("Validasi diantrekan", "kuning", "hourglass"),
    MENUNGGU_PEMBAYARAN("Menunggu bayar", "kuning", "credit-card"),
    DALAM_VERIFIKASI("Dalam verifikasi", "biru", "hourglass"),
    DIKEMBALIKAN("Dikembalikan", "kuning", "triangle-alert"),
    DITOLAK("Ditolak", "merah", "circle-x"),
    DISETUJUI("Disetujui, SK diproses", "biru", "loader"),
    DISAHKAN("SK terbit", "hijau", "circle-check"),
    DIBATALKAN("Dibatalkan", "netral", "x");

    private final String label;
    private final String warna;
    private final String ikon;

    StatusPermohonan(String label, String warna, String ikon) {
        this.label = label;
        this.warna = warna;
        this.ikon = ikon;
    }

    public String getLabel() {
        return label;
    }

    public String getWarna() {
        return warna;
    }

    public String getIkon() {
        return ikon;
    }

    /** Status yang berubah sendiri tanpa tindakan pengguna; halaman status memantau perubahannya. */
    public boolean berubahOtomatis() {
        return this == DIAJUKAN || this == MENUNGGU_PEMBAYARAN || this == DALAM_VERIFIKASI || this == DISETUJUI;
    }

    public boolean selesai() {
        return this == DISAHKAN || this == DITOLAK || this == DIBATALKAN;
    }
}
