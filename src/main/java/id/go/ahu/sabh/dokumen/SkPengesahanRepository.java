package id.go.ahu.sabh.dokumen;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SkPengesahanRepository extends JpaRepository<SkPengesahan, String> {

    Optional<SkPengesahan> findByNomorPermohonan(String nomorPermohonan);
}
