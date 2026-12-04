package id.go.ahu.sabh.pengajuan;

/** Status pemadanan NIK ke Dukcapil (RULE-01). */
public enum StatusPadan {
    BELUM_DIPERIKSA("Belum diperiksa"),
    DIANTREKAN("Diantrekan"),
    PADAN("Padan"),
    TIDAK_PADAN("Tidak padan");

    private final String label;

    StatusPadan(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
