package id.go.ahu.sabh;

import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import id.go.ahu.sabh.akun.Pengguna;
import id.go.ahu.sabh.akun.PenggunaMasuk;
import id.go.ahu.sabh.akun.PenggunaRepository;
import id.go.ahu.sabh.bersama.event.RelayOutbox;
import id.go.ahu.sabh.bersama.util.JamSistem;
import id.go.ahu.sabh.contoh.DataContoh;
import id.go.ahu.sabh.integrasi.PemutusSirkuit;
import id.go.ahu.sabh.pengajuan.KriteriaBo;
import id.go.ahu.sabh.pengajuan.KueriPermohonan;
import id.go.ahu.sabh.pengajuan.LayananPengajuan;
import id.go.ahu.sabh.pengajuan.Permohonan;
import id.go.ahu.sabh.pnbp.LayananPnbp;
import id.go.ahu.sabh.pnbp.TagihanPnbp;
import id.go.ahu.sabh.simulasi.PengaturanSimulator;
import id.go.ahu.sabh.simulasi.SimulatorSimponi;

/**
 * Dasar pengujian integrasi: aplikasi utuh (Spring) dengan data contoh, basis data H2 terpisah per konteks,
 * dan relay event yang dijalankan manual agar urutan kejadian dapat diperiksa langkah demi langkah.
 */
@SpringBootTest
@ActiveProfiles("uji")
@AutoConfigureMockMvc
public abstract class UjiIntegrasi {

    @Autowired protected MockMvc mvc;
    @Autowired protected PenggunaRepository penggunaRepo;
    @Autowired protected LayananPengajuan pengajuan;
    @Autowired protected KueriPermohonan kueri;
    @Autowired protected LayananPnbp pnbp;
    @Autowired protected RelayOutbox relay;
    @Autowired protected SimulatorSimponi simponi;
    @Autowired protected PengaturanSimulator simulator;
    @Autowired protected PemutusSirkuit sirkuit;
    @Autowired protected JamSistem jam;

    private static final String[] KATA = {"Arunika", "Bahtera", "Cendana", "Dirgantara", "Elang", "Gemilang", "Harmoni", "Jatayu",
        "Kencana", "Lazuardi", "Mentari", "Nirwana", "Pelita", "Rajawali", "Samudra", "Tirta", "Wijaya", "Gelora", "Bintang", "Purnama"};

    @AfterEach
    void bersihkan() {
        SecurityContextHolder.clearContext();
        simulator.normalkanSemua();
        for (String m : PengaturanSimulator.MITRA) {
            sirkuit.reset(m);
        }
        jam.lepas();
    }

    protected Pengguna akun(String username) {
        return penggunaRepo.findByUsernameIgnoreCase(username).orElseThrow();
    }

    protected void sebagai(Pengguna p) {
        PenggunaMasuk m = new PenggunaMasuk(p);
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(m, null, m.getAuthorities()));
    }

    /** Menjalankan relay sampai outbox kosong, seperti penjadwal di latar belakang (tanpa konteks pengguna). */
    protected void tuntas() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        SecurityContextHolder.clearContext();
        for (int i = 0; i < 10 && relay.prosesSampaiTuntas() > 0; i++) {
            // ulangi sampai tidak ada event baru
        }
        if (a != null) {
            SecurityContextHolder.getContext().setAuthentication(a);
        }
    }

    protected void bayar(String kodeBilling) {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        SecurityContextHolder.clearContext();
        simponi.bayar(kodeBilling);
        tuntas();
        if (a != null) {
            SecurityContextHolder.getContext().setAuthentication(a);
        }
    }

    protected String kode(List<TagihanPnbp> tagihan) {
        return pnbp.tagihanAktif(tagihan).orElseThrow(() -> new AssertionError("Tagihan aktif tidak ditemukan")).getKodeBilling();
    }

    /** Nama unik tiga kata agar tidak bentrok dengan nama yang sudah ada (BR-07). */
    protected static String namaUnik() {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        return KATA[r.nextInt(KATA.length)] + " " + KATA[r.nextInt(KATA.length)] + " Uji" + Long.toString(r.nextLong(1_000_000L, 9_999_999L), 36);
    }

    /** NIK baru berformat benar (Jakarta Selatan, lahir 1990); simulator Dukcapil menganggapnya terdaftar. */
    protected static String nikBaru() {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        return "317106" + String.format("%02d", r.nextInt(1, 28)) + "0790" + String.format("%04d", r.nextInt(1001, 7999));
    }

    /** Membuat draf lengkap dan siap diajukan oleh notaris; mengembalikan nomor permohonan. */
    protected String drafSiap(Pengguna notaris, String nama, long modalDasar, long modalDisetor) {
        Long id = notaris.getIdPengguna();
        sebagai(notaris);
        Permohonan p = pengajuan.mulaiPendirian(id, nama, null);
        tuntas();
        bayar(kode(pnbp.tagihanPemesanan(p.getNomorPemesanan())));
        String n = p.getNomorPermohonan();
        sebagai(notaris);
        pengajuan.simpanDataPerseroan(n, id, new LayananPengajuan.DataPerseroanMasukan("Kota Jakarta Selatan", "Jl. Uji Coba No. 1",
                "Kuningan Barat", "Mampang Prapatan", "12710", BigDecimal.valueOf(modalDasar), BigDecimal.valueOf(modalDisetor),
                new BigDecimal("1000000")));
        String nikA = nikBaru();
        String nikB = nikBaru();
        pengajuan.tambahPengurus(n, id, nikA, "Budi Santoso Uji", "DIRUT");
        pengajuan.tambahPengurus(n, id, nikB, "Sri Wahyuni Uji", "KOMUT");
        long lembar = modalDisetor / 1_000_000L;
        pengajuan.tambahPemegangSaham(n, id, nikA, "Budi Santoso Uji", lembar * 6 / 10);
        pengajuan.tambahPemegangSaham(n, id, nikB, "Sri Wahyuni Uji", lembar - lembar * 6 / 10);
        pengajuan.tambahKbli(n, id, "62019");
        pengajuan.buatAktaContoh(n, id);
        pengajuan.simpanPemilikManfaat(n, id, Map.of(nikA, EnumSet.of(KriteriaBo.SAHAM_LEBIH_25, KriteriaBo.MENGENDALIKAN),
                nikB, Set.of(KriteriaBo.SAHAM_LEBIH_25)));
        tuntas();
        return n;
    }

    protected static String sandiDemo() {
        return DataContoh.KATA_SANDI;
    }
}
