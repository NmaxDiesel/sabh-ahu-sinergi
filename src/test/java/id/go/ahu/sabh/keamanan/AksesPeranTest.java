package id.go.ahu.sabh.keamanan;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import id.go.ahu.sabh.UjiIntegrasi;
import id.go.ahu.sabh.akun.PenggunaMasuk;

@DisplayName("Kontrol akses berbasis peran (RBAC), CSRF, dan halaman publik")
class AksesPeranTest extends UjiIntegrasi {

    private RequestPostProcessor sebagaiAkun(String username) {
        return user(new PenggunaMasuk(akun(username)));
    }

    @Test
    @DisplayName("Halaman publik terbuka tanpa masuk; portal meminta masuk")
    void publik() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
        mvc.perform(get("/").param("q", "sinar")).andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("PT Sinar Lestari Nusantara")));
        mvc.perform(get("/verifikasi")).andExpect(status().isOk());
        mvc.perform(get("/panduan")).andExpect(status().isOk());
        mvc.perform(get("/api/nama/cek").param("nama", "Sinar Lestari Nusantara")).andExpect(jsonPath("$.tersedia").value(false));
        mvc.perform(get("/notaris")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("**/masuk"));
        mvc.perform(get("/admin")).andExpect(status().is3xxRedirection());
    }

    @Test
    @DisplayName("Setiap peran hanya dapat membuka portalnya sendiri")
    void peran() throws Exception {
        mvc.perform(get("/notaris").with(sebagaiAkun("ratna.kusuma"))).andExpect(status().isOk());
        mvc.perform(get("/verifikator").with(sebagaiAkun("ratna.kusuma"))).andExpect(status().isForbidden());
        mvc.perform(get("/admin").with(sebagaiAkun("ratna.kusuma"))).andExpect(status().isForbidden());
        mvc.perform(get("/verifikator").with(sebagaiAkun("joko.susilo"))).andExpect(status().isOk());
        mvc.perform(get("/notaris").with(sebagaiAkun("joko.susilo"))).andExpect(status().isForbidden());
        mvc.perform(get("/umk").with(sebagaiAkun("sari.wulandari"))).andExpect(status().isOk());
        mvc.perform(get("/notaris").with(sebagaiAkun("sari.wulandari"))).andExpect(status().isForbidden());
        mvc.perform(get("/aph").with(sebagaiAkun("rudi.hartono"))).andExpect(status().isOk());
        mvc.perform(get("/admin").with(sebagaiAkun("rudi.hartono"))).andExpect(status().isForbidden());
        mvc.perform(get("/admin").with(sebagaiAkun("admin.pusdatin"))).andExpect(status().isOk());
        mvc.perform(get("/admin/audit").with(sebagaiAkun("admin.pusdatin"))).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Notaris tidak dapat membuka permohonan milik notaris lain")
    void kepemilikan() throws Exception {
        String nomor = kueri.milik(akun("ratna.kusuma").getIdPengguna()).get(0).getNomorPermohonan();
        mvc.perform(get("/notaris/permohonan/" + nomor).with(sebagaiAkun("teguh.wibowo"))).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Formulir tanpa token CSRF ditolak")
    void csrfWajib() throws Exception {
        mvc.perform(post("/notaris/pendirian/baru").param("nama", "Uji Tanpa Token Csrf").with(sebagaiAkun("ratna.kusuma")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Masuk: berhasil diarahkan ke portal peran; sandi salah dan akun nonaktif ditolak")
    void masuk() throws Exception {
        mvc.perform(post("/masuk").param("nama", "ratna.kusuma").param("sandi", sandiDemo()).with(csrf()))
                .andExpect(redirectedUrl("/notaris"));
        mvc.perform(post("/masuk").param("nama", "joko.susilo").param("sandi", sandiDemo()).with(csrf()))
                .andExpect(redirectedUrl("/verifikator"));
        mvc.perform(post("/masuk").param("nama", "ratna.kusuma").param("sandi", "salah").with(csrf()))
                .andExpect(redirectedUrl("/masuk?gagal"));
        mvc.perform(post("/masuk").param("nama", "dimas.pratama").param("sandi", sandiDemo()).with(csrf()))
                .andExpect(redirectedUrl("/masuk?nonaktif"));
    }
}
