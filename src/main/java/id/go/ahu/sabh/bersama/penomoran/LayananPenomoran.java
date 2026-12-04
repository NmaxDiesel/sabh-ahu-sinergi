package id.go.ahu.sabh.bersama.penomoran;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Penomoran berkas per periode:
 * PMH-YYMM-NNNN (permohonan), PN-YYMM-NNNN (pemesanan nama), PRS-NNNN (perseroan),
 * dan nomor SK AHU-NNNNNNN.AH.01.xx.TAHUN YYYY.
 */
@Service
public class LayananPenomoran {

    private static final DateTimeFormatter YYMM = DateTimeFormatter.ofPattern("yyMM");

    private final JdbcTemplate jdbc;
    private final Clock jam;

    public LayananPenomoran(JdbcTemplate jdbc, Clock jam) {
        this.jdbc = jdbc;
        this.jam = jam;
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public synchronized int berikutnya(String jenis, String periode) {
        int diubah = jdbc.update("update penomoran set nilai_terakhir = nilai_terakhir + 1 where jenis = ? and periode = ?",
                jenis, periode);
        if (diubah == 0) {
            jdbc.update("insert into penomoran (jenis, periode, nilai_terakhir) values (?, ?, 1)", jenis, periode);
            return 1;
        }
        Integer nilai = jdbc.queryForObject("select nilai_terakhir from penomoran where jenis = ? and periode = ?",
                Integer.class, jenis, periode);
        return nilai == null ? 1 : nilai;
    }

    /** Menetapkan nilai awal penomoran (dipakai data contoh agar nomor tampak realistis). */
    @Transactional
    public synchronized void aturNilaiAwal(String jenis, String periode, int nilai) {
        int diubah = jdbc.update("update penomoran set nilai_terakhir = ? where jenis = ? and periode = ? and nilai_terakhir < ?",
                nilai, jenis, periode, nilai);
        if (diubah == 0) {
            Integer ada = jdbc.queryForObject("select count(*) from penomoran where jenis = ? and periode = ?",
                    Integer.class, jenis, periode);
            if (ada == null || ada == 0) {
                jdbc.update("insert into penomoran (jenis, periode, nilai_terakhir) values (?, ?, ?)", jenis, periode, nilai);
            }
        }
    }

    public String nomorPermohonan() {
        return nomorPermohonan(LocalDate.now(jam));
    }

    public String nomorPermohonan(LocalDate tanggal) {
        String periode = tanggal.format(YYMM);
        return "PMH-" + periode + "-" + String.format("%04d", berikutnya("PMH", periode));
    }

    public String nomorPemesanan() {
        return nomorPemesanan(LocalDate.now(jam));
    }

    public String nomorPemesanan(LocalDate tanggal) {
        String periode = tanggal.format(YYMM);
        return "PN-" + periode + "-" + String.format("%04d", berikutnya("PN", periode));
    }

    public String idPerseroan() {
        return "PRS-" + String.format("%04d", berikutnya("PRS", "-"));
    }

    /** Nomor SK pengesahan PT (AH.01.01) atau sertifikat pendaftaran PT Perorangan (AH.01.30). */
    public String nomorSk(boolean perorangan, LocalDate tanggal) {
        String tahun = String.valueOf(tanggal.getYear());
        int urut = berikutnya("SK", tahun);
        String kode = perorangan ? "AH.01.30" : "AH.01.01";
        return "AHU-" + String.format("%07d", urut) + "." + kode + ".TAHUN " + tahun;
    }
}
