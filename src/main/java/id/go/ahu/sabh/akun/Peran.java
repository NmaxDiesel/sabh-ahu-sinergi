package id.go.ahu.sabh.akun;

/** Peran pengguna (RBAC, FR-01) beserta halaman awal setelah masuk. */
public enum Peran {
    NOTARIS("Notaris", "/notaris"),
    PEMOHON_UMK("Pelaku usaha", "/umk"),
    VERIFIKATOR("Verifikator", "/verifikator"),
    APH("Aparat penegak hukum", "/aph"),
    ADMIN("Admin Pusdatin", "/admin"),
    SISTEM("Sistem", "/");

    private final String label;
    private final String beranda;

    Peran(String label, String beranda) {
        this.label = label;
        this.beranda = beranda;
    }

    public String getLabel() {
        return label;
    }

    public String getBeranda() {
        return beranda;
    }
}
