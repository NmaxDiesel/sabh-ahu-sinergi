package id.go.ahu.sabh.bersama.konfigurasi;

import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

import id.go.ahu.sabh.bersama.util.JamSistem;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Bean umum: jam sistem (WIB) dan penyandi kata sandi. */
@Configuration(proxyBeanMethods = false)
public class KonfigurasiUmum {

    @Bean
    public JamSistem jam(@Value("${sabh.zona-waktu:Asia/Jakarta}") String zona) {
        return new JamSistem(ZoneId.of(zona));
    }

    @Bean
    public PasswordEncoder penyandiKataSandi() {
        return new BCryptPasswordEncoder();
    }
}
