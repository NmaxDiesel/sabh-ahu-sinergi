package id.go.ahu.sabh.pengajuan;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import id.go.ahu.sabh.akun.Notaris;
import id.go.ahu.sabh.akun.NotarisRepository;
import id.go.ahu.sabh.akun.Pengguna;
import id.go.ahu.sabh.akun.PenggunaRepository;
import id.go.ahu.sabh.akun.Peran;
import id.go.ahu.sabh.audit.LayananAudit;
import id.go.ahu.sabh.bersama.event.JenisEvent;
import id.go.ahu.sabh.bersama.event.PenerbitEvent;
import id.go.ahu.sabh.bersama.penomoran.LayananPenomoran;
import id.go.ahu.sabh.bersama.util.Hash;
import id.go.ahu.sabh.bersama.util.Nik;
import id.go.ahu.sabh.bersama.util.PelanggaranAturan;
import id.go.ahu.sabh.bersama.util.Wilayah;
import id.go.ahu.sabh.dokumen.PembuatAktaContoh;
import id.go.ahu.sabh.dokumen.RepositoriDokumen;
import id.go.ahu.sabh.integrasi.GangguanMitra;
import id.go.ahu.sabh.integrasi.GatewayIntegrasi;
import id.go.ahu.sabh.integrasi.PenolakanMitra;
import id.go.ahu.sabh.nama.LayananNama;
import id.go.ahu.sabh.nama.PemesananNama;
import id.go.ahu.sabh.pnbp.LayananPnbp;

/**
 * Layanan Pengajuan (Pengelola Draf pada Gambar 4 P12): menyimpan isian per langkah, memeriksa aturan bisnis,
 * lalu mengajukan permohonan. Perubahan data dan event ditulis dalam satu transaksi (pola outbox).
 */
@Service
public class LayananPengajuan {

    public record DataPerseroanMasukan(String kabKota, String jalan, String kelurahan, String kecamatan, String kodePos,
            BigDecimal modalDasar, BigDecimal modalDisetor, BigDecimal nilaiNominalSaham) {
    }

    public record DataUmkMasukan(String nama, BigDecimal modalDasar, BigDecimal modalDisetor, String jalan, String kelurahan,
            String kecamatan, String kabKota, String kodePos) {
    }

    /** Nilai nominal per lembar saham PT Perorangan (asumsi prototipe). */
    public static final BigDecimal NOMINAL_PT_PERORANGAN = new BigDecimal("1000");

    private final PermohonanRepository permohonanRepo;
    private final PerseroanRepository perseroanRepo;
    private final OrangRepository orangRepo;
    private final JabatanRepository jabatanRepo;
    private final PengurusRepository pengurusRepo;
    private final KepemilikanSahamRepository sahamRepo;
    private final PemilikManfaatRepository boRepo;
    private final KriteriaPemilikManfaatRepository kriteriaRepo;
    private final KegiatanUsahaRepository kegiatanRepo;
    private final AktaRepository aktaRepo;
    private final NotarisRepository notarisRepo;
    private final PenggunaRepository penggunaRepo;
    private final KueriPermohonan kueri;
    private final MesinAturanBisnis aturan;
    private final LayananNama layananNama;
    private final LayananPnbp layananPnbp;
    private final RepositoriDokumen repositoriDokumen;
    private final PembuatAktaContoh pembuatAkta;
    private final GatewayIntegrasi gateway;
    private final LayananPenomoran penomoran;
    private final PenerbitEvent penerbit;
    private final LayananAudit audit;
    private final ObjectMapper json;
    private final Clock jam;

    public LayananPengajuan(PermohonanRepository permohonanRepo, PerseroanRepository perseroanRepo, OrangRepository orangRepo,
            JabatanRepository jabatanRepo, PengurusRepository pengurusRepo, KepemilikanSahamRepository sahamRepo,
            PemilikManfaatRepository boRepo, KriteriaPemilikManfaatRepository kriteriaRepo, KegiatanUsahaRepository kegiatanRepo,
            AktaRepository aktaRepo, NotarisRepository notarisRepo, PenggunaRepository penggunaRepo, KueriPermohonan kueri,
            MesinAturanBisnis aturan, LayananNama layananNama, LayananPnbp layananPnbp, RepositoriDokumen repositoriDokumen,
            PembuatAktaContoh pembuatAkta, GatewayIntegrasi gateway, LayananPenomoran penomoran, PenerbitEvent penerbit,
            LayananAudit audit, ObjectMapper json, Clock jam) {
        this.permohonanRepo = permohonanRepo;
        this.perseroanRepo = perseroanRepo;
        this.orangRepo = orangRepo;
        this.jabatanRepo = jabatanRepo;
        this.pengurusRepo = pengurusRepo;
        this.sahamRepo = sahamRepo;
        this.boRepo = boRepo;
        this.kriteriaRepo = kriteriaRepo;
        this.kegiatanRepo = kegiatanRepo;
        this.aktaRepo = aktaRepo;
        this.notarisRepo = notarisRepo;
        this.penggunaRepo = penggunaRepo;
        this.kueri = kueri;
        this.aturan = aturan;
        this.layananNama = layananNama;
        this.layananPnbp = layananPnbp;
        this.repositoriDokumen = repositoriDokumen;
        this.pembuatAkta = pembuatAkta;
        this.gateway = gateway;
        this.penomoran = penomoran;
        this.penerbit = penerbit;
        this.audit = audit;
        this.json = json;
        this.jam = jam;
    }

    // ------------------------------------------------------------------ Notaris: pendirian PT

    /** Langkah 1: memesan nama, lalu membuat draf permohonan pendirian PT. */
    @Transactional
    public Permohonan mulaiPendirian(Long idPengguna, String nama, String singkatan) {
        Notaris notaris = notarisRepo.findByIdPengguna(idPengguna)
                .orElseThrow(() -> new PelanggaranAturan("FR-01", "Hanya akun notaris yang dapat mengajukan pendirian PT."));
        PemesananNama pn = layananNama.pesan(idPengguna, nama, singkatan, false, true, notaris.getNamaNotaris());
        Perseroan s = new Perseroan();
        s.setIdPerseroan(penomoran.idPerseroan());
        s.setNamaPerseroan(pn.getNamaDiusulkan());
        s.setSingkatan(pn.getSingkatan());
        s.setJenisPerseroan(JenisPerseroan.PERSEKUTUAN_MODAL);
        s.setStatusBadanHukum("DALAM_PROSES");
        perseroanRepo.save(s);
        Permohonan p = buatPermohonan(JenisLayanan.PENDIRIAN_PT, s.getIdPerseroan(), idPengguna, pn.getNomorPemesanan(), 2);
        audit.catat("pengajuan", "Membuat draf pendirian " + s.getNamaPerseroan(), p.getNomorPermohonan(), null);
        return p;
    }

    /** Langkah 3: data perseroan (kedudukan, alamat, modal). */
    @Transactional
    public void simpanDataPerseroan(String nomor, Long idPengguna, DataPerseroanMasukan m) {
        Permohonan p = milikDanBolehDiubah(nomor, idPengguna);
        Perseroan s = kueri.perseroan(p.getIdPerseroan());
        Wilayah.KabKota w = Wilayah.berdasarkanNama(m.kabKota())
                .orElseThrow(() -> new PelanggaranAturan("Pilih kedudukan dari daftar kabupaten/kota."));
        periksaModal(m.modalDasar(), m.modalDisetor(), m.nilaiNominalSaham());
        s.setKabKota(w.nama());
        s.setProvinsi(w.provinsi());
        s.setJalan(wajib(m.jalan(), "Alamat jalan"));
        s.setKelurahan(bersih(m.kelurahan()));
        s.setKecamatan(bersih(m.kecamatan()));
        s.setKodePos(kodePos(m.kodePos()));
        s.setModalDasar(m.modalDasar());
        s.setModalDisetor(m.modalDisetor());
        s.setNilaiNominalSaham(m.nilaiNominalSaham());
        sentuh(p, 3);
    }

    @Transactional
    public void tambahPengurus(String nomor, Long idPengguna, String nik, String nama, String kodeJabatan) {
        Permohonan p = milikDanBolehDiubah(nomor, idPengguna);
        String nikBersih = nikValid(nik);
        Jabatan j = jabatanRepo.findById(kodeJabatan == null ? "" : kodeJabatan)
                .orElseThrow(() -> new PelanggaranAturan("Pilih jabatan pengurus."));
        List<KueriPermohonan.BarisPengurus> ada = kueri.pengurus(p.getIdPerseroan());
        for (KueriPermohonan.BarisPengurus b : ada) {
            if (b.nik().equals(nikBersih) && b.isDireksi() != j.isDireksi()) {
                throw new PelanggaranAturan("Seseorang tidak dapat menjadi anggota Direksi dan Dewan Komisaris sekaligus.");
            }
            if (b.nik().equals(nikBersih)) {
                throw new PelanggaranAturan(b.nama() + " sudah tercatat sebagai " + b.namaJabatan() + ".");
            }
            if (b.kodeJabatan().equals(kodeJabatan) && ("DIRUT".equals(kodeJabatan) || "KOMUT".equals(kodeJabatan))) {
                throw new PelanggaranAturan(j.getNamaJabatan() + " sudah diisi oleh " + b.nama() + ".");
            }
        }
        pastikanOrang(nikBersih, nama, p);
        Pengurus baru = new Pengurus();
        baru.setIdPerseroan(p.getIdPerseroan());
        baru.setNik(nikBersih);
        baru.setKodeJabatan(j.getKodeJabatan());
        baru.setTanggalMulai(LocalDate.now(jam));
        pengurusRepo.save(baru);
        sentuh(p, 3);
    }

    @Transactional
    public void hapusPengurus(String nomor, Long idPengguna, String nik, String kodeJabatan) {
        Permohonan p = milikDanBolehDiubah(nomor, idPengguna);
        pengurusRepo.deleteById(new Pengurus.Kunci(p.getIdPerseroan(), nik, kodeJabatan));
        sentuh(p, 3);
    }

    @Transactional
    public void tambahPemegangSaham(String nomor, Long idPengguna, String nik, String nama, Long lembar) {
        Permohonan p = milikDanBolehDiubah(nomor, idPengguna);
        String nikBersih = nikValid(nik);
        if (lembar == null || lembar <= 0) {
            throw new PelanggaranAturan("Jumlah lembar saham harus lebih dari 0.");
        }
        pastikanOrang(nikBersih, nama, p);
        KepemilikanSaham k = sahamRepo.findById(new KepemilikanSaham.Kunci(p.getIdPerseroan(), nikBersih)).orElseGet(() -> {
            KepemilikanSaham b = new KepemilikanSaham();
            b.setIdPerseroan(p.getIdPerseroan());
            b.setNik(nikBersih);
            b.setKlasifikasiSaham("BIASA");
            return b;
        });
        k.setJumlahLembar(lembar);
        sahamRepo.save(k);
        sentuh(p, 3);
    }

    @Transactional
    public void hapusPemegangSaham(String nomor, Long idPengguna, String nik) {
        Permohonan p = milikDanBolehDiubah(nomor, idPengguna);
        sahamRepo.deleteById(new KepemilikanSaham.Kunci(p.getIdPerseroan(), nik));
        sentuh(p, 3);
    }

    @Transactional
    public void tambahKbli(String nomor, Long idPengguna, String kode) {
        Permohonan p = milikDanBolehDiubah(nomor, idPengguna);
        Kbli k = kueri.kbliKode(kode).filter(x -> "KELOMPOK".equals(x.getTingkat()))
                .orElseThrow(() -> new PelanggaranAturan("BR-16", "Pilih kode KBLI 5 digit (tingkat kelompok) dari daftar."));
        KegiatanUsaha ku = new KegiatanUsaha();
        ku.setIdPerseroan(p.getIdPerseroan());
        ku.setKodeKbli(k.getKodeKbli());
        kegiatanRepo.save(ku);
        sentuh(p, 3);
    }

    @Transactional
    public void hapusKbli(String nomor, Long idPengguna, String kode) {
        Permohonan p = milikDanBolehDiubah(nomor, idPengguna);
        kegiatanRepo.deleteById(new KegiatanUsaha.Kunci(p.getIdPerseroan(), kode));
        sentuh(p, 3);
    }

    /** Mengunggah salinan akta pendirian (PDF). Hash SHA-256 disimpan sebagai bukti keutuhan berkas. */
    @Transactional
    public void unggahAkta(String nomor, Long idPengguna, String nomorAkta, LocalDate tanggalAkta, String namaBerkas, byte[] isi) {
        Permohonan p = milikDanBolehDiubah(nomor, idPengguna);
        Notaris n = notarisRepo.findByIdPengguna(idPengguna).orElseThrow(() -> new PelanggaranAturan("Akun bukan akun notaris."));
        String noAkta = wajib(nomorAkta, "Nomor akta");
        if (noAkta.length() > 50) {
            throw new PelanggaranAturan("Nomor akta paling panjang 50 karakter.");
        }
        if (tanggalAkta == null || tanggalAkta.isAfter(LocalDate.now(jam))) {
            throw new PelanggaranAturan("Tanggal akta wajib diisi dan tidak boleh melewati hari ini.");
        }
        if (isi == null || isi.length == 0) {
            throw new PelanggaranAturan("Pilih berkas PDF salinan akta.");
        }
        int halaman;
        try (PDDocument d = Loader.loadPDF(isi)) {
            halaman = d.getNumberOfPages();
        } catch (IOException e) {
            throw new PelanggaranAturan("Berkas bukan PDF yang valid. Unggah salinan akta dalam format PDF.");
        }
        Akta.Kunci kunci = new Akta.Kunci(n.getNomorSkNotaris(), noAkta, tanggalAkta);
        aktaRepo.findById(kunci).ifPresent(a -> {
            if (!a.getNomorPermohonan().equals(nomor)) {
                throw new PelanggaranAturan("Akta nomor " + noAkta + " tanggal tersebut sudah dipakai pada permohonan "
                        + a.getNomorPermohonan() + ".");
            }
        });
        aktaRepo.findByNomorPermohonan(nomor).ifPresent(a -> {
            aktaRepo.delete(a);
            aktaRepo.flush();
        });
        String nama = namaBerkas == null || namaBerkas.isBlank() ? "akta-" + noAkta + ".pdf" : namaBerkas;
        RepositoriDokumen.Berkas b = repositoriDokumen.simpan("AKTA", nama, "application/pdf", isi, halaman);
        Akta a = new Akta();
        a.setNomorSkNotaris(n.getNomorSkNotaris());
        a.setNomorAkta(noAkta);
        a.setTanggalAkta(tanggalAkta);
        a.setJenisAkta("PENDIRIAN");
        a.setHashBerkas(b.hash());
        a.setLokasiBerkas(b.lokasi());
        a.setNomorPermohonan(nomor);
        aktaRepo.save(a);
        sentuh(p, 3);
        audit.catat("pengajuan", "Mengunggah akta nomor " + noAkta + " (" + halaman + " halaman)", nomor, b.hash());
    }

    /** Membuat akta contoh fiktif dari data yang sudah diisi, untuk uji coba tanpa berkas sendiri. */
    @Transactional
    public void buatAktaContoh(String nomor, Long idPengguna) {
        Permohonan p = milikDanBolehDiubah(nomor, idPengguna);
        Perseroan s = kueri.perseroan(p.getIdPerseroan());
        Notaris n = notarisRepo.findByIdPengguna(idPengguna).orElseThrow(() -> new PelanggaranAturan("Akun bukan akun notaris."));
        List<KueriPermohonan.BarisPengurus> pengurus = kueri.pengurus(s.getIdPerseroan());
        if (s.getModalDisetor() == null || pengurus.isEmpty()) {
            throw new PelanggaranAturan("Simpan data perseroan dan tambahkan pengurus terlebih dahulu, lalu buat akta contoh.");
        }
        Map<String, PembuatAktaContoh.Orang> orang = new LinkedHashMap<>();
        for (KueriPermohonan.BarisPengurus b : pengurus) {
            orang.put(b.nik(), new PembuatAktaContoh.Orang(b.nama(), b.namaJabatan(), 0));
        }
        for (KueriPermohonan.BarisSaham b : kueri.saham(s.getIdPerseroan())) {
            PembuatAktaContoh.Orang lama = orang.get(b.nik());
            orang.put(b.nik(), new PembuatAktaContoh.Orang(b.nama(), lama == null ? "Pemegang saham" : lama.jabatan(), b.lembar()));
        }
        String nomorAkta = String.valueOf(11 + aktaRepo.hitungMilikNotaris(n.getNomorSkNotaris()));
        LocalDate tanggal = LocalDate.now(jam);
        PembuatAktaContoh.Hasil h = pembuatAkta.buat(new PembuatAktaContoh.DataAkta(nomorAkta, tanggal, n.getNamaNotaris(),
                n.getKedudukan(), s.getNamaPerseroan(), s.getKabKota(), s.getAlamatLengkap(), s.getModalDasar(), s.getModalDisetor(),
                s.getNilaiNominalSaham(), kueri.kbli(s.getIdPerseroan()).stream().map(k -> k.getKodeKbli() + " " + k.getJudulKbli()).toList(),
                new ArrayList<>(orang.values())));
        unggahAkta(nomor, idPengguna, nomorAkta, tanggal, "akta-contoh-" + nomorAkta + ".pdf", h.isi());
    }

    /** Langkah 4: pemilik manfaat beserta kriterianya (BR-15). */
    @Transactional
    public void simpanPemilikManfaat(String nomor, Long idPengguna, Map<String, Set<KriteriaBo>> pilihan) {
        Permohonan p = milikDanBolehDiubah(nomor, idPengguna);
        String id = p.getIdPerseroan();
        Set<String> boleh = new HashSet<>();
        kueri.orangTerkait(id).forEach(o -> boleh.add(o.getNik()));
        Map<String, Set<KriteriaBo>> terpilih = new LinkedHashMap<>();
        pilihan.forEach((nik, k) -> {
            if (k != null && !k.isEmpty()) {
                if (!boleh.contains(nik)) {
                    throw new PelanggaranAturan("Pemilik manfaat harus tercatat sebagai pengurus, pemegang saham, atau ditambahkan lebih dulu.");
                }
                terpilih.put(nik, k);
            }
        });
        if (terpilih.isEmpty()) {
            throw new PelanggaranAturan("BR-15", "Tetapkan paling sedikit satu pemilik manfaat dengan sedikitnya satu kriteria.");
        }
        kriteriaRepo.deleteAll(kriteriaRepo.findByIdPerseroan(id));
        kriteriaRepo.flush();
        List<PemilikManfaat> lama = boRepo.findByIdPerseroan(id);
        Set<String> tetap = new HashSet<>(terpilih.keySet());
        // orang yang ditambahkan khusus sebagai pemilik manfaat tetap dipertahankan walau belum dicentang
        Set<String> anggota = new HashSet<>();
        kueri.pengurus(id).forEach(b -> anggota.add(b.nik()));
        kueri.saham(id).forEach(b -> anggota.add(b.nik()));
        for (PemilikManfaat bo : lama) {
            if (!tetap.contains(bo.getNik()) && anggota.contains(bo.getNik())) {
                boRepo.delete(bo);
            }
        }
        boRepo.flush();
        LocalDate hariIni = LocalDate.now(jam);
        terpilih.forEach((nik, kriteria) -> {
            PemilikManfaat bo = boRepo.findById(new PemilikManfaat.Kunci(id, nik)).orElseGet(PemilikManfaat::new);
            bo.setIdPerseroan(id);
            bo.setNik(nik);
            bo.setTanggalDeklarasi(hariIni);
            boRepo.save(bo);
            for (KriteriaBo k : kriteria) {
                KriteriaPemilikManfaat km = new KriteriaPemilikManfaat();
                km.setIdPerseroan(id);
                km.setNik(nik);
                km.setKriteriaBo(k.name());
                kriteriaRepo.save(km);
            }
        });
        sentuh(p, 5);
    }

    /** Menambahkan orang di luar pengurus dan pemegang saham sebagai calon pemilik manfaat. */
    @Transactional
    public void tambahCalonPemilikManfaat(String nomor, Long idPengguna, String nik, String nama) {
        Permohonan p = milikDanBolehDiubah(nomor, idPengguna);
        String nikBersih = nikValid(nik);
        pastikanOrang(nikBersih, nama, p);
        if (boRepo.findById(new PemilikManfaat.Kunci(p.getIdPerseroan(), nikBersih)).isEmpty()) {
            PemilikManfaat bo = new PemilikManfaat();
            bo.setIdPerseroan(p.getIdPerseroan());
            bo.setNik(nikBersih);
            bo.setTanggalDeklarasi(LocalDate.now(jam));
            boRepo.save(bo);
        }
        sentuh(p, 4);
    }

    @Transactional(readOnly = true)
    public List<MesinAturanBisnis.Hasil> periksaKesiapan(String nomor) {
        Permohonan p = kueri.permohonan(nomor);
        Perseroan s = kueri.perseroan(p.getIdPerseroan());
        Optional<PemesananNama> pn = layananNama.pemesanan(p.getNomorPemesanan());
        boolean namaLunas = layananPnbp.lunas(layananPnbp.tagihanPemesanan(p.getNomorPemesanan()));
        int lain = 0;
        if (s.isPerorangan()) {
            List<KueriPermohonan.BarisSaham> saham = kueri.saham(s.getIdPerseroan());
            if (!saham.isEmpty()) {
                Instant awalTahun = LocalDate.now(jam).withDayOfYear(1).atStartOfDay(ZoneId.of("Asia/Jakarta")).toInstant();
                lain = (int) permohonanRepo.ptPeroranganOlehNikSejak(saham.get(0).nik(), awalTahun).stream()
                        .filter(x -> !x.getNomorPermohonan().equals(nomor)).count();
            }
        }
        return aturan.periksa(new MesinAturanBisnis.Konteks(p, s, kueri.pengurus(s.getIdPerseroan()), kueri.saham(s.getIdPerseroan()),
                kueri.pemilikManfaat(s.getIdPerseroan()), kueri.kbli(s.getIdPerseroan()), kueri.akta(nomor), kueri.notarisPemohon(p),
                pn, namaLunas, lain, LocalDate.now(jam)));
    }

    /**
     * Langkah 5: menandatangani dengan TTE notaris lalu mengajukan. Setelah ini permohonan dikunci dan
     * validasi NIK/NPWP berjalan di belakang (event PermohonanDiajukan), sehingga jawaban kembali dalam hitungan detik.
     */
    @Transactional
    public void ajukan(String nomor, Long idPengguna, String passphrase, boolean setuju) {
        Permohonan p = milikDanBolehDiubah(nomor, idPengguna);
        if (!setuju) {
            throw new PelanggaranAturan("Centang pernyataan bahwa data yang diajukan sesuai akta dan dokumen asli.");
        }
        if (passphrase == null || passphrase.isBlank()) {
            throw new PelanggaranAturan("Masukkan passphrase TTE untuk menandatangani permohonan.");
        }
        pastikanSiap(nomor);
        Notaris n = notarisRepo.findByIdPengguna(idPengguna).orElseThrow();
        String hash = hashDataPengajuan(nomor);
        GatewayIntegrasi.HasilTte tte;
        try {
            tte = gateway.tandaTanganiPengajuan(n.getNomorSkNotaris(), passphrase, hash, nomor);
        } catch (PenolakanMitra e) {
            throw new PelanggaranAturan("BSrE menolak TTE: " + e.getMessage());
        } catch (GangguanMitra e) {
            throw new PelanggaranAturan("Layanan BSrE sedang terganggu sehingga TTE belum dapat dibubuhkan. "
                    + "Data Anda tetap tersimpan; coba lagi beberapa saat.");
        }
        p.setIdTtePengaju(tte.idTte());
        ajukanInternal(p, "Mengajukan permohonan dengan TTE notaris (" + tte.idTte() + ")");
    }

    @Transactional
    public void batalkan(String nomor, Long idPengguna) {
        Permohonan p = kueri.permohonanMilik(nomor, idPengguna);
        if (p.getStatusPermohonan() != StatusPermohonan.DRAF) {
            throw new PelanggaranAturan("Hanya draf yang belum diajukan yang dapat dibatalkan.");
        }
        p.setStatusPermohonan(StatusPermohonan.DIBATALKAN);
        p.setDiperbaruiPada(Instant.now(jam));
        kueri.perseroan(p.getIdPerseroan()).setStatusBadanHukum("BATAL");
        if (p.getNomorPemesanan() != null) {
            layananNama.ubahStatus(p.getNomorPemesanan(), "DIBATALKAN");
        }
        audit.catat("pengajuan", "Membatalkan draf", nomor, null);
    }

    // ------------------------------------------------------------------ Pelaku UMK: PT Perorangan

    /** Membuat draf PT Perorangan sekaligus (kegiatan usaha, nama, modal, dan alamat). */
    @Transactional
    public Permohonan buatPtPerorangan(Long idPengguna, DataUmkMasukan m, List<String> kodeKbli) {
        Pengguna u = penggunaRepo.findById(idPengguna).filter(x -> x.getPeran() == Peran.PEMOHON_UMK && x.getNik() != null)
                .orElseThrow(() -> new PelanggaranAturan("FR-01", "Pendaftaran PT Perorangan hanya untuk akun pelaku usaha ber-NIK."));
        if (kodeKbli == null || kodeKbli.isEmpty()) {
            throw new PelanggaranAturan("BR-16", "Pilih paling sedikit satu kegiatan usaha.");
        }
        periksaPendiriUmk(u);
        periksaModalUmk(m.modalDasar(), m.modalDisetor());
        Wilayah.KabKota w = Wilayah.berdasarkanNama(m.kabKota())
                .orElseThrow(() -> new PelanggaranAturan("Pilih kabupaten/kota dari daftar."));
        PemesananNama pn = layananNama.pesan(idPengguna, m.nama(), null, true, false, u.getNamaLengkap());
        Perseroan s = new Perseroan();
        s.setIdPerseroan(penomoran.idPerseroan());
        s.setNamaPerseroan(pn.getNamaDiusulkan());
        s.setJenisPerseroan(JenisPerseroan.PERORANGAN);
        s.setStatusBadanHukum("DALAM_PROSES");
        isiAlamatUmk(s, m, w);
        perseroanRepo.save(s);
        Permohonan p = buatPermohonan(JenisLayanan.PENDAFTARAN_PT_PERORANGAN, s.getIdPerseroan(), idPengguna, pn.getNomorPemesanan(), 4);
        Orang pendiri = orangRepo.findById(u.getNik()).orElseGet(() -> {
            Orang o = new Orang();
            o.setNik(u.getNik());
            o.setNamaLengkap(u.getNamaLengkap());
            o.setTanggalLahir(Nik.tanggalLahir(u.getNik()).orElse(null));
            o.setKewarganegaraan("WNI");
            o.setStatusPadanDukcapil(StatusPadan.BELUM_DIPERIKSA);
            return orangRepo.save(o);
        });
        Pengurus direktur = new Pengurus();
        direktur.setIdPerseroan(s.getIdPerseroan());
        direktur.setNik(pendiri.getNik());
        direktur.setKodeJabatan("DIR");
        direktur.setTanggalMulai(LocalDate.now(jam));
        pengurusRepo.save(direktur);
        aturSahamPendiri(s);
        PemilikManfaat bo = new PemilikManfaat();
        bo.setIdPerseroan(s.getIdPerseroan());
        bo.setNik(pendiri.getNik());
        bo.setTanggalDeklarasi(LocalDate.now(jam));
        boRepo.save(bo);
        for (KriteriaBo k : EnumSet.of(KriteriaBo.SAHAM_LEBIH_25, KriteriaBo.MENGENDALIKAN)) {
            KriteriaPemilikManfaat km = new KriteriaPemilikManfaat();
            km.setIdPerseroan(s.getIdPerseroan());
            km.setNik(pendiri.getNik());
            km.setKriteriaBo(k.name());
            kriteriaRepo.save(km);
        }
        simpanDaftarKbli(s.getIdPerseroan(), kodeKbli);
        audit.catat("pengajuan", "Membuat draf PT Perorangan " + s.getNamaPerseroan(), p.getNomorPermohonan(), null);
        return p;
    }

    @Transactional
    public void ubahKbliUmk(String nomor, Long idPengguna, List<String> kodeKbli) {
        Permohonan p = milikDanBolehDiubah(nomor, idPengguna);
        if (kodeKbli == null || kodeKbli.isEmpty()) {
            throw new PelanggaranAturan("BR-16", "Pilih paling sedikit satu kegiatan usaha.");
        }
        kegiatanRepo.deleteAll(kegiatanRepo.findByIdPerseroan(p.getIdPerseroan()));
        kegiatanRepo.flush();
        simpanDaftarKbli(p.getIdPerseroan(), kodeKbli);
        sentuh(p, 4);
    }

    @Transactional
    public void ubahDataUmk(String nomor, Long idPengguna, DataUmkMasukan m) {
        Permohonan p = milikDanBolehDiubah(nomor, idPengguna);
        Perseroan s = kueri.perseroan(p.getIdPerseroan());
        periksaModalUmk(m.modalDasar(), m.modalDisetor());
        Wilayah.KabKota w = Wilayah.berdasarkanNama(m.kabKota())
                .orElseThrow(() -> new PelanggaranAturan("Pilih kabupaten/kota dari daftar."));
        String namaBaru = id.go.ahu.sabh.nama.PencocokNama.rapikan(m.nama());
        if (!namaBaru.equals(s.getNamaPerseroan())) {
            Pengguna u = penggunaRepo.findById(idPengguna).orElseThrow();
            if (p.getNomorPemesanan() != null) {
                layananNama.ubahStatus(p.getNomorPemesanan(), "DIBATALKAN");
            }
            s.setStatusBadanHukum("BATAL");
            perseroanRepo.saveAndFlush(s);
            PemesananNama pn = layananNama.pesan(idPengguna, m.nama(), null, true, false, u.getNamaLengkap());
            s.setNamaPerseroan(pn.getNamaDiusulkan());
            s.setStatusBadanHukum("DALAM_PROSES");
            p.setNomorPemesanan(pn.getNomorPemesanan());
        }
        isiAlamatUmk(s, m, w);
        aturSahamPendiri(s);
        sentuh(p, 4);
    }

    @Transactional
    public void ajukanPtPerorangan(String nomor, Long idPengguna) {
        Permohonan p = milikDanBolehDiubah(nomor, idPengguna);
        pastikanSiap(nomor);
        ajukanInternal(p, "Mengajukan pendaftaran PT Perorangan");
    }

    // ------------------------------------------------------------------ bantuan

    private void ajukanInternal(Permohonan p, String uraianAudit) {
        Instant sekarang = Instant.now(jam);
        p.setStatusPermohonan(StatusPermohonan.DIAJUKAN);
        p.setTanggalDiajukan(sekarang);
        sentuh(p, 6);
        Perseroan s = kueri.perseroan(p.getIdPerseroan());
        if (p.getNomorPemesanan() != null) {
            layananNama.ubahStatus(p.getNomorPemesanan(), "TERPAKAI");
        }
        List<Map<String, Object>> orang = new ArrayList<>();
        for (Orang o : kueri.orangTerkait(s.getIdPerseroan())) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("nik", o.getNik());
            m.put("nama", o.getNamaLengkap());
            m.put("statusPadan", o.getStatusPadanDukcapil().name());
            m.put("statusKswp", o.getStatusKswp());
            m.put("waktuPadan", o.getWaktuPadanDukcapil() == null ? null : o.getWaktuPadanDukcapil().toString());
            orang.add(m);
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("nomorPermohonan", p.getNomorPermohonan());
        payload.put("idPemohon", p.getIdPengguna());
        payload.put("namaPerseroan", s.getNamaPerseroan());
        payload.put("jenisPerseroan", s.getJenisPerseroan().name());
        payload.put("orang", orang);
        penerbit.terbitkan(JenisEvent.PERMOHONAN_DIAJUKAN, p.getNomorPermohonan(), payload);
        audit.catat("pengajuan", uraianAudit, p.getNomorPermohonan(), hashDataPengajuan(p.getNomorPermohonan()));
    }

    private void pastikanSiap(String nomor) {
        List<String> gagal = periksaKesiapan(nomor).stream().filter(h -> !h.lulus())
                .map(h -> h.uraian() + " (" + h.kode() + ")").toList();
        if (!gagal.isEmpty()) {
            throw new PelanggaranAturan("Permohonan belum dapat diajukan: " + String.join("; ", gagal) + ".");
        }
    }

    private String hashDataPengajuan(String nomor) {
        try {
            return Hash.sha256Hex(json.writeValueAsString(kueri.dataLegalitas(nomor)));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private Permohonan buatPermohonan(JenisLayanan jenis, String idPerseroan, Long idPengguna, String nomorPemesanan, int langkah) {
        Instant sekarang = Instant.now(jam);
        Permohonan p = new Permohonan();
        p.setNomorPermohonan(penomoran.nomorPermohonan());
        p.setJenisLayanan(jenis);
        p.setStatusPermohonan(StatusPermohonan.DRAF);
        p.setIdPerseroan(idPerseroan);
        p.setIdPengguna(idPengguna);
        p.setNomorPemesanan(nomorPemesanan);
        p.setDibuatPada(sekarang);
        p.setDiperbaruiPada(sekarang);
        p.setLangkahTerakhir(langkah);
        return permohonanRepo.save(p);
    }

    private Permohonan milikDanBolehDiubah(String nomor, Long idPengguna) {
        Permohonan p = kueri.permohonanMilik(nomor, idPengguna);
        if (!p.bolehDiubah()) {
            throw new PelanggaranAturan("Permohonan sudah diajukan. Data dikunci sampai ada keputusan verifikasi.");
        }
        return p;
    }

    private void sentuh(Permohonan p, int langkah) {
        p.setDiperbaruiPada(Instant.now(jam));
        p.setLangkahTerakhir(Math.max(p.getLangkahTerakhir(), langkah));
    }

    /**
     * Memastikan data orang tersedia. Orang baru atau yang belum padan dipadankan ke Dukcapil di belakang
     * (event PemadananDiminta); pengisian formulir tidak perlu menunggu hasilnya.
     */
    private Orang pastikanOrang(String nik, String nama, Permohonan p) {
        String namaBersih = namaOrang(nama);
        Optional<Orang> ada = orangRepo.findById(nik);
        Orang o;
        if (ada.isPresent()) {
            o = ada.get();
            if (o.getStatusPadanDukcapil() == StatusPadan.PADAN) {
                if (!samaNama(o.getNamaLengkap(), namaBersih)) {
                    throw new PelanggaranAturan("RULE-01", "Nama tidak sesuai dengan data kependudukan untuk NIK tersebut. "
                            + "Periksa penulisan nama sesuai KTP.");
                }
                return o;
            }
            o.setNamaLengkap(namaBersih);
        } else {
            o = new Orang();
            o.setNik(nik);
            o.setNamaLengkap(namaBersih);
            o.setTanggalLahir(Nik.tanggalLahir(nik).orElse(null));
            o.setKewarganegaraan("WNI");
        }
        o.setStatusPadanDukcapil(StatusPadan.DIANTREKAN);
        o.setStatusKswp(null);
        orangRepo.save(o);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("nik", nik);
        payload.put("nama", namaBersih);
        payload.put("nomorPermohonan", p.getNomorPermohonan());
        payload.put("idPemohon", p.getIdPengguna());
        penerbit.terbitkan(JenisEvent.PEMADANAN_DIMINTA, p.getNomorPermohonan(), payload);
        return o;
    }

    private void periksaPendiriUmk(Pengguna u) {
        int usia = Nik.usia(u.getNik(), LocalDate.now(jam));
        if (usia < 17) {
            throw new PelanggaranAturan("BR-12", "Pendiri PT Perorangan harus berusia paling sedikit 17 tahun.");
        }
        Instant awalTahun = LocalDate.now(jam).withDayOfYear(1).atStartOfDay(ZoneId.of("Asia/Jakarta")).toInstant();
        List<Permohonan> lain = permohonanRepo.ptPeroranganOlehNikSejak(u.getNik(), awalTahun);
        if (!lain.isEmpty()) {
            String nama = kueri.perseroan(lain.get(0).getIdPerseroan()).getNamaPerseroan();
            throw new PelanggaranAturan("PP 8/2021", "Satu orang hanya dapat mendirikan satu PT Perorangan dalam satu tahun. "
                    + "Tahun ini Anda sudah mendaftarkan " + nama + ".");
        }
    }

    private void periksaModal(BigDecimal dasar, BigDecimal disetor, BigDecimal nominal) {
        if (dasar == null || dasar.signum() <= 0) {
            throw new PelanggaranAturan("Modal dasar wajib diisi dan lebih dari 0.");
        }
        if (disetor == null || disetor.signum() <= 0) {
            throw new PelanggaranAturan("Modal disetor wajib diisi dan lebih dari 0.");
        }
        if (disetor.compareTo(dasar) > 0) {
            throw new PelanggaranAturan("Modal disetor tidak boleh melebihi modal dasar.");
        }
        if (disetor.multiply(BigDecimal.valueOf(4)).compareTo(dasar) < 0) {
            BigDecimal minimal = dasar.divide(BigDecimal.valueOf(4), 0, java.math.RoundingMode.CEILING);
            throw new PelanggaranAturan("BR-13", "Modal disetor minimal 25% dari modal dasar, yaitu Rp"
                    + String.format(Locale.forLanguageTag("id"), "%,d", minimal.longValue()).replace(',', '.') + ".");
        }
        if (nominal == null || nominal.signum() <= 0) {
            throw new PelanggaranAturan("Nilai nominal per lembar saham wajib diisi dan lebih dari 0.");
        }
        if (disetor.remainder(nominal).signum() != 0) {
            throw new PelanggaranAturan("BR-14", "Modal disetor harus habis dibagi nilai nominal per lembar agar jumlah lembar saham bulat.");
        }
    }

    private void periksaModalUmk(BigDecimal dasar, BigDecimal disetor) {
        periksaModal(dasar, disetor, NOMINAL_PT_PERORANGAN);
        if (dasar.compareTo(MesinAturanBisnis.BATAS_MODAL_UMK) > 0) {
            throw new PelanggaranAturan("UMK", "Modal dasar PT Perorangan paling banyak Rp5.000.000.000 (kriteria usaha mikro dan kecil).");
        }
    }

    private void isiAlamatUmk(Perseroan s, DataUmkMasukan m, Wilayah.KabKota w) {
        s.setJalan(wajib(m.jalan(), "Alamat usaha"));
        s.setKelurahan(bersih(m.kelurahan()));
        s.setKecamatan(bersih(m.kecamatan()));
        s.setKabKota(w.nama());
        s.setProvinsi(w.provinsi());
        s.setKodePos(kodePos(m.kodePos()));
        s.setModalDasar(m.modalDasar());
        s.setModalDisetor(m.modalDisetor());
        s.setNilaiNominalSaham(NOMINAL_PT_PERORANGAN);
    }

    private void aturSahamPendiri(Perseroan s) {
        Pengurus pendiri = pengurusRepo.findByIdPerseroan(s.getIdPerseroan()).stream().findFirst().orElse(null);
        if (pendiri == null) {
            return;
        }
        KepemilikanSaham k = sahamRepo.findById(new KepemilikanSaham.Kunci(s.getIdPerseroan(), pendiri.getNik())).orElseGet(() -> {
            KepemilikanSaham b = new KepemilikanSaham();
            b.setIdPerseroan(s.getIdPerseroan());
            b.setNik(pendiri.getNik());
            b.setKlasifikasiSaham("BIASA");
            return b;
        });
        k.setJumlahLembar(s.getModalDisetor().divide(NOMINAL_PT_PERORANGAN).longValueExact());
        sahamRepo.save(k);
    }

    private void simpanDaftarKbli(String idPerseroan, List<String> kodeKbli) {
        for (String kode : new LinkedHashSet<>(kodeKbli)) {
            Kbli k = kueri.kbliKode(kode).filter(x -> "KELOMPOK".equals(x.getTingkat()))
                    .orElseThrow(() -> new PelanggaranAturan("BR-16", "Kode KBLI " + kode + " tidak dikenal."));
            KegiatanUsaha ku = new KegiatanUsaha();
            ku.setIdPerseroan(idPerseroan);
            ku.setKodeKbli(k.getKodeKbli());
            kegiatanRepo.save(ku);
        }
    }

    private static String nikValid(String nik) {
        String bersih = nik == null ? "" : nik.replaceAll("\\s", "");
        Nik.periksaFormat(bersih).ifPresent(pesan -> {
            throw new PelanggaranAturan("RULE-01", pesan);
        });
        return bersih;
    }

    private static String namaOrang(String nama) {
        String n = nama == null ? "" : nama.trim().replaceAll("\\s+", " ");
        if (n.length() < 3 || n.length() > 150 || !n.matches("[A-Za-z .,'-]+")) {
            throw new PelanggaranAturan("Nama lengkap 3 sampai 150 huruf, sesuai KTP (boleh memakai titik, koma, atau tanda petik).");
        }
        return n;
    }

    private static boolean samaNama(String a, String b) {
        return a.toUpperCase(Locale.ROOT).replaceAll("[^A-Z]", "").equals(b.toUpperCase(Locale.ROOT).replaceAll("[^A-Z]", ""));
    }

    private static String wajib(String nilai, String label) {
        if (nilai == null || nilai.isBlank()) {
            throw new PelanggaranAturan(label + " wajib diisi.");
        }
        return nilai.trim();
    }

    private static String bersih(String nilai) {
        return nilai == null || nilai.isBlank() ? null : nilai.trim();
    }

    private static String kodePos(String kode) {
        String k = kode == null ? "" : kode.trim();
        if (!k.matches("\\d{5}")) {
            throw new PelanggaranAturan("Kode pos harus 5 digit angka.");
        }
        return k;
    }

}
