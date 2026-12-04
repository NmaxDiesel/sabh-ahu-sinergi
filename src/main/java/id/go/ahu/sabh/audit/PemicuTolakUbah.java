package id.go.ahu.sabh.audit;

import java.sql.Connection;
import java.sql.SQLException;

import org.h2.api.Trigger;

/**
 * Pemicu basis data untuk tabel yang hanya boleh ditambah (JEJAK_AUDIT dan LOG_INTEGRASI).
 * Setiap UPDATE atau DELETE langsung ditolak oleh basis data, sehingga riwayat tidak dapat
 * diubah walaupun lewat SQL manual (NFR-03, BR-20).
 */
public class PemicuTolakUbah implements Trigger {

    @Override
    public void fire(Connection koneksi, Object[] barisLama, Object[] barisBaru) throws SQLException {
        throw new SQLException("Data ini hanya boleh ditambah. Perubahan dan penghapusan ditolak.", "45000");
    }
}
