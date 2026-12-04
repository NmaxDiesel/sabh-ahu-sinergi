package id.go.ahu.sabh.pengajuan;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PerseroanRepository extends JpaRepository<Perseroan, String> {

    List<Perseroan> findByStatusBadanHukumIn(Collection<String> status);
}
