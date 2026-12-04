package id.go.ahu.sabh.nama;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PemesananNamaRepository extends JpaRepository<PemesananNama, String> {

    List<PemesananNama> findByStatusPemesanan(String status);

    List<PemesananNama> findByIdPenggunaOrderByTanggalPesanDesc(Long idPengguna);

    List<PemesananNama> findByStatusPemesananAndTanggalPesanBefore(String status, Instant batas);
}
