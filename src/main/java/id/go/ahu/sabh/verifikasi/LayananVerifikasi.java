package id.go.ahu.sabh.verifikasi;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import id.go.ahu.sabh.akun.Notaris;
import id.go.ahu.sabh.akun.Pengguna;
import id.go.ahu.sabh.akun.PenggunaRepository;
import id.go.ahu.sabh.audit.LayananAudit;
import id.go.ahu.sabh.bersama.event.EventMasuk;
import id.go.ahu.sabh.bersama.event.JenisEvent;
import id.go.ahu.sabh.bersama.event.PelangganEvent;
import id.go.ahu.sabh.bersama.event.PenerbitEvent;
import id.go.ahu.sabh.bersama.util.Format;
import id.go.ahu.sabh.bersama.util.JamKerja;
import id.go.ahu.sabh.bersama.util.PelanggaranAturan;
import id.go.ahu.sabh.pengajuan.KueriPermohonan;
import id.go.ahu.sabh.pengajuan.Permohonan;
import id.go.ahu.sabh.pengajuan.Perseroan;
import id.go.ahu.sabh.pengajuan.StatusPermohonan;
import id.go.ahu.sabh.pnbp.LayananPnbp;
import id.go.ahu.sabh.pnbp.TagihanPnbp;

/**
 * Layanan Verifikasi: menjalankan pemeriksaan otomatis, mengelola antrean verifikator per wilayah
 * (diurutkan dari sisa waktu layanan paling sedikit), dan mencatat keputusan setuju, kembalikan, atau tolak.
 * Target layanan: paling lama 1 hari kerja (8 jam kerja) sejak PNBP lunas (NFR-01).
 */
@Service
@Order(50)
public class LayananVerifikasi implements PelangganEvent {

    public static final String[] BUTIR_SUBSTANSI = {
        "Modal disetor minimal 25% dari modal dasar",
        "Susunan direksi dan dewan komisaris sesuai akta",
        "Maksud dan tujuan sesuai KBLI yang dipilih",
        "Kedudukan dan alamat sesuai akta"};

    public record ItemAntrean(String nomor, String namaPerseroan, String layanan, String pengaju, String provinsi,
            Instant mulaiSla, Duration sisa, long cekLulus, long cekTotal, String sedangDiperiksaOleh) {

        public boolean mendesak() {
            return sisa.compareTo(Duration.ofHours(2)) < 0;
        }

        public boolean lewat() {
            return sisa.isNegative();
        }
    }

    public record Statistik(int menunggu, int masukHariIni, int sisaDiBawahDuaJam, int melewatiSla) {
    }

    public record BarisKinerja(String verifikator, String unit, int selesai, int setuju, int kembali, int tolak,
            Duration rataDurasi, int dalamSla) {

        public int persenDalamSla() {
            return selesai == 0 ? 100 : Math.round(dalamSla * 100f / selesai);
        }
    }

    private final VerifikasiRepository repositori;
    private final KueriPermohonan kueri;
    private final PemeriksaanOtomatis pemeriksaan;
    private final LayananPnbp pnbp;
    private final PenggunaRepository penggunaRepo;
    private final PenerbitEvent penerbit;
    private final LayananAudit audit;
    private final Format fmt;
    private final Clock jam;
    private final boolean otomatisPtPersekutuan;

    public LayananVerifikasi(VerifikasiRepository repositori, KueriPermohonan kueri, PemeriksaanOtomatis pemeriksaan,
            LayananPnbp pnbp, PenggunaRepository penggunaRepo, PenerbitEvent penerbit, LayananAudit audit, Format fmt, Clock jam,
            @Value("${sabh.verifikasi.otomatis-pt-persekutuan:false}") boolean otomatisPtPersekutuan) {
        this.repositori = repositori;
        this.kueri = kueri;
        this.pemeriksaan = pemeriksaan;
        this.pnbp = pnbp;
        this.penggunaRepo = penggunaRepo;
        this.penerbit = penerbit;
        this.audit = audit;
        this.fmt = fmt;
        this.jam = jam;
        this.otomatisPtPersekutuan = otomatisPtPersekutuan;
    }

    @Override
    public String nama() {
        return "verifikasi.keputusan";
    }

    @Override
    public Set<String> jenisEvent() {
        return Set.of(JenisEvent.VERIFIKASI_DIMINTA, JenisEvent.IDENTITAS_TIDAK_PADAN);
    }

    @Override
    public void tangani(EventMasuk e) {
        String nomor = e.teks("nomorPermohonan");
        if (JenisEvent.IDENTITAS_TIDAK_PADAN.equals(e.jenis())) {
            boolean tolak = "KSWP".equals(e.teks("jenis"));
            Verifikasi v = catat(nomor, LayananAudit.ID_SISTEM, tolak ? Verifikasi.DITOLAK : Verifikasi.DIKEMBALIKAN,
                    e.teks("alasan"), null);
            umumkan(v, nomor, tolak ? "TOLAK" : "KEMBALIKAN", "Sistem (" + (tolak ? "RULE-02" : "RULE-01") + ")");
            return;
        }
        Permohonan p = kueri.permohonan(nomor);
        if (p.getStatusPermohonan() != StatusPermohonan.DALAM_VERIFIKASI) {
            return;
        }
        Perseroan s = kueri.perseroan(p.getIdPerseroan());
        List<PemeriksaanOtomatis.Cek> cek = pemeriksaan.periksa(nomor);
        boolean lulus = cek.stream().allMatch(PemeriksaanOtomatis.Cek::lulus);
        if (lulus && (s.isPerorangan() || otomatisPtPersekutuan)) {
            Verifikasi v = catat(nomor, LayananAudit.ID_SISTEM, Verifikasi.DISETUJUI,
                    "Disahkan otomatis: seluruh pemeriksaan otomatis lulus.", null);
            umumkan(v, nomor, "SETUJUI", "Sistem (pengesahan otomatis)");
        }
    }

    // ------------------------------------------------------------------ antrean

    @Transactional(readOnly = true)
    public List<ItemAntrean> antrean(Pengguna verifikator, String cari, String filterOtomatis) {
        Optional<String> provinsi = provinsiUnit(verifikator.getUnitKerja());
        ZonedDateTime sekarang = ZonedDateTime.now(jam);
        List<ItemAntrean> hasil = new ArrayList<>();
        for (Permohonan p : kueri.berstatus(StatusPermohonan.DALAM_VERIFIKASI)) {
            if (sudahDiputuskan(p)) {
                continue;
            }
            Perseroan s = kueri.perseroan(p.getIdPerseroan());
            if (provinsi.isPresent() && !provinsi.get().equals(s.getProvinsi())) {
                continue;
            }
            if (cari != null && !cari.isBlank()) {
                String q = cari.trim().toLowerCase(Locale.ROOT);
                if (!p.getNomorPermohonan().toLowerCase(Locale.ROOT).contains(q) && !s.getNamaPerseroan().toLowerCase(Locale.ROOT).contains(q)) {
                    continue;
                }
            }
            List<PemeriksaanOtomatis.Cek> cek = pemeriksaan.periksa(p.getNomorPermohonan());
            long lulus = PemeriksaanOtomatis.jumlahLulus(cek);
            if ("lulus".equals(filterOtomatis) && lulus != cek.size()) {
                continue;
            }
            if ("catatan".equals(filterOtomatis) && lulus == cek.size()) {
                continue;
            }
            Instant mulai = mulaiSla(p);
            Duration sisa = JamKerja.sisa(mulai.atZone(jam.getZone()), sekarang, JamKerja.SATU_HARI_KERJA);
            String pengaju = kueri.notarisPemohon(p).map(Notaris::getNamaNotaris).map(LayananVerifikasi::namaRingkas)
                    .orElseGet(() -> kueri.pemohon(p).map(Pengguna::getNamaLengkap).map(LayananVerifikasi::namaRingkas).orElse("-"));
            String oleh = bukaan(p).flatMap(v -> penggunaRepo.findById(v.getIdPengguna())).map(Pengguna::getNamaLengkap).orElse(null);
            hasil.add(new ItemAntrean(p.getNomorPermohonan(), s.getNamaPerseroan(), p.getJenisLayanan().getLabel(), pengaju,
                    s.getProvinsi(), mulai, sisa, lulus, cek.size(), oleh));
        }
        hasil.sort(Comparator.comparing(ItemAntrean::sisa));
        return hasil;
    }

    @Transactional(readOnly = true)
    public Statistik statistik(Pengguna verifikator) {
        List<ItemAntrean> semua = antrean(verifikator, null, null);
        LocalDate hariIni = LocalDate.now(jam);
        int masukHariIni = (int) semua.stream().filter(i -> i.mulaiSla().atZone(jam.getZone()).toLocalDate().equals(hariIni)).count();
        int mendesak = (int) semua.stream().filter(i -> i.mendesak() && !i.lewat()).count();
        int lewat = (int) semua.stream().filter(ItemAntrean::lewat).count();
        return new Statistik(semua.size(), masukHariIni, mendesak, lewat);
    }

    /** Mencatat mulai pemeriksaan saat verifikator membuka berkas (Waktu_Mulai pada VERIFIKASI). */
    @Transactional
    public void mulai(String nomor, Pengguna verifikator) {
        Permohonan p = kueri.permohonan(nomor);
        if (p.getStatusPermohonan() != StatusPermohonan.DALAM_VERIFIKASI || sudahDiputuskan(p) || bukaan(p).isPresent()) {
            return;
        }
        catat(nomor, verifikator.getIdPengguna(), Verifikasi.DALAM_PEMERIKSAAN, null, null);
        audit.catat("verifikasi", "Membuka berkas untuk diperiksa (akses data pribadi pengurus)", nomor, null);
    }

    /** Keputusan verifikator: SETUJUI, KEMBALIKAN, atau TOLAK (BR-04, BR-19). */
    @Transactional
    public synchronized void putuskan(String nomor, Pengguna verifikator, String keputusan, String catatan, Set<Integer> butirDicentang) {
        Permohonan p = kueri.permohonan(nomor);
        if (p.getStatusPermohonan() != StatusPermohonan.DALAM_VERIFIKASI || sudahDiputuskan(p)) {
            throw new PelanggaranAturan("Permohonan ini sudah diputuskan atau tidak sedang dalam verifikasi.");
        }
        Optional<String> provinsi = provinsiUnit(verifikator.getUnitKerja());
        if (provinsi.isPresent() && !provinsi.get().equals(kueri.perseroan(p.getIdPerseroan()).getProvinsi())) {
            throw new PelanggaranAturan("Permohonan ini berada di luar wilayah kerja " + verifikator.getUnitKerja() + ".");
        }
        String catatanBersih = catatan == null ? "" : catatan.trim();
        String hasil;
        switch (keputusan == null ? "" : keputusan) {
            case "SETUJUI" -> {
                if (butirDicentang == null || butirDicentang.size() < BUTIR_SUBSTANSI.length) {
                    throw new PelanggaranAturan("Centang keempat butir pemeriksaan substansi sebelum menyetujui.");
                }
                if (!pemeriksaan.periksa(nomor).stream().allMatch(PemeriksaanOtomatis.Cek::lulus)) {
                    throw new PelanggaranAturan("Pemeriksaan otomatis belum lulus seluruhnya, sehingga permohonan belum dapat disetujui.");
                }
                hasil = Verifikasi.DISETUJUI;
            }
            case "KEMBALIKAN", "TOLAK" -> {
                if (catatanBersih.length() < 10) {
                    throw new PelanggaranAturan("Tulis catatan untuk notaris (paling sedikit 10 karakter) bila permohonan dikembalikan atau ditolak.");
                }
                hasil = "KEMBALIKAN".equals(keputusan) ? Verifikasi.DIKEMBALIKAN : Verifikasi.DITOLAK;
            }
            default -> throw new PelanggaranAturan("Pilih keputusan: setujui, kembalikan, atau tolak.");
        }
        Verifikasi v = bukaan(p).orElseGet(() -> {
            Verifikasi baru = new Verifikasi();
            baru.setNomorPermohonan(nomor);
            baru.setWaktuMulai(Instant.now(jam));
            return baru;
        });
        v.setIdPengguna(verifikator.getIdPengguna());
        v.setWaktuSelesai(Instant.now(jam));
        v.setHasil(hasil);
        v.setCatatan(catatanBersih.isEmpty() ? null : catatanBersih);
        v.setPeriksaSubstansi(butirDicentang == null || butirDicentang.isEmpty() ? null
                : String.join(",", new TreeSet<>(butirDicentang).stream().map(String::valueOf).toList()));
        repositori.save(v);
        umumkan(v, nomor, keputusan, verifikator.getNamaLengkap() + ", " + verifikator.getUnitKerja());
        audit.catat("verifikasi", "Keputusan " + hasil.toLowerCase(Locale.ROOT) + (catatanBersih.isEmpty() ? "" : ": " + catatanBersih),
                nomor, hasil + "|" + catatanBersih);
    }

    // ------------------------------------------------------------------ riwayat dan kinerja

    @Transactional(readOnly = true)
    public List<Verifikasi> riwayatPermohonan(String nomor) {
        return repositori.findByNomorPermohonanOrderByWaktuMulaiAsc(nomor);
    }

    @Transactional(readOnly = true)
    public List<Verifikasi> riwayatVerifikator(Long idVerifikator) {
        return repositori.findTop100ByIdPenggunaAndHasilNotOrderByWaktuSelesaiDesc(idVerifikator, Verifikasi.DALAM_PEMERIKSAAN);
    }

    @Transactional(readOnly = true)
    public Optional<Verifikasi> keputusanTerakhir(String nomor) {
        return repositori.findByNomorPermohonanOrderByWaktuMulaiAsc(nomor).stream().filter(Verifikasi::isFinal)
                .reduce((a, b) -> b);
    }

    /** Laporan kinerja verifikasi per bulan (Gambar 6 Tugas 4). */
    @Transactional(readOnly = true)
    public List<BarisKinerja> kinerja(YearMonth bulan) {
        Instant dari = bulan.atDay(1).atStartOfDay(jam.getZone()).toInstant();
        Instant sampai = bulan.plusMonths(1).atDay(1).atStartOfDay(jam.getZone()).toInstant();
        Map<Long, List<Verifikasi>> perOrang = new LinkedHashMap<>();
        for (Verifikasi v : repositori.selesaiAntara(dari, sampai)) {
            perOrang.computeIfAbsent(v.getIdPengguna(), k -> new ArrayList<>()).add(v);
        }
        List<BarisKinerja> hasil = new ArrayList<>();
        perOrang.forEach((id, daftar) -> {
            Pengguna u = penggunaRepo.findById(id).orElse(null);
            Duration total = Duration.ZERO;
            int dalamSla = 0;
            for (Verifikasi v : daftar) {
                Duration d = JamKerja.durasiKerja(v.getWaktuMulai().atZone(jam.getZone()), v.getWaktuSelesai().atZone(jam.getZone()));
                total = total.plus(d);
                if (d.compareTo(JamKerja.SATU_HARI_KERJA) <= 0) {
                    dalamSla++;
                }
            }
            hasil.add(new BarisKinerja(u == null ? "-" : u.getNamaLengkap(), u == null ? "-" : u.getUnitKerja(), daftar.size(),
                    (int) daftar.stream().filter(v -> Verifikasi.DISETUJUI.equals(v.getHasil())).count(),
                    (int) daftar.stream().filter(v -> Verifikasi.DIKEMBALIKAN.equals(v.getHasil())).count(),
                    (int) daftar.stream().filter(v -> Verifikasi.DITOLAK.equals(v.getHasil())).count(),
                    total.dividedBy(daftar.size()), dalamSla));
        });
        hasil.sort(Comparator.comparing(BarisKinerja::verifikator));
        return hasil;
    }

    public Instant mulaiSla(Permohonan p) {
        Instant bayar = pnbp.tagihanPermohonan(p.getNomorPermohonan()).stream().filter(TagihanPnbp::isLunas)
                .map(TagihanPnbp::getTanggalBayar).max(Comparator.naturalOrder()).orElse(p.getTanggalDiajukan());
        Instant diajukan = p.getTanggalDiajukan() == null ? bayar : p.getTanggalDiajukan();
        return bayar.isAfter(diajukan) ? bayar : diajukan;
    }

    public Duration sisaSla(Permohonan p) {
        return JamKerja.sisa(mulaiSla(p).atZone(jam.getZone()), ZonedDateTime.now(jam), JamKerja.SATU_HARI_KERJA);
    }

    public static Optional<String> provinsiUnit(String unitKerja) {
        if (unitKerja != null && unitKerja.startsWith("Kanwil ")) {
            return Optional.of(unitKerja.substring("Kanwil ".length()));
        }
        return Optional.empty();
    }

    private boolean sudahDiputuskan(Permohonan p) {
        Instant sejak = p.getTanggalDiajukan() == null ? Instant.EPOCH : p.getTanggalDiajukan();
        return repositori.findByNomorPermohonanOrderByWaktuMulaiAsc(p.getNomorPermohonan()).stream()
                .anyMatch(v -> v.isFinal() && v.getWaktuSelesai() != null && !v.getWaktuSelesai().isBefore(sejak));
    }

    private Optional<Verifikasi> bukaan(Permohonan p) {
        Instant sejak = p.getTanggalDiajukan() == null ? Instant.EPOCH : p.getTanggalDiajukan();
        return repositori.findByNomorPermohonanOrderByWaktuMulaiAsc(p.getNomorPermohonan()).stream()
                .filter(v -> !v.isFinal() && !v.getWaktuMulai().isBefore(sejak)).reduce((a, b) -> b);
    }

    private Verifikasi catat(String nomor, Long idPengguna, String hasil, String catatan, String substansi) {
        Instant sekarang = Instant.now(jam);
        Verifikasi v = new Verifikasi();
        v.setNomorPermohonan(nomor);
        v.setIdPengguna(idPengguna);
        v.setWaktuMulai(sekarang);
        v.setWaktuSelesai(Verifikasi.DALAM_PEMERIKSAAN.equals(hasil) ? null : sekarang);
        v.setHasil(hasil);
        v.setCatatan(catatan);
        v.setPeriksaSubstansi(substansi);
        return repositori.save(v);
    }

    private void umumkan(Verifikasi v, String nomor, String keputusan, String oleh) {
        Permohonan p = kueri.permohonan(nomor);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("nomorPermohonan", nomor);
        payload.put("idPemohon", p.getIdPengguna());
        payload.put("oleh", oleh);
        payload.put("catatan", v.getCatatan());
        payload.put("waktu", v.getWaktuSelesai().toString());
        switch (keputusan) {
            case "SETUJUI" -> {
                payload.put("data", kueri.dataLegalitas(nomor));
                penerbit.terbitkan(JenisEvent.PERMOHONAN_DISETUJUI, nomor, payload);
            }
            case "KEMBALIKAN" -> penerbit.terbitkan(JenisEvent.PERMOHONAN_DIKEMBALIKAN, nomor, payload);
            default -> penerbit.terbitkan(JenisEvent.PERMOHONAN_DITOLAK, nomor, payload);
        }
    }

    /** "Ratna Dewi Kusuma, S.H., M.Kn." menjadi "R. D. Kusuma" seperti pada desain antrean. */
    static String namaRingkas(String nama) {
        String inti = nama.split(",")[0].trim();
        String[] p = inti.split("\\s+");
        if (p.length == 1) {
            return inti;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < p.length - 1; i++) {
            sb.append(p[i].charAt(0)).append(". ");
        }
        return sb.append(p[p.length - 1]).toString();
    }

    public String labelHasil(String hasil) {
        return switch (hasil) {
            case Verifikasi.DISETUJUI -> "Disetujui";
            case Verifikasi.DIKEMBALIKAN -> "Dikembalikan";
            case Verifikasi.DITOLAK -> "Ditolak";
            default -> "Dalam pemeriksaan";
        };
    }

    public Format getFmt() {
        return fmt;
    }
}
