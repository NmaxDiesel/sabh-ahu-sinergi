package id.go.ahu.sabh.audit;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import id.go.ahu.sabh.bersama.event.KonteksPengguna;
import id.go.ahu.sabh.bersama.util.Hash;

/**
 * Layanan Audit: mencatat setiap tindakan penting secara append-only dengan rantai hash (NFR-03, BR-20).
 * Setiap baris memuat hash baris sebelumnya, sehingga perubahan pada satu baris langsung terdeteksi.
 */
@Service
public class LayananAudit {

    /** Akun SISTEM (dibuat di zona1-data.sql) untuk proses otomatis tanpa pengguna. */
    public static final long ID_SISTEM = 1L;

    private final JejakAuditRepository repositori;
    private final Clock jam;

    public LayananAudit(JejakAuditRepository repositori, Clock jam) {
        this.repositori = repositori;
        this.jam = jam;
    }

    /** Mencatat tindakan oleh pengguna yang sedang masuk (atau SISTEM bila tidak ada). */
    public void catat(String modul, String tindakan, String nomorPermohonan, String payload) {
        Long id = KonteksPengguna.idPengguna();
        catatOleh(id == null ? ID_SISTEM : id, KonteksPengguna.alamatIp(), modul, tindakan, nomorPermohonan, payload);
    }

    /**
     * Penambahan baris diserialkan dan langsung dikomit (REQUIRES_NEW) agar rantai hash tidak bercabang
     * walaupun ada beberapa transaksi berjalan bersamaan.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public synchronized JejakAudit catatOleh(Long idPengguna, String alamatIp, String modul, String tindakan,
            String nomorPermohonan, String payload) {
        JejakAudit j = new JejakAudit();
        j.setIdPengguna(idPengguna == null ? ID_SISTEM : idPengguna);
        j.setWaktuAkses(Instant.now(jam).truncatedTo(ChronoUnit.MILLIS));
        j.setAlamatIp(alamatIp);
        j.setModul(modul);
        j.setTindakan(tindakan.length() > 255 ? tindakan.substring(0, 255) : tindakan);
        j.setHashPayload(payload == null ? null : Hash.sha256Hex(payload));
        j.setNomorPermohonan(nomorPermohonan);
        j.setHashSebelumnya(repositori.findTopByOrderByIdJejakDesc().map(JejakAudit::getHashRantai).orElse(Hash.NOL));
        j.setHashRantai(Hash.sha256Hex(j.isiRantai()));
        return repositori.save(j);
    }

    /** Memeriksa ulang seluruh rantai dari baris pertama. */
    @Transactional(readOnly = true)
    public HasilPemeriksaan periksaIntegritas() {
        List<JejakAudit> semua = repositori.findAll(Sort.by("idJejak"));
        String sebelumnya = Hash.NOL;
        for (JejakAudit j : semua) {
            if (!sebelumnya.equals(j.getHashSebelumnya()) || !Hash.sha256Hex(j.isiRantai()).equals(j.getHashRantai())) {
                return new HasilPemeriksaan(false, semua.size(), j.getIdJejak(), Instant.now(jam));
            }
            sebelumnya = j.getHashRantai();
        }
        return new HasilPemeriksaan(true, semua.size(), null, Instant.now(jam));
    }

    public record HasilPemeriksaan(boolean utuh, int jumlahBaris, Long idBarisRusak, Instant waktuPeriksa) {
    }
}
