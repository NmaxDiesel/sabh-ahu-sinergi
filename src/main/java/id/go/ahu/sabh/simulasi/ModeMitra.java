package id.go.ahu.sabh.simulasi;

/** Keadaan sistem mitra tiruan yang dapat diatur admin untuk demonstrasi toleransi gangguan. */
public enum ModeMitra {
    NORMAL("Normal", "Respons cepat"),
    LAMBAT("Lambat", "Respons sekitar dua detik"),
    GANGGUAN("Gangguan", "Tidak dapat dihubungi (HTTP 503)");

    private final String label;
    private final String keterangan;

    ModeMitra(String label, String keterangan) {
        this.label = label;
        this.keterangan = keterangan;
    }

    public String getLabel() {
        return label;
    }

    public String getKeterangan() {
        return keterangan;
    }
}
