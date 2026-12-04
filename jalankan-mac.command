#!/bin/sh
# SABH / AHU-Sinergi - menjalankan prototipe di macOS (klik dua kali di Finder, atau jalankan: sh jalankan-mac.command)
cd "$(dirname "$0")" || exit 1
echo "============================================================"
echo " SABH / AHU-Sinergi - prototipe pengesahan badan hukum"
echo "============================================================"
if ! command -v java >/dev/null 2>&1; then
  echo "Java belum terpasang. Pasang Java 21 dulu, lihat README.md bagian Prasyarat."
  exit 1
fi
echo "Saat pertama kali, komponen diunduh dari internet (3 sampai 10 menit)."
echo "Setelah muncul tulisan 'Data contoh siap', buka http://localhost:8080"
echo "Untuk menghentikan aplikasi, tekan Ctrl+C atau tutup jendela Terminal."
sh ./mvnw -q spring-boot:run
