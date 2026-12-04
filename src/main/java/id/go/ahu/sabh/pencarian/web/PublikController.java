package id.go.ahu.sabh.pencarian.web;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import id.go.ahu.sabh.bersama.util.DataTidakDitemukan;
import id.go.ahu.sabh.bersama.util.KodeQr;
import id.go.ahu.sabh.bersama.util.TautanPublik;
import id.go.ahu.sabh.pencarian.LayananPencarian;

/** Portal publik (layar P1): pencarian badan hukum, profil, dan pemeriksaan keaslian SK. Semua data dari Zona 2. */
@Controller
public class PublikController {

    private final LayananPencarian pencarian;
    private final TautanPublik tautan;

    public PublikController(LayananPencarian pencarian, TautanPublik tautan) {
        this.pencarian = pencarian;
        this.tautan = tautan;
    }

    @GetMapping({"/", "/cari"})
    public String cari(@RequestParam(required = false) String q, Model model) {
        String kunci = q == null ? "" : q.trim();
        model.addAttribute("q", kunci);
        if (!kunci.isEmpty()) {
            List<LayananPencarian.HasilCari> hasil = pencarian.cari(kunci.length() > 100 ? kunci.substring(0, 100) : kunci, true);
            model.addAttribute("hasil", hasil);
        }
        model.addAttribute("pembaruan", pencarian.pembaruanTerakhir());
        model.addAttribute("jumlahProfil", pencarian.jumlahProfil());
        return "publik/beranda";
    }

    @GetMapping("/profil/{id}")
    public String profil(@PathVariable String id, Model model) {
        LayananPencarian.Profil p = pencarian.profil(id).orElseThrow(() -> new DataTidakDitemukan("Profil badan hukum tidak ditemukan."));
        model.addAttribute("profil", p);
        model.addAttribute("tautanVerifikasi", p.nomorSk() == null ? null : tautan.verifikasiSk(p.nomorSk()));
        return "publik/profil";
    }

    @GetMapping("/verifikasi")
    public String verifikasi() {
        return "publik/verifikasi";
    }

    /** Tujuan QR digital seal pada SK. */
    @GetMapping("/verifikasi/sk")
    public String verifikasiNomor(@RequestParam(required = false) String nomor, Model model) {
        model.addAttribute("nomor", nomor);
        if (nomor != null && !nomor.isBlank()) {
            Optional<LayananPencarian.SkPublik> sk = pencarian.sk(nomor);
            model.addAttribute("diperiksa", true);
            sk.ifPresent(s -> {
                model.addAttribute("sk", s);
                model.addAttribute("tteSah", pencarian.tteSah(s));
            });
        }
        return "publik/verifikasi";
    }

    /** Pencocokan hash: berkas PDF yang diunggah dibandingkan dengan arsip SABH. */
    @PostMapping("/verifikasi/berkas")
    public String verifikasiBerkas(@RequestParam("berkas") MultipartFile berkas, Model model) throws IOException {
        model.addAttribute("modeBerkas", true);
        model.addAttribute("diperiksa", true);
        if (berkas == null || berkas.isEmpty()) {
            model.addAttribute("pesanGalat", "Pilih berkas PDF SK yang akan diperiksa.");
            model.addAttribute("diperiksa", false);
            return "publik/verifikasi";
        }
        model.addAttribute("namaBerkas", berkas.getOriginalFilename());
        model.addAttribute("hashBerkas", id.go.ahu.sabh.bersama.util.Hash.sha256Hex(berkas.getBytes()));
        pencarian.skDenganBerkas(berkas.getBytes()).ifPresent(s -> {
            model.addAttribute("sk", s);
            model.addAttribute("tteSah", pencarian.tteSah(s));
        });
        return "publik/verifikasi";
    }

    @GetMapping(value = "/qr/sk.png", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> qr(@RequestParam String nomor) {
        LayananPencarian.SkPublik sk = pencarian.sk(nomor).orElseThrow(() -> new DataTidakDitemukan("SK tidak ditemukan."));
        return ResponseEntity.ok().cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS))
                .body(KodeQr.png(tautan.verifikasiSk(sk.nomorSk()), 320));
    }

    @GetMapping("/panduan")
    public String panduan() {
        return "publik/panduan";
    }
}
