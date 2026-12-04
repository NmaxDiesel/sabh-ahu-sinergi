package id.go.ahu.sabh.notifikasi;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PesanKeluarRepository extends JpaRepository<PesanKeluar, Long> {

    Page<PesanKeluar> findAllByOrderByIdPesanDesc(Pageable halaman);
}
