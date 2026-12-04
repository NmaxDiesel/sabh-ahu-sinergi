# Daftar tangkapan layar

Diambil otomatis oleh skrip uji skenario (`docs/test/skrip/skenario_e2e.py`) dari aplikasi yang sedang berjalan dengan data contoh. Layar desktop berukuran 1440 × 900 piksel; layar ponsel 390 × 844 (kepadatan 2×). Kode layar mengikuti berkas desain UI/UX kelompok.

| Berkas | Layar | Isi |
|---|---|---|
| `P1-pencarian-publik.png` | P1 | Pencarian publik "sinergi": PT aktif dan nama yang sedang dipesan |
| `P2-profil-publik.png` | – | Profil PT dengan NIK disamarkan dan QR keaslian SK |
| `P3-verifikasi-sk.png` | – | Verifikasi SK lewat nomor: terdaftar, TTE valid |
| `P4-verifikasi-berkas-asli.png` | – | Unggah berkas SK asli: hash cocok |
| `P5-verifikasi-berkas-diubah.png` | – | Unggah berkas SK yang diubah satu bit: tidak cocok |
| `N1-masuk.png` | N1 | Halaman masuk dengan pesan sandi salah dan daftar akun demo |
| `N2-dasbor-notaris.png` | N2 | Dasbor notaris: ringkasan, permohonan terbaru, pengingat |
| `N3-pemesanan-nama.png` | N3 | Pemesanan nama dengan pemeriksaan langsung dan nama mirip |
| `N4-pembayaran-pnbp.png` | N4 | Kode billing SIMPONI PNBP nama dan cara bayar |
| `N5-data-perseroan.png` | N5 | Data perseroan, pengurus (status Dukcapil dan KSWP), pemegang saham |
| `N5-validasi-diantrekan.png` | N5 | Saat Dukcapil terganggu: status pengurus "Diantrekan", pengisian tetap berjalan |
| `N6-pemilik-manfaat.png` | N6 | Pemilik manfaat dengan saran sistem |
| `N7-tinjau-dan-tte.png` | N7 | Tinjau, pemeriksaan aturan bisnis, dan TTE (setelah passphrase salah ditolak) |
| `N8-status-menunggu-bayar.png` | N8 | Status setelah validasi: kode billing pengesahan |
| `N8-status-sk-terbit.png` | N8 | Status selesai: riwayat proses, SK ber-QR, NIB |
| `N9-permohonan-saya.png` | – | Daftar permohonan notaris dengan saringan status |
| `N2-dasbor-notaris-akhir.png` | N2 | Dasbor notaris di akhir skenario |
| `V1-antrean-verifikasi.png` | V1 | Antrean Kanwil DKI Jakarta dengan sisa SLA |
| `V2-detail-verifikasi.png` | V2 | Detail berkas: pemeriksaan otomatis, substansi, pratinjau akta, riwayat |
| `V3-kinerja-sla.png` | – | Kinerja SLA verifikator per bulan |
| `V4-riwayat-keputusan.png` | – | Riwayat keputusan verifikator |
| `M0-daftar-nik-tidak-ditemukan.png` | – | Pendaftaran akun UMK: NIK tidak ditemukan Dukcapil |
| `M1-beranda-umk.png` | M1 | Beranda pelaku UMK (ponsel) |
| `M2-kegiatan-usaha.png` | M2 | Pilih kegiatan usaha (KBLI) dengan kata sehari-hari |
| `M3-modal-dan-alamat.png` | M3 | Nama, modal, dan alamat usaha |
| `M4-ringkasan-dan-bayar.png` | M4 | Ringkasan dan kode billing Rp50.000 |
| `M5-selesai.png` | M5 | PT Perorangan resmi terdaftar: sertifikat dan NIB |
| `A1-admin-dasbor.png` | – | Dasbor admin: event, audit, integrasi, status mitra |
| `A2-jejak-audit.png` | – | Jejak audit dan hasil cek integritas rantai hash |
| `A3-simulator-mitra.png` | – | Simulator mitra dengan Dukcapil dalam mode gangguan |
| `A4-log-integrasi.png` | – | Log integrasi Zona 3 dan status pemutus sirkuit |
| `A5-pemantauan-event.png` | – | Pemantauan event outbox |
| `APH-data-pemilik-manfaat.png` | – | Data pemilik manfaat untuk APH setelah dasar permintaan diisi |
| `G1-akses-ditolak.png` | – | Notaris membuka halaman admin: akses ditolak |
