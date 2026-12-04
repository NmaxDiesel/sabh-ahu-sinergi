# Log cacat

Cacat yang ditemukan selama pengembangan dan pengujian prototipe, termasuk uji skenario lewat peramban yang dijalankan seperti pengguna sungguhan. Setiap cacat dicatat beserta cara menemukannya, penyebab, perbaikan, dan bukti uji ulang.

Tingkat keparahan:
- **Tinggi:** alur utama terhenti atau data salah.
- **Sedang:** pengguna terganggu tetapi ada jalan keluar.
- **Rendah:** tampilan atau kenyamanan.

## Cacat aplikasi

| ID | Ditemukan lewat | Gejala | Keparahan | Penyebab | Perbaikan | Status dan bukti |
|---|---|---|---|---|---|---|
| CACAT-01 | Uji skenario UJI-07 (putaran 1) | Setelah simpan data perseroan ditolak karena modal disetor kurang dari 25%, **semua isian ikut terhapus**. Pengguna yang hanya membetulkan modal disetor lalu menyimpan lagi mendapat galat baru "Modal dasar wajib diisi". | Tinggi | Halaman diisi ulang dari data tersimpan, bukan dari isian terakhir pengguna | Isian dikembalikan bersama pesan galat untuk data perseroan, pengurus, pemegang saham, dan akta | Selesai. UJI-07 dan UJI-08 lulus pada putaran 3 dan seterusnya |
| CACAT-02 | Uji halaman notaris lewat HTTP | Halaman *Pendirian PT baru* galat 500 | Tinggi | Pada Thymeleaf, `th:replace` diproses sebelum `th:if`, sehingga lencana status dirender walau permohonan belum ada | Kondisi dipindahkan ke `th:block` pembungkus; pola serupa diperiksa di semua templat | Selesai. Semua halaman notaris berstatus 200 |
| CACAT-03 | Tinjauan tangkapan layar N2 | Logo timbangan di menu samping tidak terlihat | Rendah | Aturan CSS `.merek span` mengalahkan warna `.logo` (spesifisitas) | Aturan khusus `.merek .logo` | Selesai. Terlihat di N2, V1, A1 |
| CACAT-04 | Uji ketahanan (Dukcapil terganggu) | Notifikasi "Validasi NIK … padan" muncul dua kali setelah antrean pulih | Rendah | Dua permintaan pemadanan yang tertunda (saat pengurus ditambahkan dan saat diajukan) sama-sama berhasil setelah Dukcapil pulih | Notifikasi yang sama untuk berkas yang sama dalam 10 menit tidak dikirim ulang | Selesai |
| CACAT-05 | Uji alur pada hari Sabtu | Kotak hasil N8 menampilkan "Selesai dalam 0 menit jam kerja" | Rendah | Di luar jam kerja durasi SLA memang nol, tetapi kalimatnya membingungkan | Ditampilkan lama proses sebenarnya, ditambah keterangan bahwa proses di luar jam kerja tidak memakai waktu SLA | Selesai |
| CACAT-06 | Bandingkan dengan Figma N2 | Inisial avatar "RK" untuk Ratna Dewi Kusuma, sedangkan desain "RD" | Rendah | Inisial diambil dari kata pertama dan terakhir | Inisial diambil dari dua kata pertama | Selesai |
| CACAT-07 | Bandingkan dengan Figma N2 | Menu "Tanda tangan elektronik" terlipat dua baris | Rendah | Ukuran huruf dan jarak ikon sedikit lebih besar dari desain | Ukuran huruf 14,5 px dan jarak ikon 10 px | Selesai |
| CACAT-08 | Tinjauan tangkapan layar P1 dan M1 | Teks merek "AHU-Sinergi" di kepala halaman publik dan ponsel abu-abu pucat (kontras rendah) | Rendah | Warna abu-abu untuk latar navy ikut terpakai di latar putih | Warna teks merek mengikuti warna teks utama pada latar putih | Selesai |
| CACAT-09 | Uji APH (UJI-19) | Pesan validasi untuk dasar permintaan yang terlalu pendek memakai bahasa bawaan peramban | Rendah | Isian belum diberi pesan validasi kustom | Ditambah pesan berbahasa Indonesia ("Isi nomor surat permintaan (minimal 5 karakter).") | Selesai. UJI-19 memeriksa isi pesan |
| CACAT-10 | Uji otomatis SK PDF/A | SK gagal validasi PDF/A-1b ("cross reference streams are not allowed") | Tinggi | Berkas disimpan sebagai PDF 1.5 dengan kompresi *object stream* | Disimpan sebagai PDF 1.4 tanpa kompresi objek | Selesai. `DokumenSkPdfaTest` dan `AlurPendirianPtTest` memvalidasi PDF/A |
| CACAT-11 | Tinjauan berkas SK | Teks tautan di bawah QR menimpa kotak tanda tangan | Rendah | Tautan verifikasi terlalu panjang untuk lebar kotak | Diganti keterangan singkat; tautan tetap ada di dalam QR | Selesai |
| CACAT-12 | Menjalankan aplikasi pertama kali | Skema gagal dibuat: tipe `BLOB` tidak dikenal di H2 mode PostgreSQL | Tinggi | Mode PostgreSQL memakai `BYTEA` | Kolom berkas memakai `BYTEA` | Selesai |
| CACAT-13 | Menjalankan aplikasi pertama kali | Validasi skema Hibernate gagal untuk kolom hash `CHAR(64)` | Tinggi | Pemetaan tipe kolom tidak cocok dengan JPA | Anotasi `@JdbcTypeCode(SqlTypes.CHAR)` | Selesai |

## Perbaikan pada skrip uji (bukan cacat aplikasi)

| ID | Gejala | Penyebab | Perbaikan |
|---|---|---|---|
| SKRIP-01 | `JejakAuditTest` gagal: pesan galat yang diharapkan "append-only" | Pemicu basis data ternyata sudah memberi pesan berbahasa Indonesia ("Data ini hanya boleh ditambah…") | Uji diubah agar memeriksa pesan berbahasa Indonesia |
| SKRIP-02 | UJI-08 gagal pada "Buat akta contoh" | Pemilih teks mengenai judul kotak, bukan tombol | Pemilih diganti menjadi tombol |
| SKRIP-03 | UJI-12 dan UJI-14 gagal karena *strict mode* Playwright | Teks yang dicari muncul di lebih dari satu elemen | Pemilih dipersempit ke elemen judul (`h2`) atau teks tebal (`b`) |

## Keterbatasan yang diketahui (tidak diperbaiki, sengaja dicatat)

| Hal | Keterangan |
|---|---|
| Data hilang saat aplikasi ditutup | Basis data H2 di memori, sesuai keputusan "mudah dijalankan tanpa instalasi basis data". Setiap aplikasi dijalankan, data contoh dimuat ulang. |
| SK yang diunduh pada sesi lalu dinyatakan tidak cocok | SK dibuat ulang setiap aplikasi dijalankan (waktu dan nomor berbeda), sehingga hash berkas lama tidak ada di arsip baru. |
| Nama pengguna tidak tetap terisi setelah gagal masuk | Perilaku bawaan Spring Security; hanya soal kenyamanan. |
| Alamat yang tidak ada (misalnya `/abc`) untuk pengunjung yang belum masuk diarahkan ke halaman masuk, bukan 404 | Pilihan keamanan: semua alamat di luar daftar publik dianggap memerlukan masuk. |
| Format tanggal pada isian tanggal mengikuti bahasa peramban | Isian `type="date"` bawaan peramban; di peramban berbahasa Indonesia tampil hh/bb/tttt. |
