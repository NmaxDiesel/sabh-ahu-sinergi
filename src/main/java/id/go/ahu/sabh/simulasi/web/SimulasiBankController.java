package id.go.ahu.sabh.simulasi.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import id.go.ahu.sabh.simulasi.MitraMenolak;
import id.go.ahu.sabh.simulasi.SimulatorSimponi;

/**
 * Halaman tiruan pembayaran di bank/ATM/m-banking lewat MPN G3. Hanya untuk demonstrasi: setelah "dibayar",
 * SIMPONI tiruan mengirim callback pelunasan ke SABH sehingga status berubah otomatis tanpa unggah bukti bayar.
 */
@Controller
public class SimulasiBankController {

    private final SimulatorSimponi simponi;

    public SimulasiBankController(SimulatorSimponi simponi) {
        this.simponi = simponi;
    }

    @GetMapping("/simulasi/bank")
    public String halaman(@RequestParam(required = false) String kode, Model model) {
        if (kode != null && !kode.isBlank()) {
            model.addAttribute("kode", kode.replaceAll("\\s", ""));
            simponi.cari(kode).ifPresentOrElse(b -> model.addAttribute("billing", b),
                    () -> model.addAttribute("pesanGalat", "Kode billing tidak dikenal oleh SIMPONI. Periksa kembali 15 digit kodenya."));
        }
        model.addAttribute("belumBayar", simponi.semuaBilling().stream().filter(b -> !b.lunas()).limit(8).toList());
        return "simulasi/bank";
    }

    @PostMapping("/simulasi/bank/bayar")
    public String bayar(@RequestParam String kode, RedirectAttributes ra) {
        try {
            SimulatorSimponi.Billing b = simponi.bayar(kode);
            ra.addFlashAttribute("pesanSukses", "Pembayaran berhasil. NTPN " + b.ntpn()
                    + ". MPN G3 mengirim konfirmasi ke SABH secara otomatis; tidak perlu mengunggah bukti bayar.");
        } catch (MitraMenolak e) {
            ra.addFlashAttribute("pesanGalat", e.getMessage());
        }
        return "redirect:/simulasi/bank?kode=" + kode.replaceAll("\\s", "");
    }
}
