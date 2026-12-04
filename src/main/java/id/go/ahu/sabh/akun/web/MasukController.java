package id.go.ahu.sabh.akun.web;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import id.go.ahu.sabh.akun.LayananAkun;
import id.go.ahu.sabh.akun.PenggunaMasuk;
import id.go.ahu.sabh.bersama.util.PelanggaranAturan;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;

/** Halaman masuk (layar N1) dan pendaftaran akun pelaku usaha. */
@Controller
public class MasukController {

    private final LayananAkun layananAkun;

    public MasukController(LayananAkun layananAkun) {
        this.layananAkun = layananAkun;
    }

    @GetMapping("/masuk")
    public String masuk(@RequestParam(defaultValue = "notaris") String tab, Authentication auth, Model model) {
        if (auth != null && auth.getPrincipal() instanceof PenggunaMasuk p) {
            return "redirect:" + p.getPeran().getBeranda();
        }
        model.addAttribute("tab", switch (tab) {
            case "usaha", "petugas" -> tab;
            default -> "notaris";
        });
        return "auth/masuk";
    }

    @GetMapping("/daftar")
    public String formDaftar(Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new LayananAkun.DataPendaftaran("", "", "", "", "", ""));
        }
        return "auth/daftar";
    }

    @PostMapping("/daftar")
    public String daftar(@ModelAttribute("form") FormDaftar form, HttpServletRequest req, Model model) {
        LayananAkun.DataPendaftaran data = new LayananAkun.DataPendaftaran(form.getNik(), form.getNamaLengkap(), form.getEmail(),
                form.getNomorPonsel(), form.getKataSandi(), form.getUlangiKataSandi());
        try {
            layananAkun.daftarPelakuUsaha(data);
        } catch (PelanggaranAturan e) {
            model.addAttribute("pesanGalat", e.getMessage());
            model.addAttribute("form", new LayananAkun.DataPendaftaran(form.getNik(), form.getNamaLengkap(), form.getEmail(),
                    form.getNomorPonsel(), "", ""));
            return "auth/daftar";
        }
        try {
            req.login(form.getEmail().trim().toLowerCase(), form.getKataSandi());
            return "redirect:/umk?baru";
        } catch (ServletException e) {
            return "redirect:/masuk?terdaftar&tab=usaha";
        }
    }

    /** Isian formulir pendaftaran. */
    public static class FormDaftar {
        private String nik;
        private String namaLengkap;
        private String email;
        private String nomorPonsel;
        private String kataSandi;
        private String ulangiKataSandi;

        public String getNik() {
            return nik;
        }

        public void setNik(String nik) {
            this.nik = nik;
        }

        public String getNamaLengkap() {
            return namaLengkap;
        }

        public void setNamaLengkap(String namaLengkap) {
            this.namaLengkap = namaLengkap;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getNomorPonsel() {
            return nomorPonsel;
        }

        public void setNomorPonsel(String nomorPonsel) {
            this.nomorPonsel = nomorPonsel;
        }

        public String getKataSandi() {
            return kataSandi;
        }

        public void setKataSandi(String kataSandi) {
            this.kataSandi = kataSandi;
        }

        public String getUlangiKataSandi() {
            return ulangiKataSandi;
        }

        public void setUlangiKataSandi(String ulangiKataSandi) {
            this.ulangiKataSandi = ulangiKataSandi;
        }
    }
}
