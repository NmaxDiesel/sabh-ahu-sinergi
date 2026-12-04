package id.go.ahu.sabh.pengajuan;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PengurusRepository extends JpaRepository<Pengurus, Pengurus.Kunci> {

    List<Pengurus> findByIdPerseroan(String idPerseroan);

    List<Pengurus> findByIdPerseroanAndNik(String idPerseroan, String nik);
}
