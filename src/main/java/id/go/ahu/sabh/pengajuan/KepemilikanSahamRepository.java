package id.go.ahu.sabh.pengajuan;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface KepemilikanSahamRepository extends JpaRepository<KepemilikanSaham, KepemilikanSaham.Kunci> {

    List<KepemilikanSaham> findByIdPerseroanOrderByJumlahLembarDesc(String idPerseroan);
}
