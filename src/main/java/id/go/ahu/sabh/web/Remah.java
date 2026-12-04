package id.go.ahu.sabh.web;

import java.util.ArrayList;
import java.util.List;

/** Butir remah roti (breadcrumb) di bilah atas. */
public record Remah(String label, String url) {

    public static List<Remah> dari(String... labelDanUrl) {
        List<Remah> hasil = new ArrayList<>();
        for (int i = 0; i < labelDanUrl.length; i += 2) {
            hasil.add(new Remah(labelDanUrl[i], i + 1 < labelDanUrl.length ? labelDanUrl[i + 1] : null));
        }
        return hasil;
    }
}
