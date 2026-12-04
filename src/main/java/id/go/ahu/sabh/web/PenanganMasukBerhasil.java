package id.go.ahu.sabh.web;

import java.io.IOException;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.SavedRequest;
import org.springframework.stereotype.Component;

import id.go.ahu.sabh.akun.PenggunaMasuk;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Setelah masuk, pengguna diarahkan ke halaman awal sesuai perannya (atau ke halaman yang tadi diminta). */
@Component
public class PenanganMasukBerhasil extends SavedRequestAwareAuthenticationSuccessHandler {

    private final HttpSessionRequestCache simpanan = new HttpSessionRequestCache();

    @Override
    public void onAuthenticationSuccess(HttpServletRequest req, HttpServletResponse res, Authentication auth)
            throws IOException, ServletException {
        SavedRequest diminta = simpanan.getRequest(req, res);
        if (diminta != null && !diminta.getRedirectUrl().contains("/error") && !diminta.getRedirectUrl().contains("/notifikasi/jumlah")) {
            super.onAuthenticationSuccess(req, res, auth);
            return;
        }
        simpanan.removeRequest(req, res);
        String tujuan = auth.getPrincipal() instanceof PenggunaMasuk p ? p.getPeran().getBeranda() : "/";
        getRedirectStrategy().sendRedirect(req, res, tujuan);
    }
}
