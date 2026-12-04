package id.go.ahu.sabh.akun;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface NotarisRepository extends JpaRepository<Notaris, String> {

    Optional<Notaris> findByIdPengguna(Long idPengguna);
}
