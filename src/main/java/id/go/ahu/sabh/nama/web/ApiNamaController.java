package id.go.ahu.sabh.nama.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import id.go.ahu.sabh.nama.LayananNama;

/** API pemeriksaan nama saat mengetik (dipakai halaman pemesanan nama). */
@RestController
public class ApiNamaController {

    private final LayananNama layananNama;

    public ApiNamaController(LayananNama layananNama) {
        this.layananNama = layananNama;
    }

    @GetMapping("/api/nama/cek")
    public LayananNama.HasilCek cek(@RequestParam String nama, @RequestParam(defaultValue = "false") boolean perorangan) {
        return layananNama.cek(nama.length() > 160 ? nama.substring(0, 160) : nama, perorangan);
    }
}
