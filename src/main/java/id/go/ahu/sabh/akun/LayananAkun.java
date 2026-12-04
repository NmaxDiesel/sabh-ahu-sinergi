package id.go.ahu.sabh.akun;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import id.go.ahu.sabh.audit.LayananAudit;
import id.go.ahu.sabh.bersama.util.Nik;
import id.go.ahu.sabh.bersama.util.PelanggaranAturan;
import id.go.ahu.sabh.integrasi.GangguanMitra;
import id.go.ahu.sabh.integrasi.GatewayIntegrasi;
import id.go.ahu.sabh.integrasi.PenolakanMitra;

/** Layanan Akun dan Akses: pendaftaran pelaku usaha dengan pemadanan NIK, dan pengelolaan akun oleh admin. */
@Service
public class LayananAkun {

    public record DataPendaftaran(String nik, String namaLengkap, String email, String nomorPonsel, String kataSandi,
            String ulangiKataSandi) {
    }

    private final PenggunaRepository penggunaRepo;
    private final NotarisRepository notarisRepo;
    private final TeleponNotarisRepository teleponRepo;
    private final PasswordEncoder penyandi;
    private final GatewayIntegrasi gateway;
    private final LayananAudit audit;
    private final Clock jam;

    public LayananAkun(PenggunaRepository penggunaRepo, NotarisRepository notarisRepo, TeleponNotarisRepository teleponRepo,
            PasswordEncoder penyandi, GatewayIntegrasi gateway, LayananAudit audit, Clock jam) {
        this.penggunaRepo = penggunaRepo;
        this.notarisRepo = notarisRepo;
        this.teleponRepo = teleponRepo;
        this.penyandi = penyandi;
        this.gateway = gateway;
        this.audit = audit;
        this.jam = jam;
    }

    /** Pendaftaran akun pelaku UMK. NIK dan nama dipadankan langsung ke Dukcapil (RULE-01). */
    @Transactional
    public Pengguna daftarPelakuUsaha(DataPendaftaran d) {
        String nik = d.nik() == null ? "" : d.nik().replaceAll("\\s", "");
        Nik.periksaFormat(nik).ifPresent(p -> {
            throw new PelanggaranAturan("RULE-01", p);
        });
        String nama = d.namaLengkap() == null ? "" : d.namaLengkap().trim().replaceAll("\\s+", " ");
        if (nama.length() < 3 || !nama.matches("[A-Za-z .,'-]+")) {
            throw new PelanggaranAturan("Nama lengkap minimal 3 huruf dan ditulis sesuai KTP.");
        }
        String email = d.email() == null ? "" : d.email().trim().toLowerCase(Locale.ROOT);
        if (!email.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$")) {
            throw new PelanggaranAturan("Alamat email tidak valid.");
        }
        String ponsel = d.nomorPonsel() == null ? "" : d.nomorPonsel().replaceAll("[\\s-]", "");
        if (!ponsel.matches("^(\\+62|0)8\\d{7,12}$")) {
            throw new PelanggaranAturan("Nomor ponsel harus diawali 08 atau +628, 10 sampai 15 digit.");
        }
        periksaKataSandi(d.kataSandi(), d.ulangiKataSandi());
        if (Nik.usia(nik, LocalDate.now(jam)) < 17) {
            throw new PelanggaranAturan("BR-12", "Pendaftar harus berusia paling sedikit 17 tahun.");
        }
        if (penggunaRepo.existsByNik(nik)) {
            throw new PelanggaranAturan("NIK ini sudah terdaftar. Silakan masuk dengan akun yang ada.");
        }
        if (penggunaRepo.existsByEmailIgnoreCase(email) || penggunaRepo.existsByUsernameIgnoreCase(email)) {
            throw new PelanggaranAturan("Email ini sudah dipakai akun lain.");
        }
        GatewayIntegrasi.HasilPadan padan;
        try {
            padan = gateway.padankanNik(nik, nama, "PENDAFTARAN-AKUN");
        } catch (GangguanMitra e) {
            throw new PelanggaranAturan("Layanan Dukcapil sedang terganggu sehingga NIK belum dapat dipadankan. Coba lagi beberapa saat.");
        } catch (PenolakanMitra e) {
            throw new PelanggaranAturan("RULE-01", "Dukcapil menolak permintaan: " + e.getMessage());
        }
        if (!padan.padan()) {
            throw new PelanggaranAturan("RULE-01", "NIK dan nama tidak padan dengan data Dukcapil (" + padan.alasan()
                    + "). Periksa kembali sesuai KTP.");
        }
        Pengguna p = new Pengguna();
        p.setUsername(email);
        p.setEmail(email);
        p.setNik(nik);
        p.setNamaLengkap(nama);
        p.setPeran(Peran.PEMOHON_UMK);
        p.setStatusAkun("AKTIF");
        p.setTanggalDaftar(Instant.now(jam));
        p.setKataSandiHash(penyandi.encode(d.kataSandi()));
        p.setNomorPonsel(ponsel);
        penggunaRepo.save(p);
        audit.catatOleh(LayananAudit.ID_SISTEM, null, "akun", "Pendaftaran akun pelaku usaha " + email + " (NIK padan Dukcapil)", null, email);
        return p;
    }

    /** Membuat akun (dipakai data contoh). Kata sandi disimpan sebagai hash BCrypt. */
    @Transactional
    public Pengguna buatAkun(String username, String email, String nik, String nama, Peran peran, String unitKerja,
            String kataSandi, String ponsel, Instant tanggalDaftar) {
        Pengguna p = new Pengguna();
        p.setUsername(username);
        p.setEmail(email);
        p.setNik(nik);
        p.setNamaLengkap(nama);
        p.setPeran(peran);
        p.setUnitKerja(unitKerja);
        p.setStatusAkun("AKTIF");
        p.setTanggalDaftar(tanggalDaftar);
        p.setKataSandiHash(penyandi.encode(kataSandi));
        p.setNomorPonsel(ponsel);
        return penggunaRepo.save(p);
    }

    /** Membuat profil notaris beserta nomor teleponnya (dipakai data contoh). */
    @Transactional
    public Notaris buatNotaris(Pengguna akun, String nomorSkNotaris, String kedudukan, String jalan, String kabKota,
            String provinsi, LocalDate akhirSertifikat, String... telepon) {
        Notaris n = new Notaris();
        n.setNomorSkNotaris(nomorSkNotaris);
        n.setNamaNotaris(akun.getNamaLengkap());
        n.setKedudukan(kedudukan);
        n.setJalan(jalan);
        n.setKabKota(kabKota);
        n.setProvinsi(provinsi);
        n.setTanggalAkhirSertifikat(akhirSertifikat);
        n.setStatusSertifikatTte("AKTIF");
        n.setIdPengguna(akun.getIdPengguna());
        notarisRepo.save(n);
        for (String t : telepon) {
            TeleponNotaris tn = new TeleponNotaris();
            tn.setNomorSkNotaris(nomorSkNotaris);
            tn.setNomorTelepon(t);
            teleponRepo.save(tn);
        }
        return n;
    }

    @Transactional
    public void ubahStatus(Long idTarget, String statusBaru, Long idAdmin) {
        if (!"AKTIF".equals(statusBaru) && !"NONAKTIF".equals(statusBaru)) {
            throw new PelanggaranAturan("Status akun tidak dikenal.");
        }
        Pengguna p = penggunaRepo.findById(idTarget).orElseThrow(() -> new PelanggaranAturan("Akun tidak ditemukan."));
        if (p.getPeran() == Peran.SISTEM || p.getIdPengguna().equals(idAdmin)) {
            throw new PelanggaranAturan("Akun ini tidak dapat dinonaktifkan dari halaman ini.");
        }
        p.setStatusAkun(statusBaru);
        audit.catat("akun", ("AKTIF".equals(statusBaru) ? "Mengaktifkan" : "Menonaktifkan") + " akun " + p.getUsername(), null, null);
    }

    @Transactional(readOnly = true)
    public List<Pengguna> semuaPengguna() {
        return penggunaRepo.findByPeranNotOrderByPeranAscNamaLengkapAsc(Peran.SISTEM);
    }

    @Transactional(readOnly = true)
    public Optional<Pengguna> pengguna(Long id) {
        return penggunaRepo.findById(id);
    }

    @Transactional(readOnly = true)
    public Optional<Notaris> notarisDariPengguna(Long idPengguna) {
        return notarisRepo.findByIdPengguna(idPengguna);
    }

    @Transactional(readOnly = true)
    public List<TeleponNotaris> teleponNotaris(String nomorSk) {
        return teleponRepo.findByNomorSkNotaris(nomorSk);
    }

    private static void periksaKataSandi(String sandi, String ulangi) {
        if (sandi == null || sandi.length() < 8 || !sandi.matches(".*[A-Za-z].*") || !sandi.matches(".*\\d.*")) {
            throw new PelanggaranAturan("Kata sandi minimal 8 karakter dan memuat huruf serta angka.");
        }
        if (!sandi.equals(ulangi)) {
            throw new PelanggaranAturan("Ulangi kata sandi dengan isi yang sama.");
        }
    }
}
