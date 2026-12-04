package id.go.ahu.sabh.bersama.konfigurasi;

import java.util.List;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.jdbc.init.DataSourceScriptDatabaseInitializer;
import org.springframework.boot.sql.init.DatabaseInitializationMode;
import org.springframework.boot.sql.init.DatabaseInitializationSettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import com.zaxxer.hikari.HikariDataSource;

import id.go.ahu.sabh.bersama.data.DokumenJdbc;
import id.go.ahu.sabh.bersama.data.Zona2Jdbc;
import id.go.ahu.sabh.bersama.data.Zona3Jdbc;

/**
 * Empat basis data terpisah sesuai topologi data P12:
 * Zona 1 (transaksi, dipakai JPA), Zona 2 (baca publik), Zona 3 (log integrasi), dan repositori dokumen.
 */
@Configuration(proxyBeanMethods = false)
public class KonfigurasiBasisData {

    @Bean
    @Primary
    @ConfigurationProperties("sabh.datasource.zona1")
    public DataSourceProperties zona1Properties() {
        return new DataSourceProperties();
    }

    @Bean
    @Primary
    public DataSource dataSource(@Qualifier("zona1Properties") DataSourceProperties properti) {
        return buat(properti, "zona1-transaksional");
    }

    @Bean
    @ConfigurationProperties("sabh.datasource.zona2")
    public DataSourceProperties zona2Properties() {
        return new DataSourceProperties();
    }

    @Bean
    public DataSource zona2DataSource(@Qualifier("zona2Properties") DataSourceProperties properti) {
        return buat(properti, "zona2-baca-publik");
    }

    @Bean
    @ConfigurationProperties("sabh.datasource.zona3")
    public DataSourceProperties zona3Properties() {
        return new DataSourceProperties();
    }

    @Bean
    public DataSource zona3DataSource(@Qualifier("zona3Properties") DataSourceProperties properti) {
        return buat(properti, "zona3-log-integrasi");
    }

    @Bean
    @ConfigurationProperties("sabh.datasource.dokumen")
    public DataSourceProperties dokumenProperties() {
        return new DataSourceProperties();
    }

    @Bean
    public DataSource dokumenDataSource(@Qualifier("dokumenProperties") DataSourceProperties properti) {
        return buat(properti, "repositori-dokumen");
    }

    @Bean
    public DataSourceScriptDatabaseInitializer zona2Inisialisasi(@Qualifier("zona2DataSource") DataSource ds) {
        return inisialisasi(ds, "classpath:db/zona2-skema.sql");
    }

    @Bean
    public DataSourceScriptDatabaseInitializer zona3Inisialisasi(@Qualifier("zona3DataSource") DataSource ds) {
        return inisialisasi(ds, "classpath:db/zona3-skema.sql");
    }

    @Bean
    public DataSourceScriptDatabaseInitializer dokumenInisialisasi(@Qualifier("dokumenDataSource") DataSource ds) {
        return inisialisasi(ds, "classpath:db/dokumen-skema.sql");
    }

    @Bean
    public Zona2Jdbc zona2Jdbc(@Qualifier("zona2DataSource") DataSource ds) {
        return new Zona2Jdbc(ds);
    }

    @Bean
    public Zona3Jdbc zona3Jdbc(@Qualifier("zona3DataSource") DataSource ds) {
        return new Zona3Jdbc(ds);
    }

    @Bean
    public DokumenJdbc dokumenJdbc(@Qualifier("dokumenDataSource") DataSource ds) {
        return new DokumenJdbc(ds);
    }

    private static DataSource buat(DataSourceProperties properti, String namaPool) {
        HikariDataSource ds = properti.initializeDataSourceBuilder().type(HikariDataSource.class).build();
        ds.setPoolName(namaPool);
        return ds;
    }

    private static DataSourceScriptDatabaseInitializer inisialisasi(DataSource ds, String skrip) {
        DatabaseInitializationSettings pengaturan = new DatabaseInitializationSettings();
        pengaturan.setSchemaLocations(List.of(skrip));
        pengaturan.setMode(DatabaseInitializationMode.ALWAYS);
        return new DataSourceScriptDatabaseInitializer(ds, pengaturan);
    }
}
