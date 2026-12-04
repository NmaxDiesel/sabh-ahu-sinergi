package id.go.ahu.sabh.contoh;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import id.go.ahu.sabh.akun.LayananAkun;
import id.go.ahu.sabh.akun.Pengguna;
import id.go.ahu.sabh.akun.PenggunaMasuk;
import id.go.ahu.sabh.akun.PenggunaRepository;
import id.go.ahu.sabh.akun.Peran;
import id.go.ahu.sabh.bersama.event.RelayOutbox;
import id.go.ahu.sabh.bersama.penomoran.LayananPenomoran;
import id.go.ahu.sabh.bersama.util.JamKerja;
import id.go.ahu.sabh.bersama.util.JamSistem;
import id.go.ahu.sabh.bersama.util.Nik;
import id.go.ahu.sabh.bersama.util.Wilayah;
import id.go.ahu.sabh.notifikasi.LayananNotifikasi;
import id.go.ahu.sabh.pengajuan.KriteriaBo;
import id.go.ahu.sabh.pengajuan.LayananPengajuan;
import id.go.ahu.sabh.pengajuan.Permohonan;
import id.go.ahu.sabh.pnbp.LayananPnbp;
import id.go.ahu.sabh.pnbp.TagihanPnbp;
import id.go.ahu.sabh.simulasi.PengaturanSimulator;
import id.go.ahu.sabh.simulasi.SimulatorBsre;
import id.go.ahu.sabh.simulasi.SimulatorDukcapil;
import id.go.ahu.sabh.simulasi.SimulatorDukcapil.Penduduk;
import id.go.ahu.sabh.simulasi.SimulatorSimponi;
import id.go.ahu.sabh.verifikasi.LayananVerifikasi;

/**
 * Memuat data contoh saat aplikasi dijalankan: akun demo untuk setiap peran, penduduk tiruan di simulator Dukcapil,
 * sertifikat TTE tiruan, serta permohonan dalam berbagai status. Seluruh data dibuat lewat layanan aplikasi yang
 * sebenarnya (event, jejak audit, SK PDF, proyeksi baca publik) dengan jam sistem yang dimundurkan, sehingga riwayat
 * dan sisa SLA terlihat wajar. Semua nama, NIK, dan nomor adalah fiktif.
 */
@Component
@Order(10)
@ConditionalOnProperty(name = "sabh.data-contoh.aktif", havingValue = "true", matchIfMissing = true)
public class DataContoh implements ApplicationRunner {

    public static final String KATA_SANDI = "sabh2026";
    public static final String PASSPHRASE_TTE = "tte2026";

    private static final Logger LOG = LoggerFactory.getLogger(DataContoh.class);
    private static final ZoneId WIB = ZoneId.of("Asia/Jakarta");
    private static final Set<Integer> SEMUA_BUTIR = Set.of(1, 2, 3, 4);

    private final LayananAkun layananAkun;
    private final PenggunaRepository penggunaRepo;
    private final LayananPengajuan pengajuan;
    private final LayananPnbp pnbp;
    private final LayananVerifikasi verifikasi;
    private final LayananNotifikasi notifikasi;
    private final LayananPenomoran penomoran;
    private final RelayOutbox relay;
    private final SimulatorDukcapil dukcapil;
    private final SimulatorBsre bsre;
    private final SimulatorSimponi simponi;
    private final PengaturanSimulator pengaturan;
    private final JamSistem jam;
    private final String urlPublik;

    private final Map<String, Penduduk> penduduk = new LinkedHashMap<>();
    private final Map<String, Pengguna> akun = new LinkedHashMap<>();
    private ZonedDateTime sekarang;
    private int jumlahPermohonan;

    public DataContoh(LayananAkun layananAkun, PenggunaRepository penggunaRepo, LayananPengajuan pengajuan, LayananPnbp pnbp,
            LayananVerifikasi verifikasi, LayananNotifikasi notifikasi, LayananPenomoran penomoran, RelayOutbox relay,
            SimulatorDukcapil dukcapil, SimulatorBsre bsre, SimulatorSimponi simponi, PengaturanSimulator pengaturan, JamSistem jam,
            @Value("${sabh.url-publik:http://localhost:8080}") String urlPublik) {
        this.urlPublik = urlPublik;
        this.layananAkun = layananAkun;
        this.penggunaRepo = penggunaRepo;
        this.pengajuan = pengajuan;
        this.pnbp = pnbp;
        this.verifikasi = verifikasi;
        this.notifikasi = notifikasi;
        this.penomoran = penomoran;
        this.relay = relay;
        this.dukcapil = dukcapil;
        this.bsre = bsre;
        this.simponi = simponi;
        this.pengaturan = pengaturan;
        this.jam = jam;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (penggunaRepo.count() > 1) {
            LOG.info("Data contoh sudah ada, tidak dimuat ulang.");
            return;
        }
        long mulai = System.currentTimeMillis();
        relay.tahan(true);
        pengaturan.aturTanpaLatensi(true);
        try {
            sekarang = ZonedDateTime.now(jam).withZoneSameInstant(WIB);
            muat();
        } finally {
            jam.lepas();
            SecurityContextHolder.clearContext();
            pengaturan.aturTanpaLatensi(false);
            relay.tahan(false);
        }
        LOG.info("Data contoh siap dalam {} ms: {} akun, {} permohonan. Buka {} lalu masuk dengan kata sandi {}",
                System.currentTimeMillis() - mulai, akun.size(), jumlahPermohonan, urlPublik, KATA_SANDI);
    }

    // ------------------------------------------------------------------ isi data

    private void muat() {
        aturPenomoran();
        daftarkanPenduduk();
        buatAkun();

        Pengguna ratna = akun.get("ratna.kusuma");
        Pengguna teguh = akun.get("teguh.wibowo");
        Pengguna lina = akun.get("lina.marlina");
        Pengguna bambang = akun.get("bambang.haryono");
        Pengguna fitri = akun.get("fitri.handayani");
        Pengguna joko = akun.get("joko.susilo");
        Pengguna ika = akun.get("ika.purnamasari");
        Pengguna wulan = akun.get("wulan.sari");

        // 1) Badan hukum yang sudah disahkan (urut dari yang paling lama)
        ptPerorangan(akun.get("bagus.wicaksono"), 52);
        aktif(new Rencana("PT Batik Kawung Mandiri", null, fitri, "Kota Yogyakarta", "Jl. Prawirotaman No. 18", "Brontokusuman",
                "Mergangsan", "55153", 1_000_000_000L, 250_000_000L, 100_000L)
                .pengurus("3471014102800001", "DIRUT").pengurus("3471020906840002", "KOMUT")
                .saham("3471014102800001", 1500).saham("3471020906840002", 1000).kbli("14111", "47711", "47912")
                .bo("3471014102800001", KriteriaBo.SAHAM_LEBIH_25, KriteriaBo.MENGENDALIKAN).bo("3471020906840002", KriteriaBo.SAHAM_LEBIH_25),
                30, 0, ika);
        aktif(new Rencana("PT Sinar Lestari Nusantara", "SLN", ratna, "Kota Jakarta Selatan", "Jl. Wolter Monginsidi No. 41",
                "Petogogan", "Kebayoran Baru", "12170", 2_000_000_000L, 500_000_000L, 1_000_000L)
                .pengurus("3171051203850001", "DIRUT").pengurus("3171055807880002", "DIR").pengurus("3173032509790003", "KOMUT")
                .saham("3171051203850001", 300).saham("3171055807880002", 200).kbli("46201", "52101")
                .bo("3171051203850001", KriteriaBo.SAHAM_LEBIH_25, KriteriaBo.MENGANGKAT_MEMBERHENTIKAN)
                .bo("3171055807880002", KriteriaBo.SAHAM_LEBIH_25),
                26, 10, joko);
        aktif(new Rencana("PT Samudra Biru Logistik", null, teguh, "Kota Surabaya", "Jl. Tanjung Perak Barat No. 210", "Perak Barat",
                "Krembangan", "60177", 3_000_000_000L, 800_000_000L, 100_000L)
                .pengurus("3578020304820001", "DIRUT").pengurus("3578106512870002", "KOMUT").pengurus("3515020708760003", "KOM")
                .saham("3578020304820001", 4000).saham("3578106512870002", 2500).saham("3515020708760003", 1500)
                .kbli("49431", "52101").bo("3578020304820001", KriteriaBo.SAHAM_LEBIH_25, KriteriaBo.MENGENDALIKAN)
                .bo("3578106512870002", KriteriaBo.SAHAM_LEBIH_25),
                22, 25, wulan);
        aktif(new Rencana("PT Arunika Digital Solusi", "ADS", ratna, "Kota Jakarta Selatan", "Jl. Prof. Dr. Satrio Kav. 18",
                "Karet Kuningan", "Setiabudi", "12940", 1_500_000_000L, 500_000_000L, 500_000L)
                .pengurus("3171061910920005", "DIRUT").pengurus("3172035005940006", "DIR").pengurus("3174014611900004", "KOMUT")
                .saham("3171061910920005", 600).saham("3172035005940006", 400).kbli("62019", "62020", "63111")
                .bo("3171061910920005", KriteriaBo.SAHAM_LEBIH_25, KriteriaBo.MENGENDALIKAN)
                .bo("3172035005940006", KriteriaBo.SAHAM_LEBIH_25),
                17, 5, joko);
        aktif(new Rencana("PT Bumi Hijau Agrotama", null, lina, "Kota Bandung", "Jl. Soekarno-Hatta No. 455", "Batununggal",
                "Bandung Kidul", "40266", 2_000_000_000L, 500_000_000L, 100_000L)
                .pengurus("3273011402830001", "DIRUT").pengurus("3201022211780003", "DIR").pengurus("3273045310860002", "KOMUT")
                .saham("3273011402830001", 2000).saham("3273045310860002", 1500).saham("3201022211780003", 1500)
                .kbli("46201", "52101").bo("3273011402830001", KriteriaBo.SAHAM_LEBIH_25)
                .bo("3273045310860002", KriteriaBo.SAHAM_LEBIH_25).bo("3201022211780003", KriteriaBo.SAHAM_LEBIH_25),
                14, 15, ika);
        aktif(new Rencana("PT Sinergi Nusa Teknik", "SNT", bambang, "Kota Jakarta Pusat", "Jl. Kramat Raya No. 65", "Kramat",
                "Senen", "10450", 4_000_000_000L, 1_000_000_000L, 1_000_000L)
                .pengurus("3173052803870007", "DIRUT").pengurus("3671011505860001", "DIR").pengurus("3175016307910008", "KOMUT")
                .saham("3173052803870007", 700).saham("3671011505860001", 300).kbli("41012", "41011", "70209")
                .bo("3173052803870007", KriteriaBo.SAHAM_LEBIH_25, KriteriaBo.MENGANGKAT_MEMBERHENTIKAN, KriteriaBo.MENGENDALIKAN)
                .bo("3671011505860001", KriteriaBo.SAHAM_LEBIH_25),
                11, 0, joko);
        aktif(new Rencana("PT Nusantara Teknologi Prima", "NTP", ratna, "Kota Jakarta Selatan", "Jl. TB Simatupang Kav. 22",
                "Cilandak Timur", "Pasar Minggu", "12560", 2_000_000_000L, 500_000_000L, 250_000L)
                .pengurus("3171081504830011", "DIRUT").pengurus("3171105203900015", "DIR").pengurus("3173046802960010", "KOMUT")
                .saham("3171081504830011", 1200).saham("3171105203900015", 800).kbli("62019", "62090", "63112")
                .bo("3171081504830011", KriteriaBo.SAHAM_LEBIH_25, KriteriaBo.MENGENDALIKAN)
                .bo("3171105203900015", KriteriaBo.SAHAM_LEBIH_25),
                8, 20, ika);
        aktif(new Rencana("PT Kirana Medika Utama", null, teguh, "Kota Surabaya", "Jl. Raya Darmo No. 90", "Keputran",
                "Tegalsari", "60265", 20_000_000_000L, 5_000_000_000L, 500_000L)
                .pengurus("3578051109800005", "DIRUT").pengurus("3578034404930004", "KOMUT")
                .saham("3578051109800005", 6000).saham("3578034404930004", 4000).kbli("86103")
                .bo("3578051109800005", KriteriaBo.SAHAM_LEBIH_25).bo("3578034404930004", KriteriaBo.SAHAM_LEBIH_25),
                6, 10, wulan);
        aktif(new Rencana("PT Bayu Energi Terbarukan", "BET", lina, "Kota Bandung", "Jl. Asia Afrika No. 133", "Paledang",
                "Lengkong", "40261", 4_000_000_000L, 1_000_000_000L, 100_000L)
                .pengurus("3273062106890003", "DIRUT").pengurus("3275014709920001", "KOMUT").pengurus("3374011003770001", "KOM")
                .saham("3273062106890003", 5000).saham("3275014709920001", 3000).saham("3374011003770001", 2000)
                .kbli("35111", "70209").bo("3273062106890003", KriteriaBo.SAHAM_LEBIH_25, KriteriaBo.MENGENDALIKAN)
                .bo("3275014709920001", KriteriaBo.SAHAM_LEBIH_25),
                4, 0, ika);
        akun.values().forEach(p -> notifikasi.tandaiSemuaDibaca(p.getIdPengguna()));

        // 2) Ditolak dan dikembalikan oleh verifikator
        Rencana garuda = new Rencana("PT Garuda Investama Sejahtera", null, ratna, "Kota Jakarta Selatan", "Jl. Pangeran Antasari No. 36",
                "Cilandak Barat", "Cilandak", "12430", 4_000_000_000L, 1_000_000_000L, 1_000_000L)
                .pengurus("3174022008850013", "DIRUT").pengurus("3173063107820016", "KOMUT")
                .saham("3174022008850013", 600).saham("3173063107820016", 400).kbli("70209")
                .bo("3174022008850013", KriteriaBo.SAHAM_LEBIH_25).bo("3173063107820016", KriteriaBo.SAHAM_LEBIH_25);
        pada(hariKerjaLalu(3, 8, 40));
        String nGaruda = siapkan(garuda, true);
        maju(9);
        ajukan(nGaruda, ratna);
        maju(14);
        bayarPermohonan(nGaruda);
        pada(hariKerjaLalu(3, 11, 5));
        putuskan(nGaruda, joko, "TOLAK", "Maksud dan tujuan berupa kegiatan investasi dan penghimpunan dana memerlukan izin OJK "
                + "dan tidak sesuai dengan KBLI 70209 yang dipilih. Silakan ajukan permohonan baru dengan maksud dan tujuan yang sesuai.", 40);

        Rencana mandala = new Rencana("PT Mandala Kuliner Nusantara", null, ratna, "Kota Jakarta Selatan", "Jl. Kemang Raya No. 27",
                "Bangka", "Mampang Prapatan", "12730", 2_000_000_000L, 500_000_000L, 500_000L)
                .pengurus("3172012612880014", "DIRUT").pengurus("3171095811890012", "KOMUT")
                .saham("3172012612880014", 700).saham("3171095811890012", 300).kbli("56101", "56102")
                .bo("3172012612880014", KriteriaBo.SAHAM_LEBIH_25, KriteriaBo.MENGENDALIKAN).bo("3171095811890012", KriteriaBo.SAHAM_LEBIH_25);
        pada(hariKerjaLalu(3, 12, 30));
        String nMandala = siapkan(mandala, true);
        maju(8);
        ajukan(nMandala, ratna);
        maju(16);
        bayarPermohonan(nMandala);
        pada(hariKerjaLalu(3, 15, 0));
        putuskan(nMandala, joko, "KEMBALIKAN", "Maksud dan tujuan pada akta belum memuat kegiatan warung makan (KBLI 56102). "
                + "Mohon sesuaikan daftar KBLI dengan akta, lalu ajukan kembali.", 30);

        // 3) Antrean verifikasi dengan sisa SLA beragam (dihitung dalam jam kerja)
        antrean(new Rencana("PT Lintas Niaga Pratama", null, bambang, "Kota Jakarta Pusat", "Jl. Gunung Sahari Raya No. 12",
                "Gunung Sahari Selatan", "Kemayoran", "10610", 3_000_000_000L, 800_000_000L, 1_000_000L)
                .pengurus("3173063107820016", "DIRUT").pengurus("3173046802960010", "KOMUT")
                .saham("3173063107820016", 450).saham("3173046802960010", 350).kbli("46201", "49431")
                .bo("3173063107820016", KriteriaBo.SAHAM_LEBIH_25, KriteriaBo.MENGENDALIKAN).bo("3173046802960010", KriteriaBo.SAHAM_LEBIH_25),
                Duration.ofMinutes(8 * 60 + 50));
        String nCakrawala = antrean(new Rencana("PT Cakrawala Data Integra", "CDI", ratna, "Kota Jakarta Selatan",
                "Jl. HR Rasuna Said Kav. C-5", "Kuningan Timur", "Setiabudi", "12950", 3_000_000_000L, 750_000_000L, 500_000L)
                .pengurus("3171070111800009", "DIRUT").pengurus("3171105203900015", "DIR").pengurus("3171081504830011", "KOMUT")
                .saham("3171070111800009", 900).saham("3171081504830011", 600).kbli("62019", "63111", "62020")
                .bo("3171070111800009", KriteriaBo.SAHAM_LEBIH_25, KriteriaBo.MENGENDALIKAN).bo("3171081504830011", KriteriaBo.SAHAM_LEBIH_25),
                Duration.ofMinutes(7 * 60 + 25));
        antrean(new Rencana("PT Sumber Rejeki Pangan", null, teguh, "Kota Surabaya", "Jl. Rungkut Industri III No. 18",
                "Kali Rungkut", "Rungkut", "60293", 1_500_000_000L, 500_000_000L, 100_000L)
                .pengurus("3578076004910006", "DIRUT").pengurus("3578051109800005", "KOMUT")
                .saham("3578076004910006", 3000).saham("3578051109800005", 2000).kbli("10710", "46201")
                .bo("3578076004910006", KriteriaBo.SAHAM_LEBIH_25, KriteriaBo.MENGENDALIKAN).bo("3578051109800005", KriteriaBo.SAHAM_LEBIH_25),
                Duration.ofMinutes(6 * 60 + 40));
        antrean(new Rencana("PT Mitra Bangun Sentosa", null, bambang, "Kota Jakarta Pusat", "Jl. Cikini Raya No. 88", "Cikini",
                "Menteng", "10330", 4_000_000_000L, 1_000_000_000L, 500_000L)
                .pengurus("3173032509790003", "DIRUT").pengurus("3173052803870007", "KOMUT")
                .saham("3173032509790003", 1100).saham("3173052803870007", 900).kbli("41011", "41012")
                .bo("3173032509790003", KriteriaBo.SAHAM_LEBIH_25, KriteriaBo.MENGENDALIKAN).bo("3173052803870007", KriteriaBo.SAHAM_LEBIH_25),
                Duration.ofMinutes(5 * 60 + 50));
        antrean(new Rencana("PT Parahyangan Kreasi Mandiri", null, lina, "Kota Bandung", "Jl. Braga No. 21", "Braga", "Sumur Bandung",
                "40111", 2_000_000_000L, 500_000_000L, 250_000L)
                .pengurus("3273075107930004", "DIRUT").pengurus("3273011402830001", "KOMUT")
                .saham("3273075107930004", 1200).saham("3273011402830001", 800).kbli("73100", "14120")
                .bo("3273075107930004", KriteriaBo.SAHAM_LEBIH_25, KriteriaBo.MENGENDALIKAN).bo("3273011402830001", KriteriaBo.SAHAM_LEBIH_25),
                Duration.ofMinutes(4 * 60 + 30));
        antrean(new Rencana("PT Rumah Kreatif Betawi", null, ratna, "Kota Jakarta Selatan", "Jl. Moh. Kahfi II No. 9", "Srengseng Sawah",
                "Jagakarsa", "12640", 4_000_000_000L, 1_000_000_000L, 1_000_000L)
                .pengurus("3175016307910008", "DIRUT").pengurus("3171051203850001", "KOMUT")
                .saham("3175016307910008", 700).saham("3171051203850001", 300).kbli("73100", "47912")
                .bo("3175016307910008", KriteriaBo.SAHAM_LEBIH_25, KriteriaBo.MENGENDALIKAN).bo("3171051203850001", KriteriaBo.SAHAM_LEBIH_25),
                Duration.ofMinutes(3 * 60 + 20));
        antrean(new Rencana("PT Pelabuhan Emas Jaya", null, teguh, "Kota Surabaya", "Jl. Kalimas Baru No. 51", "Perak Utara",
                "Pabean Cantian", "60165", 4_000_000_000L, 1_000_000_000L, 100_000L)
                .pengurus("3573011701810001", "DIRUT").pengurus("3578106512870002", "KOMUT")
                .saham("3573011701810001", 5000).saham("3578106512870002", 5000).kbli("52101", "49431")
                .bo("3573011701810001", KriteriaBo.SAHAM_LEBIH_25).bo("3578106512870002", KriteriaBo.SAHAM_LEBIH_25),
                Duration.ofMinutes(2 * 60 + 15));
        antrean(new Rencana("PT Tirta Kencana Abadi", null, ratna, "Kota Jakarta Selatan", "Jl. Senopati No. 50", "Selong",
                "Kebayoran Baru", "12110", 2_000_000_000L, 500_000_000L, 100_000L)
                .pengurus("3174014611900004", "DIRUT").pengurus("3171061910920005", "KOMUT")
                .saham("3174014611900004", 2500).saham("3171061910920005", 2500).kbli("55110", "56101")
                .bo("3174014611900004", KriteriaBo.SAHAM_LEBIH_25).bo("3171061910920005", KriteriaBo.SAHAM_LEBIH_25),
                Duration.ofMinutes(65));
        majuKe(JamKerja.mundur(sekarang, Duration.ofMinutes(50)));
        sebagai(joko);
        verifikasi.mulai(nCakrawala, joko);

        // 4) Menunggu pembayaran dan draf
        majuKe(sekarang.minusMinutes(40));
        Rencana griya = new Rencana("PT Griya Asri Properti", "GAP", ratna, "Kota Jakarta Selatan", "Jl. Ampera Raya No. 14", "Ragunan",
                "Pasar Minggu", "12550", 10_000_000_000L, 2_500_000_000L, 1_000_000L)
                .pengurus("3171055807880002", "DIRUT").pengurus("3671011505860001", "KOMUT")
                .saham("3171055807880002", 1500).saham("3671011505860001", 1000).kbli("68111", "41011")
                .bo("3171055807880002", KriteriaBo.SAHAM_LEBIH_25, KriteriaBo.MENGENDALIKAN).bo("3671011505860001", KriteriaBo.SAHAM_LEBIH_25);
        String nGriya = siapkan(griya, true);
        maju(4);
        ajukan(nGriya, ratna);

        majuKe(sekarang.minusMinutes(14));
        siapkan(new Rencana("PT Sinergi Data Nusantara", "SDN", ratna, "Kota Jakarta Selatan", "Jl. Gatot Subroto Kav. 52",
                "Kuningan Barat", "Mampang Prapatan", "12710", 2_000_000_000L, 500_000_000L, 500_000L)
                .pengurus("3171070111800009", "DIRUT").pengurus("3171095811890012", "KOMUT"), false);

        majuKe(sekarang.minusMinutes(6));
        siapkan(new Rencana("PT Kriya Nusa Lestari", null, fitri, "Kota Yogyakarta", "Jl. Tirtodipuran No. 33", "Mantrijeron",
                "Mantrijeron", "55143", 2_000_000_000L, 500_000_000L, 500_000L)
                .pengurus("3471014102800001", "DIRUT").pengurus("3471020906840002", "KOMUT")
                .saham("3471014102800001", 600).saham("3471020906840002", 400).kbli("14120", "47912")
                .bo("3471014102800001", KriteriaBo.SAHAM_LEBIH_25).bo("3471020906840002", KriteriaBo.SAHAM_LEBIH_25), true);

        // 5) Akun yang dinonaktifkan admin
        majuKe(sekarang.minusMinutes(2));
        sebagai(akun.get("admin.pusdatin"));
        layananAkun.ubahStatus(akun.get("dimas.pratama").getIdPengguna(), "NONAKTIF", akun.get("admin.pusdatin").getIdPengguna());
        tuntas();
    }

    private void aturPenomoran() {
        DateTimeFormatter yyMM = DateTimeFormatter.ofPattern("yyMM");
        for (int i = 0; i < 5; i++) {
            String periode = sekarang.minusMonths(i).format(yyMM);
            penomoran.aturNilaiAwal("PMH", periode, 1160 - i * 23);
            penomoran.aturNilaiAwal("PN", periode, 2230 - i * 41);
        }
        penomoran.aturNilaiAwal("SK", String.valueOf(sekarang.getYear()), 93380);
        penomoran.aturNilaiAwal("PRS", "-", 5120);
    }

    private void daftarkanPenduduk() {
        orang("3171051203850001", "Andi Pratama", "Jakarta", "Jl. Bangka Raya No. 14", "Pela Mampang", "Mampang Prapatan");
        orang("3171055807880002", "Maya Lestari", "Bogor", "Jl. Kemang Selatan No. 7", "Bangka", "Mampang Prapatan");
        orang("3173032509790003", "Hendra Gunawan", "Semarang", "Jl. Kramat Raya No. 102", "Kenari", "Senen");
        orang("3174014611900004", "Dewi Anggraini", "Jakarta", "Jl. Meruya Ilir No. 23", "Meruya Utara", "Kembangan");
        orang("3578020304820001", "Rizky Ramadhan", "Surabaya", "Jl. Ngagel Jaya No. 31", "Ngagel", "Wonokromo");
        orang("3578106512870002", "Putri Maharani", "Malang", "Jl. Dharmahusada No. 55", "Mojo", "Gubeng");
        orang("3515020708760003", "Agus Setiawan", "Sidoarjo", "Jl. Pahlawan No. 9", "Sidokare", "Sidoarjo");
        orang("3171061910920005", "Fajar Nugroho", "Yogyakarta", "Jl. Tebet Barat Dalam No. 4", "Tebet Barat", "Tebet");
        orang("3172035005940006", "Nadia Putri Utami", "Jakarta", "Jl. Pemuda No. 61", "Rawamangun", "Pulo Gadung");
        orang("3273011402830001", "Yusuf Maulana", "Bandung", "Jl. Ir. H. Juanda No. 112", "Dago", "Coblong");
        orang("3273045310860002", "Rina Kartika", "Cimahi", "Jl. Setiabudi No. 45", "Ledeng", "Cidadap");
        orang("3201022211780003", "Dedi Kurniawan", "Bogor", "Jl. Raya Cibinong No. 8", "Cibinong", "Cibinong");
        orang("3404011208900001", "Bagus Wicaksono", "Sleman", "Jl. Kaliurang Km 18", "Pakembinangun", "Pakem");
        orang("3404074507950002", "Sari Wulandari", "Klaten", "Jl. Godean Km 5", "Sidoarum", "Godean");
        orang("3471014102800001", "Lestari Handayani", "Yogyakarta", "Jl. Prawirotaman No. 18", "Brontokusuman", "Mergangsan");
        orang("3471020906840002", "Bayu Aji Saputra", "Bantul", "Jl. Parangtritis No. 77", "Mantrijeron", "Mantrijeron");
        orang("3173052803870007", "Arif Hidayat", "Jakarta", "Jl. Cikini Raya No. 20", "Cikini", "Menteng");
        orang("3175016307910008", "Siti Rahmawati", "Jakarta", "Jl. Danau Sunter Utara No. 3", "Sunter Agung", "Tanjung Priok");
        orang("3671011505860001", "Kevin Santoso", "Tangerang", "Jl. Gatot Subroto No. 15", "Cimone", "Karawaci");
        orang("3171070111800009", "Galih Prasetyo", "Bandung", "Jl. Fatmawati No. 33", "Cipete Utara", "Kebayoran Baru");
        orang("3578034404930004", "Anisa Fitriani", "Surabaya", "Jl. Kertajaya No. 120", "Kertajaya", "Gubeng");
        orang("3573011701810001", "Wahyu Hidayat", "Malang", "Jl. Ijen No. 25", "Oro-oro Dowo", "Klojen");
        orang("3273062106890003", "Raka Aditya", "Bandung", "Jl. Buah Batu No. 210", "Turangga", "Lengkong");
        orang("3275014709920001", "Melati Kusumawardani", "Bekasi", "Jl. Ahmad Yani No. 5", "Marga Jaya", "Bekasi Selatan");
        orang("3374011003770001", "Budi Santosa", "Semarang", "Jl. Pandanaran No. 40", "Mugassari", "Semarang Selatan");
        orang("3173046802960010", "Cahya Permatasari", "Jakarta", "Jl. Salemba Raya No. 18", "Paseban", "Senen");
        orang("3171081504830011", "Teddy Kusnadi", "Jakarta", "Jl. Gandaria Tengah No. 9", "Kramat Pela", "Kebayoran Baru");
        orang("3171095811890012", "Yuliana Sari", "Surakarta", "Jl. Ampera Raya No. 21", "Ragunan", "Pasar Minggu");
        orang("3174022008850013", "Ilham Saputra", "Jakarta", "Jl. Tanjung Duren Raya No. 52", "Tanjung Duren Utara", "Grogol Petamburan");
        orang("3578051109800005", "Gilang Ramadhan", "Surabaya", "Jl. Raya Darmo Permai No. 12", "Pradah Kalikendal", "Dukuh Pakis");
        orang("3172012612880014", "Bima Arya Wicaksana", "Jakarta", "Jl. Raya Kalimalang No. 30", "Pondok Bambu", "Duren Sawit");
        orang("3171105203900015", "Laras Ayuningtyas", "Magelang", "Jl. Ciputat Raya No. 11", "Pondok Pinang", "Kebayoran Lama");
        orang("3173063107820016", "Rudy Hermawan", "Jakarta", "Jl. Gunung Sahari No. 70", "Gunung Sahari Selatan", "Kemayoran");
        orang("3578076004910006", "Kartika Sari Dewi", "Surabaya", "Jl. Manyar Kertoarjo No. 8", "Manyar Sabrangan", "Mulyorejo");
        orang("3273075107930004", "Intan Permata", "Bandung", "Jl. Cihampelas No. 160", "Cipaganti", "Coblong");
        // NIK berakhiran 8888: terdaftar di Dukcapil, tetapi status KSWP di DJP tidak valid (untuk uji RULE-02)
        orang("3171111006848888", "Johan Prakoso", "Jakarta", "Jl. Pangeran Antasari No. 36", "Cilandak Barat", "Cilandak");
    }

    private void buatAkun() {
        LocalDate hariIni = sekarang.toLocalDate();
        Pengguna ratna = pengguna("ratna.kusuma", "Ratna Dewi Kusuma, S.H., M.Kn.", Peran.NOTARIS, null, "3171054803780002", "081234560101", 400);
        notaris(ratna, "AHU-00421.AH.02.01.TAHUN 2014", "Kota Jakarta Selatan", "Jl. Kemang Raya No. 12", hariIni.plusYears(2),
                "BSRE-SIM-7A21C4", "021-7190123", "081234560101");
        Pengguna teguh = pengguna("teguh.wibowo", "Teguh Wibowo, S.H., M.Kn.", Peran.NOTARIS, null, "3578011506750003", "081234560102", 380);
        notaris(teguh, "AHU-00877.AH.02.01.TAHUN 2012", "Kota Surabaya", "Jl. Raya Darmo No. 88", hariIni.plusYears(1),
                "BSRE-SIM-3D90B1", "031-5671234");
        Pengguna lina = pengguna("lina.marlina", "Lina Marlina, S.H., M.Kn.", Peran.NOTARIS, null, "3273015208820001", "081234560103", 300);
        notaris(lina, "AHU-01133.AH.02.01.TAHUN 2017", "Kota Bandung", "Jl. Ir. H. Juanda No. 140", hariIni.plusMonths(18),
                "BSRE-SIM-5C11E8", "022-2501234");
        Pengguna bambang = pengguna("bambang.haryono", "Bambang Haryono, S.H.", Peran.NOTARIS, null, "3173012003700004", "081234560104", 420);
        notaris(bambang, "AHU-00256.AH.02.01.TAHUN 2010", "Kota Jakarta Pusat", "Jl. Cikini Raya No. 45", hariIni.plusYears(1),
                "BSRE-SIM-9E44A2", "021-3141234");
        Pengguna fitri = pengguna("fitri.handayani", "Fitri Handayani, S.H., M.Kn.", Peran.NOTARIS, null, "3471016104850002", "081234560105", 350);
        notaris(fitri, "AHU-01542.AH.02.01.TAHUN 2019", "Kota Yogyakarta", "Jl. Mataram No. 60", hariIni.minusDays(12),
                "BSRE-SIM-2B67F0", "0274-561234");
        Pengguna dimas = pengguna("dimas.pratama", "Dimas Pratama, S.H., M.Kn.", Peran.NOTARIS, null, "3275011107860002", "081234560106", 200);
        layananAkun.buatNotaris(dimas, "AHU-01877.AH.02.01.TAHUN 2021", "Kota Bekasi", "Jl. Ahmad Yani No. 20", "Kota Bekasi", "Jawa Barat",
                hariIni.plusYears(1), "021-8851234");

        pengguna("sari.wulandari", "Sari Wulandari", Peran.PEMOHON_UMK, null, "3404074507950002", "081234560201", 20);
        pengguna("bagus.wicaksono", "Bagus Wicaksono", Peran.PEMOHON_UMK, null, "3404011208900001", "081234560202", 120);
        pengguna("joko.susilo", "Joko Susilo", Peran.VERIFIKATOR, "Kanwil DKI Jakarta", null, "081234560301", 600);
        pengguna("ika.purnamasari", "Ika Purnamasari", Peran.VERIFIKATOR, "Direktorat Badan Usaha (Pusat)", null, "081234560302", 600);
        pengguna("wulan.sari", "Wulan Sari", Peran.VERIFIKATOR, "Kanwil Jawa Timur", null, "081234560303", 500);
        pengguna("rudi.hartono", "Rudi Hartono", Peran.APH, "Direktorat Tindak Pidana Ekonomi Khusus (simulasi)", null, "081234560401", 90);
        pengguna("admin.pusdatin", "Admin Pusdatin", Peran.ADMIN, "Pusat Data dan Teknologi Informasi", null, "081234560501", 700);
    }

    // ------------------------------------------------------------------ alur per permohonan

    /** Badan hukum yang sudah disahkan: seluruh alur dijalankan pada hari kerja ke-n sebelum hari ini. */
    private void aktif(Rencana r, int hariKerja, int geserMenit, Pengguna verifikator) {
        pada(hariKerjaLalu(hariKerja, 8, 25).plusMinutes(geserMenit));
        String nomor = siapkan(r, true);
        maju(11);
        ajukan(nomor, r.notaris);
        maju(17);
        bayarPermohonan(nomor);
        maju(130 + geserMenit * 3L);
        putuskan(nomor, verifikator, "SETUJUI", null, 35 + geserMenit);
    }

    /** Permohonan di antrean verifikasi; pembayaran PNBP (awal SLA) terjadi sekian jam kerja yang lalu. */
    private String antrean(Rencana r, Duration jamKerjaLalu) {
        ZonedDateTime awalSla = JamKerja.mundur(sekarang, jamKerjaLalu);
        majuKe(awalSla.minusMinutes(30));
        String nomor = siapkan(r, true);
        majuKe(awalSla.minusMinutes(7));
        ajukan(nomor, r.notaris);
        majuKe(awalSla);
        bayarPermohonan(nomor);
        return nomor;
    }

    private void ptPerorangan(Pengguna pemilik, int hariKerja) {
        pada(hariKerjaLalu(hariKerja, 19, 40));
        sebagai(pemilik);
        Permohonan p = pengajuan.buatPtPerorangan(pemilik.getIdPengguna(), new LayananPengajuan.DataUmkMasukan("Kopi Lereng Merapi",
                new BigDecimal("50000000"), new BigDecimal("50000000"), "Jl. Kaliurang Km 18 No. 5", "Pakembinangun", "Pakem",
                "Kabupaten Sleman", "55582"), List.of("56303", "10761"));
        jumlahPermohonan++;
        tuntas();
        maju(4);
        sebagai(pemilik);
        pengajuan.ajukanPtPerorangan(p.getNomorPermohonan(), pemilik.getIdPengguna());
        tuntas();
        maju(9);
        bayarPermohonan(p.getNomorPermohonan());
    }

    /** Membuat draf lewat wizard: pesan nama, bayar PNBP nama, isi data, akta, dan pemilik manfaat. */
    private String siapkan(Rencana r, boolean lengkap) {
        Long id = r.notaris.getIdPengguna();
        sebagai(r.notaris);
        Permohonan p = pengajuan.mulaiPendirian(id, r.nama, r.singkatan);
        String nomor = p.getNomorPermohonan();
        jumlahPermohonan++;
        tuntas();
        maju(4);
        bayar(pnbp.tagihanAktif(pnbp.tagihanPemesanan(p.getNomorPemesanan())).orElseThrow().getKodeBilling());
        maju(5);
        sebagai(r.notaris);
        pengajuan.simpanDataPerseroan(nomor, id, new LayananPengajuan.DataPerseroanMasukan(r.kabKota, r.jalan, r.kelurahan, r.kecamatan,
                r.kodePos, BigDecimal.valueOf(r.modalDasar), BigDecimal.valueOf(r.modalDisetor), BigDecimal.valueOf(r.nominal)));
        maju(3);
        for (String[] o : r.pengurus) {
            pengajuan.tambahPengurus(nomor, id, o[0], namaOrang(o[0]), o[1]);
        }
        tuntas();
        if (!lengkap) {
            return nomor;
        }
        maju(3);
        sebagai(r.notaris);
        for (Map.Entry<String, Long> s : r.saham.entrySet()) {
            pengajuan.tambahPemegangSaham(nomor, id, s.getKey(), namaOrang(s.getKey()), s.getValue());
        }
        tuntas();
        maju(2);
        sebagai(r.notaris);
        r.kbli.forEach(k -> pengajuan.tambahKbli(nomor, id, k));
        maju(2);
        pengajuan.buatAktaContoh(nomor, id);
        maju(2);
        pengajuan.simpanPemilikManfaat(nomor, id, r.bo);
        tuntas();
        return nomor;
    }

    private void ajukan(String nomor, Pengguna notarisPengaju) {
        sebagai(notarisPengaju);
        pengajuan.ajukan(nomor, notarisPengaju.getIdPengguna(), PASSPHRASE_TTE, true);
        tuntas();
    }

    private void bayarPermohonan(String nomor) {
        TagihanPnbp t = pnbp.tagihanAktif(pnbp.tagihanPermohonan(nomor))
                .orElseThrow(() -> new IllegalStateException("Tagihan permohonan " + nomor + " tidak terbit"));
        bayar(t.getKodeBilling());
    }

    /** Pembayaran di bank lewat MPN G3: SIMPONI mengirim callback ke SABH (tanpa pengguna yang masuk). */
    private void bayar(String kodeBilling) {
        SecurityContextHolder.clearContext();
        simponi.bayar(kodeBilling);
        tuntas();
    }

    private void putuskan(String nomor, Pengguna verifikator, String keputusan, String catatan, int menitPeriksa) {
        sebagai(verifikator);
        verifikasi.mulai(nomor, verifikator);
        maju(menitPeriksa);
        sebagai(verifikator);
        verifikasi.putuskan(nomor, verifikator, keputusan, catatan, "SETUJUI".equals(keputusan) ? SEMUA_BUTIR : Set.of(1, 2));
        tuntas();
    }

    // ------------------------------------------------------------------ bantuan

    /** Memproses seluruh event di outbox seperti relay di latar belakang (tanpa konteks pengguna). */
    private void tuntas() {
        var konteks = SecurityContextHolder.getContext().getAuthentication();
        SecurityContextHolder.clearContext();
        for (int i = 0; i < 6; i++) {
            if (relay.prosesSampaiTuntas() == 0) {
                break;
            }
            maju(0);
        }
        if (konteks != null) {
            SecurityContextHolder.getContext().setAuthentication(konteks);
        }
    }

    private void sebagai(Pengguna p) {
        PenggunaMasuk masuk = new PenggunaMasuk(p);
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(masuk, null, masuk.getAuthorities()));
    }

    private void pada(ZonedDateTime waktu) {
        jam.bekukan(waktu.toInstant());
    }

    private void majuKe(ZonedDateTime waktu) {
        Instant t = waktu.toInstant();
        if (t.isAfter(jam.instant())) {
            jam.bekukan(t);
        } else {
            maju(1);
        }
    }

    private void maju(long menit) {
        jam.maju(Duration.ofMinutes(menit).plusSeconds(menit == 0 ? 2 : 7 + (menit * 13) % 40));
    }

    private ZonedDateTime hariKerjaLalu(int n, int jamKe, int menit) {
        LocalDate d = sekarang.toLocalDate();
        int hitung = 0;
        while (hitung < n) {
            d = d.minusDays(1);
            if (JamKerja.hariKerja(d)) {
                hitung++;
            }
        }
        return d.atTime(jamKe, 0).plusMinutes(menit).atZone(WIB);
    }

    private void orang(String nik, String nama, String tempatLahir, String jalan, String kelurahan, String kecamatan) {
        Wilayah.KabKota w = Wilayah.berdasarkanKode(Nik.kodeKabKota(nik)).orElseThrow();
        Penduduk p = new Penduduk(nik, nama, tempatLahir, Nik.tanggalLahir(nik).orElseThrow(), jalan,
                String.format("%03d/%03d", nik.charAt(13) % 9 + 1, nik.charAt(14) % 7 + 1), kelurahan, kecamatan, w.nama(), w.provinsi());
        dukcapil.daftarkan(p);
        penduduk.put(nik, p);
    }

    private String namaOrang(String nik) {
        Penduduk p = penduduk.get(nik);
        if (p == null) {
            throw new IllegalStateException("Penduduk contoh belum terdaftar: " + nik);
        }
        return p.nama();
    }

    private Pengguna pengguna(String username, String nama, Peran peran, String unit, String nik, String ponsel, int hariLalu) {
        Pengguna p = layananAkun.buatAkun(username, username + "@contoh.id", nik, nama, peran, unit, KATA_SANDI, ponsel,
                sekarang.minusDays(hariLalu).toInstant());
        akun.put(username, p);
        return p;
    }

    private void notaris(Pengguna p, String nomorSk, String kabKota, String jalan, LocalDate akhirSertifikat, String nomorSeri,
            String... telepon) {
        Wilayah.KabKota w = Wilayah.berdasarkanNama(kabKota).orElseThrow();
        layananAkun.buatNotaris(p, nomorSk, kabKota, jalan, kabKota, w.provinsi(), akhirSertifikat, telepon);
        bsre.daftarkanSertifikat(nomorSk, nomorSeri, p.getNamaLengkap(), akhirSertifikat, PASSPHRASE_TTE);
    }

    /** Rencana isi satu permohonan pendirian PT persekutuan modal. */
    private static final class Rencana {
        final String nama;
        final String singkatan;
        final Pengguna notaris;
        final String kabKota;
        final String jalan;
        final String kelurahan;
        final String kecamatan;
        final String kodePos;
        final long modalDasar;
        final long modalDisetor;
        final long nominal;
        final List<String[]> pengurus = new ArrayList<>();
        final Map<String, Long> saham = new LinkedHashMap<>();
        final List<String> kbli = new ArrayList<>();
        final Map<String, Set<KriteriaBo>> bo = new LinkedHashMap<>();

        Rencana(String nama, String singkatan, Pengguna notaris, String kabKota, String jalan, String kelurahan, String kecamatan,
                String kodePos, long modalDasar, long modalDisetor, long nominal) {
            this.nama = nama;
            this.singkatan = singkatan;
            this.notaris = notaris;
            this.kabKota = kabKota;
            this.jalan = jalan;
            this.kelurahan = kelurahan;
            this.kecamatan = kecamatan;
            this.kodePos = kodePos;
            this.modalDasar = modalDasar;
            this.modalDisetor = modalDisetor;
            this.nominal = nominal;
        }

        Rencana pengurus(String nik, String jabatan) {
            pengurus.add(new String[] {nik, jabatan});
            return this;
        }

        Rencana saham(String nik, long lembar) {
            saham.put(nik, lembar);
            return this;
        }

        Rencana kbli(String... kode) {
            kbli.addAll(List.of(kode));
            return this;
        }

        Rencana bo(String nik, KriteriaBo pertama, KriteriaBo... lain) {
            bo.put(nik, EnumSet.of(pertama, lain));
            return this;
        }
    }
}
