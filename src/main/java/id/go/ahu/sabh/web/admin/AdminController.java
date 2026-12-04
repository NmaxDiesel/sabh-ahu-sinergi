package id.go.ahu.sabh.web.admin;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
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
import id.go.ahu.sabh.akun.Peran;
import id.go.ahu.sabh.audit.JejakAudit;
import id.go.ahu.sabh.audit.JejakAuditRepository;
import id.go.ahu.sabh.audit.LayananAudit;
import id.go.ahu.sabh.bersama.event.OutboxEvent;
import id.go.ahu.sabh.bersama.event.OutboxEventRepository;
import id.go.ahu.sabh.bersama.event.RelayOutbox;
import id.go.ahu.sabh.bersama.util.PelanggaranAturan;
import id.go.ahu.sabh.dokumen.RepositoriDokumen;
import id.go.ahu.sabh.integrasi.GatewayIntegrasi;
import id.go.ahu.sabh.integrasi.LogIntegrasi;
import id.go.ahu.sabh.integrasi.PemutusSirkuit;
import id.go.ahu.sabh.notifikasi.LayananNotifikasi;
import id.go.ahu.sabh.notifikasi.PesanKeluar;
import id.go.ahu.sabh.pencarian.LayananPencarian;
import id.go.ahu.sabh.pengajuan.KueriPermohonan;
import id.go.ahu.sabh.pengajuan.StatusPermohonan;
import id.go.ahu.sabh.pnbp.LayananPnbp;
import id.go.ahu.sabh.pnbp.TagihanPnbp;
import id.go.ahu.sabh.simulasi.ModeMitra;
import id.go.ahu.sabh.simulasi.MitraMenolak;
import id.go.ahu.sabh.simulasi.PengaturanSimulator;
import id.go.ahu.sabh.simulasi.SimulatorSimponi;
import id.go.ahu.sabh.verifikasi.LayananVerifikasi;
import id.go.ahu.sabh.web.Angka;
import id.go.ahu.sabh.web.Remah;

/** Portal admin Pusdatin: pengguna, jejak audit, pemantauan event, integrasi, simulator mitra, tarif, laporan. */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private static final int UKURAN = 25;

    private final LayananAkun akun;
    private final KueriPermohonan kueri;
    private final LayananAudit audit;
    private final JejakAuditRepository auditRepo;
    private final OutboxEventRepository outbox;
    private final RelayOutbox relay;
    private final LogIntegrasi logIntegrasi;
    private final GatewayIntegrasi gateway;
    private final PemutusSirkuit sirkuit;
    private final PengaturanSimulator simulator;
    private final SimulatorSimponi simponi;
    private final LayananPnbp pnbp;
    private final LayananVerifikasi verifikasi;
    private final LayananNotifikasi notifikasi;
    private final LayananPencarian pencarian;
    private final RepositoriDokumen repositori;
    private final JdbcTemplate jdbc;
    private final Clock jam;

    public AdminController(LayananAkun akun, KueriPermohonan kueri, LayananAudit audit, JejakAuditRepository auditRepo,
            OutboxEventRepository outbox, RelayOutbox relay, LogIntegrasi logIntegrasi, GatewayIntegrasi gateway, PemutusSirkuit sirkuit,
            PengaturanSimulator simulator, SimulatorSimponi simponi, LayananPnbp pnbp, LayananVerifikasi verifikasi,
            LayananNotifikasi notifikasi, LayananPencarian pencarian, RepositoriDokumen repositori, JdbcTemplate jdbc, Clock jam) {
        this.akun = akun;
        this.kueri = kueri;
        this.audit = audit;
        this.auditRepo = auditRepo;
        this.outbox = outbox;
        this.relay = relay;
        this.logIntegrasi = logIntegrasi;
        this.gateway = gateway;
        this.sirkuit = sirkuit;
        this.simulator = simulator;
        this.simponi = simponi;
        this.pnbp = pnbp;
        this.verifikasi = verifikasi;
        this.notifikasi = notifikasi;
        this.pencarian = pencarian;
        this.repositori = repositori;
        this.jdbc = jdbc;
        this.jam = jam;
    }

    @GetMapping
    public String dasbor(Model m) {
        Map<StatusPermohonan, Integer> perStatus = new EnumMap<>(StatusPermohonan.class);
        for (StatusPermohonan s : StatusPermohonan.values()) {
            perStatus.put(s, kueri.berstatus(s).size());
        }
        Map<String, Long> event = new LinkedHashMap<>();
        for (String s : List.of("BARU", "COBA_ULANG", "SELESAI", "DLQ")) {
            event.put(s, outbox.findByStatusOrderByIdEventDesc(s, PageRequest.of(0, 1)).getTotalElements());
        }
        Map<Peran, Long> perPeran = akun.semuaPengguna().stream().collect(Collectors.groupingBy(Pengguna::getPeran,
                () -> new EnumMap<>(Peran.class), Collectors.counting()));
        m.addAttribute("perStatus", perStatus);
        m.addAttribute("event", event);
        m.addAttribute("perPeran", perPeran);
        m.addAttribute("jumlahAudit", auditRepo.count());
        m.addAttribute("mitra", gateway.statusMitra().values());
        m.addAttribute("ringkasanIntegrasi", logIntegrasi.ringkasan());
        m.addAttribute("jumlahLog", logIntegrasi.jumlah());
        m.addAttribute("jumlahProfil", pencarian.jumlahProfil());
        m.addAttribute("jumlahBerkas", repositori.jumlah());
        m.addAttribute("ukuranBerkas", repositori.totalUkuran());
        m.addAttribute("remah", Remah.dari("Dasbor sistem", null));
        return "admin/dasbor";
    }

    // ------------------------------------------------------------------ pengguna

    @GetMapping("/pengguna")
    public String pengguna(Model m) {
        m.addAttribute("daftar", akun.semuaPengguna());
        m.addAttribute("remah", Remah.dari("Pengguna", null));
        return "admin/pengguna";
    }

    @PostMapping("/pengguna/{id}/status")
    public String ubahStatus(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable Long id, @RequestParam String status,
            RedirectAttributes ra) {
        try {
            akun.ubahStatus(id, status, u.getIdPengguna());
            ra.addFlashAttribute("pesanSukses", "Status akun diubah menjadi " + status.toLowerCase() + ".");
        } catch (PelanggaranAturan e) {
            ra.addFlashAttribute("pesanGalat", e.getMessage());
        }
        return "redirect:/admin/pengguna";
    }

    // ------------------------------------------------------------------ jejak audit

    @GetMapping("/audit")
    public String jejakAudit(@RequestParam(required = false) String modul, @RequestParam(required = false) String nomor,
            @RequestParam(defaultValue = "0") int halaman, Model m) {
        Page<JejakAudit> hasil = auditRepo.cari(kosong(modul), kosong(nomor), null, PageRequest.of(Math.max(0, halaman), UKURAN));
        m.addAttribute("hasil", hasil);
        m.addAttribute("modul", modul);
        m.addAttribute("nomor", nomor);
        m.addAttribute("daftarModul", auditRepo.daftarModul());
        m.addAttribute("namaPengguna", namaPengguna());
        m.addAttribute("remah", Remah.dari("Jejak audit", null));
        return "admin/audit";
    }

    @PostMapping("/audit/periksa")
    public String periksaIntegritas(RedirectAttributes ra) {
        LayananAudit.HasilPemeriksaan h = audit.periksaIntegritas();
        if (h.utuh()) {
            ra.addFlashAttribute("pesanSukses", "Rantai hash utuh: " + h.jumlahBaris() + " baris jejak audit diperiksa ulang dan tidak ada yang diubah.");
        } else {
            ra.addFlashAttribute("pesanGalat", "Rantai hash RUSAK mulai baris " + h.idBarisRusak() + ". Ada catatan audit yang diubah di luar aplikasi.");
        }
        audit.catat("audit", "Pemeriksaan integritas jejak audit: " + (h.utuh() ? "utuh" : "rusak di baris " + h.idBarisRusak()), null, null);
        return "redirect:/admin/audit";
    }

    // ------------------------------------------------------------------ event

    @GetMapping("/event")
    public String event(@RequestParam(required = false) String status, @RequestParam(defaultValue = "0") int halaman, Model m) {
        PageRequest pr = PageRequest.of(Math.max(0, halaman), UKURAN);
        Page<OutboxEvent> hasil = status == null || status.isBlank() ? outbox.findAllByOrderByIdEventDesc(pr)
                : outbox.findByStatusOrderByIdEventDesc(status, pr);
        m.addAttribute("hasil", hasil);
        m.addAttribute("status", status);
        m.addAttribute("remah", Remah.dari("Pemantauan event", null));
        return "admin/event";
    }

    @PostMapping("/event/{id}/ulang")
    public String ulangEvent(@PathVariable long id, RedirectAttributes ra) {
        relay.prosesUlang(id);
        audit.catat("admin", "Memproses ulang event " + id + " dari DLQ", null, null);
        ra.addFlashAttribute("pesanSukses", "Event " + id + " dijadwalkan ulang untuk diproses.");
        return "redirect:/admin/event";
    }

    // ------------------------------------------------------------------ integrasi dan simulator

    @GetMapping("/integrasi")
    public String integrasi(@RequestParam(required = false) String mitra, @RequestParam(defaultValue = "0") int halaman, Model m) {
        m.addAttribute("log", logIntegrasi.daftar(kosong(mitra), null, Math.max(0, halaman), 40));
        m.addAttribute("mitraDipilih", mitra);
        m.addAttribute("halaman", Math.max(0, halaman));
        m.addAttribute("statusMitra", gateway.statusMitra().values());
        m.addAttribute("ringkasan", logIntegrasi.ringkasan());
        m.addAttribute("namaMitra", GatewayIntegrasi.NAMA_MITRA);
        m.addAttribute("remah", Remah.dari("Log integrasi", null));
        return "admin/integrasi";
    }

    @PostMapping("/integrasi/{kode}/reset")
    public String resetSirkuit(@PathVariable String kode, RedirectAttributes ra) {
        sirkuit.reset(kode);
        audit.catat("admin", "Mengatur ulang pemutus sirkuit " + kode, null, null);
        ra.addFlashAttribute("pesanSukses", "Pemutus sirkuit " + kode + " diatur ulang ke keadaan normal.");
        return "redirect:/admin/integrasi";
    }

    @GetMapping("/simulator")
    public String simulator(Model m) {
        m.addAttribute("mode", simulator.semua());
        m.addAttribute("namaMitra", GatewayIntegrasi.NAMA_MITRA);
        m.addAttribute("statusMitra", gateway.statusMitra());
        m.addAttribute("callbackTertunda", simponi.jumlahCallbackTertunda());
        m.addAttribute("billingLunas", simponi.semuaBilling().stream().filter(SimulatorSimponi.Billing::lunas).limit(6).toList());
        m.addAttribute("remah", Remah.dari("Simulator mitra", null));
        return "admin/simulator";
    }

    @PostMapping("/simulator")
    public String aturSimulator(@RequestParam String kode, @RequestParam String mode, RedirectAttributes ra) {
        try {
            ModeMitra baru = ModeMitra.valueOf(mode);
            simulator.atur(kode, baru);
            audit.catat("admin", "Mengubah mode simulator " + kode + " menjadi " + baru, null, null);
            ra.addFlashAttribute("pesanSukses", "Simulator " + GatewayIntegrasi.NAMA_MITRA.getOrDefault(kode, kode) + " sekarang " + baru.name().toLowerCase() + ".");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("pesanGalat", "Mode atau sistem mitra tidak dikenal.");
        }
        return "redirect:/admin/simulator";
    }

    @PostMapping("/simulator/callback")
    public String kirimUlangCallback(@RequestParam String kode, RedirectAttributes ra) {
        try {
            simponi.kirimUlangCallback(kode);
            ra.addFlashAttribute("pesanSukses", "Callback pelunasan " + kode + " dikirim ulang. Gateway menolaknya sebagai duplikat (idempoten), "
                    + "tagihan tidak tercatat dua kali. Lihat log integrasi SIMPONI.");
        } catch (MitraMenolak e) {
            ra.addFlashAttribute("pesanGalat", e.getMessage());
        }
        return "redirect:/admin/simulator";
    }

    // ------------------------------------------------------------------ tarif, laporan, pesan, basis data

    @GetMapping("/tarif")
    public String tarif(Model m) {
        m.addAttribute("tarif", pnbp.semuaTarif());
        m.addAttribute("remah", Remah.dari("Tarif PNBP", null));
        return "admin/tarif";
    }

    @PostMapping("/tarif")
    public String ubahTarif(@RequestParam String kode, @RequestParam String tarif, RedirectAttributes ra) {
        try {
            BigDecimal nilai = Angka.rupiah(tarif, "Tarif");
            pnbp.ubahTarif(kode, nilai);
            ra.addFlashAttribute("pesanSukses", "Tarif " + kode + " diubah. Tarif baru berlaku untuk tagihan berikutnya.");
        } catch (PelanggaranAturan e) {
            ra.addFlashAttribute("pesanGalat", e.getMessage());
        }
        return "redirect:/admin/tarif";
    }

    @GetMapping("/laporan")
    public String laporan(@RequestParam(required = false) String bulan, Model m) {
        YearMonth ym;
        try {
            ym = bulan == null || bulan.isBlank() ? YearMonth.now(jam) : YearMonth.parse(bulan);
        } catch (RuntimeException e) {
            ym = YearMonth.now(jam);
        }
        ZoneId zona = jam.getZone();
        YearMonth dipilih = ym;
        List<TagihanPnbp> lunas = pnbp.tagihanSemua().stream().filter(TagihanPnbp::isLunas)
                .filter(t -> YearMonth.from(t.getTanggalBayar().atZone(zona)).equals(dipilih)).toList();
        Map<String, BigDecimal> perTarif = new TreeMap<>();
        Map<String, Long> jumlahPerTarif = new TreeMap<>();
        for (TagihanPnbp t : lunas) {
            perTarif.merge(t.getKodeTarif(), t.getNominal(), BigDecimal::add);
            jumlahPerTarif.merge(t.getKodeTarif(), 1L, Long::sum);
        }
        Map<String, String> uraian = new LinkedHashMap<>();
        pnbp.semuaTarif().forEach(t -> uraian.put(t.getKodeTarif(), t.getUraianTarif()));
        m.addAttribute("bulan", ym);
        m.addAttribute("perTarif", perTarif);
        m.addAttribute("jumlahPerTarif", jumlahPerTarif);
        m.addAttribute("uraian", uraian);
        m.addAttribute("total", lunas.stream().map(TagihanPnbp::getNominal).reduce(BigDecimal.ZERO, BigDecimal::add));
        m.addAttribute("jumlahTransaksi", lunas.size());
        m.addAttribute("kinerja", verifikasi.kinerja(ym));
        m.addAttribute("waktuCetak", jam.instant());
        m.addAttribute("remah", Remah.dari("Laporan", null));
        return "admin/laporan";
    }

    @GetMapping("/pesan")
    public String pesan(@RequestParam(defaultValue = "0") int halaman, Model m) {
        Page<PesanKeluar> hasil = notifikasi.pesanKeluar(Math.max(0, halaman));
        m.addAttribute("hasil", hasil);
        m.addAttribute("remah", Remah.dari("Pesan keluar", null));
        return "admin/pesan";
    }

    @GetMapping("/basis-data")
    public String basisData(Model m) {
        Map<String, Integer> tabel = new LinkedHashMap<>();
        List<String> nama = jdbc.queryForList("select table_name from information_schema.tables where table_schema = 'public' order by table_name",
                String.class);
        for (String t : nama) {
            Integer n = jdbc.queryForObject("select count(*) from " + t.replaceAll("[^a-z_]", ""), Integer.class);
            tabel.put(t, n);
        }
        m.addAttribute("tabel", tabel);
        m.addAttribute("jumlahProfil", pencarian.jumlahProfil());
        m.addAttribute("contohTerenkripsi", pencarian.contohDataTerenkripsi().orElse(null));
        m.addAttribute("jumlahLog", logIntegrasi.jumlah());
        m.addAttribute("jumlahBerkas", repositori.jumlah());
        m.addAttribute("ukuranBerkas", repositori.totalUkuran());
        m.addAttribute("remah", Remah.dari("Basis data", null));
        return "admin/basis-data";
    }

    private Map<Long, String> namaPengguna() {
        Map<Long, String> hasil = new LinkedHashMap<>();
        akun.semuaPengguna().forEach(p -> hasil.put(p.getIdPengguna(), p.getNamaLengkap()));
        hasil.put(LayananAudit.ID_SISTEM, "Sistem");
        return hasil;
    }

    private static String kosong(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    /** Dipakai templat untuk daftar mode. */
    public static List<String> semuaMode() {
        List<String> hasil = new ArrayList<>();
        for (ModeMitra mm : ModeMitra.values()) {
            hasil.add(mm.name());
        }
        return hasil;
    }
}
