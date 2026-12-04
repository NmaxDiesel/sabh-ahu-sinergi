@echo off
title SABH / AHU-Sinergi
echo ============================================================
echo  SABH / AHU-Sinergi - prototipe pengesahan badan hukum
echo ============================================================
echo.
where java >nul 2>nul
if errorlevel 1 (
  echo Java belum terpasang. Pasang Java 21 dulu, lihat README.md bagian Prasyarat.
  pause
  exit /b 1
)
echo Menyiapkan dan menjalankan aplikasi. Saat pertama kali, proses ini
echo mengunduh komponen dari internet dan bisa memakan waktu 3 sampai 10 menit.
echo.
echo Setelah muncul tulisan "Data contoh siap", buka peramban ke:
echo     http://localhost:8080
echo.
echo Untuk menghentikan aplikasi, tutup jendela ini atau tekan Ctrl+C.
echo.
call mvnw.cmd -q spring-boot:run
pause
