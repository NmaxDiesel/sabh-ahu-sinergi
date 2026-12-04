package id.go.ahu.sabh.akun;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PenggunaRepository extends JpaRepository<Pengguna, Long> {

    @Query("select p from Pengguna p where lower(p.username) = lower(:kunci) or lower(p.email) = lower(:kunci)")
    Optional<Pengguna> cariUntukMasuk(@Param("kunci") String usernameAtauEmail);

    Optional<Pengguna> findByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByNik(String nik);

    List<Pengguna> findByPeranOrderByNamaLengkap(Peran peran);

    List<Pengguna> findByPeranNotOrderByPeranAscNamaLengkapAsc(Peran peran);

    long countByStatusAkunAndPeranNot(String statusAkun, Peran peran);
}
