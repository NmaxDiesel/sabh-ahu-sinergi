package id.go.ahu.sabh.simulasi;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.stereotype.Component;

/** Tiruan OSS: menerima data legalitas lalu menerbitkan Nomor Induk Berusaha (NIB) 13 digit. */
@Component
public class SimulatorOss {

    public record JawabanNib(String nib, String kodeRespons) {
    }

    private final AtomicInteger urut = new AtomicInteger(45700);
    private final PengaturanSimulator pengaturan;
    private final Clock jam;

    public SimulatorOss(PengaturanSimulator pengaturan, Clock jam) {
        this.pengaturan = pengaturan;
        this.jam = jam;
    }

    public JawabanNib terbitkanNib(String nomorSk, String namaPerseroan) {
        pengaturan.terapkan("OSS");
        if (nomorSk == null || nomorSk.isBlank()) {
            throw new MitraMenolak("422", "Nomor SK wajib dikirim untuk penerbitan NIB.");
        }
        String nib = "0" + LocalDate.now(jam).format(DateTimeFormatter.ofPattern("ddMMyy"))
                + String.format("%06d", urut.incrementAndGet());
        return new JawabanNib(nib, "201");
    }
}
