package id.go.ahu.sabh.pengajuan;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface KegiatanUsahaRepository extends JpaRepository<KegiatanUsaha, KegiatanUsaha.Kunci> {

    List<KegiatanUsaha> findByIdPerseroan(String idPerseroan);
}
