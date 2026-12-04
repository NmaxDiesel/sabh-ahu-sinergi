package id.go.ahu.sabh.nama;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import id.go.ahu.sabh.audit.LayananAudit;
import id.go.ahu.sabh.bersama.event.JenisEvent;
import id.go.ahu.sabh.bersama.event.PenerbitEvent;
import id.go.ahu.sabh.bersama.penomoran.LayananPenomoran;
import id.go.ahu.sabh.bersama.util.Format;
import id.go.ahu.sabh.bersama.util.PelanggaranAturan;

/** Layanan Nama Perseroan: uji ketersediaan nama (BR-07), pemesanan, dan masa berlaku 60 hari (BR-08). */
@Service
public class LayananNama {

    public record NamaMirip(String nama, String keterangan, double skor) {
    }

    public record HasilCek(String namaRapi, boolean tersedia, String pesan, List<NamaMirip> mirip) {
    }

    private final PemesananNamaRepository repositori;
    private final SumberNamaTerdaftar sumberNama;
    private final LayananPenomoran penomoran;
    private final PenerbitEvent penerbit;
    private final LayananAudit audit;
    private final Format fmt;
    private final Clock jam;

    public LayananNama(PemesananNamaRepository repositori, SumberNamaTerdaftar sumberNama, LayananPenomoran penomoran,
            PenerbitEvent penerbit, LayananAudit audit, Format fmt, Clock jam) {
        this.repositori = repositori;
        this.sumberNama = sumberNama;
        this.penomoran = penomoran;
        this.penerbit = penerbit;
        this.audit = audit;
        this.fmt = fmt;
        this.jam = jam;
    }

    @Transactional(readOnly = true)
    public HasilCek cek(String masukan, boolean perorangan) {
        String rapi = PencocokNama.rapikan(masukan);
        Optional<String> galat = PencocokNama.periksaFormat(rapi, perorangan);
        if (galat.isPresent()) {
            return new HasilCek(rapi, false, galat.get(), List.of());
        }
        Map<String, String> pembanding = new LinkedHashMap<>();
        for (SumberNamaTerdaftar.NamaTerdaftar n : sumberNama.namaTerpakai()) {
            pembanding.put(n.nama(), n.keterangan());
        }
        Instant sekarang = Instant.now(jam);
        for (PemesananNama p : repositori.findByStatusPemesanan("AKTIF")) {
            if (p.getBerlakuSampai().isAfter(sekarang)) {
                pembanding.putIfAbsent(p.getNamaDiusulkan(), "Pemesanan aktif s.d. " + fmt.tanggalPendek(p.getBerlakuSampai()));
            }
        }
        String bentrok = null;
        List<NamaMirip> mirip = new ArrayList<>();
        for (Map.Entry<String, String> e : pembanding.entrySet()) {
            if (PencocokNama.samaPadaPokoknya(rapi, e.getKey())) {
                bentrok = e.getKey() + " (" + e.getValue() + ")";
            } else {
                double skor = PencocokNama.skorMirip(rapi, e.getKey());
                if (skor >= 0.2) {
                    mirip.add(new NamaMirip(e.getKey(), e.getValue(), skor));
                }
            }
        }
        mirip.sort(Comparator.comparingDouble(NamaMirip::skor).reversed());
        List<NamaMirip> teratas = mirip.size() > 5 ? mirip.subList(0, 5) : mirip;
        if (bentrok != null) {
            return new HasilCek(rapi, false, "Nama sama pada pokoknya dengan " + bentrok
                    + ". Silakan ajukan nama lain (BR-07).", teratas);
        }
        return new HasilCek(rapi, true, "Nama tersedia. Tidak sama pada pokoknya dengan nama PT aktif maupun pemesanan aktif.",
                teratas);
    }

    /** Memesan nama. Pemesanan PT persekutuan modal ditagih PNBP persetujuan pemakaian nama. */
    @Transactional
    public PemesananNama pesan(Long idPengguna, String masukan, String singkatan, boolean perorangan, boolean perluTagihan,
            String wajibBayar) {
        HasilCek h = cek(masukan, perorangan);
        if (!h.tersedia()) {
            throw new PelanggaranAturan("BR-07", h.pesan());
        }
        String sing = singkatan == null || singkatan.isBlank() ? null : singkatan.trim().toUpperCase();
        if (sing != null && !sing.matches("[A-Z0-9 .&-]{2,50}")) {
            throw new PelanggaranAturan("Singkatan 2 sampai 50 karakter, berupa huruf, angka, atau tanda . & -");
        }
        PemesananNama p = new PemesananNama();
        p.setNomorPemesanan(penomoran.nomorPemesanan());
        p.setNamaDiusulkan(h.namaRapi());
        p.setSingkatan(sing);
        p.setTanggalPesan(Instant.now(jam));
        p.setStatusPemesanan("AKTIF");
        p.setIdPengguna(idPengguna);
        try {
            repositori.saveAndFlush(p);
        } catch (DataIntegrityViolationException e) {
            throw new PelanggaranAturan("BR-07", "Nama " + h.namaRapi() + " baru saja dipesan pengguna lain. Silakan ajukan nama lain.");
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("nomorPemesanan", p.getNomorPemesanan());
        payload.put("nama", p.getNamaDiusulkan());
        payload.put("singkatan", p.getSingkatan());
        payload.put("berlakuSampai", p.getBerlakuSampai().toString());
        payload.put("perluTagihan", perluTagihan);
        payload.put("wajibBayar", wajibBayar);
        payload.put("idPemohon", idPengguna);
        penerbit.terbitkan(JenisEvent.PEMESANAN_NAMA_DIBUAT, p.getNomorPemesanan(), payload);
        audit.catat("nama", "Memesan nama " + p.getNamaDiusulkan() + " (" + p.getNomorPemesanan() + ")", null, p.getNamaDiusulkan());
        return p;
    }

    @Transactional
    public void ubahStatus(String nomorPemesanan, String statusBaru) {
        repositori.findById(nomorPemesanan).ifPresent(p -> {
            if (statusBaru.equals(p.getStatusPemesanan())) {
                return;
            }
            p.setStatusPemesanan(statusBaru);
            umumkanPerubahan(p);
        });
    }

    /** BR-08: pemesanan yang tidak dipakai dalam 60 hari menjadi kedaluwarsa dan nama dapat dipesan pihak lain. */
    @Transactional
    public int kedaluwarsakan() {
        Instant batas = Instant.now(jam).minus(PemesananNama.MASA_BERLAKU);
        List<PemesananNama> lewat = repositori.findByStatusPemesananAndTanggalPesanBefore("AKTIF", batas);
        for (PemesananNama p : lewat) {
            p.setStatusPemesanan("KEDALUWARSA");
            umumkanPerubahan(p);
        }
        return lewat.size();
    }

    @Transactional(readOnly = true)
    public Optional<PemesananNama> pemesanan(String nomor) {
        return nomor == null ? Optional.empty() : repositori.findById(nomor);
    }

    @Transactional(readOnly = true)
    public List<PemesananNama> milik(Long idPengguna) {
        return repositori.findByIdPenggunaOrderByTanggalPesanDesc(idPengguna);
    }

    private void umumkanPerubahan(PemesananNama p) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("nomorPemesanan", p.getNomorPemesanan());
        payload.put("nama", p.getNamaDiusulkan());
        payload.put("status", p.getStatusPemesanan());
        payload.put("berlakuSampai", p.getBerlakuSampai().toString());
        payload.put("idPemohon", p.getIdPengguna());
        penerbit.terbitkan(JenisEvent.PEMESANAN_NAMA_BERUBAH, p.getNomorPemesanan(), payload);
    }
}
