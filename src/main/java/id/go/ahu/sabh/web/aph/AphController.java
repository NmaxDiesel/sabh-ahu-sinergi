package id.go.ahu.sabh.web.aph;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import id.go.ahu.sabh.audit.LayananAudit;
import id.go.ahu.sabh.bersama.util.DataTidakDitemukan;
import id.go.ahu.sabh.pencarian.LayananPencarian;
import id.go.ahu.sabh.web.Remah;

/**
 * Portal aparat penegak hukum. Data pemilik manfaat dibaca dari STAKEHOLDER_READ_VIEW di Zona 2 yang tersimpan
 * terenkripsi (AES-GCM) dan hanya dibuka setelah petugas mengisi dasar permintaan; setiap akses dicatat di jejak audit.
 */
@Controller
@RequestMapping("/aph")
public class AphController {

    private final LayananPencarian pencarian;
    private final LayananAudit audit;

    public AphController(LayananPencarian pencarian, LayananAudit audit) {
        this.pencarian = pencarian;
        this.audit = audit;
    }

    @GetMapping
    public String cari(@RequestParam(required = false) String q, Model m) {
        String kunci = q == null ? "" : q.trim();
        m.addAttribute("q", kunci);
        m.addAttribute("hasil", kunci.isEmpty() ? List.of() : pencarian.cariAph(kunci.length() > 100 ? kunci.substring(0, 100) : kunci));
        m.addAttribute("remah", Remah.dari("Data badan hukum", null));
        return "aph/cari";
    }

    @GetMapping("/perseroan/{id}")
    public String permintaan(@PathVariable String id, Model m) {
        m.addAttribute("profil", pencarian.profil(id).orElseThrow(() -> new DataTidakDitemukan("Badan hukum tidak ditemukan.")));
        m.addAttribute("remah", Remah.dari("Data badan hukum", "/aph", id, null));
        return "aph/permintaan";
    }

    @PostMapping("/perseroan/{id}")
    public String buka(@PathVariable String id, @RequestParam String nomorSurat, @RequestParam String tujuan, Model m) {
        m.addAttribute("profil", pencarian.profil(id).orElseThrow(() -> new DataTidakDitemukan("Badan hukum tidak ditemukan.")));
        m.addAttribute("remah", Remah.dari("Data badan hukum", "/aph", id, null));
        String surat = nomorSurat == null ? "" : nomorSurat.trim();
        String alasan = tujuan == null ? "" : tujuan.trim();
        if (surat.length() < 5 || alasan.length() < 15) {
            m.addAttribute("pesanGalat", "Isi nomor surat permintaan (minimal 5 karakter) dan tujuan penggunaan data (minimal 15 karakter). "
                    + "Akses data pemilik manfaat wajib memiliki dasar permintaan yang sah.");
            m.addAttribute("nomorSurat", surat);
            m.addAttribute("tujuan", alasan);
            return "aph/permintaan";
        }
        audit.catat("pencarian", "APH membuka data pemilik manfaat " + id + " berdasarkan surat " + surat + " (" + alasan + ")", null,
                id + "|" + surat + "|" + alasan);
        m.addAttribute("data", pencarian.dataAph(id).orElseThrow(() -> new DataTidakDitemukan("Data pemangku kepentingan tidak ditemukan.")));
        m.addAttribute("nomorSurat", surat);
        return "aph/data";
    }
}
