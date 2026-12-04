package id.go.ahu.sabh.bersama.event;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    @Query("select e from OutboxEvent e where e.status in ('BARU', 'COBA_ULANG') order by e.idEvent")
    List<OutboxEvent> antrean(Pageable halaman);

    long countByStatus(String status);

    Page<OutboxEvent> findAllByOrderByIdEventDesc(Pageable halaman);

    Page<OutboxEvent> findByStatusOrderByIdEventDesc(String status, Pageable halaman);

    List<OutboxEvent> findByKunciAgregatOrderByIdEventAsc(String kunciAgregat);

    boolean existsByKunciAgregatAndStatusIn(String kunciAgregat, List<String> status);

    boolean existsByJenisEventAndKunciAgregatAndStatusIn(String jenisEvent, String kunciAgregat, List<String> status);
}
