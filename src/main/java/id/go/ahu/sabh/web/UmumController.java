package id.go.ahu.sabh.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import id.go.ahu.sabh.akun.PenggunaMasuk;
import id.go.ahu.sabh.notifikasi.LayananNotifikasi;

/** Halaman bersama untuk semua pengguna yang sudah masuk: beranda, notifikasi, dan bantuan. */
@Controller
public class UmumController {

    private final LayananNotifikasi notifikasi;

    public UmumController(LayananNotifikasi notifikasi) {
        this.notifikasi = notifikasi;
    }

    @GetMapping("/beranda")
    public String beranda(@AuthenticationPrincipal PenggunaMasuk pengguna) {
        return "redirect:" + (pengguna == null ? "/" : pengguna.getPeran().getBeranda());
    }

    @GetMapping("/notifikasi")
    public String notifikasi(@AuthenticationPrincipal PenggunaMasuk pengguna, Model model) {
        model.addAttribute("daftar", notifikasi.daftar(pengguna.getIdPengguna()));
        model.addAttribute("remah", Remah.dari("Notifikasi", null));
        return pengguna.getPeran().name().equals("PEMOHON_UMK") ? "umk/notifikasi" : "umum/notifikasi";
    }

    @PostMapping("/notifikasi/baca")
    public String tandaiDibaca(@AuthenticationPrincipal PenggunaMasuk pengguna, RedirectAttributes ra) {
        notifikasi.tandaiSemuaDibaca(pengguna.getIdPengguna());
        ra.addFlashAttribute("pesanSukses", "Semua notifikasi ditandai sudah dibaca.");
        return "redirect:/notifikasi";
    }

    @GetMapping("/bantuan")
    public String bantuan(@AuthenticationPrincipal PenggunaMasuk pengguna, Model model) {
        model.addAttribute("remah", Remah.dari("Bantuan", null));
        return pengguna.getPeran().name().equals("PEMOHON_UMK") ? "umk/bantuan" : "umum/bantuan";
    }

    @GetMapping("/akses-ditolak")
    public String aksesDitolak() {
        return "galat/403";
    }
}
