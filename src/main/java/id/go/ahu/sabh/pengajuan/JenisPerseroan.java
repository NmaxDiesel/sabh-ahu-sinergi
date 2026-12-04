package id.go.ahu.sabh.pengajuan;

public enum JenisPerseroan {
    PERSEKUTUAN_MODAL("PT Persekutuan Modal"),
    PERORANGAN("PT Perorangan");

    private final String label;

    JenisPerseroan(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
