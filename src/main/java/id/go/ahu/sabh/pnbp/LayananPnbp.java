package id.go.ahu.sabh.pnbp;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import id.go.ahu.sabh.audit.LayananAudit;
import id.go.ahu.sabh.bersama.event.EventMasuk;
import id.go.ahu.sabh.bersama.event.JenisEvent;
import id.go.ahu.sabh.bersama.event.PelangganEvent;
import id.go.ahu.sabh.bersama.event.PenerbitEvent;
import id.go.ahu.sabh.bersama.util.PelanggaranAturan;

/**
 * Layanan PNBP dan Pembayaran (FR-03, RULE-03): menghitung tarif, meminta kode billing lewat gateway,
 * mencatat TAGIHAN_PNBP, dan mengubah status menjadi LUNAS saat callback MPN G3 diterima.
 */
@Service
@Order(30)
public class LayananPnbp implements PelangganEvent {

    public static final String OBJEK_PERMOHONAN = "PERMOHONAN";
    public static final String OBJEK_PEMESANAN = "PEMESANAN";

    private final TarifPnbpRepository tarifRepo;
    private final TagihanPnbpRepository tagihanRepo;
    private final PenerbitEvent penerbit;
    private final LayananAudit audit;
    private final Clock jam;

    public LayananPnbp(TarifPnbpRepository tarifRepo, TagihanPnbpRepository tagihanRepo, PenerbitEvent penerbit,
            LayananAudit audit, Clock jam) {
        this.tarifRepo = tarifRepo;
        this.tagihanRepo = tagihanRepo;
        this.penerbit = penerbit;
        this.audit = audit;
        this.jam = jam;
    }

    @Override
    public String nama() {
        return "pnbp.tagihan";
    }

    @Override
    public Set<String> jenisEvent() {
        return Set.of(JenisEvent.PEMESANAN_NAMA_DIBUAT, JenisEvent.TAGIHAN_DIMINTA, JenisEvent.BILLING_DIBUAT,
                JenisEvent.PEMBAYARAN_DITERIMA);
    }

    @Override
    public void tangani(EventMasuk e) {
        switch (e.jenis()) {
            case JenisEvent.PEMESANAN_NAMA_DIBUAT -> {
                if (e.benar("perluTagihan")) {
                    TarifPnbp t = tarifTunggal("PEMESANAN_NAMA");
                    mintaBilling(OBJEK_PEMESANAN, e.teks("nomorPemesanan"), t, e.teks("wajibBayar"), e.angka("idPemohon"));
                }
            }
            case JenisEvent.TAGIHAN_DIMINTA -> {
                TarifPnbp t = tarifUntuk(e.teks("kelompok"), e.desimal("modalDasar"));
                mintaBilling(OBJEK_PERMOHONAN, e.teks("nomorPermohonan"), t, e.teks("wajibBayar"), e.angka("idPemohon"));
            }
            case JenisEvent.BILLING_DIBUAT -> catatTagihan(e);
            case JenisEvent.PEMBAYARAN_DITERIMA -> terimaPelunasan(e.teks("kodeBilling"), e.teks("ntpn"),
                    Instant.parse(e.teks("waktuBayar")));
            default -> {
            }
        }
    }

    /** BR-11: tarif dipilih menurut kelompok layanan dan rentang modal dasar. */
    public TarifPnbp tarifUntuk(String kelompok, BigDecimal modalDasar) {
        List<TarifPnbp> daftar = tarifRepo.findByKelompokLayananOrderByBatasModalBawahAsc(kelompok);
        if (daftar.isEmpty()) {
            throw new PelanggaranAturan("BR-11", "Tarif PNBP untuk layanan " + kelompok + " belum diatur.");
        }
        if (daftar.size() == 1 || modalDasar == null) {
            return daftar.get(0);
        }
        for (TarifPnbp t : daftar) {
            boolean diAtasBawah = t.getBatasModalBawah() == null || modalDasar.compareTo(t.getBatasModalBawah()) >= 0;
            boolean diBawahAtas = t.getBatasModalAtas() == null || modalDasar.compareTo(t.getBatasModalAtas()) <= 0;
            if (diAtasBawah && diBawahAtas) {
                return t;
            }
        }
        return daftar.get(daftar.size() - 1);
    }

    public TarifPnbp tarifTunggal(String kelompok) {
        return tarifUntuk(kelompok, null);
    }

    /** Semua tagihan (untuk laporan PNBP admin). */
    public List<TagihanPnbp> tagihanSemua() {
        return tagihanRepo.findAll();
    }

    public List<TagihanPnbp> tagihanPermohonan(String nomorPermohonan) {
        return tagihanRepo.findByNomorPermohonanOrderByTanggalTerbitDesc(nomorPermohonan);
    }

    public List<TagihanPnbp> tagihanPemesanan(String nomorPemesanan) {
        return nomorPemesanan == null ? List.of() : tagihanRepo.findByNomorPemesananOrderByTanggalTerbitDesc(nomorPemesanan);
    }

    public Optional<TagihanPnbp> tagihanAktif(List<TagihanPnbp> daftar) {
        return daftar.stream().filter(t -> !TagihanPnbp.KEDALUWARSA.equals(t.getStatusBayar())).findFirst();
    }

    public boolean lunas(List<TagihanPnbp> daftar) {
        return daftar.stream().anyMatch(TagihanPnbp::isLunas);
    }

    public List<TagihanPnbp> tagihanMilik(Collection<String> nomorPermohonan, Collection<String> nomorPemesanan) {
        if (nomorPermohonan.isEmpty() && nomorPemesanan.isEmpty()) {
            return List.of();
        }
        return tagihanRepo.milikObjek(nomorPermohonan.isEmpty() ? List.of("-") : nomorPermohonan,
                nomorPemesanan.isEmpty() ? List.of("-") : nomorPemesanan);
    }

    public Optional<TagihanPnbp> tagihan(String kodeBilling) {
        return tagihanRepo.findById(kodeBilling);
    }

    public List<TarifPnbp> semuaTarif() {
        return tarifRepo.findAllByOrderByKelompokLayananAscBatasModalBawahAsc();
    }

    /** Perubahan tarif cukup lewat data, tanpa rilis ulang (karakteristik evolvability P12). */
    @Transactional
    public void ubahTarif(String kodeTarif, BigDecimal tarifBaru) {
        if (tarifBaru == null || tarifBaru.signum() < 0) {
            throw new PelanggaranAturan("Tarif harus berupa angka nol atau lebih.");
        }
        TarifPnbp t = tarifRepo.findById(kodeTarif).orElseThrow(() -> new PelanggaranAturan("Kode tarif tidak dikenal."));
        BigDecimal lama = t.getTarif();
        t.setTarif(tarifBaru);
        audit.catat("pnbp", "Tarif " + kodeTarif + " diubah dari " + lama.toPlainString() + " menjadi " + tarifBaru.toPlainString(),
                null, kodeTarif + "|" + lama + "|" + tarifBaru);
    }

    /** Billing yang lewat masa berlaku ditandai kedaluwarsa lalu diterbitkan ulang (asumsi 7 hari, Tugas 4). */
    @Transactional
    public int kedaluwarsakanBilling() {
        List<TagihanPnbp> lewat = tagihanRepo.findByStatusBayarAndTanggalKedaluwarsaBefore(TagihanPnbp.BELUM_BAYAR, Instant.now(jam));
        for (TagihanPnbp t : lewat) {
            t.setStatusBayar(TagihanPnbp.KEDALUWARSA);
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("kodeBilling", t.getKodeBilling());
            payload.put("objek", t.getNomorPermohonan() != null ? OBJEK_PERMOHONAN : OBJEK_PEMESANAN);
            payload.put("nomor", t.getNomorPermohonan() != null ? t.getNomorPermohonan() : t.getNomorPemesanan());
            payload.put("kodeTarif", t.getKodeTarif());
            payload.put("nominal", t.getNominal());
            penerbit.terbitkan(JenisEvent.TAGIHAN_KEDALUWARSA, (String) payload.get("nomor"), payload);
        }
        return lewat.size();
    }

    /** Dipanggil orkestrator untuk menerbitkan ulang billing yang kedaluwarsa. */
    public void mintaBillingUlang(String objek, String nomor, String kodeTarif, String wajibBayar, Long idPemohon) {
        TarifPnbp t = tarifRepo.findById(kodeTarif).orElseThrow();
        mintaBilling(objek, nomor, t, wajibBayar, idPemohon);
    }

    private void mintaBilling(String objek, String nomor, TarifPnbp tarif, String wajibBayar, Long idPemohon) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("objek", objek);
        payload.put("nomor", nomor);
        payload.put("kodeTarif", tarif.getKodeTarif());
        payload.put("nominal", tarif.getTarif());
        payload.put("uraianTarif", tarif.getUraianTarif());
        payload.put("wajibBayar", wajibBayar);
        payload.put("idPemohon", idPemohon);
        penerbit.terbitkan(JenisEvent.BUAT_BILLING, nomor, payload);
    }

    private void catatTagihan(EventMasuk e) {
        if (tagihanRepo.existsById(e.teks("kodeBilling"))) {
            return;
        }
        TagihanPnbp t = new TagihanPnbp();
        t.setKodeBilling(e.teks("kodeBilling"));
        t.setKodeTarif(e.teks("kodeTarif"));
        t.setNominal(e.desimal("nominal"));
        t.setTanggalTerbit(Instant.parse(e.teks("terbit")));
        t.setTanggalKedaluwarsa(Instant.parse(e.teks("kedaluwarsa")));
        t.setStatusBayar(TagihanPnbp.BELUM_BAYAR);
        if (OBJEK_PERMOHONAN.equals(e.teks("objek"))) {
            t.setNomorPermohonan(e.teks("nomor"));
        } else {
            t.setNomorPemesanan(e.teks("nomor"));
        }
        tagihanRepo.save(t);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("objek", e.teks("objek"));
        payload.put("nomor", e.teks("nomor"));
        payload.put("kodeBilling", t.getKodeBilling());
        payload.put("nominal", t.getNominal());
        payload.put("kedaluwarsa", t.getTanggalKedaluwarsa().toString());
        payload.put("idPemohon", e.angka("idPemohon"));
        penerbit.terbitkan(JenisEvent.TAGIHAN_DITERBITKAN, e.kunciAgregat(), payload);
    }

    /** Idempoten: callback ganda atas billing yang sudah lunas tidak menghasilkan pembayaran kedua. */
    private void terimaPelunasan(String kodeBilling, String ntpn, Instant waktuBayar) {
        TagihanPnbp t = tagihanRepo.findById(kodeBilling).orElse(null);
        if (t == null || t.isLunas()) {
            return;
        }
        t.setStatusBayar(TagihanPnbp.LUNAS);
        t.setNtpn(ntpn);
        t.setTanggalBayar(waktuBayar);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("objek", t.getNomorPermohonan() != null ? OBJEK_PERMOHONAN : OBJEK_PEMESANAN);
        payload.put("nomor", t.getNomorPermohonan() != null ? t.getNomorPermohonan() : t.getNomorPemesanan());
        payload.put("kodeBilling", kodeBilling);
        payload.put("ntpn", ntpn);
        payload.put("nominal", t.getNominal());
        payload.put("waktuBayar", waktuBayar.toString());
        penerbit.terbitkan(JenisEvent.PEMBAYARAN_LUNAS, (String) payload.get("nomor"), payload);
    }
}
