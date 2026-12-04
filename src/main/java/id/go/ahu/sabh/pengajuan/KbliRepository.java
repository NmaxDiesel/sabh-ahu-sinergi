package id.go.ahu.sabh.pengajuan;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface KbliRepository extends JpaRepository<Kbli, String> {

    List<Kbli> findByTingkatOrderByKodeKbli(String tingkat);

    @Query("select k from Kbli k where k.tingkat = 'KELOMPOK' and (lower(k.judulKbli) like lower(concat('%', :q, '%')) "
            + "or lower(k.uraian) like lower(concat('%', :q, '%')) or k.kodeKbli like concat(:q, '%')) order by k.kodeKbli")
    List<Kbli> cariKelompok(@Param("q") String kataKunci);
}
