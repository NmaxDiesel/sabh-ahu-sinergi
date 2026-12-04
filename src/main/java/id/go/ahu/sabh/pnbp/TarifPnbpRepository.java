package id.go.ahu.sabh.pnbp;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TarifPnbpRepository extends JpaRepository<TarifPnbp, String> {

    List<TarifPnbp> findByKelompokLayananOrderByBatasModalBawahAsc(String kelompok);

    List<TarifPnbp> findAllByOrderByKelompokLayananAscBatasModalBawahAsc();
}
