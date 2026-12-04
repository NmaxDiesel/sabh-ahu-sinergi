package id.go.ahu.sabh.alur;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import id.go.ahu.sabh.UjiIntegrasi;
import id.go.ahu.sabh.akun.Pengguna;
import id.go.ahu.sabh.bersama.event.JenisEvent;
import id.go.ahu.sabh.bersama.event.OutboxEvent;
import id.go.ahu.sabh.bersama.event.OutboxEventRepository;
import id.go.ahu.sabh.integrasi.LogIntegrasi;
import id.go.ahu.sabh.pengajuan.Orang;
import id.go.ahu.sabh.pengajuan.OrangRepository;
import id.go.ahu.sabh.pengajuan.StatusPadan;
import id.go.ahu.sabh.pengajuan.StatusPermohonan;
import id.go.ahu.sabh.pnbp.TagihanPnbp;
import id.go.ahu.sabh.simulasi.ModeMitra;

@DisplayName("Ketahanan integrasi: antrean saat mitra terganggu, pemutus sirkuit, dan callback idempoten")
class KetahananIntegrasiTest extends UjiIntegrasi {

    @Autowired OrangRepository orangRepo;
    @Autowired OutboxEventRepository outbox;
    @Autowired LogIntegrasi logIntegrasi;

    @Test
    @DisplayName("Dukcapil terganggu: validasi diantrekan, sirkuit terbuka setelah 3 kegagalan, lalu pulih otomatis")
    void dukcapilTerganggu() {
        Pengguna ratna = akun("ratna.kusuma");
        String n = drafSiap(ratna, namaUnik(), 1_000_000_000L, 250_000_000L);
        jam.bekukan(jam.instant());
        simulator.atur("DUKCAPIL", ModeMitra.GANGGUAN);
        String nik = nikBaru();
        sebagai(ratna);
        pengajuan.tambahPengurus(n, ratna.getIdPengguna(), nik, "Dewi Lestari Uji", "DIR");
        for (int i = 0; i < 3; i++) {
            tuntas();
            jam.maju(Duration.ofSeconds(31));
        }
        assertThat(orangRepo.findById(nik).map(Orang::getStatusPadanDukcapil)).contains(StatusPadan.DIANTREKAN);
        assertThat(sirkuit.status("DUKCAPIL").getKeadaan().name()).isNotEqualTo("TERTUTUP");
        assertThat(logIntegrasi.daftar("DUKCAPIL", null, 0, 20)).anyMatch(l -> !l.isBerhasil());

        // Pengajuan tetap diterima walau validasi masih diantrekan (tidak menghalangi pengisian)
        sebagai(ratna);
        pengajuan.ajukan(n, ratna.getIdPengguna(), "tte2026", true);
        tuntas();
        assertThat(kueri.permohonan(n).getStatusPermohonan()).isEqualTo(StatusPermohonan.DIAJUKAN);

        // Dukcapil pulih; setelah masa sirkuit terbuka lewat, antrean diproses dan tagihan terbit
        simulator.atur("DUKCAPIL", ModeMitra.NORMAL);
        jam.maju(Duration.ofSeconds(31));
        tuntas();
        jam.maju(Duration.ofSeconds(31));
        tuntas();
        assertThat(orangRepo.findById(nik).map(Orang::getStatusPadanDukcapil)).contains(StatusPadan.PADAN);
        assertThat(kueri.permohonan(n).getStatusPermohonan()).isEqualTo(StatusPermohonan.MENUNGGU_PEMBAYARAN);
    }

    @Test
    @DisplayName("Callback SIMPONI yang dikirim ulang tidak membuat pelunasan ganda (idempoten)")
    void callbackIdempoten() {
        Pengguna ratna = akun("ratna.kusuma");
        sebagai(ratna);
        var p = pengajuan.mulaiPendirian(ratna.getIdPengguna(), namaUnik(), null);
        tuntas();
        String kode = kode(pnbp.tagihanPemesanan(p.getNomorPemesanan()));
        bayar(kode);
        simponi.kirimUlangCallback(kode);
        simponi.kirimUlangCallback(kode);
        tuntas();
        List<OutboxEvent> diterima = outbox.findByKunciAgregatOrderByIdEventAsc(kode).stream()
                .filter(e -> e.getJenisEvent().equals(JenisEvent.PEMBAYARAN_DITERIMA)).toList();
        assertThat(diterima).hasSize(1);
        List<TagihanPnbp> tagihan = pnbp.tagihanPemesanan(p.getNomorPemesanan());
        assertThat(tagihan).hasSize(1);
        assertThat(tagihan.get(0).isLunas()).isTrue();
    }
}
