package id.go.ahu.sabh.pengajuan;

import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import id.go.ahu.sabh.nama.SumberNamaTerdaftar;

/** Menyediakan nama perseroan yang aktif atau sedang diproses untuk uji ketersediaan nama (BR-07). */
@Component
public class SumberNamaPerseroan implements SumberNamaTerdaftar {

    private final PerseroanRepository repositori;

    public SumberNamaPerseroan(PerseroanRepository repositori) {
        this.repositori = repositori;
    }

    @Override
    @Transactional(readOnly = true)
    public List<NamaTerdaftar> namaTerpakai() {
        return repositori.findByStatusBadanHukumIn(List.of("AKTIF", "DALAM_PROSES")).stream()
                .map(s -> new NamaTerdaftar(s.getNamaPerseroan(), "AKTIF".equals(s.getStatusBadanHukum())
                        ? "Aktif · " + (s.getKabKota() == null ? "-" : s.getKabKota())
                        : "Sedang dalam proses pengesahan"))
                .toList();
    }
}
