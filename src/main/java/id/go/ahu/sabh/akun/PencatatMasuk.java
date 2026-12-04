package id.go.ahu.sabh.akun;

import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

import id.go.ahu.sabh.audit.LayananAudit;
import id.go.ahu.sabh.bersama.event.KonteksPengguna;

/** Mencatat setiap upaya masuk, berhasil maupun gagal, ke jejak audit (BR-20). */
@Component
public class PencatatMasuk {

    private final LayananAudit audit;

    public PencatatMasuk(LayananAudit audit) {
        this.audit = audit;
    }

    @EventListener
    public void berhasil(AuthenticationSuccessEvent e) {
        if (e.getAuthentication().getPrincipal() instanceof PenggunaMasuk p) {
            audit.catatOleh(p.getIdPengguna(), KonteksPengguna.alamatIp(), "akun", "Berhasil masuk sebagai " + p.getPeran().getLabel(),
                    null, null);
        }
    }

    @EventListener
    public void gagal(AbstractAuthenticationFailureEvent e) {
        String nama = String.valueOf(e.getAuthentication().getName());
        audit.catatOleh(LayananAudit.ID_SISTEM, KonteksPengguna.alamatIp(), "akun",
                "Gagal masuk untuk nama pengguna \"" + (nama.length() > 60 ? nama.substring(0, 60) : nama) + "\"", null, null);
    }
}
