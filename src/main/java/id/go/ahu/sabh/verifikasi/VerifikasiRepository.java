package id.go.ahu.sabh.verifikasi;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VerifikasiRepository extends JpaRepository<Verifikasi, Long> {

    List<Verifikasi> findByNomorPermohonanOrderByWaktuMulaiAsc(String nomorPermohonan);

    Optional<Verifikasi> findFirstByNomorPermohonanOrderByWaktuMulaiDesc(String nomorPermohonan);

    List<Verifikasi> findTop100ByIdPenggunaAndHasilNotOrderByWaktuSelesaiDesc(Long idPengguna, String hasil);

    @Query("select v from Verifikasi v where v.hasil <> 'DALAM_PEMERIKSAAN' and v.waktuSelesai >= :dari "
            + "and v.waktuSelesai < :sampai order by v.waktuSelesai")
    List<Verifikasi> selesaiAntara(@Param("dari") Instant dari, @Param("sampai") Instant sampai);

    long countByHasilAndWaktuSelesaiGreaterThanEqual(String hasil, Instant sejak);
}
