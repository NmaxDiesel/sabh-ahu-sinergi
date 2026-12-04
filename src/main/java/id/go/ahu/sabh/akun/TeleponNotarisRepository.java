package id.go.ahu.sabh.akun;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TeleponNotarisRepository extends JpaRepository<TeleponNotaris, TeleponNotaris.Kunci> {

    List<TeleponNotaris> findByNomorSkNotaris(String nomorSkNotaris);
}
