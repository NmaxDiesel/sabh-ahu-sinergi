package id.go.ahu.sabh.web;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import id.go.ahu.sabh.bersama.event.JenisEvent;
import id.go.ahu.sabh.bersama.event.OutboxEvent;
import id.go.ahu.sabh.bersama.event.OutboxEventRepository;
import id.go.ahu.sabh.bersama.util.Format;
import id.go.ahu.sabh.bersama.util.Wilayah;

/**
 * Menyusun linimasa "Riwayat proses" dari event pada outbox untuk satu permohonan dan pemesanan namanya.
 * Karena setiap perubahan status lahir dari event, linimasa ini selalu sama dengan yang benar-benar terjadi.
 */
@Component
public class RiwayatProses {

    /** Butir linimasa. Warna titik: hijau, biru, kuning, merah. */
    public record Butir(Instant waktu, String judul, String keterangan, String warna) {
    }

    private final OutboxEventRepository outbox;
    private final ObjectMapper json;
    private final Format fmt;

    public RiwayatProses(OutboxEventRepository outbox, ObjectMapper json, Format fmt) {
        this.outbox = outbox;
        this.json = json;
        this.fmt = fmt;
    }

    public List<Butir> untuk(String nomorPermohonan, String nomorPemesanan, String namaNotaris) {
        List<OutboxEvent> daftar = new ArrayList<>(outbox.findByKunciAgregatOrderByIdEventAsc(nomorPermohonan));
        if (nomorPemesanan != null) {
            daftar.addAll(outbox.findByKunciAgregatOrderByIdEventAsc(nomorPemesanan));
        }
        daftar.sort(Comparator.comparing(OutboxEvent::getIdEvent));
        List<Butir> hasil = new ArrayList<>();
        for (OutboxEvent e : daftar) {
            JsonNode d = baca(e.getPayload());
            Instant t = e.getDibuatPada();
            switch (e.getJenisEvent()) {
                case JenisEvent.PEMESANAN_NAMA_DIBUAT -> hasil.add(new Butir(t, "Nama dipesan",
                        teks(d, "nama") + " · berlaku 60 hari", "biru"));
                case JenisEvent.PERMOHONAN_DIAJUKAN -> hasil.add(new Butir(t,
                        "PERORANGAN".equals(teks(d, "jenisPerseroan")) ? "Pendaftaran diajukan" : "Diajukan dengan TTE notaris",
                        namaNotaris != null ? namaNotaris : "Pemohon", "hijau"));
                case JenisEvent.IDENTITAS_DIPADANKAN -> hasil.add(new Butir(t, "Pemeriksaan otomatis lulus",
                        "NIK (Dukcapil), NPWP dan KSWP (DJP), serta nama perseroan", "hijau"));
                case JenisEvent.IDENTITAS_TIDAK_PADAN -> hasil.add(new Butir(t,
                        "KSWP".equals(teks(d, "jenis")) ? "Status KSWP tidak valid" : "NIK tidak padan dengan Dukcapil",
                        teks(d, "alasan"), "merah"));
                case JenisEvent.TAGIHAN_DITERBITKAN -> hasil.add(new Butir(t,
                        "PEMESANAN".equals(teks(d, "objek")) ? "Kode billing PNBP nama terbit" : "Kode billing PNBP pengesahan terbit",
                        fmt.kodeBilling(teks(d, "kodeBilling")) + " · " + fmt.rupiah(desimal(d, "nominal")), "biru"));
                case JenisEvent.PEMBAYARAN_LUNAS -> hasil.add(new Butir(t,
                        "PEMESANAN".equals(teks(d, "objek")) ? "PNBP nama lunas" : "PNBP pengesahan lunas",
                        "NTPN " + teks(d, "ntpn") + " · dikonfirmasi otomatis oleh MPN G3", "hijau"));
                case JenisEvent.VERIFIKASI_DIMINTA -> hasil.add(new Butir(t, "Masuk antrean verifikasi",
                        "PERORANGAN".equals(teks(d, "jenisPerseroan")) ? "Diperiksa otomatis oleh sistem"
                                : "Ditangani " + Wilayah.kanwil(teks(d, "provinsi")) + " · target 1 hari kerja", "biru"));
                case JenisEvent.PERMOHONAN_DISETUJUI -> hasil.add(new Butir(t,
                        "SISTEM".equalsIgnoreCase(teks(d, "oleh")) || teks(d, "oleh").startsWith("Sistem") ? "Disetujui otomatis" : "Disetujui verifikator",
                        teks(d, "oleh") + " · " + (teks(d, "catatan").isBlank() ? "tanpa catatan" : teks(d, "catatan")), "hijau"));
                case JenisEvent.PERMOHONAN_DIKEMBALIKAN -> hasil.add(new Butir(t, "Dikembalikan untuk perbaikan",
                        teks(d, "oleh") + " · " + teks(d, "catatan"), "kuning"));
                case JenisEvent.PERMOHONAN_DITOLAK -> hasil.add(new Butir(t, "Ditolak",
                        teks(d, "oleh") + " · " + teks(d, "catatan"), "merah"));
                case JenisEvent.SK_DITERBITKAN -> hasil.add(new Butir(t, "SK ditandatangani secara elektronik",
                        teks(d, "nomorSk") + " · QR digital seal, disimpan sebagai PDF/A", "hijau"));
                case JenisEvent.NIB_DITERIMA -> hasil.add(new Butir(t, "NIB terbit di OSS",
                        "Nomor Induk Berusaha " + teks(d, "nib"), "hijau"));
                case JenisEvent.PERSEROAN_DISAHKAN -> hasil.add(new Butir(t, "Data badan hukum dipublikasikan",
                        "Tampil di pencarian publik dengan NIK disamarkan", "hijau"));
                default -> {
                }
            }
        }
        return hasil;
    }

    private JsonNode baca(String payload) {
        try {
            return json.readTree(payload);
        } catch (Exception e) {
            return json.createObjectNode();
        }
    }

    private static String teks(JsonNode d, String kunci) {
        JsonNode n = d.get(kunci);
        return n == null || n.isNull() ? "" : n.asText();
    }

    private static BigDecimal desimal(JsonNode d, String kunci) {
        JsonNode n = d.get(kunci);
        return n == null || n.isNull() ? BigDecimal.ZERO : n.decimalValue();
    }
}
