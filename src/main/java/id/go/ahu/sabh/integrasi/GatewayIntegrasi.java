package id.go.ahu.sabh.integrasi;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import id.go.ahu.sabh.bersama.event.JenisEvent;
import id.go.ahu.sabh.bersama.event.PenerbitEvent;
import id.go.ahu.sabh.simulasi.MitraMenolak;
import id.go.ahu.sabh.simulasi.SimulatorBsre;
import id.go.ahu.sabh.simulasi.SimulatorDjp;
import id.go.ahu.sabh.simulasi.SimulatorDukcapil;
import id.go.ahu.sabh.simulasi.SimulatorOss;
import id.go.ahu.sabh.simulasi.SimulatorSimponi;
import jakarta.annotation.PreDestroy;

/**
 * Gateway Integrasi K/L: satu-satunya jalur SABH ke sistem mitra (anti-corruption layer).
 * Setiap panggilan melewati circuit breaker, dibatasi waktunya, dan dicatat di LOG_INTEGRASI (Zona 3).
 * Di arsitektur target, adaptor di kelas ini memanggil API Dukcapil, DJP, SIMPONI, BSrE, dan OSS lewat mTLS;
 * di prototipe, adaptor memanggil simulator.
 */
@Service
public class GatewayIntegrasi {

    public static final Map<String, String> NAMA_MITRA = Map.of(
            "DUKCAPIL", "Dukcapil", "DJP", "DJP Coretax", "SIMPONI", "SIMPONI/MPN G3", "BSRE", "BSrE", "OSS", "OSS");

    public record HasilPadan(boolean padan, String kodeRespons, String alasan, String nama, String tempatLahir,
            LocalDate tanggalLahir, String jalan, String rtRw, String kelurahan, String kecamatan, String kabKota,
            String provinsi) {
    }

    public record HasilKswp(boolean valid, String keterangan) {
    }

    public record HasilBilling(String kodeBilling, BigDecimal nominal, Instant terbit, Instant kedaluwarsa) {
    }

    public record HasilTte(String idTte, String nomorSeri, String tandaTangan, Instant waktu) {
    }

    public record StatusMitra(String kode, String nama, PemutusSirkuit.Keadaan keadaan, boolean bermasalah,
            Instant bermasalahSejak, long latensiTerakhirMs, int gagalBeruntun) {
    }

    private final SimulatorDukcapil dukcapil;
    private final SimulatorDjp djp;
    private final SimulatorSimponi simponi;
    private final SimulatorBsre bsre;
    private final SimulatorOss oss;
    private final PemutusSirkuit sirkuit;
    private final LogIntegrasi log;
    private final PenerbitEvent penerbit;
    private final Clock jam;
    private final long batasWaktuMs;
    private final ExecutorService eksekutor;

    public GatewayIntegrasi(SimulatorDukcapil dukcapil, SimulatorDjp djp, SimulatorSimponi simponi, SimulatorBsre bsre,
            SimulatorOss oss, PemutusSirkuit sirkuit, LogIntegrasi log, PenerbitEvent penerbit, Clock jam,
            @Value("${sabh.gateway.batas-waktu-ms:3000}") long batasWaktuMs) {
        this.dukcapil = dukcapil;
        this.djp = djp;
        this.simponi = simponi;
        this.bsre = bsre;
        this.oss = oss;
        this.sirkuit = sirkuit;
        this.log = log;
        this.penerbit = penerbit;
        this.jam = jam;
        this.batasWaktuMs = batasWaktuMs;
        AtomicInteger urut = new AtomicInteger();
        this.eksekutor = Executors.newCachedThreadPool(r -> {
            Thread t = new Thread(r, "gateway-mitra-" + urut.incrementAndGet());
            t.setDaemon(true);
            return t;
        });
    }

    @PreDestroy
    void tutup() {
        eksekutor.shutdownNow();
    }

    /** RULE-01: pemadanan NIK dan nama ke Dukcapil. */
    public HasilPadan padankanNik(String nik, String nama, String referensi) {
        var j = panggil("DUKCAPIL", "POST /v1/pemadanan-nik", referensi, nik + "|" + nama,
                () -> dukcapil.padankan(nik, nama), r -> r.kodeRespons());
        var d = j.data();
        return new HasilPadan(j.padan(), j.kodeRespons(), j.alasan(), d == null ? null : d.nama(),
                d == null ? null : d.tempatLahir(), d == null ? null : d.tanggalLahir(), d == null ? null : d.jalan(),
                d == null ? null : d.rtRw(), d == null ? null : d.kelurahan(), d == null ? null : d.kecamatan(),
                d == null ? null : d.kabKota(), d == null ? null : d.provinsi());
    }

    /** RULE-02: konfirmasi status wajib pajak ke DJP Coretax (NPWP orang pribadi = NIK). */
    public HasilKswp cekKswp(String nik, String referensi) {
        var j = panggil("DJP", "GET /v1/kswp/{npwp}", referensi, nik, () -> djp.cekKswp(nik), r -> r.kodeRespons());
        return new HasilKswp(j.valid(), j.keterangan());
    }

    /** FR-03: penerbitan kode billing SIMPONI 15 digit. */
    public HasilBilling buatBilling(String kodeTarif, BigDecimal nominal, String wajibBayar, String referensi) {
        var b = panggil("SIMPONI", "POST /v1/billing", referensi, kodeTarif + "|" + nominal + "|" + wajibBayar,
                () -> simponi.buatBilling(kodeTarif, nominal, wajibBayar, referensi), r -> "201");
        return new HasilBilling(b.kodeBilling(), b.nominal(), b.terbit(), b.kedaluwarsa());
    }

    /** TTE notaris saat mengajukan permohonan (sinkron karena passphrase tidak boleh disimpan). */
    public HasilTte tandaTanganiPengajuan(String nomorSkNotaris, String passphrase, String hashDokumen, String referensi) {
        var t = panggil("BSRE", "POST /v1/tte/sign", referensi, nomorSkNotaris + "|" + hashDokumen,
                () -> bsre.tandaTangani(nomorSkNotaris, passphrase, hashDokumen), r -> "200");
        return new HasilTte(t.idTte(), t.nomorSeri(), t.tandaTangan(), t.waktu());
    }

    /** FR-04 dan RULE-04: segel elektronik Ditjen AHU atas hash SK. */
    public HasilTte segelSk(String hashDokumen, String referensi) {
        var t = panggil("BSRE", "POST /v1/tte/seal", referensi, hashDokumen,
                () -> bsre.tandaTangani(SimulatorBsre.ID_SEGEL_AHU, null, hashDokumen), r -> "200");
        return new HasilTte(t.idTte(), t.nomorSeri(), t.tandaTangan(), t.waktu());
    }

    /** Pemeriksaan keabsahan TTE untuk halaman verifikasi publik. */
    public boolean verifikasiTte(String hashDokumen, String tandaTangan) {
        return panggil("BSRE", "POST /v1/tte/verify", null, hashDokumen, () -> bsre.verifikasi(hashDokumen, tandaTangan),
                r -> r ? "200" : "422");
    }

    /** FR-05 dan RULE-05: kirim data legalitas ke OSS untuk penerbitan NIB. */
    public String terbitkanNib(String nomorSk, String namaPerseroan, String referensi) {
        var j = panggil("OSS", "POST /v1/legalitas", referensi, nomorSk + "|" + namaPerseroan,
                () -> oss.terbitkanNib(nomorSk, namaPerseroan), r -> r.kodeRespons());
        return j.nib();
    }

    /**
     * Callback pelunasan dari MPN G3/SIMPONI. Kunci idempotensi disimpan di Zona 3; callback yang sama
     * diterima lagi tidak menghasilkan event baru. Mengembalikan true bila callback baru.
     */
    @Transactional
    public boolean terimaCallbackSimponi(String kodeBilling, String ntpn, Instant waktuBayar, String kunciIdempotensi) {
        long mulai = System.nanoTime();
        boolean baru = log.simpanKunciCallback(kunciIdempotensi, kodeBilling, ntpn);
        long latensi = (System.nanoTime() - mulai) / 1_000_000;
        if (!baru) {
            log.catat("SIMPONI", "CALLBACK /v1/pelunasan", null, kunciIdempotensi, "200", "BERHASIL", latensi,
                    "Callback ganda untuk billing " + kodeBilling + " diabaikan (idempoten)");
            return false;
        }
        penerbit.terbitkan(JenisEvent.PEMBAYARAN_DITERIMA, kodeBilling,
                Map.of("kodeBilling", kodeBilling, "ntpn", ntpn, "waktuBayar", waktuBayar.toString()));
        log.catat("SIMPONI", "CALLBACK /v1/pelunasan", null, kunciIdempotensi, "200", "BERHASIL", latensi,
                "Pelunasan billing " + kodeBilling + ", NTPN " + ntpn);
        return true;
    }

    public Map<String, StatusMitra> statusMitra() {
        Map<String, StatusMitra> hasil = new LinkedHashMap<>();
        for (String kode : new String[] {"DUKCAPIL", "DJP", "SIMPONI", "BSRE", "OSS"}) {
            PemutusSirkuit.Status s = sirkuit.status(kode);
            hasil.put(kode, new StatusMitra(kode, NAMA_MITRA.get(kode), s.getKeadaan(), sirkuit.bermasalah(kode),
                    s.getBermasalahSejak(), s.getLatensiTerakhirMs(), s.getGagalBeruntun()));
        }
        return hasil;
    }

    private <T> T panggil(String kode, String layananApi, String referensi, String payload, Callable<T> aksi,
            Function<T, String> kodeRespons) {
        String nama = NAMA_MITRA.get(kode);
        if (!sirkuit.izinkan(kode)) {
            log.catat(kode, layananApi, referensi, payload, null, "SIRKUIT_TERBUKA", 0,
                    "Panggilan ditahan circuit breaker");
            throw new GangguanMitra(kode, "Layanan " + nama + " sedang terganggu. Permintaan diantrekan dan dicoba ulang otomatis.");
        }
        long mulai = System.nanoTime();
        Future<T> tugas = eksekutor.submit(aksi);
        try {
            T hasil = tugas.get(batasWaktuMs, TimeUnit.MILLISECONDS);
            long latensi = (System.nanoTime() - mulai) / 1_000_000;
            sirkuit.sukses(kode, latensi);
            log.catat(kode, layananApi, referensi, payload, kodeRespons.apply(hasil), "BERHASIL", latensi, null);
            return hasil;
        } catch (TimeoutException e) {
            tugas.cancel(true);
            sirkuit.gagal(kode);
            log.catat(kode, layananApi, referensi, payload, "504", "TIMEOUT", batasWaktuMs, "Tidak ada jawaban dalam batas waktu");
            throw new GangguanMitra(kode, "Layanan " + nama + " tidak menjawab dalam " + batasWaktuMs / 1000 + " detik.");
        } catch (ExecutionException e) {
            long latensi = (System.nanoTime() - mulai) / 1_000_000;
            Throwable sebab = e.getCause();
            if (sebab instanceof MitraMenolak m) {
                sirkuit.sukses(kode, latensi);
                log.catat(kode, layananApi, referensi, payload, m.getKodeRespons(), "DITOLAK_MITRA", latensi, m.getMessage());
                throw new PenolakanMitra(kode, m.getKodeRespons(), m.getMessage());
            }
            sirkuit.gagal(kode);
            log.catat(kode, layananApi, referensi, payload, "503", "GAGAL", latensi,
                    sebab == null ? "Galat tidak dikenal" : sebab.getMessage());
            throw new GangguanMitra(kode, "Layanan " + nama + " sedang tidak dapat dihubungi.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new GangguanMitra(kode, "Panggilan ke " + nama + " terputus.");
        }
    }
}
