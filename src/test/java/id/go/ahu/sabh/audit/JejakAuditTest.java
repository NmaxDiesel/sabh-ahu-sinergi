package id.go.ahu.sabh.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import id.go.ahu.sabh.UjiIntegrasi;

@DisplayName("Jejak audit append-only dengan rantai hash")
class JejakAuditTest extends UjiIntegrasi {

    @Autowired LayananAudit audit;
    @Autowired JdbcTemplate jdbc;

    @Test
    @DisplayName("Baris audit tidak dapat diubah atau dihapus lewat SQL; perubahan paksa terdeteksi rantai hash")
    void tidakDapatDiubah() {
        assertThat(audit.periksaIntegritas().utuh()).isTrue();
        Long id = jdbc.queryForObject("select min(id_jejak) + 3 from jejak_audit", Long.class);
        assertThatThrownBy(() -> jdbc.update("update jejak_audit set tindakan = 'diubah' where id_jejak = ?", id))
                .hasMessageContaining("hanya boleh ditambah");
        assertThatThrownBy(() -> jdbc.update("delete from jejak_audit where id_jejak = ?", id)).hasMessageContaining("hanya boleh ditambah");

        // Simulasi penyusup yang mematikan pemicu: perubahan tetap ketahuan karena hash rantai tidak cocok
        String asli = jdbc.queryForObject("select tindakan from jejak_audit where id_jejak = ?", String.class, id);
        jdbc.execute("drop trigger trg_jejak_audit_tanpa_ubah");
        try {
            jdbc.update("update jejak_audit set tindakan = 'diubah diam-diam' where id_jejak = ?", id);
            LayananAudit.HasilPemeriksaan rusak = audit.periksaIntegritas();
            assertThat(rusak.utuh()).isFalse();
            assertThat(rusak.idBarisRusak()).isEqualTo(id);
            jdbc.update("update jejak_audit set tindakan = ? where id_jejak = ?", asli, id);
        } finally {
            jdbc.execute("create trigger trg_jejak_audit_tanpa_ubah before update, delete on jejak_audit for each row call "
                    + "'id.go.ahu.sabh.audit.PemicuTolakUbah'");
        }
        assertThat(audit.periksaIntegritas().utuh()).isTrue();
    }
}
