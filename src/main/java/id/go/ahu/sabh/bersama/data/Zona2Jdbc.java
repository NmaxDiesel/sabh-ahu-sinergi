package id.go.ahu.sabh.bersama.data;

import javax.sql.DataSource;

/** Basis data baca publik (Zona 2). Hanya dipakai modul pencarian. */
public class Zona2Jdbc extends JdbcZona {

    public Zona2Jdbc(DataSource dataSource) {
        super(dataSource);
    }
}
