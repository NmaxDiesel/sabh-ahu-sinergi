package id.go.ahu.sabh.audit;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JejakAuditRepository extends JpaRepository<JejakAudit, Long> {

    Optional<JejakAudit> findTopByOrderByIdJejakDesc();

    List<JejakAudit> findByNomorPermohonanOrderByIdJejakAsc(String nomorPermohonan);

    @Query("select j from JejakAudit j where (:modul is null or j.modul = :modul) "
            + "and (:nomor is null or j.nomorPermohonan = :nomor) "
            + "and (:idPengguna is null or j.idPengguna = :idPengguna) order by j.idJejak desc")
    Page<JejakAudit> cari(@Param("modul") String modul, @Param("nomor") String nomor,
            @Param("idPengguna") Long idPengguna, Pageable halaman);

    @Query("select distinct j.modul from JejakAudit j order by j.modul")
    List<String> daftarModul();
}
