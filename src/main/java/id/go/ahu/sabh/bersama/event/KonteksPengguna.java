package id.go.ahu.sabh.bersama.event;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;

/** Pengguna dan alamat IP dari permintaan yang sedang berjalan, untuk event dan jejak audit. */
public final class KonteksPengguna {

    private KonteksPengguna() {
    }

    public static Long idPengguna() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a != null && a.getPrincipal() instanceof PemilikIdPengguna p) {
            return p.getIdPengguna();
        }
        return null;
    }

    public static String alamatIp() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atribut) {
            HttpServletRequest r = atribut.getRequest();
            String diteruskan = r.getHeader("X-Forwarded-For");
            if (diteruskan != null && !diteruskan.isBlank()) {
                return diteruskan.split(",")[0].trim();
            }
            return r.getRemoteAddr();
        }
        return null;
    }

    /** Diimplementasikan objek pengguna yang sedang masuk. */
    public interface PemilikIdPengguna {
        Long getIdPengguna();
    }
}
