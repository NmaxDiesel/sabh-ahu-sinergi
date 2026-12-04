package id.go.ahu.sabh.dokumen;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Component;

import id.go.ahu.sabh.bersama.util.Format;

/**
 * Membuat salinan akta pendirian fiktif dari data yang sudah diisi, agar alur prototipe dapat dicoba tanpa
 * menyiapkan berkas PDF sendiri. Setiap halaman bertanda "CONTOH FIKTIF".
 */
@Component
public class PembuatAktaContoh {

    public record Orang(String nama, String jabatan, long lembar) {
    }

    public record DataAkta(String nomorAkta, LocalDate tanggalAkta, String namaNotaris, String kedudukanNotaris,
            String namaPerseroan, String kabKota, String alamat, BigDecimal modalDasar, BigDecimal modalDisetor,
            BigDecimal nominal, List<String> kbli, List<Orang> orang) {
    }

    public record Hasil(byte[] isi, int halaman) {
    }

    private final Format fmt;

    public PembuatAktaContoh(Format fmt) {
        this.fmt = fmt;
    }

    public Hasil buat(DataAkta d) {
        try (PembuatPdf pdf = new PembuatPdf("Akta Pendirian " + d.namaPerseroan() + " (contoh fiktif)", d.namaNotaris(),
                "Akta nomor " + d.nomorAkta(), "CONTOH FIKTIF  -  UNTUK UJI COBA")) {
            String nama = d.namaPerseroan().toUpperCase(Locale.forLanguageTag("id"));
            pdf.spasi(10);
            pdf.teksTengah("SALINAN AKTA PENDIRIAN PERSEROAN TERBATAS", 13, true, PembuatPdf.HITAM);
            pdf.teksTengah(nama, 12, true, PembuatPdf.HITAM);
            pdf.teksTengah("Nomor " + d.nomorAkta(), 10.5f, false, PembuatPdf.HITAM);
            pdf.spasi(12);
            pdf.teksKiri("Pada hari ini, " + fmt.hariTanggal(d.tanggalAkta()) + ", menghadap kepada saya, "
                    + d.namaNotaris() + ", Notaris di " + d.kedudukanNotaris() + ", para penghadap yang akan disebutkan di bawah ini. "
                    + "Para penghadap menerangkan bahwa mereka bersama-sama mendirikan perseroan terbatas dengan anggaran dasar "
                    + "sebagai berikut.", 10.5f, false, PembuatPdf.HITAM);
            pdf.spasi(8);
            pasal(pdf, "Pasal 1 - Nama dan Tempat Kedudukan", "Perseroan ini bernama " + nama + " dan berkedudukan di "
                    + d.kabKota() + ", beralamat di " + d.alamat() + ".");
            pasal(pdf, "Pasal 2 - Jangka Waktu", "Perseroan didirikan untuk jangka waktu yang tidak terbatas.");
            pasal(pdf, "Pasal 3 - Maksud dan Tujuan", "Maksud dan tujuan perseroan adalah menjalankan kegiatan usaha: "
                    + String.join("; ", d.kbli()) + ".");
            long lembar = d.orang().stream().mapToLong(Orang::lembar).sum();
            pasal(pdf, "Pasal 4 - Modal", "Modal dasar perseroan berjumlah " + fmt.rupiah(d.modalDasar())
                    + ", terbagi atas saham-saham dengan nilai nominal " + fmt.rupiah(d.nominal()) + " per lembar. "
                    + "Dari modal dasar tersebut telah ditempatkan dan disetor penuh sebesar " + fmt.rupiah(d.modalDisetor())
                    + " atau " + fmt.angka(lembar) + " lembar saham.");
            pdf.spasi(4);
            pdf.teksKiri("Susunan pengurus dan pemegang saham", 10.5f, true, PembuatPdf.HITAM);
            pdf.spasi(2);
            List<String[]> baris = new ArrayList<>();
            for (Orang o : d.orang()) {
                baris.add(new String[] {o.nama(), o.jabatan() == null ? "-" : o.jabatan(), o.lembar() > 0 ? fmt.angka(o.lembar()) : "-"});
            }
            pdf.tabel(new float[] {220, 150, 101}, new String[] {"Nama", "Jabatan", "Lembar saham"}, baris, 9.5f);
            pdf.spasi(12);
            pdf.teksKiri("Demikian akta ini dibuat dan diresmikan di " + d.kedudukanNotaris() + " pada hari dan tanggal "
                    + "tersebut di atas. Salinan ini merupakan contoh fiktif untuk uji coba prototipe SABH.", 10, false, PembuatPdf.ABU);
            pdf.spasi(30);
            pdf.paragraf(d.namaNotaris(), PembuatPdf.LEBAR / 2 + 20, 200, 10.5f, true, PembuatPdf.HITAM);
            pdf.paragraf("Notaris di " + d.kedudukanNotaris(), PembuatPdf.LEBAR / 2 + 20, 200, 10, false, PembuatPdf.HITAM);
            byte[] isi = pdf.selesai("Salinan akta nomor " + d.nomorAkta(), "CONTOH FIKTIF",
                    "Berkas uji coba prototipe SABH / AHU-Sinergi. Bukan akta autentik.");
            return new Hasil(isi, pdf.jumlahHalaman());
        } catch (IOException e) {
            throw new UncheckedIOException("Gagal membuat akta contoh", e);
        }
    }

    private void pasal(PembuatPdf pdf, String judul, String isi) throws IOException {
        pdf.teksKiri(judul, 10.5f, true, PembuatPdf.HITAM);
        pdf.teksKiri(isi, 10.5f, false, PembuatPdf.HITAM);
        pdf.spasi(6);
    }
}
