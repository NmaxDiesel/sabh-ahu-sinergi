-- Data acuan Zona 1. Akun, perseroan, dan permohonan contoh dimuat oleh
-- kelas DataContoh agar tanggalnya relatif terhadap hari aplikasi dijalankan.

INSERT INTO JABATAN (kode_jabatan, nama_jabatan, organ) VALUES
    ('DIRUT', 'Direktur Utama',  'DIREKSI'),
    ('DIR',   'Direktur',        'DIREKSI'),
    ('KOMUT', 'Komisaris Utama', 'DEWAN_KOMISARIS'),
    ('KOM',   'Komisaris',       'DEWAN_KOMISARIS');

INSERT INTO SISTEM_MITRA (kode_sistem, nama_sistem, instansi, url_endpoint) VALUES
    ('DUKCAPIL', 'Pemadanan data kependudukan (NIK)',       'Ditjen Dukcapil Kemendagri',  'simulasi://dukcapil/v1/pemadanan-nik'),
    ('DJP',      'Coretax: NPWP 16 digit dan KSWP',         'Ditjen Pajak Kemenkeu',       'simulasi://djp-coretax/v1/kswp'),
    ('SIMPONI',  'SIMPONI dan MPN G3: kode billing PNBP',   'Ditjen Anggaran Kemenkeu',    'simulasi://simponi/v1/billing'),
    ('BSRE',     'Tanda tangan elektronik tersertifikasi',  'BSrE BSSN',                   'simulasi://bsre/v1/tte'),
    ('OSS',      'Online Single Submission: penerbitan NIB','Kementerian Investasi/BKPM',  'simulasi://oss/v1/nib');

-- BR-11: tarif PNBP sesuai PP 28/2019 (nilai PT Perorangan dan pemberitahuan data adalah asumsi kelompok)
INSERT INTO TARIF_PNBP (kode_tarif, uraian_tarif, batas_modal_bawah, batas_modal_atas, tarif, dasar_hukum, kelompok_layanan) VALUES
    ('NAMA_PT',           'Persetujuan pemakaian nama PT',                                   NULL,       NULL,       100000,  'PP 28/2019',                'PEMESANAN_NAMA'),
    ('PENGESAHAN_PT_A',   'Pengesahan badan hukum PT, modal dasar s.d. Rp25 juta',           0,          25000000,   200000,  'PP 28/2019',                'PENGESAHAN_PT'),
    ('PENGESAHAN_PT_B',   'Pengesahan badan hukum PT, modal dasar di atas Rp25 juta s.d. Rp1 miliar', 25000001, 1000000000, 500000, 'PP 28/2019',       'PENGESAHAN_PT'),
    ('PENGESAHAN_PT_C',   'Pengesahan badan hukum PT, modal dasar di atas Rp1 miliar',       1000000001, NULL,       1000000, 'PP 28/2019',                'PENGESAHAN_PT'),
    ('PT_PERORANGAN',     'Pendaftaran PT Perorangan',                                       NULL,       NULL,       50000,   'PP 28/2019 (asumsi kelompok)', 'PT_PERORANGAN'),
    ('PERUBAHAN_AD',      'Persetujuan perubahan anggaran dasar',                            NULL,       NULL,       1000000, 'PP 28/2019',                'PERUBAHAN_AD'),
    ('PEMBERITAHUAN_DATA','Pemberitahuan perubahan data perseroan',                          NULL,       NULL,       250000,  'PP 28/2019 (asumsi kelompok)', 'PERUBAHAN_DATA');

-- Cuplikan KBLI 2020: tingkat kategori, golongan pokok, dan kelompok (5 digit).
-- Tingkat golongan dan subgolongan tidak dimuat agar data contoh tetap ringkas.
INSERT INTO KBLI (kode_kbli, judul_kbli, tingkat, uraian, kode_induk) VALUES
    ('C',  'Industri Pengolahan', 'KATEGORI', NULL, NULL),
    ('D',  'Pengadaan Listrik, Gas, Uap/Air Panas dan Udara Dingin', 'KATEGORI', NULL, NULL),
    ('F',  'Konstruksi', 'KATEGORI', NULL, NULL),
    ('G',  'Perdagangan Besar dan Eceran; Reparasi dan Perawatan Mobil dan Sepeda Motor', 'KATEGORI', NULL, NULL),
    ('H',  'Pengangkutan dan Pergudangan', 'KATEGORI', NULL, NULL),
    ('I',  'Penyediaan Akomodasi dan Penyediaan Makan Minum', 'KATEGORI', NULL, NULL),
    ('J',  'Informasi dan Komunikasi', 'KATEGORI', NULL, NULL),
    ('L',  'Real Estat', 'KATEGORI', NULL, NULL),
    ('M',  'Aktivitas Profesional, Ilmiah dan Teknis', 'KATEGORI', NULL, NULL),
    ('Q',  'Aktivitas Kesehatan Manusia dan Aktivitas Sosial', 'KATEGORI', NULL, NULL);

INSERT INTO KBLI (kode_kbli, judul_kbli, tingkat, uraian, kode_induk) VALUES
    ('10', 'Industri Makanan', 'GOLONGAN_POKOK', NULL, 'C'),
    ('14', 'Industri Pakaian Jadi', 'GOLONGAN_POKOK', NULL, 'C'),
    ('35', 'Pengadaan Listrik, Gas, Uap/Air Panas dan Udara Dingin', 'GOLONGAN_POKOK', NULL, 'D'),
    ('41', 'Konstruksi Gedung', 'GOLONGAN_POKOK', NULL, 'F'),
    ('45', 'Perdagangan, Reparasi dan Perawatan Mobil dan Sepeda Motor', 'GOLONGAN_POKOK', NULL, 'G'),
    ('46', 'Perdagangan Besar, Bukan Mobil dan Sepeda Motor', 'GOLONGAN_POKOK', NULL, 'G'),
    ('47', 'Perdagangan Eceran, Bukan Mobil dan Motor', 'GOLONGAN_POKOK', NULL, 'G'),
    ('49', 'Angkutan Darat dan Angkutan Melalui Saluran Pipa', 'GOLONGAN_POKOK', NULL, 'H'),
    ('52', 'Pergudangan dan Aktivitas Penunjang Angkutan', 'GOLONGAN_POKOK', NULL, 'H'),
    ('55', 'Penyediaan Akomodasi', 'GOLONGAN_POKOK', NULL, 'I'),
    ('56', 'Penyediaan Makanan dan Minuman', 'GOLONGAN_POKOK', NULL, 'I'),
    ('62', 'Aktivitas Pemrograman, Konsultasi Komputer dan Kegiatan yang Berhubungan dengan Itu (YBDI)', 'GOLONGAN_POKOK', NULL, 'J'),
    ('63', 'Aktivitas Jasa Informasi', 'GOLONGAN_POKOK', NULL, 'J'),
    ('68', 'Real Estat', 'GOLONGAN_POKOK', NULL, 'L'),
    ('70', 'Aktivitas Kantor Pusat dan Konsultasi Manajemen', 'GOLONGAN_POKOK', NULL, 'M'),
    ('73', 'Periklanan dan Penelitian Pasar', 'GOLONGAN_POKOK', NULL, 'M'),
    ('86', 'Aktivitas Kesehatan Manusia', 'GOLONGAN_POKOK', NULL, 'Q');

INSERT INTO KBLI (kode_kbli, judul_kbli, tingkat, uraian, kode_induk) VALUES
    ('10710', 'Industri Produk Roti dan Kue', 'KELOMPOK', 'Membuat roti, kue basah, dan kue kering untuk dijual. Kata kunci: roti, kue, bakery.', '10'),
    ('10761', 'Industri Pengolahan Kopi', 'KELOMPOK', 'Menyangrai, menggiling, dan mengemas kopi untuk dijual. Kata kunci: kopi bubuk, roasting.', '10'),
    ('14111', 'Industri Pakaian Jadi (Konveksi) dari Tekstil', 'KELOMPOK', 'Membuat pakaian jadi dalam jumlah banyak. Kata kunci: konveksi, kaos, seragam.', '14'),
    ('14120', 'Penjahitan dan Pembuatan Pakaian Sesuai Pesanan', 'KELOMPOK', 'Menjahit pakaian sesuai ukuran pemesan. Kata kunci: jahit, penjahit, tailor.', '14'),
    ('35111', 'Pembangkitan Tenaga Listrik', 'KELOMPOK', 'Membangkitkan listrik, termasuk dari tenaga surya dan angin. Kata kunci: listrik, energi, surya.', '35'),
    ('41011', 'Konstruksi Gedung Hunian', 'KELOMPOK', 'Membangun rumah dan gedung tempat tinggal. Kata kunci: kontraktor, rumah, bangunan.', '41'),
    ('41012', 'Konstruksi Gedung Perkantoran', 'KELOMPOK', 'Membangun gedung kantor. Kata kunci: kontraktor, kantor, bangunan.', '41'),
    ('45201', 'Reparasi Mobil', 'KELOMPOK', 'Memperbaiki dan merawat mobil. Kata kunci: bengkel mobil, servis.', '45'),
    ('45202', 'Pencucian dan Salon Mobil', 'KELOMPOK', 'Mencuci dan merawat tampilan mobil. Kata kunci: cuci mobil, salon mobil.', '45'),
    ('46201', 'Perdagangan Besar Padi dan Palawija', 'KELOMPOK', 'Menjual padi, jagung, dan palawija dalam jumlah besar. Kata kunci: grosir beras, hasil tani.', '46'),
    ('47711', 'Perdagangan Eceran Pakaian', 'KELOMPOK', 'Menjual pakaian langsung kepada pembeli di toko. Kata kunci: toko baju, butik, batik.', '47'),
    ('47911', 'Perdagangan Eceran Melalui Media untuk Komoditi Makanan, Minuman, Tembakau, Kimia, Farmasi, Kosmetik dan Alat Laboratorium', 'KELOMPOK', 'Menjual makanan, minuman, atau kopi kemasan lewat marketplace atau media sosial. Kata kunci: jualan online.', '47'),
    ('47912', 'Perdagangan Eceran Melalui Media untuk Komoditi Tekstil, Pakaian, Alas Kaki dan Barang Keperluan Pribadi', 'KELOMPOK', 'Menjual pakaian atau sepatu lewat marketplace atau media sosial. Kata kunci: jualan baju online.', '47'),
    ('49431', 'Angkutan Bermotor untuk Barang Umum', 'KELOMPOK', 'Mengangkut barang dengan truk atau mobil boks. Kata kunci: ekspedisi, logistik, truk.', '49'),
    ('52101', 'Pergudangan dan Penyimpanan', 'KELOMPOK', 'Menyewakan dan mengelola gudang. Kata kunci: gudang, logistik.', '52'),
    ('55110', 'Hotel Bintang', 'KELOMPOK', 'Menyediakan penginapan hotel berbintang. Kata kunci: hotel, penginapan.', '55'),
    ('56101', 'Restoran', 'KELOMPOK', 'Menyajikan makanan dan minuman di rumah makan dengan pelayanan meja. Kata kunci: rumah makan, kuliner.', '56'),
    ('56102', 'Warung Makan', 'KELOMPOK', 'Menjual makanan siap saji di warung. Kata kunci: warung, warteg, kuliner.', '56'),
    ('56303', 'Rumah Minum/Kafe', 'KELOMPOK', 'Menjual minuman kopi atau teh yang diminum di tempat. Kata kunci: kafe, kedai kopi.', '56'),
    ('62019', 'Aktivitas Pemrograman Komputer Lainnya', 'KELOMPOK', 'Membuat perangkat lunak dan aplikasi sesuai pesanan. Kata kunci: software, aplikasi, programmer.', '62'),
    ('62020', 'Aktivitas Konsultasi Komputer dan Manajemen Fasilitas Komputer Lainnya', 'KELOMPOK', 'Memberi konsultasi teknologi informasi. Kata kunci: konsultan IT.', '62'),
    ('62090', 'Aktivitas Teknologi Informasi dan Jasa Komputer Lainnya', 'KELOMPOK', 'Jasa teknologi informasi lain, misalnya pemasangan jaringan. Kata kunci: servis komputer, IT.', '62'),
    ('63111', 'Aktivitas Pengolahan Data', 'KELOMPOK', 'Mengolah data untuk pihak lain. Kata kunci: data, entri data.', '63'),
    ('63112', 'Aktivitas Hosting dan YBDI', 'KELOMPOK', 'Menyewakan ruang server dan hosting situs web. Kata kunci: hosting, server.', '63'),
    ('68111', 'Real Estat yang Dimiliki Sendiri atau Disewa', 'KELOMPOK', 'Menyewakan atau menjual properti milik sendiri. Kata kunci: properti, sewa kantor.', '68'),
    ('70209', 'Aktivitas Konsultasi Manajemen Lainnya', 'KELOMPOK', 'Memberi saran pengelolaan usaha. Kata kunci: konsultan bisnis, manajemen.', '70'),
    ('73100', 'Periklanan', 'KELOMPOK', 'Membuat dan memasang iklan. Kata kunci: iklan, agensi, promosi.', '73'),
    ('86103', 'Aktivitas Rumah Sakit Swasta', 'KELOMPOK', 'Menyelenggarakan rumah sakit milik swasta. Kata kunci: rumah sakit, klinik, kesehatan.', '86');

-- Akun SISTEM (id 1) dipakai sebagai pelaku pada jejak audit untuk proses otomatis.
INSERT INTO PENGGUNA (id_pengguna, username, email, nik, nama_lengkap, peran, unit_kerja, status_akun, tanggal_daftar, kata_sandi_hash)
VALUES (1, 'sistem', 'sistem@sabh.contoh', NULL, 'Sistem SABH', 'SISTEM', 'Pusdatin Kemenkum', 'AKTIF', CURRENT_TIMESTAMP, NULL);
ALTER TABLE PENGGUNA ALTER COLUMN id_pengguna RESTART WITH 2;
