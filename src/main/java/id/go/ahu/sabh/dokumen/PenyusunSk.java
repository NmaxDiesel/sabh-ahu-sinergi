package id.go.ahu.sabh.dokumen;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Component;

import id.go.ahu.sabh.bersama.event.DataLegalitas;
import id.go.ahu.sabh.bersama.util.Format;
import id.go.ahu.sabh.bersama.util.KodeQr;

/**
 * Menyusun SK Pengesahan (PT persekutuan modal) atau Sertifikat Pendaftaran (PT Perorangan) dalam PDF/A-1b.
 * Setiap halaman diberi tanda air dan keterangan bahwa dokumen adalah simulasi prototipe akademik.
 */
@Component
public class PenyusunSk {

    public record HasilSusun(byte[] isi, int halaman) {
    }

    private static final String TANDA_AIR = "SIMULASI  -  BUKAN DOKUMEN RESMI";
    private final Format fmt;

    public PenyusunSk(Format fmt) {
        this.fmt = fmt;
    }

    public HasilSusun susun(DataLegalitas d, String nomorSk, Instant tanggalSk, String isiQr) {
        boolean perorangan = d.perorangan();
        String judul = (perorangan ? "Sertifikat Pendaftaran " : "SK Pengesahan ") + d.namaPerseroan();
        try (PembuatPdf pdf = new PembuatPdf(judul, "Direktorat Jenderal AHU (simulasi SABH)",
                "Nomor " + nomorSk + ", permohonan " + d.nomorPermohonan(), TANDA_AIR)) {
            String nama = d.namaPerseroan().toUpperCase(Locale.forLanguageTag("id"));
            String tanggal = fmt.tanggal(tanggalSk);
            pdf.spasi(14);
            if (perorangan) {
                pdf.teksTengah("SERTIFIKAT PENDAFTARAN PENDIRIAN", 13, true, PembuatPdf.HITAM);
                pdf.teksTengah("PERSEROAN PERORANGAN", 13, true, PembuatPdf.HITAM);
                pdf.teksTengah("NOMOR " + nomorSk, 10.5f, true, PembuatPdf.HITAM);
                pdf.spasi(14);
                pdf.paragraf("Menteri Hukum Republik Indonesia menerangkan bahwa pernyataan pendirian Perseroan Perorangan "
                        + "untuk usaha mikro dan kecil berikut telah didaftarkan melalui Sistem Administrasi Badan Hukum (SABH) "
                        + "berdasarkan Peraturan Pemerintah Nomor 8 Tahun 2021, dengan nomor permohonan " + d.nomorPermohonan() + ".",
                        PembuatPdf.TEPI, PembuatPdf.LEBAR - 2 * PembuatPdf.TEPI, 10.5f, false, PembuatPdf.HITAM);
                pdf.spasi(8);
                pdf.barisBerlabel("Nama perseroan", nama, 140, 10.5f);
                pdf.barisBerlabel("Kedudukan", d.kabKota(), 140, 10.5f);
                pdf.barisBerlabel("Alamat", d.alamatLengkap(), 140, 10.5f);
                pdf.barisBerlabel("Modal dasar", fmt.rupiah(d.modalDasar()), 140, 10.5f);
                pdf.barisBerlabel("Modal disetor", fmt.rupiah(d.modalDisetor()), 140, 10.5f);
                String pendiri = d.pengurus().isEmpty() ? "-" : d.pengurus().get(0).nama();
                pdf.barisBerlabel("Pendiri dan direktur", pendiri, 140, 10.5f);
                pdf.barisBerlabel("Kegiatan usaha", gabungKbli(d), 140, 10.5f);
            } else {
                pdf.teksTengah("KEPUTUSAN MENTERI HUKUM REPUBLIK INDONESIA", 12.5f, true, PembuatPdf.HITAM);
                pdf.teksTengah("NOMOR " + nomorSk, 10.5f, true, PembuatPdf.HITAM);
                pdf.spasi(6);
                pdf.teksTengah("TENTANG", 10.5f, false, PembuatPdf.HITAM);
                pdf.spasi(6);
                pdf.teksTengah("PENGESAHAN PENDIRIAN BADAN HUKUM PERSEROAN TERBATAS", 10.5f, true, PembuatPdf.HITAM);
                pdf.teksTengah(nama, 10.5f, true, PembuatPdf.HITAM);
                pdf.spasi(12);
                pdf.teksTengah("MENTERI HUKUM REPUBLIK INDONESIA,", 10.5f, false, PembuatPdf.HITAM);
                pdf.spasi(8);
                pdf.teksKiri("Menimbang:", 10.5f, true, PembuatPdf.HITAM);
                pdf.butir("a.", "bahwa berdasarkan permohonan Notaris " + d.namaNotaris() + " sesuai salinan Akta Nomor "
                        + d.nomorAkta() + " tanggal " + fmt.tanggal(d.tanggalAkta()) + " yang diajukan melalui Sistem Administrasi "
                        + "Badan Hukum dengan nomor permohonan " + d.nomorPermohonan() + ", data pendirian perseroan telah "
                        + "diperiksa dan dinyatakan memenuhi persyaratan;", PembuatPdf.TEPI + 10, 10.5f);
                pdf.butir("b.", "bahwa berdasarkan pertimbangan sebagaimana dimaksud dalam huruf a, perlu menetapkan Keputusan "
                        + "Menteri Hukum tentang Pengesahan Pendirian Badan Hukum Perseroan Terbatas " + nama + ";",
                        PembuatPdf.TEPI + 10, 10.5f);
                pdf.spasi(4);
                pdf.teksKiri("Mengingat:", 10.5f, true, PembuatPdf.HITAM);
                pdf.butir("1.", "Undang-Undang Nomor 40 Tahun 2007 tentang Perseroan Terbatas sebagaimana telah diubah dengan "
                        + "Undang-Undang Nomor 6 Tahun 2023 tentang Penetapan Peraturan Pemerintah Pengganti Undang-Undang "
                        + "Nomor 2 Tahun 2022 tentang Cipta Kerja menjadi Undang-Undang;", PembuatPdf.TEPI + 10, 10.5f);
                pdf.butir("2.", "Peraturan Presiden Nomor 155 Tahun 2024 tentang Kementerian Hukum;", PembuatPdf.TEPI + 10, 10.5f);
                pdf.spasi(6);
                pdf.teksTengah("MEMUTUSKAN:", 10.5f, true, PembuatPdf.HITAM);
                pdf.spasi(4);
                pdf.butir("", "Menetapkan: KEPUTUSAN MENTERI HUKUM TENTANG PENGESAHAN PENDIRIAN BADAN HUKUM PERSEROAN "
                        + "TERBATAS " + nama + ".", PembuatPdf.TEPI - 18, 10.5f);
                pdf.spasi(2);
                pdf.butir("", "KESATU: Mengesahkan pendirian badan hukum Perseroan Terbatas " + nama + " berkedudukan di "
                        + d.kabKota() + " sesuai dengan data yang tercantum dalam lampiran keputusan ini.", PembuatPdf.TEPI - 18, 10.5f);
                pdf.butir("", "KEDUA: Keputusan Menteri ini mulai berlaku pada tanggal ditetapkan.", PembuatPdf.TEPI - 18, 10.5f);
            }
            pdf.spasi(12);
            blokPengesahan(pdf, tanggal, isiQr, perorangan);
            if (!perorangan) {
                pdf.halamanBaru();
                lampiran(pdf, d, nomorSk, nama);
            }
            byte[] isi = pdf.selesai("SABH / AHU-Sinergi  ·  " + nomorSk, "DOKUMEN SIMULASI · PROTOTIPE AKADEMIK",
                    "Permohonan " + d.nomorPermohonan() + "  ·  Dokumen ini dibuat untuk demonstrasi dan tidak berlaku sebagai dokumen hukum.");
            return new HasilSusun(isi, pdf.jumlahHalaman());
        } catch (IOException e) {
            throw new UncheckedIOException("Gagal menyusun SK", e);
        }
    }

    private void blokPengesahan(PembuatPdf pdf, String tanggal, String isiQr, boolean perorangan) throws IOException {
        pdf.pastikanRuang(190);
        float kiri = PembuatPdf.LEBAR / 2 + 10;
        float lebar = PembuatPdf.LEBAR - PembuatPdf.TEPI - kiri;
        pdf.paragraf("Ditetapkan di Jakarta", kiri, lebar, 10.5f, false, PembuatPdf.HITAM);
        pdf.paragraf("pada tanggal " + tanggal, kiri, lebar, 10.5f, false, PembuatPdf.HITAM);
        pdf.spasi(6);
        pdf.paragraf("a.n. MENTERI HUKUM REPUBLIK INDONESIA", kiri, lebar, 10, true, PembuatPdf.HITAM);
        pdf.paragraf("DIREKTUR JENDERAL ADMINISTRASI HUKUM UMUM,", kiri, lebar, 10, true, PembuatPdf.HITAM);
        pdf.spasi(6);
        float atasKotak = pdf.getY();
        pdf.paragraf("Ditandatangani secara elektronik dengan segel elektronik melalui BSrE BSSN (simulasi). "
                + "Keabsahan dapat diperiksa dengan memindai kode QR.", kiri + 6, lebar - 12, 8.5f, false, PembuatPdf.ABU);
        pdf.spasi(4);
        pdf.kotak(kiri, atasKotak + 4, lebar, atasKotak + 4 - pdf.getY(), PembuatPdf.GARIS);
        float qrAtas = atasKotak + 70;
        pdf.gambar(KodeQr.gambar(isiQr, 240), PembuatPdf.TEPI, qrAtas, 92);
        List<String> baris = new ArrayList<>(pdf.pecahBaris("Pindai kode QR untuk memeriksa keaslian dokumen "
                + "di halaman Verifikasi dokumen AHU-Sinergi.", 7f, 150));
        float yTeks = qrAtas - 100;
        for (String b : baris) {
            pdf.tulisDi(b, PembuatPdf.TEPI, yTeks, 7f, false, PembuatPdf.ABU);
            yTeks -= 9;
        }
        if (pdf.getY() > yTeks - 6) {
            pdf.spasi(pdf.getY() - (yTeks - 6));
        }
    }

    private void lampiran(PembuatPdf pdf, DataLegalitas d, String nomorSk, String nama) throws IOException {
        pdf.teksTengah("LAMPIRAN KEPUTUSAN MENTERI HUKUM REPUBLIK INDONESIA", 10.5f, true, PembuatPdf.HITAM);
        pdf.teksTengah("NOMOR " + nomorSk, 9.5f, false, PembuatPdf.HITAM);
        pdf.spasi(10);
        pdf.teksKiri("DATA PERSEROAN", 10.5f, true, PembuatPdf.NAVY);
        pdf.spasi(2);
        pdf.barisBerlabel("Nama perseroan", nama + (d.singkatan() == null || d.singkatan().isBlank() ? "" : " (" + d.singkatan() + ")"), 150, 9.5f);
        pdf.barisBerlabel("Kedudukan", d.kabKota() + ", " + d.provinsi(), 150, 9.5f);
        pdf.barisBerlabel("Alamat", d.alamatLengkap(), 150, 9.5f);
        pdf.barisBerlabel("Modal dasar", fmt.rupiah(d.modalDasar()), 150, 9.5f);
        pdf.barisBerlabel("Modal ditempatkan dan disetor", fmt.rupiah(d.modalDisetor()), 150, 9.5f);
        pdf.barisBerlabel("Nilai nominal per lembar", fmt.rupiah(d.nilaiNominalSaham()) + " (" + fmt.angka(d.jumlahLembar()) + " lembar)", 150, 9.5f);
        pdf.barisBerlabel("Akta pendirian", "Nomor " + d.nomorAkta() + " tanggal " + fmt.tanggal(d.tanggalAkta())
                + ", Notaris " + d.namaNotaris() + " di " + d.kedudukanNotaris(), 150, 9.5f);
        pdf.barisBerlabel("Kegiatan usaha (KBLI)", gabungKbli(d), 150, 9.5f);
        pdf.spasi(8);
        pdf.teksKiri("SUSUNAN PENGURUS", 10.5f, true, PembuatPdf.NAVY);
        pdf.spasi(2);
        List<String[]> pengurus = new ArrayList<>();
        for (DataLegalitas.Pengurus p : d.pengurus()) {
            pengurus.add(new String[] {p.nama(), p.jabatan(), "DIREKSI".equals(p.organ()) ? "Direksi" : "Dewan Komisaris"});
        }
        pdf.tabel(new float[] {230, 140, 101}, new String[] {"Nama", "Jabatan", "Organ"}, pengurus, 9);
        pdf.spasi(6);
        pdf.teksKiri("PEMEGANG SAHAM", 10.5f, true, PembuatPdf.NAVY);
        pdf.spasi(2);
        List<String[]> saham = new ArrayList<>();
        for (DataLegalitas.Saham s : d.pemegangSaham()) {
            saham.add(new String[] {s.nama(), fmt.angka(s.lembar()), fmt.rupiah(s.nilai()), fmt.persen(s.persen())});
        }
        saham.add(new String[] {"Jumlah", fmt.angka(d.jumlahLembar()), fmt.rupiah(d.modalDisetor()), "100%"});
        pdf.tabel(new float[] {200, 80, 121, 70}, new String[] {"Nama", "Lembar", "Nilai", "Persentase"}, saham, 9);
    }

    private String gabungKbli(DataLegalitas d) {
        if (d.kbli() == null || d.kbli().isEmpty()) {
            return "-";
        }
        StringBuilder sb = new StringBuilder();
        for (DataLegalitas.Kegiatan k : d.kbli()) {
            if (sb.length() > 0) {
                sb.append("; ");
            }
            sb.append(k.kode()).append(" ").append(k.judul());
        }
        return sb.toString();
    }
}
