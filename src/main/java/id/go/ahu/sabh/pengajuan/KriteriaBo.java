package id.go.ahu.sabh.pengajuan;

/** Kriteria pemilik manfaat menurut Perpres 13/2018 Pasal 4 (lima kriteria yang dipakai pada desain UI). */
public enum KriteriaBo {
    SAHAM_LEBIH_25("Memiliki saham lebih dari 25%"),
    HAK_SUARA_LEBIH_25("Memiliki hak suara lebih dari 25%"),
    KEUNTUNGAN_LEBIH_25("Menerima keuntungan lebih dari 25% per tahun"),
    MENGANGKAT_MEMBERHENTIKAN("Berwenang mengangkat atau memberhentikan direksi dan komisaris"),
    MENGENDALIKAN("Mengendalikan perseroan tanpa persetujuan pihak lain");

    private final String label;

    KriteriaBo(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
