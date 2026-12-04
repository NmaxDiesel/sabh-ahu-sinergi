package id.go.ahu.sabh.notifikasi;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.core.annotation.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import id.go.ahu.sabh.akun.Pengguna;
import id.go.ahu.sabh.akun.PenggunaRepository;
import id.go.ahu.sabh.akun.Peran;
import id.go.ahu.sabh.bersama.event.EventMasuk;
import id.go.ahu.sabh.bersama.event.JenisEvent;
import id.go.ahu.sabh.bersama.event.PelangganEvent;
import id.go.ahu.sabh.bersama.util.Format;
import id.go.ahu.sabh.nama.LayananNama;
import id.go.ahu.sabh.nama.PemesananNama;
import id.go.ahu.sabh.pengajuan.KueriPermohonan;
import id.go.ahu.sabh.pengajuan.Permohonan;
import id.go.ahu.sabh.pnbp.LayananPnbp;
import id.go.ahu.sabh.verifikasi.LayananVerifikasi;

/**
 * Layanan Notifikasi (Should Have): bereaksi terhadap event penting dan memberi tahu pengguna lewat
 * notifikasi di aplikasi serta email/WhatsApp. Pengiriman email dan WhatsApp disimulasikan dengan mencatatnya
 * di PESAN_KELUAR (tidak ada pesan yang benar-benar terkirim).
 */
@Service
@Order(70)
public class LayananNotifikasi implements PelangganEvent {

    private final NotifikasiRepository notifikasiRepo;
    private final PesanKeluarRepository pesanRepo;
    private final PenggunaRepository penggunaRepo;
    private final KueriPermohonan kueri;
    private final LayananNama layananNama;
    private final Format fmt;
    private final Clock jam;

    public LayananNotifikasi(NotifikasiRepository notifikasiRepo, PesanKeluarRepository pesanRepo, PenggunaRepository penggunaRepo,
            KueriPermohonan kueri, LayananNama layananNama, Format fmt, Clock jam) {
        this.notifikasiRepo = notifikasiRepo;
        this.pesanRepo = pesanRepo;
        this.penggunaRepo = penggunaRepo;
        this.kueri = kueri;
        this.layananNama = layananNama;
        this.fmt = fmt;
        this.jam = jam;
    }

    @Override
    public String nama() {
        return "notifikasi.pemberitahuan";
    }

    @Override
    public Set<String> jenisEvent() {
        return Set.of(JenisEvent.ORANG_DIPADANKAN, JenisEvent.TAGIHAN_DITERBITKAN, JenisEvent.PEMBAYARAN_LUNAS,
                JenisEvent.VERIFIKASI_DIMINTA, JenisEvent.PERMOHONAN_DIKEMBALIKAN, JenisEvent.PERMOHONAN_DITOLAK,
                JenisEvent.PERSEROAN_DISAHKAN);
    }

    @Override
    public void tangani(EventMasuk e) {
        switch (e.jenis()) {
            case JenisEvent.ORANG_DIPADANKAN -> {
                Long id = e.angka("idPemohon");
                if (id != null && e.teks("nomorPermohonan") != null) {
                    boolean padan = e.benar("padan");
                    kirim(id, "Validasi NIK " + e.teks("nama") + (padan ? ": padan" : ": tidak padan"),
                            padan ? "Hasil Dukcapil diterima" + ("TIDAK_VALID".equals(e.teks("kswp")) ? ", tetapi status KSWP di DJP tidak valid." : " dan KSWP valid.")
                                    : "Dukcapil: " + e.teks("alasan") + ". Periksa kembali NIK dan nama sesuai KTP.",
                            tautan(id, e.teks("nomorPermohonan")), false);
                }
            }
            case JenisEvent.TAGIHAN_DITERBITKAN -> {
                Long id = e.angka("idPemohon");
                String nomor = e.teks("nomor");
                kirim(id, "Kode billing PNBP terbit", "Kode billing " + fmt.kodeBilling(e.teks("kodeBilling")) + " sebesar "
                        + fmt.rupiah(e.desimal("nominal")) + ", berlaku s.d. " + fmt.waktu(Instant.parse(e.teks("kedaluwarsa")))
                        + ". Bayar lewat bank, ATM, atau m-banking (menu MPN G3).", tautanObjek(id, e.teks("objek"), nomor), true);
            }
            case JenisEvent.PEMBAYARAN_LUNAS -> {
                Optional<Long> id = pemilik(e.teks("objek"), e.teks("nomor"));
                id.ifPresent(i -> kirim(i, "Pembayaran PNBP diterima", "Billing " + fmt.kodeBilling(e.teks("kodeBilling"))
                        + " lunas dengan NTPN " + e.teks("ntpn") + ". Tidak perlu mengunggah bukti bayar.",
                        tautanObjek(i, e.teks("objek"), e.teks("nomor")), false));
            }
            case JenisEvent.VERIFIKASI_DIMINTA -> {
                if (!"PERORANGAN".equals(e.teks("jenisPerseroan"))) {
                    for (Pengguna v : penggunaRepo.findByPeranOrderByNamaLengkap(Peran.VERIFIKATOR)) {
                        Optional<String> prov = LayananVerifikasi.provinsiUnit(v.getUnitKerja());
                        if (prov.isEmpty() || prov.get().equals(e.teks("provinsi"))) {
                            kirim(v.getIdPengguna(), "Permohonan baru di antrean", e.teks("nomorPermohonan") + " · "
                                    + e.teks("namaPerseroan") + ". Target selesai paling lama 1 hari kerja.",
                                    "/verifikator/permohonan/" + e.teks("nomorPermohonan"), false);
                        }
                    }
                }
            }
            case JenisEvent.PERMOHONAN_DIKEMBALIKAN -> {
                Long id = e.angka("idPemohon");
                kirim(id, "Permohonan " + e.teks("nomorPermohonan") + " dikembalikan", "Catatan dari " + e.teks("oleh") + ": "
                        + e.teks("catatan"), tautan(id, e.teks("nomorPermohonan")), true);
            }
            case JenisEvent.PERMOHONAN_DITOLAK -> {
                Long id = e.angka("idPemohon");
                kirim(id, "Permohonan " + e.teks("nomorPermohonan") + " ditolak", "Alasan dari " + e.teks("oleh") + ": "
                        + e.teks("catatan"), tautan(id, e.teks("nomorPermohonan")), true);
            }
            case JenisEvent.PERSEROAN_DISAHKAN -> {
                Long id = e.angka("idPemohon");
                kirim(id, e.teks("namaPerseroan") + " resmi disahkan", "SK " + e.teks("nomorSk") + " dan NIB " + e.teks("nib")
                        + " sudah tersedia untuk diunduh.", tautan(id, e.teks("nomorPermohonan")), true);
            }
            default -> {
            }
        }
    }

    @Transactional
    public void kirim(Long idPengguna, String judul, String isi, String tautan, boolean jugaEmailDanWa) {
        if (idPengguna == null) {
            return;
        }
        Instant sekarang = Instant.now(jam);
        // Pemberitahuan yang sama dalam 10 menit terakhir tidak dikirim ulang (mis. validasi ulang setelah antrean pulih)
        if (tautan != null && notifikasiRepo.existsByIdPenggunaAndJudulAndTautanAndDibuatPadaAfter(idPengguna, potong(judul, 150), tautan, sekarang.minusSeconds(600))) {
            return;
        }
        Notifikasi n = new Notifikasi();
        n.setIdPengguna(idPengguna);
        n.setJudul(potong(judul, 150));
        n.setIsi(potong(isi, 500));
        n.setTautan(tautan);
        n.setDibaca(false);
        n.setDibuatPada(sekarang);
        notifikasiRepo.save(n);
        if (jugaEmailDanWa) {
            penggunaRepo.findById(idPengguna).ifPresent(u -> {
                simpanPesan("EMAIL", u.getEmail(), judul, isi, u.getIdPengguna(), sekarang);
                if (u.getNomorPonsel() != null) {
                    simpanPesan("WHATSAPP", u.getNomorPonsel(), judul, isi, u.getIdPengguna(), sekarang);
                }
            });
        }
    }

    @Transactional(readOnly = true)
    public long belumDibaca(Long idPengguna) {
        return notifikasiRepo.countByIdPenggunaAndDibacaFalse(idPengguna);
    }

    @Transactional(readOnly = true)
    public List<Notifikasi> daftar(Long idPengguna) {
        return notifikasiRepo.findTop50ByIdPenggunaOrderByDibuatPadaDesc(idPengguna);
    }

    @Transactional
    public void tandaiSemuaDibaca(Long idPengguna) {
        notifikasiRepo.tandaiSemuaDibaca(idPengguna);
    }

    @Transactional(readOnly = true)
    public Page<PesanKeluar> pesanKeluar(int halaman) {
        return pesanRepo.findAllByOrderByIdPesanDesc(PageRequest.of(halaman, 25));
    }

    private void simpanPesan(String kanal, String tujuan, String subjek, String isi, Long idPengguna, Instant waktu) {
        PesanKeluar p = new PesanKeluar();
        p.setKanal(kanal);
        p.setTujuan(tujuan);
        p.setSubjek(potong(subjek, 200));
        p.setIsi(potong(isi, 1000));
        p.setStatus("TERKIRIM_SIMULASI");
        p.setDibuatPada(waktu);
        p.setIdPengguna(idPengguna);
        pesanRepo.save(p);
    }

    private Optional<Long> pemilik(String objek, String nomor) {
        if (LayananPnbp.OBJEK_PERMOHONAN.equals(objek)) {
            return kueri.cariPermohonan(nomor).map(Permohonan::getIdPengguna);
        }
        return layananNama.pemesanan(nomor).map(PemesananNama::getIdPengguna);
    }

    private String tautanObjek(Long idPengguna, String objek, String nomor) {
        if (LayananPnbp.OBJEK_PERMOHONAN.equals(objek)) {
            return tautan(idPengguna, nomor);
        }
        return kueri.milik(idPengguna).stream().filter(p -> nomor.equals(p.getNomorPemesanan())).findFirst()
                .map(p -> tautan(idPengguna, p.getNomorPermohonan())).orElse("/notaris/pembayaran");
    }

    private String tautan(Long idPengguna, String nomorPermohonan) {
        boolean umk = penggunaRepo.findById(idPengguna).map(u -> u.getPeran() == Peran.PEMOHON_UMK).orElse(false);
        return (umk ? "/umk/permohonan/" : "/notaris/permohonan/") + nomorPermohonan;
    }

    private static String potong(String s, int maks) {
        return s == null ? "" : (s.length() > maks ? s.substring(0, maks - 1) + "…" : s);
    }
}
