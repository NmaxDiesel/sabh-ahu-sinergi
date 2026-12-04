package id.go.ahu.sabh.bersama.event;

import java.util.Map;

/**
 * Nama event mengikuti alur utama pada Gambar 5 Laporan P12. Di arsitektur target, setiap nama ini
 * adalah topik atau tipe pesan di Apache Kafka; di prototipe, event disimpan di tabel OUTBOX_EVENT.
 */
public final class JenisEvent {

    public static final String PEMESANAN_NAMA_DIBUAT = "PemesananNamaDibuat";
    public static final String PEMESANAN_NAMA_BERUBAH = "PemesananNamaBerubah";
    public static final String PEMADANAN_DIMINTA = "PemadananDiminta";
    public static final String ORANG_DIPADANKAN = "OrangDipadankan";
    public static final String PERMOHONAN_DIAJUKAN = "PermohonanDiajukan";
    public static final String IDENTITAS_DIPADANKAN = "IdentitasDipadankan";
    public static final String IDENTITAS_TIDAK_PADAN = "IdentitasTidakPadan";
    public static final String TAGIHAN_DIMINTA = "TagihanDiminta";
    public static final String BUAT_BILLING = "BuatBilling";
    public static final String BILLING_DIBUAT = "BillingDibuat";
    public static final String TAGIHAN_DITERBITKAN = "TagihanDiterbitkan";
    public static final String TAGIHAN_KEDALUWARSA = "TagihanKedaluwarsa";
    public static final String PEMBAYARAN_DITERIMA = "PembayaranDiterima";
    public static final String PEMBAYARAN_LUNAS = "PembayaranLunas";
    /** Tambahan prototipe: orkestrator menyerahkan berkas ke Layanan Verifikasi. */
    public static final String VERIFIKASI_DIMINTA = "VerifikasiDiminta";
    public static final String PERMOHONAN_DISETUJUI = "PermohonanDisetujui";
    public static final String PERMOHONAN_DIKEMBALIKAN = "PermohonanDikembalikan";
    public static final String PERMOHONAN_DITOLAK = "PermohonanDitolak";
    public static final String MINTA_TTE = "MintaTTE";
    public static final String TTE_SELESAI = "TteSelesai";
    public static final String SK_DITERBITKAN = "SkDiterbitkan";
    public static final String KIRIM_DATA_LEGALITAS = "KirimDataLegalitas";
    public static final String NIB_DITERIMA = "NibDiterima";
    public static final String PERSEROAN_DISAHKAN = "PerseroanDisahkan";

    /** Uraian singkat untuk jejak audit dan halaman pemantauan event. */
    public static final Map<String, String> URAIAN = Map.ofEntries(
            Map.entry(PEMESANAN_NAMA_DIBUAT, "Nama perseroan dipesan"),
            Map.entry(PEMESANAN_NAMA_BERUBAH, "Status pemesanan nama berubah"),
            Map.entry(PEMADANAN_DIMINTA, "Pemadanan NIK diminta"),
            Map.entry(ORANG_DIPADANKAN, "Hasil pemadanan NIK diterima"),
            Map.entry(PERMOHONAN_DIAJUKAN, "Permohonan diajukan, validasi identitas diantrekan"),
            Map.entry(IDENTITAS_DIPADANKAN, "Identitas pendiri dan pengurus padan"),
            Map.entry(IDENTITAS_TIDAK_PADAN, "Identitas tidak padan, permohonan dihentikan sistem"),
            Map.entry(TAGIHAN_DIMINTA, "Tagihan PNBP diminta"),
            Map.entry(BUAT_BILLING, "Permintaan kode billing ke SIMPONI"),
            Map.entry(BILLING_DIBUAT, "Kode billing diterima dari SIMPONI"),
            Map.entry(TAGIHAN_DITERBITKAN, "Kode billing diterbitkan"),
            Map.entry(TAGIHAN_KEDALUWARSA, "Kode billing kedaluwarsa"),
            Map.entry(PEMBAYARAN_DITERIMA, "Callback pelunasan dari MPN G3 diterima"),
            Map.entry(PEMBAYARAN_LUNAS, "Pembayaran PNBP lunas"),
            Map.entry(VERIFIKASI_DIMINTA, "Berkas masuk tahap verifikasi"),
            Map.entry(PERMOHONAN_DISETUJUI, "Permohonan disetujui"),
            Map.entry(PERMOHONAN_DIKEMBALIKAN, "Permohonan dikembalikan untuk diperbaiki"),
            Map.entry(PERMOHONAN_DITOLAK, "Permohonan ditolak"),
            Map.entry(MINTA_TTE, "Permintaan TTE ke BSrE"),
            Map.entry(TTE_SELESAI, "TTE BSrE selesai"),
            Map.entry(SK_DITERBITKAN, "SK diterbitkan"),
            Map.entry(KIRIM_DATA_LEGALITAS, "Data legalitas dikirim ke OSS"),
            Map.entry(NIB_DITERIMA, "NIB diterima dari OSS"),
            Map.entry(PERSEROAN_DISAHKAN, "Perseroan disahkan dan diumumkan ke layanan lain"));

    private JenisEvent() {
    }

    public static String uraian(String jenis) {
        return URAIAN.getOrDefault(jenis, jenis);
    }
}
