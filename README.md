# SABH / AHU-Sinergi

Prototipe **Sistem Administrasi Badan Hukum** untuk layanan pendirian perseroan terbatas (PT). Aplikasi web ini bisa dijalankan di laptop dan diklik seperti aplikasi sungguhan: notaris mengajukan pendirian PT, sistem memeriksa NIK dan NPWP, PNBP dibayar, verifikator memeriksa berkas, lalu SK ber-QR dan NIB terbit dan tampil di pencarian publik.

Proyek kelompok mata kuliah Rekayasa Perangkat Lunak Lanjut (RPLL), Program S2 Ilmu Komputer.

| Nama | NIM |
|---|---|
| Luthfi Rakan Nabila | M0503261057 |
| Irvan Septiadi | M0503261041 |
| Damba Wiratama | M0503261014 |

> **Penting.** Ini prototipe akademik. Semua nama, NIK, nomor SK, kode billing, dan NIB adalah **data fiktif**. Layanan instansi lain (Dukcapil, DJP, SIMPONI/MPN G3, BSrE, OSS) **disimulasikan** di dalam aplikasi dan diberi label "Simulasi". Tidak ada data yang dikirim ke instansi sebenarnya.

---

## Isi folder

| Folder atau berkas | Isi |
|---|---|
| `src/main/java` | Kode aplikasi (Java 21, Spring Boot), dibagi per modul sesuai arsitektur |
| `src/main/resources` | Tampilan (Thymeleaf), gaya (CSS), skema dan data awal basis data |
| `src/test/java` | Pengujian otomatis (37 uji) |
| `data-contoh/` | Daftar akun demo, data uji, dan contoh akta PDF |
| `docs/HANDOFF.md` | Catatan serah terima teknis: fitur, pemetaan kebutuhan, perbedaan dari rancangan |
| `docs/test/` | Kasus uji, hasil uji, dan log cacat |
| `docs/screenshots/` | Tangkapan layar setiap halaman |
| `jalankan-windows.bat`, `jalankan-mac.command` | Pintasan untuk menjalankan aplikasi |
| `mvnw`, `mvnw.cmd`, `.mvn/` | Maven Wrapper: mengunduh Maven otomatis, tidak perlu dipasang manual |

## Prasyarat

Yang perlu dipasang hanya **Java 21 (JDK)**. Tidak perlu Docker, basis data, atau Maven.

**Windows**
1. Buka <https://adoptium.net/temurin/releases/?version=21>, pilih *Windows*, *x64*, *JDK*, lalu unduh berkas `.msi`.
2. Jalankan pemasangnya. Pada layar pilihan fitur, aktifkan **Set JAVA_HOME variable** dan **Add to PATH**.
3. Buka *Command Prompt* baru, ketik `java -version`. Harus muncul `21.x.x`.

**Mac (termasuk MacBook Air M1)**
1. Buka alamat yang sama, pilih *macOS*, arsitektur **aarch64** untuk chip Apple M1/M2/M3 (atau *x64* untuk Mac Intel), *JDK*, lalu unduh berkas `.pkg`.
2. Jalankan pemasangnya.
3. Buka *Terminal*, ketik `java -version`. Harus muncul `21.x.x`.

Kebutuhan lain:
- **Internet** saat pertama kali dijalankan, untuk mengunduh Maven dan pustaka (sekitar 150 MB). Setelah itu aplikasi bisa dijalankan tanpa internet.
- RAM 8 GB sudah cukup. Aplikasi memakai sekitar 400 sampai 600 MB.

## Cara menjalankan

Ekstrak ZIP terlebih dahulu. Jangan menjalankan dari dalam ZIP.

**Windows**
- Klik dua kali `jalankan-windows.bat`, atau
- buka *Command Prompt* di folder proyek, lalu ketik:
  ```
  mvnw.cmd spring-boot:run
  ```

**Mac**
- Buka *Terminal*, ketik `cd ` (dengan spasi), seret folder proyek ke jendela Terminal, tekan Enter, lalu ketik:
  ```
  sh mvnw spring-boot:run
  ```
- Bisa juga `sh jalankan-mac.command`. Jika berkas diklik dua kali lalu ditolak macOS, klik kanan dan pilih **Open**.

Tunggu sampai muncul tulisan **"Data contoh siap"** (pertama kali 3 sampai 10 menit karena mengunduh, berikutnya sekitar 20 detik). Lalu buka peramban ke **<http://localhost:8080>**.

Untuk **menghentikan**, tekan `Ctrl + C` di jendela tersebut atau tutup jendelanya. Semua data tersimpan di memori, jadi setiap kali aplikasi dijalankan ulang, data kembali ke data contoh awal.

**Menjalankan pengujian otomatis:** `mvnw.cmd test` (Windows) atau `sh mvnw test` (Mac). Hasil yang benar diakhiri `Tests run: 37, Failures: 0, Errors: 0` dan `BUILD SUCCESS`.

## Akun demo

Kata sandi semua akun: **`sabh2026`**. Passphrase tanda tangan elektronik notaris: **`tte2026`**.

| Peran | Nama pengguna | Keterangan |
|---|---|---|
| Notaris | `ratna.kusuma` | Jakarta Selatan. Punya draf, berkas menunggu bayar, dikembalikan, ditolak, dan SK terbit |
| Notaris | `teguh.wibowo` | Surabaya |
| Notaris | `fitri.handayani` | Sertifikat TTE kedaluwarsa, sehingga tidak dapat mengajukan (BR-18) |
| Pelaku usaha (UMK) | `sari.wulandari` | Belum punya PT. Coba daftarkan PT Perorangan dari tampilan ponsel |
| Pelaku usaha (UMK) | `bagus.wicaksono` | Sudah punya PT Perorangan tahun ini |
| Verifikator | `joko.susilo` | Kanwil DKI Jakarta, hanya melihat berkas DKI |
| Verifikator | `ika.purnamasari` | Pusat, melihat semua wilayah |
| Verifikator | `wulan.sari` | Kanwil Jawa Timur |
| Aparat penegak hukum | `rudi.hartono` | Melihat data pemilik manfaat dengan dasar permintaan |
| Admin | `admin.pusdatin` | Pengguna, audit, event, integrasi, simulator, tarif, laporan |

## Alur demo (sekitar 10 menit)

1. **Publik.** Buka <http://localhost:8080>, cari "sinergi", buka profil PT, lalu klik *Periksa keaslian SK*. NIK pengurus tampil tersamar.
2. **Notaris.** Masuk sebagai `ratna.kusuma`, lalu klik *Pendirian PT baru*. Ketik nama, misalnya "Sinar Lestari Nusantara" (ditolak karena mirip PT aktif), lalu nama lain yang tersedia. Klik *Pesan nama dan buat billing*.
3. **Bayar PNBP nama.** Klik *Buka simulasi bank*, lalu *Bayar sekarang*. Kembali ke tab sebelumnya; status berubah sendiri menjadi lunas.
4. **Isi data.** Isi kedudukan dan modal (coba modal disetor 10% untuk melihat pesan BR-13). Tambahkan dua pengurus, misalnya NIK `3171070111800009` Galih Prasetyo (Direktur Utama) dan `3171095811890012` Yuliana Sari (Komisaris Utama). Tambahkan keduanya sebagai pemegang saham, misalnya 150 dan 100 lembar untuk modal disetor Rp250 juta dengan nominal Rp1 juta per lembar. Pilih KBLI lewat pencarian kata, lalu klik *Buat akta contoh*.
5. **Pemilik manfaat, lalu tinjau dan TTE.** Centang kriteria, lanjut ke tinjauan, masukkan passphrase `tte2026`, lalu ajukan. Tunggu beberapa detik sampai kode billing pengesahan terbit, lalu bayar di simulasi bank.
6. **Verifikator.** Di jendela samaran (incognito) atau peramban lain, masuk sebagai `joko.susilo`. Buka berkas, centang empat butir substansi, lalu klik *Setujui dan terbitkan SK*.
7. **Hasil.** Kembali ke akun notaris: SK PDF/A ber-QR dan NIB sudah terbit. Unduh SK lalu cocokkan di halaman *Verifikasi dokumen* publik.
8. **UMK.** Masuk sebagai `sari.wulandari` (paling nyaman dengan lebar jendela seperti ponsel). Daftarkan PT Perorangan; setelah membayar Rp50.000, PT langsung disahkan sistem.
9. **Uji ketahanan.** Masuk sebagai `admin.pusdatin`, buka *Simulator mitra*, lalu ubah Dukcapil menjadi *Gangguan*. Tambahkan pengurus baru di draf notaris: statusnya "Diantrekan" dan pengisian tetap bisa dilanjutkan. Kembalikan Dukcapil ke *Normal*; dalam kurang dari satu menit status menjadi "Padan".

Data uji simulasi: NIK berakhiran **9999** tidak ditemukan di Dukcapil, dan NIK berakhiran **8888** berstatus KSWP tidak valid di DJP. NIK berformat benar lainnya dianggap terdaftar atas nama yang diisi. Rincian ada di `data-contoh/AKUN_DAN_DATA_UJI.md`.

## Pemecahan masalah

| Gejala | Penyebab dan solusi |
|---|---|
| `'java' is not recognized` atau `command not found: java` | Java belum terpasang atau terminal dibuka sebelum pemasangan. Pasang Java 21, lalu buka terminal baru. |
| `release version 21 not supported` atau `invalid target release: 21` | Yang terpasang Java versi lama. Pasang Java 21 dan pastikan `java -version` menampilkan 21. |
| `Port 8080 was already in use` | Ada aplikasi lain di port 8080. Jalankan di port lain: `mvnw.cmd spring-boot:run -Dspring-boot.run.arguments=--server.port=8081`, lalu buka <http://localhost:8081>. |
| Pertama kali lama sekali | Wajar, Maven dan pustaka sedang diunduh. Jaringan kampus yang memblokir unduhan bisa diganti hotspot ponsel. |
| Mac: `permission denied: ./mvnw` | Jalankan dengan `sh mvnw spring-boot:run` (izin berkas hilang saat diunggah atau diekstrak). |
| Windows menampilkan peringatan firewall | Pilih *Allow* untuk jaringan pribadi, atau *Cancel*; akses dari laptop yang sama tetap berjalan. |
| Status tidak berubah setelah membayar | Tunggu 2 sampai 5 detik; halaman memuat ulang sendiri. Bisa juga tekan F5. |
| Data hasil percobaan hilang | Memang dirancang begitu: basis data di memori dan dimuat ulang dari data contoh setiap aplikasi dijalankan. |
| SK yang diunduh kemarin dinyatakan "tidak cocok" | SK baru dibuat ulang setiap aplikasi dijalankan. Unduh SK dari sesi yang sedang berjalan. |
| Antivirus memblokir `jalankan-windows.bat` | Jalankan perintah `mvnw.cmd spring-boot:run` secara manual di Command Prompt. |

## Dokumentasi lain

- [docs/HANDOFF.md](docs/HANDOFF.md): teknologi, fitur yang jadi, disimulasikan, dan tidak dibangun; pemetaan kebutuhan dan arsitektur; perbedaan dari rancangan.
- [docs/test/](docs/test/): kasus uji, hasil uji otomatis dan skenario, serta log cacat.
- [LISENSI-PIHAK-KETIGA.md](LISENSI-PIHAK-KETIGA.md): lisensi huruf, ikon, dan pustaka yang dipakai.
