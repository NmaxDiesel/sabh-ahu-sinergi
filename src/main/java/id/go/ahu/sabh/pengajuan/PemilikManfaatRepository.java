package id.go.ahu.sabh.pengajuan;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PemilikManfaatRepository extends JpaRepository<PemilikManfaat, PemilikManfaat.Kunci> {

    List<PemilikManfaat> findByIdPerseroan(String idPerseroan);
}
