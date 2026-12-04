# Akun demo dan data uji

Semua data di bawah ini **fiktif**. Data dibuat otomatis setiap kali aplikasi dijalankan oleh `src/main/java/id/go/ahu/sabh/contoh/DataContoh.java`, lewat alur aplikasi yang sebenarnya: pengajuan, pembayaran, verifikasi, SK, dan NIB. Waktu riwayat dimundurkan relatif terhadap saat aplikasi dijalankan, sehingga sisa SLA di antrean selalu masuk akal.

## Akun

Kata sandi semua akun: **`sabh2026`**. Passphrase TTE notaris: **`tte2026`**.

| Nama pengguna | Nama | Peran | Unit atau kedudukan | Catatan |
|---|---|---|---|---|
| `ratna.kusuma` | Ratna Dewi Kusuma, S.H., M.Kn. | Notaris | Kota Jakarta Selatan | Berkas dalam semua status |
| `teguh.wibowo` | Teguh Wibowo, S.H., M.Kn. | Notaris | Kota Surabaya | Berkas di antrean Kanwil Jawa Timur |
| `lina.marlina` | Lina Marlina, S.H., M.Kn. | Notaris | Kota Bandung | Berkas di antrean Pusat |
| `bambang.haryono` | Bambang Haryono, S.H. | Notaris | Kota Jakarta Pusat | Salah satu berkasnya melewati SLA |
| `fitri.handayani` | Fitri Handayani, S.H., M.Kn. | Notaris | Kota Yogyakarta | Sertifikat TTE kedaluwarsa (uji BR-18) |
| `dimas.pratama` | Dimas Pratama, S.H., M.Kn. | Notaris | Kota Bekasi | Akun **nonaktif**, tidak bisa masuk |
| `sari.wulandari` | Sari Wulandari | Pelaku UMK | – | Belum punya PT |
| `bagus.wicaksono` | Bagus Wicaksono | Pelaku UMK | – | Punya PT Kopi Lereng Merapi (PT Perorangan) |
| `joko.susilo` | Joko Susilo | Verifikator | Kanwil DKI Jakarta | Satu berkas sedang ia periksa |
| `ika.purnamasari` | Ika Purnamasari | Verifikator | Direktorat Badan Usaha (Pusat) | Melihat semua wilayah |
| `wulan.sari` | Wulan Sari | Verifikator | Kanwil Jawa Timur | – |
| `rudi.hartono` | Rudi Hartono | APH | Direktorat Tindak Pidana Ekonomi Khusus (simulasi) | – |
| `admin.pusdatin` | Admin Pusdatin | Admin | Pusdatin | – |

## Isi data contoh

- **10 PT aktif** dengan SK, NIB, dan profil publik, antara lain PT Sinar Lestari Nusantara, PT Samudra Biru Logistik, PT Arunika Digital Solusi, PT Kopi Lereng Merapi (PT Perorangan), PT Bumi Hijau Agrotama, PT Batik Kawung Mandiri, PT Sinergi Nusa Teknik, PT Nusantara Teknologi Prima, PT Kirana Medika Utama, dan PT Bayu Energi Terbarukan.
- **8 berkas di antrean verifikasi** dengan sisa SLA beragam (dari "lewat" sampai hampir 8 jam) di DKI Jakarta, Jawa Timur, dan Jawa Barat.
- **Berkas notaris Ratna dalam berbagai status:**
  - draf (PT Sinergi Data Nusantara);
  - menunggu pembayaran (PT Griya Asri Properti);
  - dikembalikan dengan catatan (PT Mandala Kuliner Nusantara);
  - ditolak (PT Garuda Investama Sejahtera);
  - beberapa yang sudah disahkan.
- **Draf milik Fitri** yang lengkap tetapi tidak bisa diajukan karena sertifikat TTE kedaluwarsa.

## NIK untuk mencoba

| NIK | Nama | Perilaku di simulator |
|---|---|---|
| `3171070111800009` | Galih Prasetyo | Terdaftar di Dukcapil, KSWP valid |
| `3171095811890012` | Yuliana Sari | Terdaftar, KSWP valid (perempuan, tanggal lahir 18 + 40) |
| `3171051203850001` | Andi Pratama | Terdaftar; bila diisi dengan nama lain, ditolak karena **nama tidak sesuai** |
| `3171111006848888` | Johan Prakoso | Terdaftar di Dukcapil, tetapi **KSWP tidak valid** (RULE-02) |
| NIK apa pun berakhiran `9999` | – | **Tidak ditemukan** di Dukcapil (RULE-01) |
| NIK lain berformat benar, misalnya `3174091203900031` | nama bebas | Dianggap terdaftar atas nama yang pertama kali diisi |

Format NIK: 16 digit, diawali kode provinsi yang dikenal, enam digit tanggal lahir yang sah (perempuan: tanggal + 40), dan nomor urut bukan `0000`.

## Berkas contoh

- `contoh-akta-pendirian.pdf`: contoh salinan akta bertanda "contoh fiktif" untuk mencoba fitur **Unggah salinan akta**. Fitur **Buat akta contoh** di aplikasi juga bisa dipakai.

## Pembayaran

Kode billing dibayar di halaman **Simulasi bank** (<http://localhost:8080/simulasi/bank>). Halaman ini juga menampilkan daftar tagihan yang belum dibayar, sehingga kode tidak perlu diketik ulang.
