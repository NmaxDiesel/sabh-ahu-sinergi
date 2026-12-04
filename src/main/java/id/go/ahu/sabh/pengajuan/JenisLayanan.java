package id.go.ahu.sabh.pengajuan;

/** Jenis layanan permohonan. Prototipe mengimplementasikan dua layanan pertama. */
public enum JenisLayanan {
    PENDIRIAN_PT("Pendirian PT"),
    PENDAFTARAN_PT_PERORANGAN("Pendaftaran PT Perorangan"),
    PERUBAHAN_AD("Perubahan anggaran dasar"),
    PERUBAHAN_DATA("Perubahan data perseroan"),
    PEMBUBARAN("Pembubaran");

    private final String label;

    JenisLayanan(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
