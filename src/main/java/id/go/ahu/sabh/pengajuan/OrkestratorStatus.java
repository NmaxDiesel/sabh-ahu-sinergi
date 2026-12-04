package id.go.ahu.sabh.pengajuan;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.node.ObjectNode;

import id.go.ahu.sabh.bersama.event.EventMasuk;
import id.go.ahu.sabh.bersama.event.JenisEvent;
import id.go.ahu.sabh.bersama.event.PelangganEvent;
import id.go.ahu.sabh.bersama.event.PenerbitEvent;
import id.go.ahu.sabh.nama.LayananNama;
import id.go.ahu.sabh.pnbp.LayananPnbp;
import id.go.ahu.sabh.pnbp.TagihanPnbp;

/**
 * Orkestrator Status Berkas (Gambar 4 P12). Menerima event dari layanan lain lalu menjalankan transisi
 * Draf → Diajukan → Menunggu bayar → Dalam verifikasi → Disetujui → Disahkan, serta Dikembalikan dan Ditolak.
 * Hanya kelas ini dan LayananPengajuan yang mengubah status PERMOHONAN.
 */
@Component
@Order(40)
public class OrkestratorStatus implements PelangganEvent {

    private final PermohonanRepository permohonanRepo;
    private final OrangRepository orangRepo;
    private final KueriPermohonan kueri;
    private final LayananNama layananNama;
    private final LayananPnbp layananPnbp;
    private final PenerbitEvent penerbit;
    private final Clock jam;

    public OrkestratorStatus(PermohonanRepository permohonanRepo, OrangRepository orangRepo, KueriPermohonan kueri,
            LayananNama layananNama, LayananPnbp layananPnbp, PenerbitEvent penerbit, Clock jam) {
        this.permohonanRepo = permohonanRepo;
        this.orangRepo = orangRepo;
        this.kueri = kueri;
        this.layananNama = layananNama;
        this.layananPnbp = layananPnbp;
        this.penerbit = penerbit;
        this.jam = jam;
    }

    @Override
    public String nama() {
        return "pengajuan.orkestrator-status";
    }

    @Override
    public Set<String> jenisEvent() {
        return Set.of(JenisEvent.ORANG_DIPADANKAN, JenisEvent.IDENTITAS_DIPADANKAN, JenisEvent.PEMBAYARAN_LUNAS,
                JenisEvent.TAGIHAN_KEDALUWARSA, JenisEvent.PERMOHONAN_DISETUJUI, JenisEvent.PERMOHONAN_DIKEMBALIKAN,
                JenisEvent.PERMOHONAN_DITOLAK, JenisEvent.SK_DITERBITKAN, JenisEvent.NIB_DITERIMA,
                JenisEvent.PEMESANAN_NAMA_BERUBAH);
    }

    @Override
    public void tangani(EventMasuk e) {
        switch (e.jenis()) {
            case JenisEvent.ORANG_DIPADANKAN -> catatHasilPadan(e);
            case JenisEvent.IDENTITAS_DIPADANKAN -> identitasPadan(e.teks("nomorPermohonan"));
            case JenisEvent.PEMBAYARAN_LUNAS -> {
                if (LayananPnbp.OBJEK_PERMOHONAN.equals(e.teks("objek"))) {
                    permohonanRepo.findById(e.teks("nomor")).filter(p -> p.getStatusPermohonan() == StatusPermohonan.MENUNGGU_PEMBAYARAN)
                            .ifPresent(this::masukVerifikasi);
                }
            }
            case JenisEvent.TAGIHAN_KEDALUWARSA -> terbitkanUlang(e);
            case JenisEvent.PERMOHONAN_DISETUJUI -> ubah(e.teks("nomorPermohonan"), StatusPermohonan.DISETUJUI);
            case JenisEvent.PERMOHONAN_DIKEMBALIKAN -> ubah(e.teks("nomorPermohonan"), StatusPermohonan.DIKEMBALIKAN);
            case JenisEvent.PERMOHONAN_DITOLAK -> ditolak(e.teks("nomorPermohonan"));
            case JenisEvent.SK_DITERBITKAN -> skTerbit(e);
            case JenisEvent.NIB_DITERIMA -> nibDiterima(e);
            case JenisEvent.PEMESANAN_NAMA_BERUBAH -> {
                if ("KEDALUWARSA".equals(e.teks("status"))) {
                    permohonanRepo.findByNomorPemesanan(e.teks("nomorPemesanan"))
                            .filter(p -> p.getStatusPermohonan() == StatusPermohonan.DRAF).ifPresent(p -> {
                                p.setStatusPermohonan(StatusPermohonan.DIBATALKAN);
                                p.setDiperbaruiPada(Instant.now(jam));
                                kueri.perseroan(p.getIdPerseroan()).setStatusBadanHukum("BATAL");
                            });
                }
            }
            default -> {
            }
        }
    }

    private void catatHasilPadan(EventMasuk e) {
        orangRepo.findById(e.teks("nik")).ifPresent(o -> {
            Instant waktu = Instant.parse(e.teks("waktu"));
            o.setWaktuPadanDukcapil(waktu);
            if (e.benar("padan")) {
                o.setStatusPadanDukcapil(StatusPadan.PADAN);
                o.setStatusKswp(e.teks("kswp"));
                o.setWaktuCekKswp(waktu);
                if (e.teks("tempatLahir") != null) {
                    o.setTempatLahir(e.teks("tempatLahir"));
                }
                if (e.teks("tanggalLahir") != null) {
                    o.setTanggalLahir(LocalDate.parse(e.teks("tanggalLahir")));
                }
                o.setJalan(e.teks("jalan"));
                o.setRtRw(e.teks("rtRw"));
                o.setKelurahan(e.teks("kelurahan"));
                o.setKecamatan(e.teks("kecamatan"));
                o.setKabKota(e.teks("kabKota"));
                o.setProvinsi(e.teks("provinsi"));
            } else {
                o.setStatusPadanDukcapil(StatusPadan.TIDAK_PADAN);
                o.setStatusKswp(null);
            }
        });
    }

    private void identitasPadan(String nomor) {
        permohonanRepo.findById(nomor).filter(p -> p.getStatusPermohonan() == StatusPermohonan.DIAJUKAN).ifPresent(p -> {
            List<TagihanPnbp> tagihan = layananPnbp.tagihanPermohonan(nomor);
            if (layananPnbp.lunas(tagihan)) {
                // Perbaikan setelah dikembalikan: PNBP sudah lunas, langsung kembali ke verifikasi (BR-19)
                masukVerifikasi(p);
                return;
            }
            Perseroan s = kueri.perseroan(p.getIdPerseroan());
            p.setStatusPermohonan(StatusPermohonan.MENUNGGU_PEMBAYARAN);
            p.setDiperbaruiPada(Instant.now(jam));
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("nomorPermohonan", nomor);
            payload.put("kelompok", s.isPerorangan() ? "PT_PERORANGAN" : "PENGESAHAN_PT");
            payload.put("modalDasar", s.getModalDasar());
            payload.put("wajibBayar", s.getNamaPerseroan());
            payload.put("idPemohon", p.getIdPengguna());
            penerbit.terbitkan(JenisEvent.TAGIHAN_DIMINTA, nomor, payload);
        });
    }

    private void masukVerifikasi(Permohonan p) {
        Perseroan s = kueri.perseroan(p.getIdPerseroan());
        p.setStatusPermohonan(StatusPermohonan.DALAM_VERIFIKASI);
        p.setDiperbaruiPada(Instant.now(jam));
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("nomorPermohonan", p.getNomorPermohonan());
        payload.put("idPemohon", p.getIdPengguna());
        payload.put("namaPerseroan", s.getNamaPerseroan());
        payload.put("jenisPerseroan", s.getJenisPerseroan().name());
        payload.put("provinsi", s.getProvinsi());
        penerbit.terbitkan(JenisEvent.VERIFIKASI_DIMINTA, p.getNomorPermohonan(), payload);
    }

    private void terbitkanUlang(EventMasuk e) {
        String nomor = e.teks("nomor");
        if (LayananPnbp.OBJEK_PERMOHONAN.equals(e.teks("objek"))) {
            permohonanRepo.findById(nomor).filter(p -> p.getStatusPermohonan() == StatusPermohonan.MENUNGGU_PEMBAYARAN)
                    .ifPresent(p -> layananPnbp.mintaBillingUlang(LayananPnbp.OBJEK_PERMOHONAN, nomor, e.teks("kodeTarif"),
                            kueri.perseroan(p.getIdPerseroan()).getNamaPerseroan(), p.getIdPengguna()));
        } else {
            layananNama.pemesanan(nomor).filter(pn -> "AKTIF".equals(pn.getStatusPemesanan()))
                    .ifPresent(pn -> layananPnbp.mintaBillingUlang(LayananPnbp.OBJEK_PEMESANAN, nomor, e.teks("kodeTarif"),
                            pn.getNamaDiusulkan(), pn.getIdPengguna()));
        }
    }

    private void ubah(String nomor, StatusPermohonan status) {
        permohonanRepo.findById(nomor).ifPresent(p -> {
            p.setStatusPermohonan(status);
            p.setDiperbaruiPada(Instant.now(jam));
        });
    }

    private void ditolak(String nomor) {
        permohonanRepo.findById(nomor).ifPresent(p -> {
            p.setStatusPermohonan(StatusPermohonan.DITOLAK);
            p.setTanggalSelesai(Instant.now(jam));
            p.setDiperbaruiPada(Instant.now(jam));
            kueri.perseroan(p.getIdPerseroan()).setStatusBadanHukum("BATAL");
            if (p.getNomorPemesanan() != null) {
                layananNama.ubahStatus(p.getNomorPemesanan(), "DIBATALKAN");
            }
        });
    }

    private void skTerbit(EventMasuk e) {
        permohonanRepo.findById(e.teks("nomorPermohonan")).ifPresent(p -> {
            Instant sekarang = Instant.now(jam);
            p.setStatusPermohonan(StatusPermohonan.DISAHKAN);
            p.setTanggalSelesai(sekarang);
            p.setDiperbaruiPada(sekarang);
            Perseroan s = kueri.perseroan(p.getIdPerseroan());
            s.setStatusBadanHukum("AKTIF");
            ObjectNode payload = e.payload().deepCopy();
            payload.put("namaPerseroan", s.getNamaPerseroan());
            penerbit.terbitkan(JenisEvent.KIRIM_DATA_LEGALITAS, p.getNomorPermohonan(), payload);
        });
    }

    private void nibDiterima(EventMasuk e) {
        permohonanRepo.findById(e.teks("nomorPermohonan")).ifPresent(p -> {
            Perseroan s = kueri.perseroan(p.getIdPerseroan());
            s.setNib(e.teks("nib"));
            p.setDiperbaruiPada(Instant.now(jam));
            permohonanRepo.flush();
            ObjectNode payload = e.payload().deepCopy();
            payload.putPOJO("data", kueri.dataLegalitas(p.getNomorPermohonan()));
            penerbit.terbitkan(JenisEvent.PERSEROAN_DISAHKAN, p.getNomorPermohonan(), payload);
        });
    }
}
