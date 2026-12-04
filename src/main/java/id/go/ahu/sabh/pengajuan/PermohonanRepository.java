package id.go.ahu.sabh.pengajuan;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PermohonanRepository extends JpaRepository<Permohonan, String> {

    List<Permohonan> findByIdPenggunaOrderByDiperbaruiPadaDesc(Long idPengguna);

    List<Permohonan> findByIdPenggunaAndStatusPermohonanInOrderByDiperbaruiPadaDesc(Long idPengguna,
            Collection<StatusPermohonan> status);

    List<Permohonan> findByStatusPermohonan(StatusPermohonan status);

    Optional<Permohonan> findByNomorPemesanan(String nomorPemesanan);

    Optional<Permohonan> findFirstByIdPerseroanOrderByDibuatPadaDesc(String idPerseroan);

    long countByIdPenggunaAndStatusPermohonan(Long idPengguna, StatusPermohonan status);

    @Query("select count(p) from Permohonan p where p.idPengguna = :id and p.statusPermohonan = :status "
            + "and p.tanggalSelesai >= :sejak")
    long hitungSelesaiSejak(@Param("id") Long idPengguna, @Param("status") StatusPermohonan status,
            @Param("sejak") Instant sejak);

    @Query("select p from Permohonan p, Perseroan s where p.idPerseroan = s.idPerseroan "
            + "and s.jenisPerseroan = id.go.ahu.sabh.pengajuan.JenisPerseroan.PERORANGAN "
            + "and p.statusPermohonan not in (id.go.ahu.sabh.pengajuan.StatusPermohonan.DIBATALKAN, "
            + "id.go.ahu.sabh.pengajuan.StatusPermohonan.DITOLAK) "
            + "and exists (select 1 from KepemilikanSaham k where k.idPerseroan = s.idPerseroan and k.nik = :nik) "
            + "and p.dibuatPada >= :sejak")
    List<Permohonan> ptPeroranganOlehNikSejak(@Param("nik") String nik, @Param("sejak") Instant sejak);
}
