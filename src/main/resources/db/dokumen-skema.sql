-- =====================================================================
-- REPOSITORI DOKUMEN (sabh_repositori_dokumen)
-- Pengganti object storage: menyimpan salinan akta dan SK PDF/A.
-- Alamat berkas ditulis sebagai repositori-dokumen://berkas/{id_berkas}.
-- =====================================================================

CREATE TABLE BERKAS (
    id_berkas       VARCHAR(36)  PRIMARY KEY,
    kategori        VARCHAR(10)  NOT NULL,
    nama_berkas     VARCHAR(255) NOT NULL,
    jenis_konten    VARCHAR(100) NOT NULL,
    ukuran_byte     BIGINT       NOT NULL,
    hash_sha256     CHAR(64)     NOT NULL,
    jumlah_halaman  INT,
    isi             BYTEA        NOT NULL,
    dibuat_pada     TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT ck_berkas_kategori CHECK (kategori IN ('AKTA','SK'))
);
