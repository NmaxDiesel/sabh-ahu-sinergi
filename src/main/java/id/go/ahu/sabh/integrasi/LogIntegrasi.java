package id.go.ahu.sabh.integrasi;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import id.go.ahu.sabh.bersama.data.Zona3Jdbc;
import id.go.ahu.sabh.bersama.util.Hash;

/** Pencatatan setiap pertukaran data dengan sistem mitra ke Zona 3 (LOG_INTEGRASI, append-only). */
@Service
public class LogIntegrasi {

    public record BarisLog(long idLog, String nomorPermohonan, String kodeSistem, Instant waktuKirim, String layananApi,
            String hashPayload, String kodeRespons, String statusRespons, int latensiMs, String keterangan) {

        public boolean isBerhasil() {
            return "BERHASIL".equals(statusRespons);
        }
    }

    public record Ringkasan(String kodeSistem, long jumlah, long gagal, long rataLatensiMs) {
    }

    private final Zona3Jdbc zona3;
    private final Clock jam;

    public LogIntegrasi(Zona3Jdbc zona3, Clock jam) {
        this.zona3 = zona3;
        this.jam = jam;
    }

    public void catat(String kodeSistem, String layananApi, String nomorPermohonan, String payload, String kodeRespons,
            String status, long latensiMs, String keterangan) {
        String ket = keterangan == null ? null : (keterangan.length() > 255 ? keterangan.substring(0, 255) : keterangan);
        zona3.jdbc().update("insert into log_integrasi (nomor_permohonan, kode_sistem, waktu_kirim, layanan_api, "
                + "hash_payload, kode_respons, status_respons, latensi_ms, keterangan) values (?,?,?,?,?,?,?,?,?)",
                nomorPermohonan != null && nomorPermohonan.startsWith("PMH-") ? nomorPermohonan : null,
                kodeSistem, Timestamp.from(Instant.now(jam)), layananApi, payload == null ? null : Hash.sha256Hex(payload),
                kodeRespons, status, (int) Math.min(latensiMs, Integer.MAX_VALUE),
                nomorPermohonan != null && !nomorPermohonan.startsWith("PMH-")
                        ? (ket == null ? "Ref. " + nomorPermohonan : "Ref. " + nomorPermohonan + " · " + ket) : ket);
    }

    public List<BarisLog> daftar(String kodeSistem, String nomorPermohonan, int halaman, int ukuran) {
        StringBuilder sql = new StringBuilder("select * from log_integrasi where 1=1");
        List<Object> arg = new ArrayList<>();
        if (kodeSistem != null && !kodeSistem.isBlank()) {
            sql.append(" and kode_sistem = ?");
            arg.add(kodeSistem);
        }
        if (nomorPermohonan != null && !nomorPermohonan.isBlank()) {
            sql.append(" and (nomor_permohonan = ? or keterangan like ?)");
            arg.add(nomorPermohonan.trim());
            arg.add("%" + nomorPermohonan.trim() + "%");
        }
        sql.append(" order by id_log desc limit ? offset ?");
        arg.add(ukuran);
        arg.add(halaman * ukuran);
        return zona3.jdbc().query(sql.toString(), (rs, i) -> new BarisLog(rs.getLong("id_log"), rs.getString("nomor_permohonan"),
                rs.getString("kode_sistem"), rs.getTimestamp("waktu_kirim").toInstant(), rs.getString("layanan_api"),
                rs.getString("hash_payload"), rs.getString("kode_respons"), rs.getString("status_respons"),
                rs.getInt("latensi_ms"), rs.getString("keterangan")), arg.toArray());
    }

    public List<BarisLog> untukPermohonan(String nomorPermohonan) {
        return zona3.jdbc().query("select * from log_integrasi where nomor_permohonan = ? order by id_log",
                (rs, i) -> new BarisLog(rs.getLong("id_log"), rs.getString("nomor_permohonan"), rs.getString("kode_sistem"),
                        rs.getTimestamp("waktu_kirim").toInstant(), rs.getString("layanan_api"), rs.getString("hash_payload"),
                        rs.getString("kode_respons"), rs.getString("status_respons"), rs.getInt("latensi_ms"),
                        rs.getString("keterangan")), nomorPermohonan);
    }

    public long jumlah() {
        Long n = zona3.jdbc().queryForObject("select count(*) from log_integrasi", Long.class);
        return n == null ? 0 : n;
    }

    public Map<String, Ringkasan> ringkasan() {
        Map<String, Ringkasan> hasil = new LinkedHashMap<>();
        zona3.jdbc().query("select kode_sistem, count(*) jumlah, sum(case when status_respons in ('GAGAL','TIMEOUT','SIRKUIT_TERBUKA') "
                + "then 1 else 0 end) gagal, coalesce(avg(latensi_ms), 0) rata from log_integrasi group by kode_sistem", rs -> {
                    hasil.put(rs.getString("kode_sistem"), new Ringkasan(rs.getString("kode_sistem"), rs.getLong("jumlah"),
                            rs.getLong("gagal"), Math.round(rs.getDouble("rata"))));
                });
        return hasil;
    }

    /** Idempotensi callback: true bila kunci baru, false bila callback yang sama pernah diterima. */
    public boolean simpanKunciCallback(String kunci, String kodeBilling, String ntpn) {
        try {
            zona3.jdbc().update("insert into callback_simponi (kunci_idempotensi, kode_billing, ntpn, diterima_pada) values (?,?,?,?)",
                    kunci, kodeBilling, ntpn, Timestamp.from(Instant.now(jam)));
            return true;
        } catch (org.springframework.dao.DuplicateKeyException e) {
            return false;
        }
    }
}
