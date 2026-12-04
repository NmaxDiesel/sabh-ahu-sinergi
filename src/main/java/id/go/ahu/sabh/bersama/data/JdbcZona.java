package id.go.ahu.sabh.bersama.data;

import java.util.function.Supplier;

import javax.sql.DataSource;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Akses JDBC ke basis data zona selain Zona 1. Setiap zona punya kelas turunan sendiri
 * sehingga uji arsitektur dapat memastikan hanya modul pemiliknya yang memakainya.
 */
public abstract class JdbcZona {

    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaksi;

    protected JdbcZona(DataSource dataSource) {
        this.jdbc = new JdbcTemplate(dataSource);
        this.transaksi = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
    }

    public JdbcTemplate jdbc() {
        return jdbc;
    }

    public <T> T dalamTransaksi(Supplier<T> kerja) {
        return transaksi.execute(status -> kerja.get());
    }

    public void dalamTransaksi(Runnable kerja) {
        transaksi.executeWithoutResult(status -> kerja.run());
    }
}
