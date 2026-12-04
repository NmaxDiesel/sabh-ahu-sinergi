package id.go.ahu.sabh.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import id.go.ahu.sabh.bersama.util.DataTidakDitemukan;
import id.go.ahu.sabh.bersama.util.PelanggaranAturan;

/** Halaman galat yang ramah pengguna dan berbahasa Indonesia. */
@ControllerAdvice(annotations = Controller.class)
public class PenanganGalat {

    private static final Logger LOG = LoggerFactory.getLogger(PenanganGalat.class);

    @ExceptionHandler({DataTidakDitemukan.class, NoResourceFoundException.class})
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String tidakDitemukan(Exception e, Model model) {
        model.addAttribute("pesan", e instanceof DataTidakDitemukan ? e.getMessage() : "Halaman yang Anda cari tidak ada.");
        return "galat/404";
    }

    @ExceptionHandler(PelanggaranAturan.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String aturan(PelanggaranAturan e, Model model) {
        model.addAttribute("judul", "Permintaan belum dapat diproses");
        model.addAttribute("pesan", e.getMessage());
        return "galat/umum";
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
    public String terlaluBesar(Model model) {
        model.addAttribute("judul", "Berkas terlalu besar");
        model.addAttribute("pesan", "Ukuran berkas paling besar 10 MB. Kecilkan berkas PDF lalu unggah kembali.");
        return "galat/umum";
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String umum(Exception e, Model model) {
        LOG.error("Galat tidak terduga", e);
        model.addAttribute("judul", "Terjadi kesalahan");
        model.addAttribute("pesan", "Maaf, terjadi kesalahan pada sistem. Coba ulangi beberapa saat lagi.");
        return "galat/umum";
    }
}
