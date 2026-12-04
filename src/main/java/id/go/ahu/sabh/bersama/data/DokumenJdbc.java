package id.go.ahu.sabh.bersama.data;

import javax.sql.DataSource;

/** Repositori dokumen (pengganti object storage). Hanya dipakai modul dokumen. */
public class DokumenJdbc extends JdbcZona {

    public DokumenJdbc(DataSource dataSource) {
        super(dataSource);
    }
}
