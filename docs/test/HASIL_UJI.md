# Hasil uji

Dijalankan pada **Sabtu, 28 November 2026**. Lingkungan: Linux (Ubuntu 24.04), OpenJDK 21.0.12, Maven 3.9.11 lewat Maven Wrapper, Google Chrome untuk uji skenario.

## Ringkasan

| Jenis uji | Jumlah | Lulus | Gagal |
|---|---|---|---|
| Uji otomatis JUnit (unit, integrasi, arsitektur) | 37 | 37 | 0 |
| Uji skenario lewat peramban (Playwright) | 21 | 21 | 0 |

Uji JUnit di atas dijalankan dari **salinan bersih** proyek dengan folder Maven kosong, seperti laptop anggota kelompok yang baru memasang Java 21: Maven Wrapper mengunduh Maven 3.9.11 dan 462 pustaka dari internet, lalu seluruh uji lulus. Dari salinan yang sama aplikasi juga dijalankan (`spring-boot:run`) dan data contoh termuat dalam 7,5 detik.

## A. Uji otomatis JUnit

Perintah: `sh mvnw test` (Mac/Linux) atau `mvnw.cmd test` (Windows). Total waktu eksekusi uji 4,9 detik, belum termasuk menyalakan aplikasi untuk uji integrasi.

| Kelompok uji | Kasus uji | Hasil | Waktu (detik) |
|---|---|---|---|
| Alur utama: pendirian PT oleh notaris sampai SK terbit dan tampil di pencarian publik | Pengajuan, validasi identitas, PNBP, verifikasi, SK PDF/A ber-QR, NIB, dan publikasi berjalan berurutan | Lulus | 0,96 |
| Alur utama: pendirian PT oleh notaris sampai SK terbit dan tampil di pencarian publik | Perbaikan setelah dikembalikan langsung kembali ke antrean tanpa tagihan PNBP baru (BR-19) | Lulus | 0,35 |
| Aturan bisnis dan pesan galat berbahasa Indonesia | BSrE menolak passphrase yang salah; data tetap draf | Lulus | 0,59 |
| Aturan bisnis dan pesan galat berbahasa Indonesia | BR-12, BR-15, BR-16, BR-17, RULE-03: draf belum lengkap tidak dapat diajukan | Lulus | 0,06 |
| Aturan bisnis dan pesan galat berbahasa Indonesia | RULE-01 dan RULE-02: NIK tidak padan atau KSWP tidak valid menghalangi pengajuan | Lulus | 0,16 |
| Aturan bisnis dan pesan galat berbahasa Indonesia | BR-11: tarif PNBP pengesahan mengikuti rentang modal dasar | Lulus | 0,01 |
| Aturan bisnis dan pesan galat berbahasa Indonesia | BR-13: modal disetor kurang dari 25% modal dasar ditolak dengan pesan jelas | Lulus | 0,02 |
| Aturan bisnis dan pesan galat berbahasa Indonesia | BR-18: notaris dengan sertifikat elektronik kedaluwarsa tidak dapat mengajukan | Lulus | 0,15 |
| Aturan bisnis dan pesan galat berbahasa Indonesia | BR-07: nama yang sama pada pokoknya dengan PT aktif ditolak | Lulus | 0,01 |
| Ketahanan integrasi: antrean saat mitra terganggu, pemutus sirkuit, dan callback idempoten | Callback SIMPONI yang dikirim ulang tidak membuat pelunasan ganda (idempoten) | Lulus | 0,08 |
| Ketahanan integrasi: antrean saat mitra terganggu, pemutus sirkuit, dan callback idempoten | Dukcapil terganggu: validasi diantrekan, sirkuit terbuka setelah 3 kegagalan, lalu pulih otomatis | Lulus | 0,23 |
| PT Perorangan oleh pelaku UMK: daftar dengan NIK, bayar, disahkan otomatis | Validasi pendaftaran akun memberi pesan berbahasa Indonesia | Lulus | 0,02 |
| PT Perorangan oleh pelaku UMK: daftar dengan NIK, bayar, disahkan otomatis | Pendaftaran akun dengan NIK, lalu PT Perorangan disahkan sistem tanpa verifikator | Lulus | 0,23 |
| PT Perorangan oleh pelaku UMK: daftar dengan NIK, bayar, disahkan otomatis | Modal dasar di atas Rp5 miliar bukan usaha mikro dan kecil | Lulus | 0,01 |
| Aturan arsitektur modul (ArchUnit) | Modul bersama tidak bergantung pada modul layanan | Lulus | 0,05 |
| Aturan arsitektur modul (ArchUnit) | Simulator mitra hanya dipanggil Gateway Integrasi K/L (dan alat demonstrasi) | Lulus | 0,04 |
| Aturan arsitektur modul (ArchUnit) | Modul dokumen dan pencarian tidak membaca tabel pengajuan secara langsung (hanya lewat event) | Lulus | 0,00 |
| Aturan arsitektur modul (ArchUnit) | Tidak ada ketergantungan melingkar antarmodul inti | Lulus | 0,13 |
| Aturan arsitektur modul (ArchUnit) | Basis data zona hanya diakses modul pemiliknya | Lulus | 0,03 |
| Jejak audit append-only dengan rantai hash | Baris audit tidak dapat diubah atau dihapus lewat SQL; perubahan paksa terdeteksi rantai hash | Lulus | 0,04 |
| Perhitungan SLA dalam jam kerja (Senin-Jumat 08.00-16.00 WIB) | Hanya jam kerja yang dihitung; akhir pekan dan malam hari tidak | Lulus | 0,00 |
| Perhitungan SLA dalam jam kerja (Senin-Jumat 08.00-16.00 WIB) | Mundur sejumlah jam kerja melompati akhir pekan | Lulus | 0,00 |
| Perhitungan SLA dalam jam kerja (Senin-Jumat 08.00-16.00 WIB) | Sisa SLA bernilai negatif bila melewati satu hari kerja | Lulus | 0,00 |
| Aturan NIK (format, tanggal lahir, penyamaran) | NIK disamarkan untuk tampilan publik (UU PDP) | Lulus | 0,00 |
| Aturan NIK (format, tanggal lahir, penyamaran) | Tanggal lahir perempuan ditambah 40 pada NIK | Lulus | 0,00 |
| Aturan NIK (format, tanggal lahir, penyamaran) | NIK harus 16 digit dengan kode wilayah dan tanggal lahir yang sah | Lulus | 0,00 |
| Dokumen SK: PDF/A-1b, kode QR, dan teks SK | skPtPersekutuanModalLolosValidasiPdfA1bDanQrTerbaca | Lulus | 0,20 |
| Dokumen SK: PDF/A-1b, kode QR, dan teks SK | sertifikatPtPeroranganLolosValidasiPdfA1b | Lulus | 0,06 |
| Kontrol akses berbasis peran (RBAC), CSRF, dan halaman publik | Notaris tidak dapat membuka permohonan milik notaris lain | Lulus | 0,46 |
| Kontrol akses berbasis peran (RBAC), CSRF, dan halaman publik | Halaman publik terbuka tanpa masuk; portal meminta masuk | Lulus | 0,16 |
| Kontrol akses berbasis peran (RBAC), CSRF, dan halaman publik | Masuk: berhasil diarahkan ke portal peran; sandi salah dan akun nonaktif ditolak | Lulus | 0,33 |
| Kontrol akses berbasis peran (RBAC), CSRF, dan halaman publik | Setiap peran hanya dapat membuka portalnya sendiri | Lulus | 0,46 |
| Kontrol akses berbasis peran (RBAC), CSRF, dan halaman publik | Formulir tanpa token CSRF ditolak | Lulus | 0,01 |
| Pemeriksaan nama perseroan (BR-07) | PT persekutuan modal minimal tiga kata; pesan galat berbahasa Indonesia | Lulus | 0,00 |
| Pemeriksaan nama perseroan (BR-07) | Nama mirip diberi skor sebagai pembanding | Lulus | 0,00 |
| Pemeriksaan nama perseroan (BR-07) | Nama dirapikan menjadi format PT dengan huruf kapital | Lulus | 0,00 |
| Pemeriksaan nama perseroan (BR-07) | Nama yang sama pada pokoknya terdeteksi walau urutan kata atau spasi berbeda | Lulus | 0,00 |

## B. Uji skenario lewat peramban

Skrip: `docs/test/skrip/skenario_e2e.py`. Aplikasi dijalankan ulang (data contoh baru), lalu robot peramban (Chrome) mengetik, memilih, mengklik, membuka tab simulasi bank, dan mengunduh berkas seperti pengguna. Tangkapan layar setiap layar tersimpan di `docs/screenshots`.

| ID | Skenario | Hasil | Keterangan | Waktu |
|---|---|---|---|---|
| UJI-01 | Pencarian publik menemukan PT aktif dan nama yang sedang dipesan | Lulus | hasil: 2 hasil untuk “sinergi” | 11:31:10 |
| UJI-02 | Profil publik menyamarkan NIK pengurus dan pemegang saham | Lulus | NIK tampil tersamar | 11:31:11 |
| UJI-03 | Verifikasi SK dengan nomor: terdaftar dan TTE valid | Lulus | - | 11:31:12 |
| UJI-04 | Masuk: sandi salah ditolak dengan pesan Indonesia, sandi benar ke dasbor notaris | Lulus | - | 11:31:13 |
| UJI-05 | Pemesanan nama: nama mirip PT aktif ditolak langsung, nama baru tersedia lalu dipesan | Lulus | PMH-2611-1180 | 11:31:16 |
| UJI-06 | Kode billing PNBP nama terbit; dibayar di simulasi bank; status lunas tanpa unggah bukti | Lulus | billing 820261128000105 lunas, halaman diperbarui otomatis | 11:31:20 |
| UJI-07 | Data perseroan: modal disetor 10% ditolak (BR-13), 25% diterima | Lulus | pesan BR-13 tampil, lalu tersimpan | 11:31:21 |
| UJI-08 | Pengurus dan pemegang saham dipadankan otomatis; KBLI dicari kata sehari-hari; akta tersimpan | Lulus | 2 pengurus padan, 2 pemegang saham, KBLI 62019, akta contoh | 11:31:25 |
| UJI-09 | Pemilik manfaat: sistem menyarankan pemegang saham >25%, kriteria disimpan | Lulus | - | 11:31:26 |
| UJI-10 | Tinjau dan TTE: semua aturan lulus; passphrase salah ditolak BSrE; passphrase benar mengajukan | Lulus | - | 11:31:27 |
| UJI-11 | Validasi NIK/NPWP otomatis, billing pengesahan terbit, dibayar, berkas masuk verifikasi | Lulus | billing 820261128000106 | 11:31:32 |
| UJI-12 | Verifikator: berkas ada di antrean Kanwil DKI; setuju tanpa centang butir ditolak; setuju lengkap berhasil | Lulus | - | 11:31:35 |
| UJI-13 | SK terbit dengan QR dan NIB; notaris mengunduh SK PDF/A | Lulus | SK diunduh 35031 byte | 11:31:36 |
| UJI-14 | Cek keaslian: berkas SK asli cocok; berkas yang diubah satu bit terdeteksi tidak cocok | Lulus | - | 11:31:37 |
| UJI-15 | Pelaku UMK di ponsel: pilih KBLI, isi modal dan alamat, bayar Rp50.000, sertifikat dan NIB terbit | Lulus | PT Roti Sari Godean disahkan otomatis | 11:31:46 |
| UJI-16 | Dukcapil terganggu: pengisian tetap jalan, validasi diantrekan, pulih otomatis | Lulus | status diantrekan saat gangguan, padan otomatis setelah pulih | 11:32:21 |
| UJI-17 | Admin memeriksa integritas jejak audit: rantai hash utuh | Lulus | - | 11:32:22 |
| UJI-18 | Notaris membuka halaman admin: ditolak (RBAC) | Lulus | - | 11:32:22 |
| UJI-19 | APH: tanpa dasar permintaan ditolak; dengan dasar permintaan terbuka dan tercatat di audit | Lulus | - | 11:32:24 |
| UJI-20 | Halaman pendukung: kinerja SLA, riwayat keputusan, pemantauan event, daftar permohonan | Lulus | - | 11:32:26 |
| UJI-21 | Daftar akun UMK: NIK tidak ada di Dukcapil ditolak; NIK valid langsung masuk | Lulus | - | 11:32:28 |

### Riwayat putaran uji skenario

| Putaran | Lulus | Langkah gagal | Tindak lanjut |
|---|---|---|---|
| 1 | 13 dari 21 | UJI-07, 08, 10 s.d. 14, 19 | Ditemukan CACAT-01 (isian hilang setelah galat; menyebabkan kegagalan berantai UJI-08 s.d. UJI-14) dan CACAT-09 (pesan validasi APH). Keduanya diperbaiki. |
| 2 | 15 dari 21 | UJI-08, 10 s.d. 14 | UJI-07 kini lulus. Kegagalan UJI-08 berasal dari pemilih teks pada skrip uji (SKRIP-02), bukan aplikasi. |
| 3 | 18 dari 21 | UJI-12, 13, 14 | Pemilih teks yang ambigu pada skrip uji (SKRIP-03). |
| 4 | 20 dari 21 | UJI-14 | Pemilih teks yang ambigu pada skrip uji (SKRIP-03). |
| 5 | 21 dari 21 | - | Semua lulus. Dari tangkapan layar putaran ini ditemukan CACAT-08 (kontras teks merek) dan diperbaiki. |
| 6 (akhir) | 21 dari 21 | - | Uji regresi setelah perbaikan CACAT-08. Tangkapan layar di docs/screenshots berasal dari putaran ini. |

Rincian setiap cacat ada di [LOG_CACAT.md](LOG_CACAT.md). Data mentah hasil putaran terakhir: `hasil-skenario-e2e.json`.
