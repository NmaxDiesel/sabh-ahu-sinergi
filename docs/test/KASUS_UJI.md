# Kasus uji

Pengujian dilakukan dalam tiga lapis:

1. **Uji unit**: aturan murni tanpa basis data (NIK, nama, jam kerja).
2. **Uji integrasi**: aplikasi utuh dijalankan oleh JUnit dengan basis data sendiri dan relay event yang dijalankan manual, sehingga setiap langkah alur dapat diperiksa.
3. **Uji skenario lewat peramban**: Playwright mengetik dan mengklik seperti pengguna sungguhan pada aplikasi yang sedang berjalan.

Hasil terakhir ada di [HASIL_UJI.md](HASIL_UJI.md). Cacat yang ditemukan ada di [LOG_CACAT.md](LOG_CACAT.md).

## A. Uji otomatis (JUnit, dijalankan dengan `mvnw test`)

| ID | Kelas uji | Yang diuji | Kebutuhan atau aturan | Hasil yang diharapkan |
|---|---|---|---|---|
| TO-01 | `NikTest` | Format NIK: 16 digit, kode wilayah, tanggal lahir, nomor urut | Validasi isian | Pesan galat berbahasa Indonesia untuk setiap kesalahan |
| TO-02 | `NikTest` | Tanggal lahir perempuan (tanggal + 40) dan usia | BR-12 (usia minimal 17) | Tanggal dan usia dihitung benar |
| TO-03 | `NikTest` | Penyamaran NIK untuk publik | UU PDP, FR pencarian publik | `3171 •••• •••• 0001` |
| TO-04 | `PencocokNamaTest` | Merapikan nama ke format PT | BR-07 | `pt sinar …` menjadi `PT Sinar …` |
| TO-05 | `PencocokNamaTest` | Nama sama pada pokoknya (urutan kata atau spasi berbeda) | BR-07 | Terdeteksi sama |
| TO-06 | `PencocokNamaTest` | Skor kemiripan nama pembanding | BR-07 (nama mirip ditampilkan) | Nama mirip mendapat skor lebih tinggi |
| TO-07 | `PencocokNamaTest` | PT persekutuan modal minimal tiga kata | BR-07 | Pesan galat bila kurang |
| TO-08 | `JamKerjaTest` | Durasi jam kerja melewati malam dan akhir pekan | NFR SLA 1 hari kerja | Hanya Senin–Jumat 08.00–16.00 dihitung |
| TO-09 | `JamKerjaTest` | Sisa SLA negatif setelah lewat target | NFR SLA | Sisa −1 jam |
| TO-10 | `JamKerjaTest` | Mundur sejumlah jam kerja | Data contoh | Melompati akhir pekan dengan benar |
| TO-11 | `AlurPendirianPtTest` | Alur lengkap: draf → bayar nama → ajukan dengan TTE → validasi → billing sesuai tarif → bayar → verifikasi → SK → NIB → publikasi | FR pendirian PT, BR-11, RULE-03, P12 event | Status DISAHKAN, SK lolos validasi PDF/A-1b, QR berisi tautan verifikasi, PT ditemukan di pencarian publik dengan NIK tersamar, berkas yang diubah satu bit tidak cocok, jejak audit utuh |
| TO-12 | `AlurPendirianPtTest` | Dikembalikan lalu diperbaiki dan diajukan ulang | BR-19 | Kembali ke verifikasi tanpa tagihan baru |
| TO-13 | `AturanBisnisTest` | Nama sama dengan PT aktif | BR-07 | Ditolak dengan kode BR-07 |
| TO-14 | `AturanBisnisTest` | Modal disetor kurang dari 25% | BR-13 | Ditolak, pesan menyebut minimal 25% |
| TO-15 | `AturanBisnisTest` | Draf belum lengkap tidak dapat diajukan | BR-12, BR-15, BR-16, BR-17, RULE-03 | Pemeriksaan menandai butir gagal, pengajuan ditolak |
| TO-16 | `AturanBisnisTest` | NIK tidak padan (…9999) dan KSWP tidak valid (…8888) | RULE-01, RULE-02 | Pemeriksaan gagal untuk kedua aturan |
| TO-17 | `AturanBisnisTest` | Sertifikat TTE notaris kedaluwarsa | BR-18 | Pengajuan ditolak |
| TO-18 | `AturanBisnisTest` | Passphrase TTE salah | Integrasi BSrE | Ditolak; status tetap DRAF |
| TO-19 | `AturanBisnisTest` | Tarif pengesahan per rentang modal | BR-11 | Rp200.000 / Rp500.000 / Rp1.000.000; PT Perorangan Rp50.000 |
| TO-20 | `PtPeroranganTest` | Daftar akun dengan NIK, PT Perorangan, bayar, disahkan sistem | FR UMK | SK nomor AH.01.30 terbit tanpa verifikator |
| TO-21 | `PtPeroranganTest` | PT Perorangan kedua dalam setahun | PP 8/2021 | Ditolak |
| TO-22 | `PtPeroranganTest` | Modal dasar di atas Rp5 miliar | Kriteria UMK | Ditolak |
| TO-23 | `PtPeroranganTest` | Validasi pendaftaran akun: NIK, email, kata sandi, usia, Dukcapil | FR akun, RULE-01 | Pesan galat Indonesia untuk tiap kasus |
| TO-24 | `KetahananIntegrasiTest` | Dukcapil terganggu: antrean, pemutus sirkuit, pemulihan | NFR ketersediaan, pola *circuit breaker* | Status DIANTREKAN, sirkuit terbuka, log Zona 3 mencatat gagal, pengajuan tetap diterima, pulih otomatis menjadi PADAN dan billing terbit |
| TO-25 | `KetahananIntegrasiTest` | Callback SIMPONI dikirim ulang | Idempotensi | Hanya satu event PembayaranDiterima dan satu tagihan lunas |
| TO-26 | `AksesPeranTest` | Halaman publik dan pengalihan ke halaman masuk | FR publik, keamanan | 200 untuk publik, 302 untuk portal |
| TO-27 | `AksesPeranTest` | Setiap peran hanya membuka portalnya | RBAC | 200 untuk portal sendiri, 403 untuk portal lain |
| TO-28 | `AksesPeranTest` | Notaris membuka berkas notaris lain | Otorisasi data | 404 |
| TO-29 | `AksesPeranTest` | Formulir tanpa token CSRF | Keamanan web | 403 |
| TO-30 | `AksesPeranTest` | Masuk berhasil, sandi salah, akun nonaktif | FR akun | Diarahkan ke portal peran, `?gagal`, `?nonaktif` |
| TO-31 | `JejakAuditTest` | UPDATE/DELETE langsung ke jejak audit; pemicu dimatikan lalu data diubah | NFR audit, append-only | Ditolak pemicu; perubahan paksa terdeteksi pada baris yang tepat |
| TO-32 | `ArsitekturTest` | Tanpa siklus antarmodul inti | Arsitektur P12 | Lulus |
| TO-33 | `ArsitekturTest` | Modul `bersama` tidak bergantung pada modul layanan | Arsitektur | Lulus |
| TO-34 | `ArsitekturTest` | Simulator mitra hanya dipanggil Gateway Integrasi | Anti-corruption layer | Lulus |
| TO-35 | `ArsitekturTest` | Basis data zona hanya diakses pemiliknya | Pemisahan Zona 1/2/3 | Lulus |
| TO-36 | `ArsitekturTest` | Dokumen dan pencarian tidak membaca tabel pengajuan langsung | Komunikasi lewat event | Lulus |
| TO-37 | `DokumenSkPdfaTest` | SK PT dan sertifikat PT Perorangan | PDF/A-1b, QR, watermark simulasi | Valid PDF/A, QR terbaca, teks SK benar |

## B. Uji skenario lewat peramban (Playwright, `docs/test/skrip/skenario_e2e.py`)

| ID | Peran | Langkah | Hasil yang diharapkan |
|---|---|---|---|
| UJI-01 | Publik | Cari "sinergi" di halaman depan | PT aktif dan nama yang sedang dipesan tampil |
| UJI-02 | Publik | Buka profil PT | NIK tersamar, tidak ada NIK 16 digit utuh |
| UJI-03 | Publik | Periksa keaslian SK dari profil | "SK terdaftar", TTE valid |
| UJI-04 | Notaris | Masuk dengan sandi salah, lalu benar | Pesan Indonesia; masuk ke dasbor |
| UJI-05 | Notaris | Ketik nama mirip PT aktif, lalu nama baru, dan pesan | Peringatan langsung saat mengetik; draf dibuat |
| UJI-06 | Notaris | Bayar billing nama di simulasi bank | Halaman berubah sendiri menjadi lunas |
| UJI-07 | Notaris | Simpan modal disetor 10%, lalu 25% | Pesan BR-13; isian tidak hilang; tersimpan |
| UJI-08 | Notaris | Tambah 2 pengurus dan 2 pemegang saham, cari KBLI, buat akta contoh | NIK padan, KSWP valid, akta tersimpan |
| UJI-09 | Notaris | Pemilik manfaat | Sistem menyarankan 2 orang; kriteria tersimpan |
| UJI-10 | Notaris | Tinjau; passphrase salah, lalu benar | Semua aturan lulus; BSrE menolak yang salah; berkas diajukan |
| UJI-11 | Notaris | Tunggu validasi, bayar billing pengesahan | Billing terbit otomatis; status dalam verifikasi |
| UJI-12 | Verifikator | Buka antrean Kanwil DKI, setujui tanpa centang, lalu lengkap | Berkas ada di antrean; ditolak bila butir belum dicentang; disetujui |
| UJI-13 | Notaris | Lihat status dan unduh SK | SK, QR, dan NIB tampil; PDF terunduh |
| UJI-14 | Publik | Unggah SK asli, lalu SK yang diubah satu bit | Asli cocok; yang diubah terdeteksi tidak cocok |
| UJI-15 | Pelaku UMK (ponsel) | Pilih KBLI, isi modal dan alamat, ajukan, bayar | Sertifikat dan NIB terbit otomatis |
| UJI-16 | Admin dan notaris | Dukcapil dibuat terganggu, tambah pengurus, lalu Dukcapil dipulihkan | Status diantrekan, pengisian tetap bisa, pulih otomatis |
| UJI-17 | Admin | Periksa integritas jejak audit | Rantai hash utuh |
| UJI-18 | Notaris | Buka `/admin` | Akses ditolak (403) |
| UJI-19 | APH | Buka data pemilik manfaat tanpa dan dengan dasar permintaan | Tanpa dasar ditolak (pesan Indonesia); dengan dasar terbuka; tercatat di audit |
| UJI-20 | Verifikator, admin, notaris | Buka kinerja SLA, riwayat, event, daftar permohonan | Halaman tampil tanpa galat |
| UJI-21 | Calon pelaku UMK | Daftar dengan NIK yang tidak ada di Dukcapil, lalu NIK valid | Ditolak dengan pesan jelas; NIK valid langsung masuk |
