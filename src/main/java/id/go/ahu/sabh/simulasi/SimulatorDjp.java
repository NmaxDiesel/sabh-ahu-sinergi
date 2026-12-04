package id.go.ahu.sabh.simulasi;

import org.springframework.stereotype.Component;

/**
 * Tiruan Coretax DJP untuk konfirmasi status wajib pajak (KSWP). NPWP orang pribadi = NIK (PMK 136/2023).
 * Aturan uji: nomor berakhiran 8888 berstatus "Tidak Valid".
 */
@Component
public class SimulatorDjp {

    public record JawabanKswp(boolean valid, String kodeRespons, String keterangan) {
    }

    private final PengaturanSimulator pengaturan;

    public SimulatorDjp(PengaturanSimulator pengaturan) {
        this.pengaturan = pengaturan;
    }

    public JawabanKswp cekKswp(String npwp16) {
        pengaturan.terapkan("DJP");
        if (npwp16 == null || !npwp16.matches("\\d{16}")) {
            throw new MitraMenolak("422", "NPWP harus 16 digit");
        }
        if (npwp16.endsWith("8888")) {
            return new JawabanKswp(false, "200", "Wajib pajak belum memenuhi kewajiban perpajakan (simulasi)");
        }
        return new JawabanKswp(true, "200", "Wajib pajak valid");
    }
}
