package id.go.ahu.sabh;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Titik masuk aplikasi prototipe SABH / AHU-Sinergi.
 *
 * <p>Sepuluh layanan domain pada rancangan arsitektur (Laporan P12) dijalankan sebagai modul
 * di dalam satu aplikasi agar ringan di laptop. Batas modul tetap dijaga: antarmodul berkomunikasi
 * lewat event (pola transactional outbox) dan setiap modul hanya menulis tabel miliknya.</p>
 */
@SpringBootApplication
@EnableScheduling
public class SabhApplication {

    public static void main(String[] args) {
        SpringApplication.run(SabhApplication.class, args);
    }
}
