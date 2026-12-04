package id.go.ahu.sabh.web;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import id.go.ahu.sabh.akun.PenggunaMasuk;
import id.go.ahu.sabh.integrasi.GatewayIntegrasi;
import id.go.ahu.sabh.notifikasi.LayananNotifikasi;

/** Data yang tersedia di semua halaman: pengguna yang masuk, jumlah notifikasi, dan gangguan mitra. */
@ControllerAdvice(annotations = Controller.class)
public class ModelGlobal {

    private final LayananNotifikasi notifikasi;
    private final GatewayIntegrasi gateway;

    public ModelGlobal(LayananNotifikasi notifikasi, GatewayIntegrasi gateway) {
        this.notifikasi = notifikasi;
        this.gateway = gateway;
    }

    @ModelAttribute("pengguna")
    public PenggunaMasuk pengguna() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return a != null && a.getPrincipal() instanceof PenggunaMasuk p ? p : null;
    }

    @ModelAttribute("jumlahNotifikasi")
    public long jumlahNotifikasi() {
        PenggunaMasuk p = pengguna();
        return p == null ? 0 : notifikasi.belumDibaca(p.getIdPengguna());
    }

    /** Mitra yang sedang lambat atau terganggu, untuk lencana peringatan di bilah atas. */
    @ModelAttribute("mitraBermasalah")
    public List<GatewayIntegrasi.StatusMitra> mitraBermasalah() {
        if (pengguna() == null) {
            return List.of();
        }
        return gateway.statusMitra().values().stream().filter(GatewayIntegrasi.StatusMitra::bermasalah).toList();
    }
}
