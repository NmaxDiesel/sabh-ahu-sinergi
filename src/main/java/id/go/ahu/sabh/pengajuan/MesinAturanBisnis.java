package id.go.ahu.sabh.pengajuan;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import id.go.ahu.sabh.akun.Notaris;
import id.go.ahu.sabh.bersama.util.Format;
import id.go.ahu.sabh.bersama.util.Nik;
import id.go.ahu.sabh.nama.PemesananNama;

/**
 * Mesin Aturan Bisnis (komponen Gambar 4 P12): memeriksa kesiapan permohonan sebelum diajukan.
 * Setiap butir memuat kode aturan dari Requirement Analysis (RULE-xx) atau model data Tugas 4 (BR-xx).
 */
@Component
public class MesinAturanBisnis {

    /** Batas modal dasar PT Perorangan untuk usaha mikro dan kecil (asumsi kelompok, merujuk PP 7/2021). */
    public static final BigDecimal BATAS_MODAL_UMK = new BigDecimal("5000000000");

    public record Hasil(String kode, String uraian, boolean lulus, String keterangan) {
    }

    public record Konteks(Permohonan permohonan, Perseroan perseroan, List<KueriPermohonan.BarisPengurus> pengurus,
            List<KueriPermohonan.BarisSaham> saham, List<KueriPermohonan.BarisBo> pemilikManfaat, List<Kbli> kbli,
            Optional<Akta> akta, Optional<Notaris> notaris, Optional<PemesananNama> pemesanan, boolean billingNamaLunas,
            int ptPeroranganLainTahunIni, LocalDate hariIni) {
    }

    private final Format fmt;

    public MesinAturanBisnis(Format fmt) {
        this.fmt = fmt;
    }

    public List<Hasil> periksa(Konteks k) {
        List<Hasil> h = new ArrayList<>();
        Perseroan s = k.perseroan();
        boolean perorangan = s.isPerorangan();
        boolean dataLengkap = s.getKabKota() != null && s.getJalan() != null && s.getKodePos() != null
                && s.getModalDasar() != null && s.getModalDisetor() != null && s.getNilaiNominalSaham() != null;
        h.add(new Hasil("DATA", "Data perseroan lengkap", dataLengkap,
                dataLengkap ? s.getKabKota() + " · modal disetor " + fmt.rupiah(s.getModalDisetor()) : "Kedudukan, alamat, atau modal belum diisi"));
        if (dataLengkap) {
            BigDecimal persen = s.getPersenModalDisetor();
            boolean br13 = s.getModalDisetor().multiply(BigDecimal.valueOf(4)).compareTo(s.getModalDasar()) >= 0
                    && s.getModalDisetor().compareTo(s.getModalDasar()) <= 0;
            h.add(new Hasil("BR-13", "Modal disetor minimal 25% dari modal dasar", br13,
                    "Dihitung sistem: " + fmt.persen(persen) + " dari modal dasar"));
        }
        long totalLembar = k.saham().stream().mapToLong(KueriPermohonan.BarisSaham::lembar).sum();
        if (dataLengkap) {
            BigDecimal nilai = s.getNilaiNominalSaham().multiply(BigDecimal.valueOf(totalLembar));
            boolean br14 = nilai.compareTo(s.getModalDisetor()) == 0;
            h.add(new Hasil("BR-14", "Jumlah saham sesuai modal disetor", br14,
                    fmt.angka(totalLembar) + " lembar × " + fmt.rupiah(s.getNilaiNominalSaham()) + " = " + fmt.rupiah(nilai)
                            + (br14 ? "" : ", seharusnya " + fmt.rupiah(s.getModalDisetor()))));
        }
        long direksi = k.pengurus().stream().filter(KueriPermohonan.BarisPengurus::isDireksi).count();
        long komisaris = k.pengurus().size() - direksi;
        if (perorangan) {
            boolean br12 = k.pengurus().size() == 1 && k.saham().size() == 1
                    && k.pengurus().get(0).nik().equals(k.saham().get(0).nik())
                    && Nik.usia(k.pengurus().get(0).nik(), k.hariIni()) >= 17;
            h.add(new Hasil("BR-12", "Satu pendiri WNI berusia minimal 17 tahun sebagai direktur dan pemegang saham", br12,
                    k.pengurus().isEmpty() ? "Pendiri belum tercatat"
                            : k.pengurus().get(0).nama() + ", " + Nik.usia(k.pengurus().get(0).nik(), k.hariIni()) + " tahun"));
            boolean umk = s.getModalDasar() != null && s.getModalDasar().compareTo(BATAS_MODAL_UMK) <= 0;
            h.add(new Hasil("UMK", "Modal dasar memenuhi kriteria usaha mikro dan kecil", umk,
                    "Paling banyak " + fmt.rupiah(BATAS_MODAL_UMK)));
            boolean satuPerTahun = k.ptPeroranganLainTahunIni() == 0;
            h.add(new Hasil("PP 8/2021", "Satu orang mendirikan paling banyak satu PT Perorangan dalam setahun", satuPerTahun,
                    satuPerTahun ? "Belum ada PT Perorangan lain tahun ini" : "Sudah ada PT Perorangan lain tahun ini"));
        } else {
            boolean br12 = k.saham().size() >= 2 && direksi >= 1 && komisaris >= 1;
            h.add(new Hasil("BR-12", "Paling sedikit 2 pemegang saham, 1 direktur, dan 1 komisaris", br12,
                    k.saham().size() + " pemegang saham, " + direksi + " direksi, " + komisaris + " dewan komisaris"));
        }
        boolean br15 = k.pemilikManfaat().stream().anyMatch(b -> !b.kriteria().isEmpty());
        h.add(new Hasil("BR-15", "Pemilik manfaat ditetapkan dengan kriterianya", br15,
                k.pemilikManfaat().stream().filter(b -> !b.kriteria().isEmpty()).count() + " orang"));
        h.add(new Hasil("BR-16", "Paling sedikit satu kegiatan usaha (KBLI 5 digit)", !k.kbli().isEmpty(), k.kbli().size() + " kode KBLI"));
        if (!perorangan) {
            h.add(new Hasil("BR-17", "Salinan akta pendirian terlampir", k.akta().isPresent(),
                    k.akta().map(a -> "Akta No. " + a.getNomorAkta() + " tanggal " + fmt.tanggalPendek(a.getTanggalAkta())).orElse("Belum diunggah")));
        }
        List<String> semuaNik = new ArrayList<>();
        k.pengurus().forEach(p -> semuaNik.add(p.nik()));
        long tidakPadan = k.pengurus().stream().filter(p -> p.statusPadan() == StatusPadan.TIDAK_PADAN).count()
                + k.saham().stream().filter(p -> p.statusPadan() == StatusPadan.TIDAK_PADAN && !semuaNik.contains(p.nik())).count();
        long kswpTidak = k.pengurus().stream().filter(p -> "TIDAK_VALID".equals(p.statusKswp())).count()
                + k.saham().stream().filter(p -> "TIDAK_VALID".equals(p.statusKswp()) && !semuaNik.contains(p.nik())).count();
        h.add(new Hasil("RULE-01", "Tidak ada NIK yang gagal dipadankan ke Dukcapil", tidakPadan == 0,
                tidakPadan == 0 ? "Pemadanan yang belum selesai dilanjutkan otomatis setelah diajukan" : tidakPadan + " orang tidak padan; perbaiki datanya"));
        h.add(new Hasil("RULE-02", "Tidak ada status KSWP yang tidak valid", kswpTidak == 0,
                kswpTidak == 0 ? "Dicek ke DJP Coretax" : kswpTidak + " orang berstatus KSWP tidak valid"));
        boolean namaOk = k.pemesanan().map(pn -> ("AKTIF".equals(pn.getStatusPemesanan()) || "TERPAKAI".equals(pn.getStatusPemesanan()))
                && pn.getNamaDiusulkan().equals(s.getNamaPerseroan())).orElse(false);
        h.add(new Hasil("BR-07", "Nama sesuai pemesanan yang masih berlaku", namaOk,
                k.pemesanan().map(pn -> pn.getNomorPemesanan() + " berlaku s.d. " + fmt.tanggalPendek(pn.getBerlakuSampai()))
                        .orElse("Pemesanan nama tidak ditemukan")));
        if (!perorangan) {
            h.add(new Hasil("RULE-03", "PNBP persetujuan pemakaian nama lunas", k.billingNamaLunas(),
                    k.billingNamaLunas() ? "NTPN tercatat otomatis dari SIMPONI" : "Bayar kode billing nama terlebih dahulu"));
            boolean br18 = k.notaris().map(n -> n.sertifikatBerlaku(k.hariIni())).orElse(false);
            h.add(new Hasil("BR-18", "Sertifikat elektronik notaris berlaku", br18,
                    k.notaris().map(n -> "Berlaku s.d. " + fmt.tanggalPendek(n.getTanggalAkhirSertifikat())).orElse("-")));
        }
        return h;
    }

    public static boolean semuaLulus(List<Hasil> hasil) {
        return hasil.stream().allMatch(Hasil::lulus);
    }
}
