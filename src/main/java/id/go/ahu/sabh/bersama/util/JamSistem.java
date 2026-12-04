package id.go.ahu.sabh.bersama.util;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

/**
 * Jam sistem yang dapat dibekukan atau digeser. Dipakai pembuat data contoh agar riwayat berkas (pengajuan beberapa
 * hari lalu, SLA yang hampir habis) dibuat lewat alur aplikasi yang sebenarnya, dan dipakai pengujian untuk
 * mensimulasikan berjalannya waktu (kedaluwarsa billing, SLA). Dalam operasi normal jam mengikuti waktu nyata.
 */
public class JamSistem extends Clock {

    private final ZoneId zona;
    private volatile Instant beku;
    private volatile Duration geser = Duration.ZERO;

    public JamSistem(ZoneId zona) {
        this.zona = zona;
    }

    @Override
    public ZoneId getZone() {
        return zona;
    }

    @Override
    public Clock withZone(ZoneId zonaLain) {
        if (zonaLain.equals(zona)) {
            return this;
        }
        JamSistem induk = this;
        return new Clock() {
            @Override
            public ZoneId getZone() {
                return zonaLain;
            }

            @Override
            public Clock withZone(ZoneId z) {
                return induk.withZone(z);
            }

            @Override
            public Instant instant() {
                return induk.instant();
            }
        };
    }

    @Override
    public Instant instant() {
        Instant b = beku;
        return b != null ? b : Instant.now().plus(geser);
    }

    /** Menghentikan jam pada waktu tertentu. */
    public void bekukan(Instant waktu) {
        beku = waktu;
    }

    /** Memajukan jam (yang beku maupun yang berjalan). */
    public void maju(Duration durasi) {
        Instant b = beku;
        if (b != null) {
            beku = b.plus(durasi);
        } else {
            geser = geser.plus(durasi);
        }
    }

    /** Kembali ke waktu nyata. */
    public void lepas() {
        beku = null;
        geser = Duration.ZERO;
    }

    public boolean sedangBeku() {
        return beku != null;
    }
}
