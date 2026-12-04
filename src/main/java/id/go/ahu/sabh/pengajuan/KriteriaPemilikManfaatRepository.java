package id.go.ahu.sabh.pengajuan;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface KriteriaPemilikManfaatRepository
        extends JpaRepository<KriteriaPemilikManfaat, KriteriaPemilikManfaat.Kunci> {

    List<KriteriaPemilikManfaat> findByIdPerseroan(String idPerseroan);

    List<KriteriaPemilikManfaat> findByIdPerseroanAndNik(String idPerseroan, String nik);
}
