# HANDOFF: Prototipe SABH / AHU-Sinergi

Catatan serah terima teknis untuk anggota kelompok, dosen, dan siapa pun yang melanjutkan prototipe ini. Dokumen ini menjelaskan apa yang dibangun, apa yang disimulasikan, apa yang tidak dibangun, bagaimana kode dipetakan ke kebutuhan dan arsitektur, serta di mana prototipe berbeda dari rancangan beserta alasannya.

Penulis: Luthfi Rakan Nabila (M0503261057), Irvan Septiadi (M0503261041), Damba Wiratama (M0503261014).

---

## 1. Ringkasan

- **Lingkup yang matang:** satu alur utama dari ujung ke ujung, ditambah fitur admin dasar:
  - pengajuan pendirian PT oleh notaris;
  - validasi identitas otomatis;
  - PNBP;
  - verifikasi petugas;
  - SK PDF/A ber-TTE dan QR;
  - NIB;
  - pencarian publik dengan NIK disamarkan;
  - jalur PT Perorangan untuk pelaku UMK dan akses APH.
- **Bentuk:** satu aplikasi web Spring Boot yang berisi sepuluh modul. Masing-masing modul meniru satu layanan pada arsitektur P12 dan berkomunikasi lewat event outbox.
- **Cara menjalankan:** `mvnw.cmd spring-boot:run` (Windows) atau `sh mvnw spring-boot:run` (Mac). Satu-satunya prasyarat adalah Java 21. Rinciannya ada di README.
- **Ukuran:** sekitar 13.900 baris Java aplikasi, 53 templat halaman, 37 uji otomatis, dan 21 langkah uji skenario lewat peramban. Semua uji lulus (lihat `docs/test/HASIL_UJI.md`).

## 2. Teknologi dan versi

| Komponen | Versi | Peran |
|---|---|---|
| Java (JDK) | 21 (diuji dengan OpenJDK 21.0.12) | Bahasa dan runtime |
| Maven Wrapper / Maven | 3.3.4 / 3.9.11 | Build tanpa memasang Maven |
| Spring Boot | 3.5.16 (Spring Framework 6.2, Spring Security 6) | Kerangka aplikasi, keamanan, penjadwal |
| Thymeleaf | 3.1.5 | Tampilan sisi server (pengganti Next.js) |
| Hibernate ORM | 6.6.53 | JPA untuk Zona 1 |
| H2 Database | 2.3.232, mode PostgreSQL, di memori | Empat basis data: Zona 1, Zona 2, Zona 3, repositori dokumen |
| Apache PDFBox | 3.0.8 (+ XmpBox, Preflight untuk uji) | SK PDF/A-1b, akta contoh, pratinjau akta |
| ZXing | 3.5.4 | QR digital seal |
| JUnit 5, AssertJ, Spring Test, ArchUnit 1.5.1 | – | Uji unit, integrasi, dan aturan arsitektur |
| Playwright (Python) dengan Chrome | – | Uji skenario lewat peramban (di luar build Maven) |
| Huruf Inter, Liberation Sans; ikon Lucide | – | Mengikuti design system Figma; lisensi di `LISENSI-PIHAK-KETIGA.md` |

## 3. Status fitur

### 3.1 Jadi dan berfungsi

| Area | Fitur |
|---|---|
| Akun dan akses | Masuk dengan nama pengguna atau email; tab peran di halaman masuk (N1). RBAC lima peran: notaris, pelaku UMK, verifikator, APH, admin. Pendaftaran akun UMK dengan pemadanan NIK ke Dukcapil. Akun nonaktif ditolak. CSRF, CSP, dan pencatatan masuk berhasil maupun gagal ke audit. |
| Notaris (N2–N8) | Dasbor dengan ringkasan, permohonan terbaru, dan pengingat. Wizard enam langkah: pesan nama dengan pemeriksaan langsung saat mengetik (BR-07); billing PNBP nama; data perseroan dan modal (BR-13); pengurus dan pemegang saham dengan pemadanan NIK dan KSWP di latar belakang; KBLI dengan pencarian kata sehari-hari; unggah akta atau buat akta contoh; pemilik manfaat dengan saran otomatis (Perpres 13/2018); tinjau dengan pemeriksaan aturan bisnis; TTE dengan passphrase. Halaman status dengan riwayat proses dari event, kode billing, sisa SLA, catatan verifikator, unduh SK, dan NIB. Daftar permohonan, pembayaran PNBP, info sertifikat TTE, serta pembatalan draf. |
| Verifikator (V1–V2) | Antrean diurutkan menurut sisa SLA dalam jam kerja; verifikator Kanwil hanya melihat provinsinya, verifikator Pusat melihat semua. Detail berkas: pemeriksaan otomatis empat butir, data lengkap (NIK utuh, dan akses tercatat di audit), pratinjau akta dengan cek hash, dan riwayat. Keputusan setujui (wajib empat butir substansi), kembalikan, atau tolak (wajib catatan), dengan alasan cepat. Riwayat keputusan dan kinerja SLA per bulan. |
| PT Perorangan (M1–M5) | Tampilan ponsel: beranda, pilih KBLI, modal dan alamat (maksimal Rp5 miliar), ringkasan, billing Rp50.000, selesai. Disahkan otomatis oleh sistem bila semua pemeriksaan lulus. Batas satu PT Perorangan per orang per tahun (PP 8/2021). Unduh sertifikat dan NIB. |
| Publik (P1) | Pencarian toleran urutan kata dan salah ketik ringan, profil PT dengan NIK disamarkan, cetak profil, verifikasi SK lewat nomor atau QR, dan pencocokan hash berkas PDF. |
| APH | Pencarian badan hukum; data pemilik manfaat terenkripsi di Zona 2 hanya terbuka setelah mengisi nomor surat dan tujuan, dan setiap akses tercatat di audit. |
| Admin | Dasbor kesehatan, pengguna (aktif/nonaktif), jejak audit dengan saringan dan cek integritas rantai hash, pemantauan event outbox dengan proses ulang DLQ, log integrasi Zona 3 dan reset pemutus sirkuit, simulator mitra (normal, lambat, gangguan), uji kirim ulang callback, tarif PNBP, laporan PNBP dan kinerja yang dapat dicetak, pesan keluar email/WA, serta info basis data dan konsol H2. |
| Proses latar | Relay outbox berurutan per berkas dengan percobaan ulang bertahap (1, 2, 4, … sampai 30 detik) dan DLQ setelah 15 kali. Konsumen idempoten. Pemesanan nama kedaluwarsa setelah 60 hari dan billing setelah 7 hari, dengan billing baru terbit otomatis. |
| Kualitas | Pesan galat dan validasi berbahasa Indonesia, data contoh untuk semua peran, jejak audit append-only berantai SHA-256 dengan pemicu basis data, 37 uji otomatis, uji skenario peramban, dan log cacat. |

### 3.2 Disimulasikan (diberi label "Simulasi" di aplikasi)

| Sistem mitra | Perilaku simulator | Catatan |
|---|---|---|
| Dukcapil (FR-02) | NIK berformat benar dianggap terdaftar atas nama yang pertama kali diisi; nama berbeda untuk NIK terdaftar ditolak; NIK berakhiran 9999 tidak ditemukan | Data penduduk contoh dimuat saat aplikasi mulai |
| DJP Coretax (FR-02) | KSWP valid, kecuali NIK berakhiran 8888 | – |
| SIMPONI / MPN G3 (FR-03) | Kode billing 15 digit berlaku 7 hari; halaman **Simulasi bank** meniru teller atau m-banking; callback pelunasan otomatis ke SABH, dicoba ulang setiap 5 detik bila gagal | Uji idempotensi lewat tombol *Kirim ulang callback* |
| BSrE BSSN (FR-04) | Pasangan kunci RSA 2048 tiruan, sertifikat per notaris dengan masa berlaku dan passphrase, segel instansi untuk SK, dan verifikasi tanda tangan | Tanda tangan disimpan di registri, bukan disisipkan sebagai tanda tangan PAdES di PDF |
| OSS (FR-05) | Menerbitkan NIB 13 digit untuk data legalitas yang dikirim | – |

Setiap simulator dapat dibuat **lambat** atau **terganggu** dari menu admin. Tujuannya menguji antrean, percobaan ulang, dan pemutus sirkuit di Gateway Integrasi K/L.

### 3.3 Tidak dibangun (keterbatasan)

| Hal | Alasan dan pengganti |
|---|---|
| Keycloak (SSO OIDC), MFA, dan OTP | Diganti Spring Security dengan formulir masuk dan peran. Tombol *Masuk dengan sertifikat elektronik* ditampilkan nonaktif beserta keterangannya. |
| Kong API Gateway, WAF, TLS, dan pembatas laju (Valkey) | Di luar lingkup laptop. Header keamanan (CSP, frame, referrer) dan CSRF tetap aktif. |
| Apache Kafka dan Debezium | Diganti outbox transaksional dengan relay terjadwal (lihat bagian 6). |
| OpenSearch | Pencarian publik memakai penilaian kemiripan sederhana di Java atas Zona 2. |
| Enkripsi kolom NIK di Zona 1 | Hanya payload APH di Zona 2 yang dienkripsi (AES-GCM). Kunci dibuat acak setiap aplikasi mulai, tidak ada rahasia tersimpan. |
| Layanan lain di luar pendirian | Perubahan anggaran dasar, perubahan data, pembubaran, CV/firma/yayasan/perkumpulan, dan pengaduan belum dibuat. Tabel tarif untuk sebagian layanan itu sudah ada. |
| Pengiriman email dan WhatsApp sungguhan | Pesan hanya dicatat di menu *Pesan keluar*. |
| Penyimpanan permanen | Basis data di memori; data dimuat ulang dari data contoh setiap aplikasi dijalankan. |
| Kalender hari libur nasional | SLA dihitung Senin sampai Jumat 08.00–16.00 WIB tanpa hari libur. |
| Ketersediaan tinggi (PDN/DRC, standby) | Di luar lingkup prototipe. |

## 4. Pemetaan kebutuhan ke fitur dan bukti uji

| Kebutuhan | Fitur di prototipe | Bukti uji |
|---|---|---|
| **FR-01** Portal RBAC | Portal terpisah untuk notaris, pelaku UMK, verifikator Kanwil/Pusat, APH, dan admin; pembatasan wilayah Kanwil; kepemilikan berkas | `AksesPeranTest` (TO-26 s.d. TO-30), UJI-04, UJI-12, UJI-18 |
| **FR-02** Validasi NIK dan NPWP/KSWP | Pemadanan otomatis lewat Gateway Integrasi K/L saat data diisi dan saat diajukan; status per orang (padan, diantrekan, tidak padan; KSWP) | `AturanBisnisTest`, `KetahananIntegrasiTest`, UJI-08, UJI-11, UJI-16 |
| **FR-03** Billing SIMPONI otomatis | Billing 15 digit untuk nama dan pengesahan, tarif menurut modal (BR-11), konfirmasi lunas lewat callback (tanpa unggah bukti), billing ulang bila kedaluwarsa | TO-11, TO-19, TO-25, UJI-06, UJI-11 |
| **FR-04** SK TTE BSrE dan digital seal | SK PDF/A-1b dengan watermark simulasi, QR berisi tautan verifikasi, hash SHA-256 tersimpan dan ditandatangani BSrE tiruan; verifikasi publik lewat nomor, QR, atau unggah berkas | TO-11, TO-37, UJI-13, UJI-14 |
| **FR-05** Direct-trigger NIB OSS | Event `KirimDataLegalitas` setelah SK, NIB disimpan ke perseroan dan profil publik | TO-11, UJI-13 |
| **NFR-01** SLA kurang dari 1 hari kerja | SLA dihitung dalam jam kerja sejak PNBP lunas; antrean diurutkan sisa waktu; kinerja SLA per verifikator; proses mesin dalam hitungan detik | `JamKerjaTest`, UJI-12, UJI-20 |
| **NFR-02** Dual database | Zona 1 transaksional terpisah dari Zona 2 baca publik (diisi proyektor event), Zona 3 log integrasi, dan repositori dokumen | `ArsitekturTest` (TO-35, TO-36), TO-11 |
| **NFR-03** Keamanan dan audit immutable | Jejak audit append-only berantai hash dan dijaga pemicu basis data; CSRF, CSP, BCrypt; NIK disamarkan di publik; akses data pribadi oleh verifikator dan APH dicatat | `JejakAuditTest`, UJI-02, UJI-17, UJI-19 |
| **RULE-01** Validasi identitas terpadu | NIK tidak padan menghalangi pengajuan; bila baru ketahuan setelah diajukan (antrean), berkas dikembalikan otomatis | TO-16 |
| **RULE-02** NPWP 16 digit dan KSWP | KSWP tidak valid menghalangi pengajuan; bila baru ketahuan setelah diajukan, berkas ditolak otomatis | TO-16 |
| **RULE-03** Otomatisasi pelunasan PNBP | PNBP nama wajib lunas sebelum diajukan; pengesahan ditagih setelah validasi; status berubah lewat callback | TO-11, TO-15, UJI-06 |
| **RULE-04** Otorisasi legalitas digital | Pengajuan wajib TTE notaris dengan sertifikat berlaku (BR-18); SK disegel TTE instansi | TO-17, TO-18, UJI-10 |
| **RULE-05** Interoperabilitas NIB | Sama dengan FR-05 | TO-11 |
| **BR-07, BR-12 s.d. BR-19** (Tugas 4) | Mesin aturan bisnis di modul Pengajuan dan keputusan verifikator | `AturanBisnisTest`, `PtPeroranganTest`, TO-12 |

## 5. Pemetaan modul kode ke arsitektur P12

Paket dasar: `id.go.ahu.sabh`. Setiap paket modul meniru satu layanan Spring Boot di rancangan. Antarmodul hanya berinteraksi lewat kelas layanan publik atau event outbox. Aturan ini dijaga `ArsitekturTest`.

| Layanan di rancangan P12 | Paket | Isi utama |
|---|---|---|
| Layanan Akun | `akun` | Pengguna, notaris, peran, pendaftaran UMK, pencatatan masuk |
| Layanan Nama Perseroan | `nama` | Pemesanan nama 60 hari, pencocokan nama (BR-07), kedaluwarsa terjadwal |
| Layanan Pengajuan (orkestrator) | `pengajuan` | Permohonan, perseroan, pengurus, saham, pemilik manfaat, KBLI, akta, mesin aturan bisnis, `OrkestratorStatus` |
| Layanan PNBP | `pnbp` | Tarif, tagihan, pelunasan, kedaluwarsa dan billing ulang |
| Layanan Verifikasi | `verifikasi` | Antrean per wilayah, pemeriksaan otomatis, keputusan, SLA, kinerja, pengesahan otomatis PT Perorangan |
| Layanan Dokumen & TTE | `dokumen` | Penyusun SK PDF/A dan akta contoh, repositori dokumen, pratinjau PDF |
| Layanan Pencarian Publik | `pencarian` | Proyektor event ke Zona 2, pencarian, profil, verifikasi SK, data APH terenkripsi |
| Layanan Notifikasi | `notifikasi` | Notifikasi aplikasi dan pesan keluar email/WA (dicatat) |
| Layanan Audit | `audit` | Jejak audit berantai hash, pemicu tolak ubah, pelanggan semua event |
| Gateway Integrasi K/L | `integrasi` | Adaptor mitra, batas waktu, pemutus sirkuit, log Zona 3, idempotensi callback SIMPONI, konsumen event integrasi |
| (Sistem mitra) | `simulasi` | Simulator Dukcapil, DJP, SIMPONI, BSrE, OSS dan halaman simulasi bank |
| Kafka + Debezium | `bersama.event` | `OutboxEvent`, `PenerbitEvent`, `RelayOutbox`, `PenjadwalRelay` |
| Portal web (Next.js) dan BFF | `web` | Pengendali halaman per portal, keamanan, penanganan galat, model global |
| Data contoh | `contoh` | `DataContoh`: membuat seluruh data demo lewat layanan aplikasi |

Urutan event alur utama (sesuai Gambar 5 laporan P12):

```
PemesananNamaDibuat → BuatBilling → BillingDibuat → TagihanDiterbitkan → PembayaranDiterima → PembayaranLunas
PermohonanDiajukan → PemadananDiminta → OrangDipadankan → IdentitasDipadankan → TagihanDiminta → … → PembayaranLunas
→ VerifikasiDiminta → PermohonanDisetujui → MintaTTE → TteSelesai → SkDiterbitkan → KirimDataLegalitas
→ NibDiterima → PerseroanDisahkan → (proyeksi Zona 2, notifikasi, audit)
```

## 6. Perbedaan dari rancangan dan alasannya

| Rancangan (P12, Tugas 4, Figma) | Prototipe | Alasan |
|---|---|---|
| Sepuluh layanan Spring Boot terpisah | Sepuluh modul dalam satu aplikasi | Bisa dijalankan di laptop 8 GB tanpa Docker dalam tenggat 3 hari. Batas modul tetap dijaga ArchUnit, sehingga pemisahan menjadi layanan kelak tinggal memindahkan paket. |
| Apache Kafka + Debezium | Tabel `OUTBOX_EVENT` dan relay terjadwal (setiap 0,4 detik) | Pola yang sama (transactional outbox): event ditulis dalam transaksi data, urutan per berkas terjaga, konsumen idempoten (`EVENT_DIPROSES`), percobaan ulang bertahap, dan DLQ. Kafka butuh broker terpisah. |
| Keycloak + MFA | Spring Security, formulir masuk, peran | Sama-sama RBAC; SSO/MFA tidak relevan untuk demo lokal. |
| PostgreSQL primer, standby, read-replica, dan OpenSearch | Empat basis data H2 mode PostgreSQL di memori | Tanpa instalasi. Pemisahan zona tetap nyata (sumber data terpisah) dan Zona 2 hanya diisi lewat event. |
| Next.js (portal) | Thymeleaf (render di server) | Satu bahasa dan satu proses; lebih ringan untuk dijalankan teman kelompok. Tampilan mengikuti token design system Figma. |
| Skema mengikuti ERD v1 (drawio) | Mengikuti **model relasional final Tugas 4** | ERD v1 sudah diperbarui di Tugas 4 (22 relasi). Tabel tambahan untuk implementasi diberi komentar "tambahan": `OUTBOX_EVENT`, `EVENT_DIPROSES`, `NOTIFIKASI`, `PESAN_KELUAR`, `PENOMORAN`. `LOG_INTEGRASI` ditempatkan di Zona 3 sesuai ADR 002. |
| Event pada laporan P12 | Ditambah `VerifikasiDiminta`, `PemadananDiminta`, `TagihanDiminta`, `BuatBilling` | Memperjelas peran Pengajuan sebagai orkestrator dan Gateway sebagai satu-satunya jalur ke mitra. |
| TTE PAdES di dalam PDF | Hash SHA-256 PDF ditandatangani BSrE tiruan, tanda tangan disimpan di registri SK; PDF memuat QR dan watermark simulasi | PDF/A-1b dan tanda tangan PAdES butuh sertifikat dan TSA sungguhan. Verifikasi keaslian tetap berbasis hash (FR-04). |
| Validasi identitas real-time | Validasi dimulai saat orang ditambahkan, diulang bila perlu saat diajukan, dan berjalan di latar | Sesuai prinsip P12 "pengajuan tetap diterima saat mitra lambat". |
| PT persekutuan modal bisa disahkan otomatis | Selalu ke verifikator (dapat diubah: `sabh.verifikasi.otomatis-pt-persekutuan=true`) | Memperlihatkan alur verifikator. PT Perorangan disahkan otomatis. |
| Figma N4: PNBP nama dan pengesahan dalam satu langkah | PNBP nama dibayar di langkah 2; PNBP pengesahan ditagih setelah validasi identitas | Mengikuti RULE-03 dan urutan event P12 (tagihan setelah identitas lulus). Rincian biaya di halaman menjelaskan hal ini. |
| Login sertifikat elektronik dan OTP (Figma N1, M1) | Ditampilkan nonaktif dengan keterangan | Butuh BSrE dan penyedia OTP sungguhan. |

## 7. Keputusan dan asumsi yang diambil sendiri

Keputusan berikut diambil karena tidak ditetapkan di dokumen kelompok:

- **Tarif PNBP** mengikuti angka di Tugas 4 dan blueprint:
  - persetujuan nama Rp100.000;
  - pengesahan Rp200.000 (modal ≤ Rp25 juta), Rp500.000 (sampai Rp1 miliar), dan Rp1.000.000 (di atas Rp1 miliar);
  - **asumsi**: PT Perorangan Rp50.000 dan pemberitahuan perubahan data Rp250.000.

  Tarif dapat diubah admin.
- **PT Perorangan:** modal dasar paling banyak Rp5 miliar, nilai nominal Rp1.000 per lembar, pendiri berusia minimal 17 tahun, dan satu PT Perorangan per orang per tahun kalender (PP 8/2021).
- **Nama PT persekutuan modal** minimal tiga kata. Pemesanan nama berlaku 60 hari dan kode billing berlaku 7 hari.
- **SLA:** 1 hari kerja = 8 jam kerja (Senin–Jumat 08.00–16.00 WIB), mulai dari waktu yang lebih akhir antara PNBP lunas dan diajukan.
- **Wilayah kerja:** antrean Kanwil menurut provinsi kedudukan perseroan; verifikator Pusat melihat semua.
- **Kegagalan identitas setelah diajukan:** NIK tidak padan membuat berkas dikembalikan (RULE-01); KSWP tidak valid membuat berkas ditolak (RULE-02); keduanya terjadi sebelum tagihan pengesahan terbit.
- **Data wilayah:** hanya 19 kabupaten/kota contoh. **KBLI:** hanya 28 kode lima digit yang relevan untuk demo, dengan uraian bahasa sehari-hari untuk pencarian; tingkat golongan dan subgolongan tidak dimuat.
- **Logo:** timbangan dari Lucide di kotak emas, bukan lambang resmi instansi. Label "Prototipe akademik · data fiktif" ada di setiap portal.
- **NIM Damba Wiratama** ditulis M0503261014, mengikuti dokumen kelompok sebelumnya. Perintah tugas mencantumkan M05032610514 (15 karakter), yang tampaknya salah ketik.

## 8. Cara menjalankan dan menguji (ringkas)

| Tujuan | Windows | Mac |
|---|---|---|
| Menjalankan | `mvnw.cmd spring-boot:run` | `sh mvnw spring-boot:run` |
| Uji otomatis | `mvnw.cmd test` | `sh mvnw test` |
| Port lain | `mvnw.cmd spring-boot:run -Dspring-boot.run.arguments=--server.port=8081` | sama, dengan `sh mvnw` |
| Konsol basis data | Masuk sebagai `admin.pusdatin`, lalu buka <http://localhost:8080/h2-console> (JDBC URL ada di menu *Basis data*) | sama |

Konsol H2 hanya untuk demonstrasi. Matikan dengan `spring.h2.console.enabled=false` bila aplikasi dipasang di server yang dapat diakses orang lain.

Pengaturan penting ada di `src/main/resources/application.properties` (port, latensi simulator, ambang pemutus sirkuit, relay, data contoh). Uji otomatis memakai profil `uji` (`src/test/resources/application-uji.properties`): basis data unik per konteks, relay dijalankan manual, dan latensi simulator nol.

## 9. Saran langkah berikut

1. Pisahkan modul menjadi layanan terpisah mulai dari Gateway Integrasi K/L dan Dokumen & TTE, lalu ganti outbox relay dengan Debezium + Kafka. Kontrak event sudah tetap.
2. Ganti H2 dengan PostgreSQL: skema sudah ditulis dalam dialek PostgreSQL. Tambahkan migrasi Flyway.
3. Ganti formulir masuk dengan Keycloak (OIDC) dan aktifkan MFA untuk notaris dan petugas.
4. Hubungkan adaptor Gateway ke sandbox mitra dan buat contract test.
5. Tambahkan layanan perubahan anggaran dasar dan perubahan data, karena tarif dan struktur datanya sudah ada.
