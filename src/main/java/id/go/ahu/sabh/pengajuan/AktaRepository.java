package id.go.ahu.sabh.pengajuan;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AktaRepository extends JpaRepository<Akta, Akta.Kunci> {

    Optional<Akta> findByNomorPermohonan(String nomorPermohonan);

    @Query("select count(a) from Akta a where a.nomorSkNotaris = :sk")
    long hitungMilikNotaris(@Param("sk") String nomorSkNotaris);
}
