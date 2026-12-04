package id.go.ahu.sabh.akun;

import java.io.Serial;
import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import id.go.ahu.sabh.bersama.event.KonteksPengguna;

/** Pengguna yang sedang masuk (disimpan di sesi). Peran dipetakan ke ROLE_{PERAN} untuk RBAC. */
public class PenggunaMasuk implements UserDetails, KonteksPengguna.PemilikIdPengguna {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long idPengguna;
    private final String username;
    private final String kataSandiHash;
    private final String namaLengkap;
    private final Peran peran;
    private final String unitKerja;
    private final boolean aktif;

    public PenggunaMasuk(Pengguna p) {
        this.idPengguna = p.getIdPengguna();
        this.username = p.getUsername();
        this.kataSandiHash = p.getKataSandiHash();
        this.namaLengkap = p.getNamaLengkap();
        this.peran = p.getPeran();
        this.unitKerja = p.getUnitKerja();
        this.aktif = p.isAktif();
    }

    @Override
    public Long getIdPengguna() {
        return idPengguna;
    }

    public String getNamaLengkap() {
        return namaLengkap;
    }

    /** Nama panggilan untuk sapaan, misalnya "Ratna" dari "Ratna Dewi Kusuma". */
    public String getNamaDepan() {
        return namaLengkap.split("[\\s,]+")[0];
    }

    public Peran getPeran() {
        return peran;
    }

    public String getUnitKerja() {
        return unitKerja;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + peran.name()));
    }

    @Override
    public String getPassword() {
        return kataSandiHash;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isEnabled() {
        return aktif;
    }
}
