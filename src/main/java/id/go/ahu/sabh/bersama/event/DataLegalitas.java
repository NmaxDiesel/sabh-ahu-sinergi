package id.go.ahu.sabh.bersama.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Skema baku data legalitas perseroan yang dibawa event (PermohonanDisetujui, PerseroanDisahkan).
 * Dengan skema ini Layanan Dokumen dan Layanan Pencarian tidak perlu membaca tabel milik Layanan Pengajuan.
 */
public record DataLegalitas(
        String nomorPermohonan, String jenisLayanan, String idPerseroan, String namaPerseroan, String singkatan,
        String jenisPerseroan, String jalan, String kelurahan, String kecamatan, String kabKota, String provinsi,
        String kodePos, BigDecimal modalDasar, BigDecimal modalDisetor, BigDecimal nilaiNominalSaham,
        String namaNotaris, String kedudukanNotaris, String nomorAkta, LocalDate tanggalAkta,
        List<Pengurus> pengurus, List<Saham> pemegangSaham, List<PemilikManfaat> pemilikManfaat, List<Kegiatan> kbli,
        Long idPemohon, String namaPemohon, Instant tanggalDiajukan) {

    public record Pengurus(String nik, String nama, String jabatan, String organ) {
    }

    public record Saham(String nik, String nama, long lembar, BigDecimal nilai, BigDecimal persen) {
    }

    public record PemilikManfaat(String nik, String nama, List<String> kriteria) {
    }

    public record Kegiatan(String kode, String judul) {
    }

    public boolean perorangan() {
        return "PERORANGAN".equals(jenisPerseroan);
    }

    public String alamatLengkap() {
        StringBuilder sb = new StringBuilder();
        for (String b : new String[] {jalan, kelurahan == null ? null : "Kel. " + kelurahan,
            kecamatan == null ? null : "Kec. " + kecamatan, kabKota, provinsi, kodePos}) {
            if (b != null && !b.isBlank()) {
                if (sb.length() > 0) {
                    sb.append(", ");
                }
                sb.append(b);
            }
        }
        return sb.toString();
    }

    public long jumlahLembar() {
        return pemegangSaham == null ? 0 : pemegangSaham.stream().mapToLong(Saham::lembar).sum();
    }
}
