package id.go.ahu.sabh.web.umk;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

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
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import id.go.ahu.sabh.akun.LayananAkun;
import id.go.ahu.sabh.akun.Pengguna;
import id.go.ahu.sabh.akun.PenggunaMasuk;
import id.go.ahu.sabh.bersama.util.DataTidakDitemukan;
import id.go.ahu.sabh.bersama.util.PelanggaranAturan;
import id.go.ahu.sabh.bersama.util.Wilayah;
import id.go.ahu.sabh.dokumen.LayananDokumen;
import id.go.ahu.sabh.dokumen.SkPengesahan;
import id.go.ahu.sabh.pengajuan.Kbli;
import id.go.ahu.sabh.pengajuan.KueriPermohonan;
import id.go.ahu.sabh.pengajuan.LayananPengajuan;
import id.go.ahu.sabh.pengajuan.Permohonan;
import id.go.ahu.sabh.pengajuan.Perseroan;
import id.go.ahu.sabh.pengajuan.StatusPermohonan;
import id.go.ahu.sabh.pnbp.LayananPnbp;
import id.go.ahu.sabh.pnbp.TagihanPnbp;
import id.go.ahu.sabh.verifikasi.LayananVerifikasi;
import id.go.ahu.sabh.verifikasi.Verifikasi;
import id.go.ahu.sabh.web.Angka;
import jakarta.servlet.http.HttpSession;

/** Portal pelaku usaha mikro dan kecil (layar ponsel M1 sampai M5): pendaftaran PT Perorangan tanpa notaris. */
@Controller
@RequestMapping("/umk")
public class UmkController {

    private static final String KBLI_SESI = "umk.kbli";
    private static final List<String> KBLI_POPULER = List.of("10761", "56303", "56102", "10710", "47911", "47912", "14120", "62090");

    private final KueriPermohonan kueri;
    private final LayananPengajuan pengajuan;
    private final LayananPnbp pnbp;
    private final LayananDokumen dokumen;
    private final LayananVerifikasi verifikasi;
    private final LayananAkun akun;

    public UmkController(KueriPermohonan kueri, LayananPengajuan pengajuan, LayananPnbp pnbp, LayananDokumen dokumen,
            LayananVerifikasi verifikasi, LayananAkun akun) {
        this.kueri = kueri;
        this.pengajuan = pengajuan;
        this.pnbp = pnbp;
        this.dokumen = dokumen;
        this.verifikasi = verifikasi;
        this.akun = akun;
    }

    @GetMapping
    public String beranda(@AuthenticationPrincipal PenggunaMasuk u, Model m) {
        List<Permohonan> milik = kueri.milik(u.getIdPengguna());
        Optional<Permohonan> berjalan = milik.stream().filter(p -> !p.getStatusPermohonan().selesai()).findFirst();
        Optional<Permohonan> sah = milik.stream().filter(p -> p.getStatusPermohonan() == StatusPermohonan.DISAHKAN).findFirst();
        berjalan.ifPresent(p -> {
            m.addAttribute("berjalan", p);
            m.addAttribute("perseroanBerjalan", kueri.perseroan(p.getIdPerseroan()));
        });
        sah.ifPresent(p -> {
            m.addAttribute("sah", p);
            m.addAttribute("perseroanSah", kueri.perseroan(p.getIdPerseroan()));
        });
        return "umk/beranda";
    }

    @GetMapping("/status")
    public String status(@AuthenticationPrincipal PenggunaMasuk u, Model m) {
        List<Permohonan> milik = kueri.milik(u.getIdPengguna());
        m.addAttribute("daftar", milik);
        m.addAttribute("perseroan", kueri.perseroanUntuk(milik));
        return "umk/status";
    }

    // ------------------------------------------------------------------ M2 kegiatan usaha

    @GetMapping("/kegiatan")
    public String kegiatan(@AuthenticationPrincipal PenggunaMasuk u, @RequestParam(required = false) String q,
            @RequestParam(required = false) String nomor, HttpSession sesi, Model m) {
        Set<String> dipilih = dipilih(sesi);
        if (nomor != null && sesi.getAttribute(KBLI_SESI + ".dari") == null) {
            Permohonan p = draf(u, nomor);
            dipilih.clear();
            kueri.kbli(p.getIdPerseroan()).forEach(k -> dipilih.add(k.getKodeKbli()));
            sesi.setAttribute(KBLI_SESI + ".dari", nomor);
        }
        List<Kbli> hasil = new ArrayList<>();
        if (q != null && !q.isBlank()) {
            hasil.addAll(kueri.cariKbli(q.trim()));
        } else {
            KBLI_POPULER.forEach(k -> kueri.kbliKode(k).ifPresent(hasil::add));
        }
        // Yang sudah dipilih selalu tampil paling atas
        List<Kbli> tampil = new ArrayList<>();
        dipilih.forEach(k -> kueri.kbliKode(k).ifPresent(tampil::add));
        hasil.stream().filter(k -> !dipilih.contains(k.getKodeKbli())).forEach(tampil::add);
        m.addAttribute("q", q);
        m.addAttribute("nomor", nomor);
        m.addAttribute("kbli", tampil);
        m.addAttribute("dipilih", dipilih);
        m.addAttribute("pengguna2", pengguna(u));
        return "umk/kegiatan";
    }

    @PostMapping("/kegiatan")
    public String simpanKegiatan(@AuthenticationPrincipal PenggunaMasuk u, @RequestParam(name = "kode", required = false) List<String> kode,
            @RequestParam(required = false) String q, @RequestParam(defaultValue = "lanjut") String aksi,
            @RequestParam(required = false) String nomor, HttpSession sesi, RedirectAttributes ra) {
        Set<String> dipilih = dipilih(sesi);
        dipilih.clear();
        if (kode != null) {
            dipilih.addAll(kode);
        }
        if ("cari".equals(aksi)) {
            ra.addAttribute("q", q == null ? "" : q);
            if (nomor != null && !nomor.isBlank()) {
                ra.addAttribute("nomor", nomor);
            }
            return "redirect:/umk/kegiatan";
        }
        if (dipilih.isEmpty()) {
            ra.addFlashAttribute("pesanGalat", "Pilih paling sedikit satu kegiatan usaha (BR-16).");
            return "redirect:/umk/kegiatan" + (nomor != null && !nomor.isBlank() ? "?nomor=" + nomor : "");
        }
        if (nomor != null && !nomor.isBlank()) {
            try {
                pengajuan.ubahKbliUmk(nomor, u.getIdPengguna(), new ArrayList<>(dipilih));
            } catch (PelanggaranAturan e) {
                ra.addFlashAttribute("pesanGalat", e.getMessage());
                return "redirect:/umk/kegiatan?nomor=" + nomor;
            }
            sesi.removeAttribute(KBLI_SESI + ".dari");
            return "redirect:/umk/ringkasan/" + nomor;
        }
        return "redirect:/umk/modal";
    }

    // ------------------------------------------------------------------ M3 modal dan alamat

    @GetMapping("/modal")
    public String modal(@AuthenticationPrincipal PenggunaMasuk u, @RequestParam(required = false) String nomor, HttpSession sesi, Model m) {
        if (nomor == null && dipilih(sesi).isEmpty()) {
            return "redirect:/umk/kegiatan";
        }
        if (nomor != null) {
            Permohonan p = draf(u, nomor);
            m.addAttribute("s", kueri.perseroan(p.getIdPerseroan()));
        }
        m.addAttribute("nomor", nomor);
        m.addAttribute("wilayah", Wilayah.urutNama());
        m.addAttribute("jumlahKbli", dipilih(sesi).size());
        return "umk/modal";
    }

    @PostMapping("/modal")
    public String simpanModal(@AuthenticationPrincipal PenggunaMasuk u, @RequestParam(required = false) String nomor,
            @RequestParam(required = false) String nama, @RequestParam String modalDasar, @RequestParam String modalDisetor,
            @RequestParam String jalan, @RequestParam String kelurahan, @RequestParam String kecamatan, @RequestParam String kabKota,
            @RequestParam String kodePos, HttpSession sesi, RedirectAttributes ra) {
        try {
            BigDecimal dasar = Angka.rupiah(modalDasar, "Modal dasar");
            BigDecimal disetor = Angka.rupiah(modalDisetor, "Modal disetor");
            if (nomor != null && !nomor.isBlank()) {
                Perseroan s = kueri.perseroan(draf(u, nomor).getIdPerseroan());
                pengajuan.ubahDataUmk(nomor, u.getIdPengguna(), new LayananPengajuan.DataUmkMasukan(s.getNamaPerseroan(), dasar, disetor,
                        jalan, kelurahan, kecamatan, kabKota, kodePos));
                return "redirect:/umk/ringkasan/" + nomor;
            }
            Permohonan p = pengajuan.buatPtPerorangan(u.getIdPengguna(), new LayananPengajuan.DataUmkMasukan(nama, dasar, disetor, jalan,
                    kelurahan, kecamatan, kabKota, kodePos), new ArrayList<>(dipilih(sesi)));
            sesi.removeAttribute(KBLI_SESI);
            return "redirect:/umk/ringkasan/" + p.getNomorPermohonan();
        } catch (PelanggaranAturan e) {
            ra.addFlashAttribute("pesanGalat", e.getMessage());
            ra.addFlashAttribute("isian", Map.of("nama", nilai(nama), "modalDasar", modalDasar, "modalDisetor", modalDisetor, "jalan", jalan,
                    "kelurahan", kelurahan, "kecamatan", kecamatan, "kabKota", kabKota, "kodePos", kodePos));
            return "redirect:/umk/modal" + (nomor != null && !nomor.isBlank() ? "?nomor=" + nomor : "");
        }
    }

    // ------------------------------------------------------------------ M4 ringkasan dan bayar, M5 selesai

    @GetMapping("/ringkasan/{nomor}")
    public String ringkasan(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor, Model m) {
        Permohonan p = kueri.permohonanMilik(nomor, u.getIdPengguna());
        if (p.getStatusPermohonan() == StatusPermohonan.DISAHKAN) {
            return "redirect:/umk/selesai/" + nomor;
        }
        Perseroan s = kueri.perseroan(p.getIdPerseroan());
        m.addAttribute("p", p);
        m.addAttribute("s", s);
        m.addAttribute("kbli", kueri.kbli(s.getIdPerseroan()));
        m.addAttribute("cek", p.getStatusPermohonan() == StatusPermohonan.DRAF ? pengajuan.periksaKesiapan(nomor) : List.of());
        m.addAttribute("tagihan", pnbp.tagihanAktif(pnbp.tagihanPermohonan(nomor)).orElse(null));
        m.addAttribute("tarif", pnbp.tarifTunggal("PT_PERORANGAN"));
        m.addAttribute("versi", versi(p));
        m.addAttribute("pantau", !p.getStatusPermohonan().selesai() && p.getStatusPermohonan() != StatusPermohonan.DRAF
                && p.getStatusPermohonan() != StatusPermohonan.DIKEMBALIKAN);
        verifikasi.keputusanTerakhir(nomor).filter(Verifikasi::isFinal).ifPresent(v -> m.addAttribute("keputusan", v));
        return "umk/ringkasan";
    }

    @PostMapping("/ringkasan/{nomor}/ajukan")
    public String ajukan(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor,
            @RequestParam(defaultValue = "false") boolean setuju, RedirectAttributes ra) {
        try {
            if (!setuju) {
                throw new PelanggaranAturan("Centang pernyataan bahwa data yang Anda isi benar.");
            }
            pengajuan.ajukanPtPerorangan(nomor, u.getIdPengguna());
            ra.addFlashAttribute("pesanSukses", "Pendaftaran diajukan. NIK dan NPWP Anda sedang diperiksa; kode billing muncul sebentar lagi.");
        } catch (PelanggaranAturan e) {
            ra.addFlashAttribute("pesanGalat", e.getMessage());
        }
        return "redirect:/umk/ringkasan/" + nomor;
    }

    @GetMapping("/versi/{nomor}")
    @ResponseBody
    public Map<String, String> versiJson(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor) {
        return Map.of("versi", versi(kueri.permohonanMilik(nomor, u.getIdPengguna())));
    }

    @GetMapping("/selesai/{nomor}")
    public String selesai(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor, Model m) {
        Permohonan p = kueri.permohonanMilik(nomor, u.getIdPengguna());
        if (p.getStatusPermohonan() != StatusPermohonan.DISAHKAN) {
            return "redirect:/umk/ringkasan/" + nomor;
        }
        m.addAttribute("p", p);
        m.addAttribute("s", kueri.perseroan(p.getIdPerseroan()));
        m.addAttribute("sk", dokumen.skUntukPermohonan(nomor).orElse(null));
        return "umk/selesai";
    }

    @GetMapping("/permohonan/{nomor}/sertifikat.pdf")
    public ResponseEntity<byte[]> sertifikat(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor) {
        kueri.permohonanMilik(nomor, u.getIdPengguna());
        SkPengesahan sk = dokumen.skUntukPermohonan(nomor).orElseThrow(() -> new DataTidakDitemukan("Sertifikat belum terbit."));
        byte[] isi = dokumen.isiSk(nomor).orElseThrow(() -> new DataTidakDitemukan("Berkas sertifikat tidak ditemukan."));
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).header(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename("Sertifikat-" + sk.getNomorSk().replaceAll("[^A-Za-z0-9]+", "-") + ".pdf").build().toString())
                .body(isi);
    }

    @GetMapping("/permohonan/{nomor}/nib.txt")
    public ResponseEntity<byte[]> nib(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor) {
        Permohonan p = kueri.permohonanMilik(nomor, u.getIdPengguna());
        Perseroan s = kueri.perseroan(p.getIdPerseroan());
        String isi = "Nama perseroan : " + s.getNamaPerseroan() + "\r\nNomor Induk Berusaha (NIB) : " + (s.getNib() == null ? "-" : s.getNib())
                + "\r\nSumber : SABH / AHU-Sinergi (prototipe, data simulasi)\r\n";
        return ResponseEntity.ok().contentType(new MediaType("text", "plain", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("NIB-" + nomor + ".txt").build().toString())
                .body(isi.getBytes(StandardCharsets.UTF_8));
    }

    // ------------------------------------------------------------------ bantuan

    @SuppressWarnings("unchecked")
    private static Set<String> dipilih(HttpSession sesi) {
        Object o = sesi.getAttribute(KBLI_SESI);
        if (o instanceof Set<?> s) {
            return (Set<String>) s;
        }
        Set<String> baru = new LinkedHashSet<>();
        sesi.setAttribute(KBLI_SESI, baru);
        return baru;
    }

    private Permohonan draf(PenggunaMasuk u, String nomor) {
        Permohonan p = kueri.permohonanMilik(nomor, u.getIdPengguna());
        if (p.getStatusPermohonan() != StatusPermohonan.DRAF && p.getStatusPermohonan() != StatusPermohonan.DIKEMBALIKAN) {
            throw new PelanggaranAturan("Pendaftaran " + nomor + " sudah diajukan sehingga datanya terkunci.");
        }
        return p;
    }

    private Pengguna pengguna(PenggunaMasuk u) {
        return akun.pengguna(u.getIdPengguna()).orElseThrow(() -> new DataTidakDitemukan("Akun tidak ditemukan."));
    }

    private String versi(Permohonan p) {
        StringBuilder sb = new StringBuilder(p.getStatusPermohonan().name());
        pnbp.tagihanPermohonan(p.getNomorPermohonan()).forEach(t -> sb.append('|').append(t.getStatusBayar()));
        dokumen.skUntukPermohonan(p.getNomorPermohonan()).ifPresent(x -> sb.append("|SK"));
        if (kueri.perseroan(p.getIdPerseroan()).getNib() != null) {
            sb.append("|NIB");
        }
        return Integer.toHexString(sb.toString().hashCode());
    }

    private static String nilai(String s) {
        return s == null ? "" : s;
    }

    /** Dipakai templat untuk menampilkan tagihan. */
    public static boolean lunas(TagihanPnbp t) {
        return t != null && t.isLunas();
    }
}
