package id.go.ahu.sabh.bersama.data;

import javax.sql.DataSource;

/** Basis data log integrasi (Zona 3). Hanya dipakai Gateway Integrasi K/L. */
public class Zona3Jdbc extends JdbcZona {

    public Zona3Jdbc(DataSource dataSource) {
        super(dataSource);
    }
}
