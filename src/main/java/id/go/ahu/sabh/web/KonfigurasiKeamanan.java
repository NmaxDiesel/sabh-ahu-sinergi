package id.go.ahu.sabh.web;

import java.util.UUID;

import org.springframework.boot.autoconfigure.security.servlet.PathRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

/**
 * Keamanan akses berbasis peran (FR-01, RBAC). Di arsitektur target peran dan MFA dikelola Keycloak dan
 * token diperiksa Kong; di prototipe, Spring Security menangani masuk, sesi, CSRF, dan header keamanan.
 */
@Configuration
public class KonfigurasiKeamanan {

    private static final String CSP = "default-src 'self'; img-src 'self' data:; style-src 'self'; script-src 'self'; "
            + "frame-ancestors 'self'; form-action 'self'; base-uri 'self'";

    /** Konsol H2 khusus admin (untuk memperlihatkan isi tabel saat demonstrasi). */
    @Bean
    @Order(1)
    public SecurityFilterChain rantaiKonsolH2(HttpSecurity http) throws Exception {
        http.securityMatcher(PathRequest.toH2Console())
                .authorizeHttpRequests(a -> a.anyRequest().hasRole("ADMIN"))
                .csrf(AbstractHttpConfigurer::disable)
                .headers(h -> h.frameOptions(f -> f.sameOrigin()))
                .formLogin(f -> f.loginPage("/masuk"));
        return http.build();
    }

    /** API callback mitra: tanpa sesi dan CSRF; dilindungi kunci mitra di pengendalinya. */
    @Bean
    @Order(2)
    public SecurityFilterChain rantaiApiMitra(HttpSecurity http) throws Exception {
        http.securityMatcher("/api/integrasi/**")
                .authorizeHttpRequests(a -> a.anyRequest().permitAll())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        return http.build();
    }

    @Bean
    @Order(3)
    public SecurityFilterChain rantaiUtama(HttpSecurity http, PenanganMasukBerhasil masukBerhasil,
            UserDetailsService penggunaMasuk) throws Exception {
        http.authorizeHttpRequests(a -> a
                        .requestMatchers("/", "/cari", "/profil/**", "/verifikasi/**", "/panduan", "/masuk", "/daftar",
                                "/simulasi/bank/**", "/qr/**", "/api/nama/cek", "/css/**", "/js/**", "/fonts/**", "/img/**",
                                "/favicon.ico", "/error", "/akses-ditolak").permitAll()
                        .requestMatchers("/notaris/**").hasRole("NOTARIS")
                        .requestMatchers("/umk/**").hasRole("PEMOHON_UMK")
                        .requestMatchers("/verifikator/**").hasRole("VERIFIKATOR")
                        .requestMatchers("/aph/**").hasRole("APH")
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .formLogin(f -> f.loginPage("/masuk").loginProcessingUrl("/masuk").usernameParameter("nama")
                        .passwordParameter("sandi").successHandler(masukBerhasil)
                        .failureHandler((req, res, galat) -> res.sendRedirect(req.getContextPath()
                                + (galat instanceof DisabledException ? "/masuk?nonaktif" : "/masuk?gagal")))
                        .permitAll())
                .rememberMe(r -> r.key(UUID.randomUUID().toString()).rememberMeParameter("ingat")
                        .tokenValiditySeconds(7 * 24 * 3600).userDetailsService(penggunaMasuk))
                .logout(l -> l.logoutUrl("/keluar").logoutSuccessUrl("/masuk?keluar"))
                .exceptionHandling(e -> e.accessDeniedPage("/akses-ditolak"))
                .headers(h -> h.contentSecurityPolicy(c -> c.policyDirectives(CSP))
                        .frameOptions(f -> f.sameOrigin())
                        .referrerPolicy(r -> r.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.SAME_ORIGIN)));
        return http.build();
    }
}
