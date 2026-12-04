package id.go.ahu.sabh.notifikasi;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotifikasiRepository extends JpaRepository<Notifikasi, Long> {

    List<Notifikasi> findTop50ByIdPenggunaOrderByDibuatPadaDesc(Long idPengguna);

    boolean existsByIdPenggunaAndJudulAndTautanAndDibuatPadaAfter(Long idPengguna, String judul, String tautan, java.time.Instant sejak);

    long countByIdPenggunaAndDibacaFalse(Long idPengguna);

    @Modifying
    @Query("update Notifikasi n set n.dibaca = true where n.idPengguna = :id and n.dibaca = false")
    int tandaiSemuaDibaca(@Param("id") Long idPengguna);
}
