package id.go.ahu.sabh.akun;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Memuat akun untuk proses masuk; bisa memakai nama pengguna atau email. Akun SISTEM tidak dapat masuk. */
@Service
public class LayananPenggunaMasuk implements UserDetailsService {

    private final PenggunaRepository repositori;

    public LayananPenggunaMasuk(PenggunaRepository repositori) {
        this.repositori = repositori;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String usernameAtauEmail) {
        Pengguna p = repositori.cariUntukMasuk(usernameAtauEmail == null ? "" : usernameAtauEmail.trim())
                .filter(x -> x.getPeran() != Peran.SISTEM && x.getKataSandiHash() != null)
                .orElseThrow(() -> new UsernameNotFoundException("Akun tidak ditemukan"));
        return new PenggunaMasuk(p);
    }
}
