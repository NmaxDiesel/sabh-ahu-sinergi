package id.go.ahu.sabh.pnbp;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TagihanPnbpRepository extends JpaRepository<TagihanPnbp, String> {

    List<TagihanPnbp> findByNomorPermohonanOrderByTanggalTerbitDesc(String nomorPermohonan);

    List<TagihanPnbp> findByNomorPemesananOrderByTanggalTerbitDesc(String nomorPemesanan);

    List<TagihanPnbp> findByStatusBayarAndTanggalKedaluwarsaBefore(String status, Instant batas);

    @Query("select t from TagihanPnbp t where t.nomorPermohonan in :nomor or t.nomorPemesanan in :pemesanan "
            + "order by t.tanggalTerbit desc")
    List<TagihanPnbp> milikObjek(@Param("nomor") Collection<String> nomorPermohonan,
            @Param("pemesanan") Collection<String> nomorPemesanan);

    @Query("select t from TagihanPnbp t where t.statusBayar = 'LUNAS' and t.tanggalBayar >= :dari and t.tanggalBayar < :sampai")
    List<TagihanPnbp> lunasAntara(@Param("dari") Instant dari, @Param("sampai") Instant sampai);
}
