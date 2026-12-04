package id.go.ahu.sabh.web.verifikator;

import java.time.Clock;
import java.time.Duration;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import id.go.ahu.sabh.akun.LayananAkun;
import id.go.ahu.sabh.akun.Pengguna;
import id.go.ahu.sabh.akun.PenggunaMasuk;
import id.go.ahu.sabh.bersama.util.DataTidakDitemukan;
import id.go.ahu.sabh.bersama.util.Hash;
import id.go.ahu.sabh.bersama.util.PelanggaranAturan;
import id.go.ahu.sabh.dokumen.PratinjauPdf;
import id.go.ahu.sabh.dokumen.RepositoriDokumen;
import id.go.ahu.sabh.pengajuan.Akta;
import id.go.ahu.sabh.pengajuan.KueriPermohonan;
import id.go.ahu.sabh.pengajuan.Permohonan;
import id.go.ahu.sabh.pengajuan.Perseroan;
import id.go.ahu.sabh.pengajuan.StatusPermohonan;
import id.go.ahu.sabh.verifikasi.LayananVerifikasi;
import id.go.ahu.sabh.verifikasi.PemeriksaanOtomatis;
import id.go.ahu.sabh.verifikasi.Verifikasi;
import id.go.ahu.sabh.web.Remah;
import id.go.ahu.sabh.web.RiwayatProses;

/** Portal verifikator: antrean (V1), detail dan keputusan (V2), riwayat keputusan, dan kinerja SLA. */
@Controller
@RequestMapping("/verifikator")
public class VerifikatorController {

    /** Alasan cepat yang sering dipakai saat mengembalikan berkas. */
    public static final List<String> ALASAN_CEPAT = List.of("Data pengurus belum lengkap", "KBLI tidak sesuai akta",
            "Alamat kedudukan berbeda", "Modal disetor tidak sesuai akta");

    private final LayananVerifikasi verifikasi;
    private final PemeriksaanOtomatis pemeriksaan;
    private final KueriPermohonan kueri;
    private final LayananAkun akun;
    private final RepositoriDokumen repositori;
    private final PratinjauPdf pratinjau;
    private final RiwayatProses riwayat;
    private final Clock jam;

    public VerifikatorController(LayananVerifikasi verifikasi, PemeriksaanOtomatis pemeriksaan, KueriPermohonan kueri, LayananAkun akun,
            RepositoriDokumen repositori, PratinjauPdf pratinjau, RiwayatProses riwayat, Clock jam) {
        this.verifikasi = verifikasi;
        this.pemeriksaan = pemeriksaan;
        this.kueri = kueri;
        this.akun = akun;
        this.repositori = repositori;
        this.pratinjau = pratinjau;
        this.riwayat = riwayat;
        this.jam = jam;
    }

    @GetMapping
    public String antrean(@AuthenticationPrincipal PenggunaMasuk u, @RequestParam(required = false) String cari,
            @RequestParam(required = false) String otomatis, Model m) {
        Pengguna v = verifikator(u);
        m.addAttribute("antrean", verifikasi.antrean(v, cari, otomatis));
        m.addAttribute("statistik", verifikasi.statistik(v));
        m.addAttribute("cari", cari);
        m.addAttribute("otomatis", otomatis);
        m.addAttribute("unit", v.getUnitKerja());
        m.addAttribute("remah", Remah.dari("Antrean verifikasi", null));
        return "verifikator/antrean";
    }

    @GetMapping("/permohonan/{nomor}")
    public String detail(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor, Model m) {
        Pengguna v = verifikator(u);
        Permohonan p = kueri.permohonan(nomor);
        Perseroan s = kueri.perseroan(p.getIdPerseroan());
        periksaWilayah(v, s);
        boolean bisaDiputuskan = p.getStatusPermohonan() == StatusPermohonan.DALAM_VERIFIKASI;
        if (bisaDiputuskan) {
            verifikasi.mulai(nomor, v);
            m.addAttribute("sisaSla", verifikasi.sisaSla(p));
        }
        Optional<Akta> akta = kueri.akta(nomor);
        akta.ifPresent(a -> {
            m.addAttribute("akta", a);
            repositori.info(a.getLokasiBerkas()).ifPresent(info -> m.addAttribute("infoAkta", info));
            repositori.isi(a.getLokasiBerkas()).ifPresent(isi -> {
                m.addAttribute("hashCocok", Hash.sha256Hex(isi).equals(a.getHashBerkas()));
                m.addAttribute("halamanAkta", pratinjau.halaman(a.getLokasiBerkas(), isi, 1).jumlahHalaman());
            });
        });
        m.addAttribute("p", p);
        m.addAttribute("s", s);
        m.addAttribute("cek", pemeriksaan.periksa(nomor));
        m.addAttribute("pengurus", kueri.pengurus(s.getIdPerseroan()));
        m.addAttribute("saham", kueri.saham(s.getIdPerseroan()));
        m.addAttribute("bo", kueri.pemilikManfaat(s.getIdPerseroan()));
        m.addAttribute("kbli", kueri.kbli(s.getIdPerseroan()));
        m.addAttribute("notaris", kueri.notarisPemohon(p).orElse(null));
        m.addAttribute("pemohon", kueri.pemohon(p).orElse(null));
        m.addAttribute("riwayat", riwayat.untuk(nomor, p.getNomorPemesanan(), kueri.notarisPemohon(p).map(n -> n.getNamaNotaris()).orElse(null)));
        m.addAttribute("keputusan", verifikasi.riwayatPermohonan(nomor).stream().filter(Verifikasi::isFinal).toList());
        m.addAttribute("bisaDiputuskan", bisaDiputuskan);
        m.addAttribute("butir", LayananVerifikasi.BUTIR_SUBSTANSI);
        m.addAttribute("alasanCepat", ALASAN_CEPAT);
        m.addAttribute("remah", Remah.dari("Antrean verifikasi", "/verifikator", nomor, null));
        return "verifikator/detail";
    }

    @PostMapping("/permohonan/{nomor}/putuskan")
    public String putuskan(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor, @RequestParam String keputusan,
            @RequestParam(required = false) String catatan, @RequestParam(name = "butir", required = false) List<Integer> butir,
            RedirectAttributes ra) {
        Pengguna v = verifikator(u);
        Set<Integer> dicentang = butir == null ? Set.of() : new HashSet<>(butir);
        try {
            verifikasi.putuskan(nomor, v, keputusan, catatan, dicentang);
        } catch (PelanggaranAturan e) {
            ra.addFlashAttribute("pesanGalat", e.getMessage());
            ra.addFlashAttribute("catatanTadi", catatan);
            ra.addFlashAttribute("butirTadi", dicentang);
            return "redirect:/verifikator/permohonan/" + nomor;
        }
        ra.addFlashAttribute("pesanSukses", switch (keputusan) {
            case "SETUJUI" -> nomor + " disetujui. SK disusun, disegel TTE, dan NIB diminta ke OSS secara otomatis.";
            case "KEMBALIKAN" -> nomor + " dikembalikan ke notaris dengan catatan perbaikan.";
            default -> nomor + " ditolak. Notaris menerima notifikasi beserta alasannya.";
        });
        return "redirect:/verifikator";
    }

    @GetMapping("/permohonan/{nomor}/akta.pdf")
    public ResponseEntity<byte[]> akta(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor) {
        byte[] isi = isiAkta(u, nomor);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename("Akta-" + nomor + ".pdf").build().toString())
                .body(isi);
    }

    @GetMapping("/permohonan/{nomor}/akta.png")
    public ResponseEntity<byte[]> aktaPng(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor,
            @RequestParam(defaultValue = "1") int halaman) {
        byte[] isi = isiAkta(u, nomor);
        String lokasi = kueri.akta(nomor).map(Akta::getLokasiBerkas).orElse(nomor);
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).cacheControl(CacheControl.noCache())
                .body(pratinjau.halaman(lokasi, isi, halaman).png());
    }

    @GetMapping("/riwayat")
    public String riwayatKeputusan(@AuthenticationPrincipal PenggunaMasuk u, Model m) {
        List<Verifikasi> daftar = verifikasi.riwayatVerifikator(u.getIdPengguna()).stream().filter(Verifikasi::isFinal).toList();
        Map<String, Perseroan> perseroan = new LinkedHashMap<>();
        Map<String, Duration> durasi = new LinkedHashMap<>();
        for (Verifikasi x : daftar) {
            kueri.cariPermohonan(x.getNomorPermohonan()).ifPresent(p -> perseroan.put(x.getNomorPermohonan(), kueri.perseroan(p.getIdPerseroan())));
            if (x.getWaktuMulai() != null && x.getWaktuSelesai() != null) {
                durasi.put(x.getNomorPermohonan() + x.getIdVerifikasi(), Duration.between(x.getWaktuMulai(), x.getWaktuSelesai()));
            }
        }
        m.addAttribute("daftar", daftar);
        m.addAttribute("perseroan", perseroan);
        m.addAttribute("durasi", durasi);
        m.addAttribute("layanan", verifikasi);
        m.addAttribute("remah", Remah.dari("Riwayat keputusan", null));
        return "verifikator/riwayat";
    }

    @GetMapping("/kinerja")
    public String kinerja(@RequestParam(required = false) String bulan, Model m) {
        YearMonth ym;
        try {
            ym = bulan == null || bulan.isBlank() ? YearMonth.now(jam) : YearMonth.parse(bulan);
        } catch (DateTimeParseException e) {
            ym = YearMonth.now(jam);
        }
        List<LayananVerifikasi.BarisKinerja> baris = verifikasi.kinerja(ym);
        int selesai = baris.stream().mapToInt(LayananVerifikasi.BarisKinerja::selesai).sum();
        int dalamSla = baris.stream().mapToInt(LayananVerifikasi.BarisKinerja::dalamSla).sum();
        m.addAttribute("baris", baris);
        m.addAttribute("bulan", ym);
        m.addAttribute("bulanSebelum", ym.minusMonths(1));
        m.addAttribute("bulanSesudah", ym.plusMonths(1).isAfter(YearMonth.now(jam)) ? null : ym.plusMonths(1));
        m.addAttribute("totalSelesai", selesai);
        m.addAttribute("persenSla", selesai == 0 ? 100 : Math.round(dalamSla * 100f / selesai));
        m.addAttribute("totalSetuju", baris.stream().mapToInt(LayananVerifikasi.BarisKinerja::setuju).sum());
        m.addAttribute("totalKembali", baris.stream().mapToInt(LayananVerifikasi.BarisKinerja::kembali).sum());
        m.addAttribute("totalTolak", baris.stream().mapToInt(LayananVerifikasi.BarisKinerja::tolak).sum());
        m.addAttribute("remah", Remah.dari("Kinerja SLA", null));
        return "verifikator/kinerja";
    }

    private byte[] isiAkta(PenggunaMasuk u, String nomor) {
        Pengguna v = verifikator(u);
        Permohonan p = kueri.permohonan(nomor);
        periksaWilayah(v, kueri.perseroan(p.getIdPerseroan()));
        Akta a = kueri.akta(nomor).orElseThrow(() -> new DataTidakDitemukan("Akta belum diunggah."));
        return repositori.isi(a.getLokasiBerkas()).orElseThrow(() -> new DataTidakDitemukan("Berkas akta tidak ditemukan."));
    }

    private Pengguna verifikator(PenggunaMasuk u) {
        return akun.pengguna(u.getIdPengguna()).orElseThrow(() -> new DataTidakDitemukan("Akun tidak ditemukan."));
    }

    private static void periksaWilayah(Pengguna v, Perseroan s) {
        LayananVerifikasi.provinsiUnit(v.getUnitKerja()).ifPresent(prov -> {
            if (!prov.equals(s.getProvinsi())) {
                throw new PelanggaranAturan("Permohonan ini berada di luar wilayah kerja " + v.getUnitKerja() + ".");
            }
        });
    }
}
