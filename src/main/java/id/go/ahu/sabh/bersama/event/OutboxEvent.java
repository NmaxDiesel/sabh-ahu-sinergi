package id.go.ahu.sabh.bersama.event;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Baris tabel OUTBOX_EVENT: event yang ditulis dalam transaksi yang sama dengan perubahan data. */
@Entity
@Table(name = "outbox_event")
public class OutboxEvent {

    public static final String BARU = "BARU";
    public static final String COBA_ULANG = "COBA_ULANG";
    public static final String SELESAI = "SELESAI";
    public static final String DLQ = "DLQ";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_event")
    private Long idEvent;

    @Column(name = "id_unik", nullable = false, unique = true, length = 36)
    private String idUnik;

    @Column(name = "jenis_event", nullable = false, length = 60)
    private String jenisEvent;

    @Column(name = "kunci_agregat", nullable = false, length = 30)
    private String kunciAgregat;

    @Column(name = "payload", nullable = false, length = 65535)
    private String payload;

    @Column(name = "dibuat_pada", nullable = false)
    private Instant dibuatPada;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "jumlah_percobaan", nullable = false)
    private int jumlahPercobaan;

    @Column(name = "coba_lagi_pada")
    private Instant cobaLagiPada;

    @Column(name = "diproses_pada")
    private Instant diprosesPada;

    @Column(name = "galat_terakhir", length = 1000)
    private String galatTerakhir;

    @Column(name = "id_pengguna_pemicu")
    private Long idPenggunaPemicu;

    @Column(name = "alamat_ip", length = 45)
    private String alamatIp;

    public Long getIdEvent() {
        return idEvent;
    }

    public String getIdUnik() {
        return idUnik;
    }

    public void setIdUnik(String idUnik) {
        this.idUnik = idUnik;
    }

    public String getJenisEvent() {
        return jenisEvent;
    }

    public void setJenisEvent(String jenisEvent) {
        this.jenisEvent = jenisEvent;
    }

    public String getKunciAgregat() {
        return kunciAgregat;
    }

    public void setKunciAgregat(String kunciAgregat) {
        this.kunciAgregat = kunciAgregat;
    }

    public String getPayload() {
        return payload;
    }

    public void setPayload(String payload) {
        this.payload = payload;
    }

    public Instant getDibuatPada() {
        return dibuatPada;
    }

    public void setDibuatPada(Instant dibuatPada) {
        this.dibuatPada = dibuatPada;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getJumlahPercobaan() {
        return jumlahPercobaan;
    }

    public void setJumlahPercobaan(int jumlahPercobaan) {
        this.jumlahPercobaan = jumlahPercobaan;
    }

    public Instant getCobaLagiPada() {
        return cobaLagiPada;
    }

    public void setCobaLagiPada(Instant cobaLagiPada) {
        this.cobaLagiPada = cobaLagiPada;
    }

    public Instant getDiprosesPada() {
        return diprosesPada;
    }

    public void setDiprosesPada(Instant diprosesPada) {
        this.diprosesPada = diprosesPada;
    }

    public String getGalatTerakhir() {
        return galatTerakhir;
    }

    public void setGalatTerakhir(String galatTerakhir) {
        this.galatTerakhir = galatTerakhir;
    }

    public Long getIdPenggunaPemicu() {
        return idPenggunaPemicu;
    }

    public void setIdPenggunaPemicu(Long idPenggunaPemicu) {
        this.idPenggunaPemicu = idPenggunaPemicu;
    }

    public String getAlamatIp() {
        return alamatIp;
    }

    public void setAlamatIp(String alamatIp) {
        this.alamatIp = alamatIp;
    }

    public String getUraian() {
        return JenisEvent.uraian(jenisEvent);
    }
}
