package id.go.ahu.sabh.verifikasi;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import id.go.ahu.sabh.nama.LayananNama;
import id.go.ahu.sabh.nama.PemesananNama;
import id.go.ahu.sabh.pengajuan.KueriPermohonan;
import id.go.ahu.sabh.pengajuan.Orang;
import id.go.ahu.sabh.pengajuan.Permohonan;
import id.go.ahu.sabh.pengajuan.Perseroan;
import id.go.ahu.sabh.pnbp.LayananPnbp;
import id.go.ahu.sabh.pnbp.TagihanPnbp;

/**
 * Pemeriksaan otomatis yang ditampilkan kepada verifikator (RULE-01 sampai RULE-03, BR-07):
 * pemadanan NIK, KSWP, pelunasan PNBP, dan kesesuaian nama dengan pemesanan.
 */
@Component
public class PemeriksaanOtomatis {

    public record Cek(String judul, String sumber, Instant waktu, boolean lulus, String keterangan) {
    }

    private final KueriPermohonan kueri;
    private final LayananPnbp pnbp;
    private final LayananNama nama;

    public PemeriksaanOtomatis(KueriPermohonan kueri, LayananPnbp pnbp, LayananNama nama) {
        this.kueri = kueri;
        this.pnbp = pnbp;
        this.nama = nama;
    }

    @Transactional(readOnly = true)
    public List<Cek> periksa(String nomor) {
        Permohonan p = kueri.permohonan(nomor);
        Perseroan s = kueri.perseroan(p.getIdPerseroan());
        List<Orang> orang = kueri.orangTerkait(s.getIdPerseroan());
        List<Cek> hasil = new ArrayList<>();
        long padan = orang.stream().filter(Orang::isPadan).count();
        Instant waktuPadan = orang.stream().map(Orang::getWaktuPadanDukcapil).filter(Objects::nonNull).max(Comparator.naturalOrder()).orElse(null);
        hasil.add(new Cek("Pemadanan NIK " + orang.size() + " orang", "Dukcapil", waktuPadan, padan == orang.size() && !orang.isEmpty(),
                padan + " dari " + orang.size() + " padan"));
        long kswp = orang.stream().filter(Orang::isKswpValid).count();
        Instant waktuKswp = orang.stream().map(Orang::getWaktuCekKswp).filter(Objects::nonNull).max(Comparator.naturalOrder()).orElse(null);
        hasil.add(new Cek("NPWP dan status KSWP " + (s.isPerorangan() ? "pendiri" : "pengurus"), "DJP Coretax", waktuKswp,
                kswp == orang.size() && !orang.isEmpty(), kswp + " dari " + orang.size() + " valid"));
        List<TagihanPnbp> tagihan = new ArrayList<>(pnbp.tagihanPermohonan(nomor));
        tagihan.addAll(pnbp.tagihanPemesanan(p.getNomorPemesanan()));
        List<TagihanPnbp> lunas = tagihan.stream().filter(TagihanPnbp::isLunas).toList();
        boolean pengesahanLunas = pnbp.lunas(pnbp.tagihanPermohonan(nomor));
        boolean namaLunas = s.isPerorangan() || pnbp.lunas(pnbp.tagihanPemesanan(p.getNomorPemesanan()));
        Instant waktuBayar = lunas.stream().map(TagihanPnbp::getTanggalBayar).max(Comparator.naturalOrder()).orElse(null);
        hasil.add(new Cek("PNBP lunas, " + lunas.size() + " billing", "SIMPONI · NTPN tercatat", waktuBayar,
                pengesahanLunas && namaLunas, pengesahanLunas && namaLunas ? "Lunas" : "Belum lunas"));
        Optional<PemesananNama> pn = nama.pemesanan(p.getNomorPemesanan());
        boolean namaSesuai = pn.map(x -> x.getNamaDiusulkan().equals(s.getNamaPerseroan())
                && ("TERPAKAI".equals(x.getStatusPemesanan()) || "AKTIF".equals(x.getStatusPemesanan()))).orElse(false);
        hasil.add(new Cek("Nama sesuai pemesanan " + pn.map(PemesananNama::getNomorPemesanan).orElse("-"), "SABH",
                p.getTanggalDiajukan(), namaSesuai, namaSesuai ? "Sesuai" : "Tidak sesuai"));
        return hasil;
    }

    public static long jumlahLulus(List<Cek> hasil) {
        return hasil.stream().filter(Cek::lulus).count();
    }
}
