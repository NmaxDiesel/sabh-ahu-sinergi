package id.go.ahu.sabh.web.notaris;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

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
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import id.go.ahu.sabh.akun.LayananAkun;
import id.go.ahu.sabh.akun.Notaris;
import id.go.ahu.sabh.akun.PenggunaMasuk;
import id.go.ahu.sabh.bersama.util.DataTidakDitemukan;
import id.go.ahu.sabh.bersama.util.Format;
import id.go.ahu.sabh.bersama.util.PelanggaranAturan;
import id.go.ahu.sabh.bersama.util.TautanPublik;
import id.go.ahu.sabh.bersama.util.Wilayah;
import id.go.ahu.sabh.dokumen.LayananDokumen;
import id.go.ahu.sabh.dokumen.RepositoriDokumen;
import id.go.ahu.sabh.dokumen.SkPengesahan;
import id.go.ahu.sabh.nama.LayananNama;
import id.go.ahu.sabh.nama.PemesananNama;
import id.go.ahu.sabh.pengajuan.Akta;
import id.go.ahu.sabh.pengajuan.KriteriaBo;
import id.go.ahu.sabh.pengajuan.KueriPermohonan;
import id.go.ahu.sabh.pengajuan.LayananPengajuan;
import id.go.ahu.sabh.pengajuan.MesinAturanBisnis;
import id.go.ahu.sabh.pengajuan.Permohonan;
import id.go.ahu.sabh.pengajuan.Perseroan;
import id.go.ahu.sabh.pengajuan.StatusPermohonan;
import id.go.ahu.sabh.pnbp.LayananPnbp;
import id.go.ahu.sabh.pnbp.TagihanPnbp;
import id.go.ahu.sabh.verifikasi.LayananVerifikasi;
import id.go.ahu.sabh.verifikasi.Verifikasi;
import id.go.ahu.sabh.web.Angka;
import id.go.ahu.sabh.web.Langkah;
import id.go.ahu.sabh.web.Remah;
import id.go.ahu.sabh.web.RiwayatProses;

/** Portal notaris: dasbor (N2), wizard pendirian PT (N3 sampai N7), status permohonan (N8), dan daftar pendukung. */
@Controller
@RequestMapping("/notaris")
public class NotarisController {

    private static final String DASAR = "/notaris/permohonan/";

    /** Baris tabel permohonan beserta tindak lanjut yang disarankan. */
    public record Baris(Permohonan permohonan, Perseroan perseroan, String tindakan, String tautan, String keterangan) {
    }

    /** Butir pengingat di dasbor. */
    public record Pengingat(String ikon, String warna, String judul, String isi, String tautan) {
    }

    private final KueriPermohonan kueri;
    private final LayananPengajuan pengajuan;
    private final LayananPnbp pnbp;
    private final LayananNama nama;
    private final LayananDokumen dokumen;
    private final RepositoriDokumen repositori;
    private final LayananVerifikasi verifikasi;
    private final LayananAkun akun;
    private final RiwayatProses riwayat;
    private final TautanPublik tautan;
    private final Format fmt;
    private final Clock jam;

    public NotarisController(KueriPermohonan kueri, LayananPengajuan pengajuan, LayananPnbp pnbp, LayananNama nama,
            LayananDokumen dokumen, RepositoriDokumen repositori, LayananVerifikasi verifikasi, LayananAkun akun,
            RiwayatProses riwayat, TautanPublik tautan, Format fmt, Clock jam) {
        this.kueri = kueri;
        this.pengajuan = pengajuan;
        this.pnbp = pnbp;
        this.nama = nama;
        this.dokumen = dokumen;
        this.repositori = repositori;
        this.verifikasi = verifikasi;
        this.akun = akun;
        this.riwayat = riwayat;
        this.tautan = tautan;
        this.fmt = fmt;
        this.jam = jam;
    }

    // ================================================================== dasbor (N2)

    @GetMapping
    public String dasbor(@AuthenticationPrincipal PenggunaMasuk u, Model m) {
        List<Permohonan> semua = kueri.milik(u.getIdPengguna());
        Map<String, Perseroan> ps = kueri.perseroanUntuk(semua);
        Instant sekarang = Instant.now(jam);

        List<Permohonan> draf = berstatus(semua, StatusPermohonan.DRAF);
        long drafLama = draf.stream().filter(p -> p.getDiperbaruiPada().isBefore(sekarang.minus(Duration.ofDays(7)))).count();
        List<Permohonan> bayar = berstatus(semua, StatusPermohonan.MENUNGGU_PEMBAYARAN);
        Optional<Instant> billingTerdekat = bayar.stream().flatMap(p -> pnbp.tagihanAktif(pnbp.tagihanPermohonan(p.getNomorPermohonan())).stream())
                .map(TagihanPnbp::getTanggalKedaluwarsa).min(Comparator.naturalOrder());
        List<Permohonan> verif = semua.stream().filter(p -> p.getStatusPermohonan() == StatusPermohonan.DALAM_VERIFIKASI
                || p.getStatusPermohonan() == StatusPermohonan.DIAJUKAN).toList();
        Optional<Duration> sisaTerdekat = berstatus(semua, StatusPermohonan.DALAM_VERIFIKASI).stream().map(verifikasi::sisaSla)
                .min(Comparator.naturalOrder());
        YearMonth bulanIni = YearMonth.now(jam);
        long skBulanIni = semua.stream().filter(p -> p.getStatusPermohonan() == StatusPermohonan.DISAHKAN && p.getTanggalSelesai() != null
                && YearMonth.from(p.getTanggalSelesai().atZone(jam.getZone())).equals(bulanIni)).count();
        long skBulanLalu = semua.stream().filter(p -> p.getStatusPermohonan() == StatusPermohonan.DISAHKAN && p.getTanggalSelesai() != null
                && YearMonth.from(p.getTanggalSelesai().atZone(jam.getZone())).equals(bulanIni.minusMonths(1))).count();
        long perluTindakan = semua.stream().filter(p -> p.getStatusPermohonan() == StatusPermohonan.DRAF
                || p.getStatusPermohonan() == StatusPermohonan.DIKEMBALIKAN || p.getStatusPermohonan() == StatusPermohonan.MENUNGGU_PEMBAYARAN).count();

        m.addAttribute("jumlahDraf", draf.size());
        m.addAttribute("drafLama", drafLama);
        m.addAttribute("jumlahBayar", bayar.size());
        m.addAttribute("billingTerdekat", billingTerdekat.orElse(null));
        m.addAttribute("jumlahVerifikasi", verif.size());
        m.addAttribute("sisaTerdekat", sisaTerdekat.orElse(null));
        m.addAttribute("skBulanIni", skBulanIni);
        m.addAttribute("skBulanLalu", skBulanLalu);
        m.addAttribute("namaBulanLalu", fmt.namaBulan(bulanIni.minusMonths(1).getMonthValue()));
        m.addAttribute("perluTindakan", perluTindakan);
        m.addAttribute("terbaru", semua.stream().limit(6).map(p -> baris(p, ps.get(p.getIdPerseroan()))).toList());
        m.addAttribute("pengingat", pengingat(u, semua));
        m.addAttribute("remah", Remah.dari("Beranda", null));
        return "notaris/dasbor";
    }

    @GetMapping("/permohonan")
    public String daftar(@AuthenticationPrincipal PenggunaMasuk u, @RequestParam(required = false) String status, Model m) {
        List<Permohonan> semua = kueri.milik(u.getIdPengguna());
        Map<String, Perseroan> ps = kueri.perseroanUntuk(semua);
        List<Permohonan> tampil = status == null || status.isBlank() ? semua
                : semua.stream().filter(p -> p.getStatusPermohonan().name().equals(status)).toList();
        Map<StatusPermohonan, Long> jumlah = semua.stream().collect(Collectors.groupingBy(Permohonan::getStatusPermohonan,
                () -> new java.util.EnumMap<>(StatusPermohonan.class), Collectors.counting()));
        m.addAttribute("baris", tampil.stream().map(p -> baris(p, ps.get(p.getIdPerseroan()))).toList());
        m.addAttribute("jumlahPerStatus", jumlah);
        m.addAttribute("jumlahSemua", semua.size());
        m.addAttribute("status", status);
        m.addAttribute("remah", Remah.dari("Permohonan saya", null));
        return "notaris/daftar";
    }

    @GetMapping("/pembayaran")
    public String pembayaran(@AuthenticationPrincipal PenggunaMasuk u, Model m) {
        List<Permohonan> semua = kueri.milik(u.getIdPengguna());
        Map<String, Perseroan> ps = kueri.perseroanUntuk(semua);
        Map<String, Permohonan> perPermohonan = new LinkedHashMap<>();
        Map<String, Permohonan> perPemesanan = new LinkedHashMap<>();
        semua.forEach(p -> {
            perPermohonan.put(p.getNomorPermohonan(), p);
            if (p.getNomorPemesanan() != null) {
                perPemesanan.put(p.getNomorPemesanan(), p);
            }
        });
        List<TagihanPnbp> tagihan = new ArrayList<>(pnbp.tagihanMilik(perPermohonan.keySet(), perPemesanan.keySet()));
        tagihan.sort(Comparator.comparing(TagihanPnbp::getTanggalTerbit).reversed());
        Map<String, String> namaPerseroan = new LinkedHashMap<>();
        Map<String, String> nomorTerkait = new LinkedHashMap<>();
        for (TagihanPnbp t : tagihan) {
            Permohonan p = t.getNomorPermohonan() != null ? perPermohonan.get(t.getNomorPermohonan()) : perPemesanan.get(t.getNomorPemesanan());
            if (p != null) {
                namaPerseroan.put(t.getKodeBilling(), ps.get(p.getIdPerseroan()).getNamaPerseroan());
                nomorTerkait.put(t.getKodeBilling(), p.getNomorPermohonan());
            }
        }
        m.addAttribute("tagihan", tagihan);
        m.addAttribute("namaPerseroan", namaPerseroan);
        m.addAttribute("nomorTerkait", nomorTerkait);
        m.addAttribute("tarif", pnbp.semuaTarif());
        m.addAttribute("remah", Remah.dari("Pembayaran PNBP", null));
        return "notaris/pembayaran";
    }

    @GetMapping("/tte")
    public String tte(@AuthenticationPrincipal PenggunaMasuk u, Model m) {
        Notaris n = notaris(u);
        m.addAttribute("notaris", n);
        m.addAttribute("berlaku", n.sertifikatBerlaku(LocalDate.now(jam)));
        m.addAttribute("sisaHari", java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(jam), n.getTanggalAkhirSertifikat()));
        m.addAttribute("telepon", akun.teleponNotaris(n.getNomorSkNotaris()));
        m.addAttribute("remah", Remah.dari("Tanda tangan elektronik", null));
        return "notaris/tte";
    }

    // ================================================================== wizard pendirian (N3 sampai N7)

    @GetMapping("/pendirian/baru")
    public String formBaru(Model m) {
        if (!m.containsAttribute("namaUsulan")) {
            m.addAttribute("namaUsulan", "");
            m.addAttribute("singkatan", "");
        }
        m.addAttribute("tarifNama", pnbp.tarifTunggal("PEMESANAN_NAMA"));
        m.addAttribute("langkah", langkahBaru());
        m.addAttribute("remah", Remah.dari("Pendirian PT", null, "Pemesanan nama", null));
        return "notaris/nama";
    }

    @PostMapping("/pendirian/baru")
    public String pesanNama(@AuthenticationPrincipal PenggunaMasuk u, @RequestParam String nama,
            @RequestParam(required = false) String singkatan, RedirectAttributes ra) {
        try {
            Permohonan p = pengajuan.mulaiPendirian(u.getIdPengguna(), nama, singkatan == null || singkatan.isBlank() ? null : singkatan.trim());
            ra.addFlashAttribute("pesanSukses", "Nama berhasil dipesan dan draf " + p.getNomorPermohonan()
                    + " dibuat. Kode billing PNBP nama sedang diterbitkan oleh SIMPONI.");
            return "redirect:" + DASAR + p.getNomorPermohonan() + "/pembayaran";
        } catch (PelanggaranAturan e) {
            ra.addFlashAttribute("pesanGalat", e.getMessage());
            ra.addFlashAttribute("namaUsulan", nama);
            ra.addFlashAttribute("singkatan", singkatan);
            return "redirect:/notaris/pendirian/baru";
        }
    }

    @GetMapping("/permohonan/{nomor}")
    public String buka(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor, Model m) {
        Permohonan p = kueri.permohonanMilik(nomor, u.getIdPengguna());
        if (p.getStatusPermohonan() == StatusPermohonan.DRAF) {
            Perseroan s = kueri.perseroan(p.getIdPerseroan());
            Map<String, Boolean> lulus = kodeLulus(nomor);
            if (!namaLunas(p)) {
                return "redirect:" + DASAR + nomor + "/pembayaran";
            }
            if (!dataLengkap(lulus, s)) {
                return "redirect:" + DASAR + nomor + "/data";
            }
            if (!Boolean.TRUE.equals(lulus.get("BR-15"))) {
                return "redirect:" + DASAR + nomor + "/pemilik-manfaat";
            }
            return "redirect:" + DASAR + nomor + "/tinjau";
        }
        return status(u, p, m);
    }

    @GetMapping("/permohonan/{nomor}/nama")
    public String langkahNama(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor, Model m) {
        Permohonan p = muat(u, nomor, m, 0);
        m.addAttribute("pemesanan", nama.pemesanan(p.getNomorPemesanan()).orElse(null));
        m.addAttribute("tarifNama", pnbp.tarifTunggal("PEMESANAN_NAMA"));
        return "notaris/nama";
    }

    @GetMapping("/permohonan/{nomor}/pembayaran")
    public String langkahBayar(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor, Model m) {
        Permohonan p = muat(u, nomor, m, 1);
        List<TagihanPnbp> tagihan = pnbp.tagihanPemesanan(p.getNomorPemesanan());
        m.addAttribute("tagihan", tagihan.isEmpty() ? null : tagihan.get(tagihan.size() - 1));
        m.addAttribute("lunas", pnbp.lunas(tagihan));
        m.addAttribute("pemesanan", nama.pemesanan(p.getNomorPemesanan()).orElse(null));
        return "notaris/pembayaran-nama";
    }

    @GetMapping("/permohonan/{nomor}/data")
    public String langkahData(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor,
            @RequestParam(name = "cari_kbli", required = false) String cariKbli, Model m) {
        Permohonan p = muat(u, nomor, m, 2);
        Perseroan s = kueri.perseroan(p.getIdPerseroan());
        m.addAttribute("pengurus", kueri.pengurus(s.getIdPerseroan()));
        m.addAttribute("saham", kueri.saham(s.getIdPerseroan()));
        m.addAttribute("kbli", kueri.kbli(s.getIdPerseroan()));
        m.addAttribute("akta", kueri.akta(nomor).orElse(null));
        m.addAttribute("infoAkta", kueri.akta(nomor).flatMap(a -> repositori.info(a.getLokasiBerkas())).orElse(null));
        m.addAttribute("wilayah", Wilayah.urutNama());
        m.addAttribute("cariKbli", cariKbli);
        if (cariKbli != null && !cariKbli.isBlank()) {
            m.addAttribute("hasilKbli", kueri.cariKbli(cariKbli.trim()));
        }
        long lembar = kueri.saham(s.getIdPerseroan()).stream().mapToLong(KueriPermohonan.BarisSaham::lembar).sum();
        m.addAttribute("totalLembar", lembar);
        m.addAttribute("totalNilai", kueri.saham(s.getIdPerseroan()).stream().map(KueriPermohonan.BarisSaham::nilai)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add));
        m.addAttribute("menungguPadan", kueri.pengurus(s.getIdPerseroan()).stream()
                .anyMatch(o -> o.statusPadan().name().equals("DIANTREKAN") || o.statusPadan().name().equals("BELUM_DIPERIKSA")));
        return "notaris/data";
    }

    @PostMapping("/permohonan/{nomor}/data")
    public String simpanData(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor, @RequestParam String kabKota,
            @RequestParam String jalan, @RequestParam String kelurahan, @RequestParam String kecamatan, @RequestParam String kodePos,
            @RequestParam String modalDasar, @RequestParam String modalDisetor, @RequestParam String nilaiNominal, RedirectAttributes ra) {
        Map<String, String> masukan = isian("kabKota", kabKota, "jalan", jalan, "kelurahan", kelurahan, "kecamatan", kecamatan,
                "kodePos", kodePos, "modalDasar", modalDasar, "modalDisetor", modalDisetor, "nilaiNominal", nilaiNominal);
        return jalankan(ra, nomor, "data-perseroan", "Data perseroan disimpan.", masukan, () -> pengajuan.simpanDataPerseroan(nomor, u.getIdPengguna(),
                new LayananPengajuan.DataPerseroanMasukan(kabKota, jalan, kelurahan, kecamatan, kodePos, Angka.rupiah(modalDasar, "Modal dasar"),
                        Angka.rupiah(modalDisetor, "Modal disetor"), Angka.rupiah(nilaiNominal, "Nilai nominal per lembar saham"))));
    }

    @PostMapping("/permohonan/{nomor}/pengurus")
    public String tambahPengurus(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor, @RequestParam String nik,
            @RequestParam String nama, @RequestParam String jabatan, RedirectAttributes ra) {
        return jalankan(ra, nomor, "pengurus", "Pengurus ditambahkan. Pemadanan NIK ke Dukcapil berjalan otomatis.",
                isian("nik", nik, "nama", nama, "jabatan", jabatan), () -> pengajuan.tambahPengurus(nomor, u.getIdPengguna(), nik.trim(), nama.trim(), jabatan));
    }

    @PostMapping("/permohonan/{nomor}/pengurus/hapus")
    public String hapusPengurus(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor, @RequestParam String nik,
            @RequestParam String jabatan, RedirectAttributes ra) {
        return jalankan(ra, nomor, "pengurus", "Pengurus dihapus.", () -> pengajuan.hapusPengurus(nomor, u.getIdPengguna(), nik, jabatan));
    }

    @PostMapping("/permohonan/{nomor}/saham")
    public String tambahSaham(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor, @RequestParam String nik,
            @RequestParam String nama, @RequestParam String lembar, RedirectAttributes ra) {
        return jalankan(ra, nomor, "saham", "Pemegang saham disimpan.", isian("nik", nik, "nama", nama, "lembar", lembar),
                () -> pengajuan.tambahPemegangSaham(nomor, u.getIdPengguna(), nik.trim(), nama.trim(), Angka.bulat(lembar, "Jumlah lembar saham")));
    }

    @PostMapping("/permohonan/{nomor}/saham/hapus")
    public String hapusSaham(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor, @RequestParam String nik,
            RedirectAttributes ra) {
        return jalankan(ra, nomor, "saham", "Pemegang saham dihapus.", () -> pengajuan.hapusPemegangSaham(nomor, u.getIdPengguna(), nik));
    }

    @PostMapping("/permohonan/{nomor}/kbli")
    public String tambahKbli(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor, @RequestParam String kode,
            RedirectAttributes ra) {
        return jalankan(ra, nomor, "kbli", "Kegiatan usaha " + kode + " ditambahkan.", () -> pengajuan.tambahKbli(nomor, u.getIdPengguna(), kode.trim()));
    }

    @PostMapping("/permohonan/{nomor}/kbli/hapus")
    public String hapusKbli(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor, @RequestParam String kode,
            RedirectAttributes ra) {
        return jalankan(ra, nomor, "kbli", "Kegiatan usaha " + kode + " dihapus.", () -> pengajuan.hapusKbli(nomor, u.getIdPengguna(), kode));
    }

    @PostMapping("/permohonan/{nomor}/akta")
    public String unggahAkta(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor, @RequestParam String nomorAkta,
            @RequestParam String tanggalAkta, @RequestParam("berkas") MultipartFile berkas, RedirectAttributes ra) {
        return jalankan(ra, nomor, "akta", "Salinan akta diunggah dan disimpan di repositori dokumen.",
                isian("nomorAkta", nomorAkta, "tanggalAkta", tanggalAkta), () -> {
            LocalDate tanggal;
            try {
                tanggal = LocalDate.parse(tanggalAkta);
            } catch (DateTimeParseException e) {
                throw new PelanggaranAturan("Isi tanggal akta dengan benar.");
            }
            if (berkas == null || berkas.isEmpty()) {
                throw new PelanggaranAturan("Pilih berkas PDF salinan akta.");
            }
            try {
                pengajuan.unggahAkta(nomor, u.getIdPengguna(), nomorAkta, tanggal, berkas.getOriginalFilename(), berkas.getBytes());
            } catch (IOException e) {
                throw new PelanggaranAturan("Berkas tidak dapat dibaca. Coba unggah ulang.");
            }
        });
    }

    @PostMapping("/permohonan/{nomor}/akta/contoh")
    public String aktaContoh(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor, RedirectAttributes ra) {
        return jalankan(ra, nomor, "akta", "Akta contoh dibuat dari data yang Anda isi (khusus prototipe).",
                () -> pengajuan.buatAktaContoh(nomor, u.getIdPengguna()));
    }

    @GetMapping("/permohonan/{nomor}/pemilik-manfaat")
    public String langkahBo(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor, Model m) {
        Permohonan p = muat(u, nomor, m, 3);
        Perseroan s = kueri.perseroan(p.getIdPerseroan());
        List<KueriPermohonan.BarisSaham> saham = kueri.saham(s.getIdPerseroan());
        List<KueriPermohonan.BarisBo> bo = kueri.pemilikManfaat(s.getIdPerseroan());
        Map<String, Set<KriteriaBo>> terpilih = new LinkedHashMap<>();
        bo.forEach(b -> terpilih.put(b.nik(), b.kriteria()));
        // Calon: pemegang saham, lalu pemilik manfaat tambahan yang bukan pemegang saham
        Map<String, String> calon = new LinkedHashMap<>();
        Map<String, String> jabatan = new LinkedHashMap<>();
        kueri.pengurus(s.getIdPerseroan()).forEach(o -> jabatan.merge(o.nik(), o.namaJabatan(), (a, b) -> a + ", " + b));
        saham.forEach(x -> calon.put(x.nik(), x.nama()));
        bo.forEach(b -> calon.putIfAbsent(b.nik(), b.nama()));
        List<KueriPermohonan.BarisSaham> disarankan = saham.stream().filter(x -> x.persen().compareTo(new java.math.BigDecimal("25")) > 0).toList();
        Map<String, java.math.BigDecimal> persen = new LinkedHashMap<>();
        saham.forEach(x -> persen.put(x.nik(), x.persen()));
        m.addAttribute("calon", calon);
        m.addAttribute("jabatan", jabatan);
        m.addAttribute("persen", persen);
        m.addAttribute("terpilih", terpilih);
        m.addAttribute("disarankan", disarankan);
        m.addAttribute("kriteria", KriteriaBo.values());
        return "notaris/pemilik-manfaat";
    }

    @PostMapping("/permohonan/{nomor}/pemilik-manfaat")
    public String simpanBo(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor,
            @RequestParam(name = "kriteria", required = false) List<String> kriteria, @RequestParam(defaultValue = "simpan") String lanjut,
            RedirectAttributes ra) {
        Map<String, Set<KriteriaBo>> pilihan = new LinkedHashMap<>();
        if (kriteria != null) {
            for (String k : kriteria) {
                String[] bagian = k.split(":", 2);
                if (bagian.length == 2) {
                    try {
                        pilihan.computeIfAbsent(bagian[0], x -> EnumSet.noneOf(KriteriaBo.class)).add(KriteriaBo.valueOf(bagian[1]));
                    } catch (IllegalArgumentException e) {
                        // nilai kriteria tidak dikenal diabaikan
                    }
                }
            }
        }
        try {
            pengajuan.simpanPemilikManfaat(nomor, u.getIdPengguna(), pilihan);
        } catch (PelanggaranAturan e) {
            ra.addFlashAttribute("pesanGalat", e.getMessage());
            return "redirect:" + DASAR + nomor + "/pemilik-manfaat";
        }
        if ("tinjau".equals(lanjut)) {
            return "redirect:" + DASAR + nomor + "/tinjau";
        }
        ra.addFlashAttribute("pesanSukses", "Pemilik manfaat disimpan.");
        return "redirect:" + DASAR + nomor + "/pemilik-manfaat";
    }

    @PostMapping("/permohonan/{nomor}/pemilik-manfaat/tambah")
    public String tambahBo(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor, @RequestParam String nik,
            @RequestParam String nama, RedirectAttributes ra) {
        try {
            pengajuan.tambahCalonPemilikManfaat(nomor, u.getIdPengguna(), nik.trim(), nama.trim());
            ra.addFlashAttribute("pesanSukses", "Calon pemilik manfaat ditambahkan. Centang kriteria yang terpenuhi, lalu simpan.");
        } catch (PelanggaranAturan e) {
            ra.addFlashAttribute("pesanGalat", e.getMessage());
        }
        return "redirect:" + DASAR + nomor + "/pemilik-manfaat";
    }

    @GetMapping("/permohonan/{nomor}/tinjau")
    public String langkahTinjau(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor, Model m) {
        Permohonan p = muat(u, nomor, m, 4);
        Perseroan s = kueri.perseroan(p.getIdPerseroan());
        List<MesinAturanBisnis.Hasil> cek = pengajuan.periksaKesiapan(nomor);
        m.addAttribute("cek", cek);
        m.addAttribute("siap", cek.stream().allMatch(MesinAturanBisnis.Hasil::lulus));
        m.addAttribute("pengurus", kueri.pengurus(s.getIdPerseroan()));
        m.addAttribute("saham", kueri.saham(s.getIdPerseroan()));
        m.addAttribute("bo", kueri.pemilikManfaat(s.getIdPerseroan()));
        m.addAttribute("kbli", kueri.kbli(s.getIdPerseroan()));
        m.addAttribute("akta", kueri.akta(nomor).orElse(null));
        m.addAttribute("infoAkta", kueri.akta(nomor).flatMap(a -> repositori.info(a.getLokasiBerkas())).orElse(null));
        m.addAttribute("tagihanNama", pnbp.tagihanPemesanan(p.getNomorPemesanan()).stream().filter(TagihanPnbp::isLunas).findFirst().orElse(null));
        Notaris n = notaris(u);
        m.addAttribute("notaris", n);
        m.addAttribute("sertifikatBerlaku", n.sertifikatBerlaku(LocalDate.now(jam)));
        kueri.orangTerkait(s.getIdPerseroan()).stream().filter(o -> o.getWaktuPadanDukcapil() != null)
                .max(Comparator.comparing(id.go.ahu.sabh.pengajuan.Orang::getWaktuPadanDukcapil))
                .ifPresent(o -> m.addAttribute("validasiTerakhir", o));
        return "notaris/tinjau";
    }

    @PostMapping("/permohonan/{nomor}/ajukan")
    public String ajukan(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor, @RequestParam(required = false) String passphrase,
            @RequestParam(defaultValue = "false") boolean setuju, RedirectAttributes ra) {
        try {
            pengajuan.ajukan(nomor, u.getIdPengguna(), passphrase, setuju);
        } catch (PelanggaranAturan e) {
            ra.addFlashAttribute("pesanGalat", e.getMessage());
            return "redirect:" + DASAR + nomor + "/tinjau";
        }
        ra.addFlashAttribute("pesanSukses", "Permohonan ditandatangani dan diajukan. Validasi NIK dan NPWP berjalan otomatis; "
                + "kode billing PNBP terbit setelah validasi selesai.");
        return "redirect:" + DASAR + nomor;
    }

    @PostMapping("/permohonan/{nomor}/batalkan")
    public String batalkan(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor, RedirectAttributes ra) {
        try {
            pengajuan.batalkan(nomor, u.getIdPengguna());
            ra.addFlashAttribute("pesanSukses", "Draf " + nomor + " dibatalkan dan pemesanan namanya dilepas.");
        } catch (PelanggaranAturan e) {
            ra.addFlashAttribute("pesanGalat", e.getMessage());
        }
        return "redirect:/notaris/permohonan";
    }

    /** Dipakai halaman untuk memuat ulang otomatis saat status berubah di latar belakang. */
    @GetMapping("/permohonan/{nomor}/versi")
    @ResponseBody
    public Map<String, String> versi(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor) {
        return Map.of("versi", versiData(kueri.permohonanMilik(nomor, u.getIdPengguna())));
    }

    @GetMapping("/permohonan/{nomor}/sk.pdf")
    public ResponseEntity<byte[]> unduhSk(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor) {
        kueri.permohonanMilik(nomor, u.getIdPengguna());
        SkPengesahan sk = dokumen.skUntukPermohonan(nomor).orElseThrow(() -> new DataTidakDitemukan("SK belum terbit."));
        byte[] isi = dokumen.isiSk(nomor).orElseThrow(() -> new DataTidakDitemukan("Berkas SK tidak ditemukan."));
        return pdf(isi, "SK-" + sk.getNomorSk().replaceAll("[^A-Za-z0-9]+", "-") + ".pdf");
    }

    @GetMapping("/permohonan/{nomor}/akta.pdf")
    public ResponseEntity<byte[]> unduhAkta(@AuthenticationPrincipal PenggunaMasuk u, @PathVariable String nomor) {
        kueri.permohonanMilik(nomor, u.getIdPengguna());
        Akta a = kueri.akta(nomor).orElseThrow(() -> new DataTidakDitemukan("Akta belum diunggah."));
        byte[] isi = repositori.isi(a.getLokasiBerkas()).orElseThrow(() -> new DataTidakDitemukan("Berkas akta tidak ditemukan."));
        return pdf(isi, "Akta-" + nomor + ".pdf");
    }

    // ================================================================== status (N8)

    private String status(PenggunaMasuk u, Permohonan p, Model m) {
        Perseroan s = kueri.perseroan(p.getIdPerseroan());
        String nomor = p.getNomorPermohonan();
        m.addAttribute("p", p);
        m.addAttribute("s", s);
        m.addAttribute("langkah", langkahStatus(p));
        m.addAttribute("riwayat", riwayat.untuk(nomor, p.getNomorPemesanan(), u.getNamaLengkap()));
        m.addAttribute("versi", versiData(p));
        m.addAttribute("pantau", !p.getStatusPermohonan().selesai() && p.getStatusPermohonan() != StatusPermohonan.DIKEMBALIKAN);
        Optional<SkPengesahan> sk = dokumen.skUntukPermohonan(nomor);
        sk.ifPresent(x -> {
            m.addAttribute("sk", x);
            m.addAttribute("tautanVerifikasi", tautan.verifikasiSk(x.getNomorSk()));
        });
        m.addAttribute("tagihan", pnbp.tagihanAktif(pnbp.tagihanPermohonan(nomor)).orElse(null));
        m.addAttribute("tagihanLunas", pnbp.tagihanPermohonan(nomor).stream().filter(TagihanPnbp::isLunas).findFirst().orElse(null));
        Optional<Verifikasi> keputusan = verifikasi.keputusanTerakhir(nomor);
        keputusan.ifPresent(v -> m.addAttribute("keputusan", v));
        if (p.getStatusPermohonan() == StatusPermohonan.DALAM_VERIFIKASI) {
            m.addAttribute("sisaSla", verifikasi.sisaSla(p));
        }
        if (p.getStatusPermohonan() == StatusPermohonan.DISAHKAN && p.getTanggalDiajukan() != null && sk.isPresent()) {
            m.addAttribute("durasiTotal", Duration.between(verifikasi.mulaiSla(p), sk.get().getTanggalSk()));
            m.addAttribute("durasiKerja", id.go.ahu.sabh.bersama.util.JamKerja.durasiKerja(
                    verifikasi.mulaiSla(p).atZone(jam.getZone()), sk.get().getTanggalSk().atZone(jam.getZone())));
        }
        m.addAttribute("remah", Remah.dari("Permohonan saya", "/notaris/permohonan", nomor, null));
        m.addAttribute("menu", "permohonan");
        return "notaris/status";
    }

    // ================================================================== bantuan

    private Permohonan muat(PenggunaMasuk u, String nomor, Model m, int langkahKe) {
        Permohonan p = kueri.permohonanMilik(nomor, u.getIdPengguna());
        if (p.getStatusPermohonan() != StatusPermohonan.DRAF && p.getStatusPermohonan() != StatusPermohonan.DIKEMBALIKAN) {
            throw new PelanggaranAturan("Permohonan " + nomor + " sudah diajukan sehingga datanya terkunci. Lihat statusnya di menu Permohonan saya.");
        }
        Perseroan s = kueri.perseroan(p.getIdPerseroan());
        m.addAttribute("p", p);
        m.addAttribute("s", s);
        m.addAttribute("langkah", langkahDraf(p, s, langkahKe));
        m.addAttribute("langkahKe", langkahKe + 1);
        m.addAttribute("versi", versiData(p));
        String[] judul = {"Pemesanan nama", "Pembayaran PNBP", "Data perseroan", "Pemilik manfaat", "Tinjau dan TTE"};
        m.addAttribute("remah", Remah.dari("Pendirian PT", DASAR + nomor, judul[langkahKe], null));
        m.addAttribute("menu", "pendirian");
        if (p.getStatusPermohonan() == StatusPermohonan.DIKEMBALIKAN) {
            verifikasi.keputusanTerakhir(nomor).ifPresent(v -> m.addAttribute("keputusan", v));
        }
        m.addAttribute("tersimpan", p.getDiperbaruiPada());
        return p;
    }

    private List<Langkah> langkahBaru() {
        return List.of(new Langkah("Pemesanan nama", "Sedang diisi", "aktif", null), new Langkah("Pembayaran PNBP", "", "", null),
                new Langkah("Data perseroan", "", "", null), new Langkah("Pemilik manfaat", "", "", null),
                new Langkah("Tinjau dan TTE", "", "", null), new Langkah("SK terbit", "", "", null));
    }

    private List<Langkah> langkahDraf(Permohonan p, Perseroan s, int aktif) {
        String n = DASAR + p.getNomorPermohonan();
        Map<String, Boolean> lulus = kodeLulus(p.getNomorPermohonan());
        boolean adaTagihan = !pnbp.tagihanPemesanan(p.getNomorPemesanan()).isEmpty();
        boolean[] selesai = {true, namaLunas(p), dataLengkap(lulus, s), Boolean.TRUE.equals(lulus.get("BR-15")), false};
        String[] judul = {"Pemesanan nama", "Pembayaran PNBP", "Data perseroan", "Pemilik manfaat", "Tinjau dan TTE"};
        String[] url = {n + "/nama", n + "/pembayaran", n + "/data", n + "/pemilik-manfaat", n + "/tinjau"};
        List<Langkah> hasil = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            String kelas;
            String ket;
            if (i == aktif) {
                kelas = "aktif";
                ket = "Sedang diisi";
            } else if (selesai[i]) {
                kelas = "selesai";
                ket = "Selesai";
            } else if (i == 1 && adaTagihan) {
                kelas = "menunggu";
                ket = "Menunggu bayar";
            } else {
                kelas = "";
                ket = i == 2 && p.getStatusPermohonan() == StatusPermohonan.DIKEMBALIKAN ? "Perlu perbaikan" : "";
            }
            hasil.add(new Langkah(judul[i], ket, kelas, url[i]));
        }
        hasil.add(new Langkah("SK terbit", "", "", null));
        return hasil;
    }

    private List<Langkah> langkahStatus(Permohonan p) {
        StatusPermohonan st = p.getStatusPermohonan();
        List<Langkah> hasil = new ArrayList<>();
        String[] judul = {"Pemesanan nama", "Pembayaran PNBP", "Data perseroan", "Pemilik manfaat", "Tinjau dan TTE"};
        boolean perorangan = kueri.perseroan(p.getIdPerseroan()).isPerorangan();
        if (perorangan) {
            judul = new String[] {"Kegiatan usaha", "Modal dan alamat", "Ringkasan", "Pembayaran", "Pemeriksaan otomatis"};
        }
        boolean ditolak = st == StatusPermohonan.DITOLAK || st == StatusPermohonan.DIBATALKAN;
        for (int i = 0; i < 5; i++) {
            String kelas = "selesai";
            String ket = "Selesai";
            if (perorangan && i == 3 && st == StatusPermohonan.MENUNGGU_PEMBAYARAN) {
                kelas = "menunggu";
                ket = "Menunggu bayar";
            }
            if (perorangan && i == 4 && (st == StatusPermohonan.DIAJUKAN || st == StatusPermohonan.MENUNGGU_PEMBAYARAN)) {
                kelas = st == StatusPermohonan.DIAJUKAN ? "aktif" : "";
                ket = st == StatusPermohonan.DIAJUKAN ? "Berjalan" : "";
            }
            hasil.add(new Langkah(judul[i], ket, kelas, null));
        }
        String kelas6 = switch (st) {
            case DISAHKAN -> "selesai";
            case DITOLAK, DIBATALKAN -> "";
            case MENUNGGU_PEMBAYARAN -> "menunggu";
            default -> "aktif";
        };
        String ket6 = switch (st) {
            case DISAHKAN -> "Selesai";
            case DITOLAK -> "Ditolak";
            case DIBATALKAN -> "Dibatalkan";
            case MENUNGGU_PEMBAYARAN -> "Menunggu PNBP";
            case DIKEMBALIKAN -> "Perlu perbaikan";
            case DISETUJUI -> "SK sedang terbit";
            default -> "Diproses";
        };
        if (ditolak) {
            kelas6 = "";
        }
        hasil.add(new Langkah("SK terbit", ket6, kelas6, null));
        return hasil;
    }

    private Map<String, Boolean> kodeLulus(String nomor) {
        Map<String, Boolean> hasil = new LinkedHashMap<>();
        for (MesinAturanBisnis.Hasil h : pengajuan.periksaKesiapan(nomor)) {
            hasil.merge(h.kode(), h.lulus(), Boolean::logicalAnd);
        }
        return hasil;
    }

    private static boolean dataLengkap(Map<String, Boolean> lulus, Perseroan s) {
        for (String k : List.of("DATA", "BR-13", "BR-14", "BR-12", "BR-16", "BR-17")) {
            if (lulus.containsKey(k) && !lulus.get(k)) {
                return false;
            }
        }
        return s.getModalDasar() != null;
    }

    private boolean namaLunas(Permohonan p) {
        return p.getNomorPemesanan() == null || pnbp.lunas(pnbp.tagihanPemesanan(p.getNomorPemesanan()));
    }

    private String versiData(Permohonan p) {
        StringBuilder sb = new StringBuilder(p.getStatusPermohonan().name());
        sb.append('|').append(p.getDiperbaruiPada());
        pnbp.tagihanPermohonan(p.getNomorPermohonan()).forEach(t -> sb.append('|').append(t.getStatusBayar()));
        if (p.getNomorPemesanan() != null) {
            pnbp.tagihanPemesanan(p.getNomorPemesanan()).forEach(t -> sb.append('|').append(t.getStatusBayar()));
        }
        kueri.orangTerkait(p.getIdPerseroan()).forEach(o -> sb.append('|').append(o.getStatusPadanDukcapil()).append(o.getStatusKswp()));
        dokumen.skUntukPermohonan(p.getNomorPermohonan()).ifPresent(x -> sb.append("|SK"));
        Perseroan s = kueri.perseroan(p.getIdPerseroan());
        if (s.getNib() != null) {
            sb.append("|NIB");
        }
        return Integer.toHexString(sb.toString().hashCode());
    }

    private Baris baris(Permohonan p, Perseroan s) {
        String n = DASAR + p.getNomorPermohonan();
        return switch (p.getStatusPermohonan()) {
            case DRAF -> new Baris(p, s, "Lanjutkan pengisian", n, null);
            case DIKEMBALIKAN -> new Baris(p, s, "Perbaiki dan ajukan ulang", n, null);
            case MENUNGGU_PEMBAYARAN -> new Baris(p, s, "Lihat billing", n, null);
            case DIAJUKAN -> new Baris(p, s, null, null, "Validasi NIK dan NPWP berjalan");
            case DALAM_VERIFIKASI -> {
                Duration sisa = verifikasi.sisaSla(p);
                yield new Baris(p, s, null, null, sisa.isNegative() ? "Melewati target layanan" : "Sisa waktu " + fmt.durasi(sisa));
            }
            case DISETUJUI -> new Baris(p, s, null, null, "SK sedang diterbitkan");
            case DISAHKAN -> new Baris(p, s, "Unduh SK", n + "/sk.pdf", null);
            case DITOLAK -> new Baris(p, s, "Lihat alasan", n, null);
            case DIBATALKAN -> new Baris(p, s, null, null, "Dibatalkan " + fmt.tanggalPendek(p.getDiperbaruiPada()));
        };
    }

    private List<Pengingat> pengingat(PenggunaMasuk u, List<Permohonan> semua) {
        List<Pengingat> hasil = new ArrayList<>();
        Notaris n = notaris(u);
        LocalDate hariIni = LocalDate.now(jam);
        if (!n.sertifikatBerlaku(hariIni)) {
            hasil.add(new Pengingat("triangle-alert", "merah", "Sertifikat elektronik kedaluwarsa",
                    "Berakhir " + fmt.tanggal(n.getTanggalAkhirSertifikat()) + ". Perpanjang di BSrE agar dapat mengajukan (BR-18).", "/notaris/tte"));
        } else if (n.getTanggalAkhirSertifikat().isBefore(hariIni.plusDays(30))) {
            hasil.add(new Pengingat("clock", "kuning", "Sertifikat elektronik segera berakhir",
                    "Berlaku sampai " + fmt.tanggal(n.getTanggalAkhirSertifikat()) + ".", "/notaris/tte"));
        } else {
            hasil.add(new Pengingat("shield-check", "hijau", "Sertifikat elektronik aktif",
                    "Berlaku sampai " + fmt.tanggal(n.getTanggalAkhirSertifikat()) + ".", "/notaris/tte"));
        }
        Set<String> drafPemesanan = new LinkedHashSet<>();
        semua.stream().filter(p -> p.getStatusPermohonan() == StatusPermohonan.DRAF).forEach(p -> drafPemesanan.add(p.getNomorPemesanan()));
        List<PemesananNama> segera = nama.milik(u.getIdPengguna()).stream()
                .filter(pn -> pn.isAktif() && drafPemesanan.contains(pn.getNomorPemesanan()))
                .filter(pn -> fmt.sisaHari(pn.getBerlakuSampai()) <= 14).toList();
        if (!segera.isEmpty()) {
            hasil.add(new Pengingat("clock", "kuning", segera.size() + " pemesanan nama segera kedaluwarsa",
                    segera.stream().map(pn -> pn.getNamaDiusulkan() + " (" + fmt.sisaHari(pn.getBerlakuSampai()) + " hari)")
                            .collect(Collectors.joining(" dan ")) + ".", "/notaris/permohonan?status=DRAF"));
        } else {
            long aktif = nama.milik(u.getIdPengguna()).stream().filter(pn -> pn.isAktif() && drafPemesanan.contains(pn.getNomorPemesanan())).count();
            hasil.add(new Pengingat("clock", "biru", aktif + " pemesanan nama aktif",
                    "Pemesanan berlaku 60 hari. Ajukan sebelum masa berlaku habis agar nama tidak dilepas.", "/notaris/permohonan?status=DRAF"));
        }
        hasil.add(new Pengingat("bell", "biru", "Notifikasi aktif", "Hasil validasi dan keputusan dikirim ke aplikasi, email, dan WhatsApp (simulasi).",
                "/notifikasi"));
        hasil.add(new Pengingat("file-text", "biru", "Panduan pendirian PT", "Langkah lengkap, akun demo, dan data uji simulasi.", "/bantuan"));
        return hasil;
    }

    private Notaris notaris(PenggunaMasuk u) {
        return akun.notarisDariPengguna(u.getIdPengguna()).orElseThrow(() -> new DataTidakDitemukan("Profil notaris tidak ditemukan."));
    }

    private static List<Permohonan> berstatus(List<Permohonan> semua, StatusPermohonan st) {
        return semua.stream().filter(p -> p.getStatusPermohonan() == st).toList();
    }

    private static String jalankan(RedirectAttributes ra, String nomor, String jangkar, String pesanSukses, Runnable aksi) {
        return jalankan(ra, nomor, jangkar, pesanSukses, null, aksi);
    }

    /** Menjalankan aksi formulir; bila melanggar aturan, pesan dan isian pengguna dikembalikan agar tidak perlu mengetik ulang. */
    private static String jalankan(RedirectAttributes ra, String nomor, String jangkar, String pesanSukses, Map<String, String> isian,
            Runnable aksi) {
        try {
            aksi.run();
            ra.addFlashAttribute("pesanSukses", pesanSukses);
        } catch (PelanggaranAturan e) {
            ra.addFlashAttribute("pesanGalat", e.getMessage());
            ra.addFlashAttribute("bagianGalat", jangkar);
            if (isian != null) {
                ra.addFlashAttribute("isian", isian);
            }
        }
        return "redirect:" + DASAR + nomor + "/data#" + jangkar;
    }

    private static Map<String, String> isian(String... kunciNilai) {
        Map<String, String> hasil = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kunciNilai.length; i += 2) {
            hasil.put(kunciNilai[i], kunciNilai[i + 1] == null ? "" : kunciNilai[i + 1]);
        }
        return hasil;
    }

    private static ResponseEntity<byte[]> pdf(byte[] isi, String namaBerkas) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(namaBerkas).build().toString())
                .body(isi);
    }
}
