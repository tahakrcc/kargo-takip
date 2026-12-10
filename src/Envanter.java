import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

final class Envanter implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final Map<Urun, Integer> urunler = new LinkedHashMap<>();

    Map<Urun, Integer> getUrunler() { return Collections.unmodifiableMap(new LinkedHashMap<>(urunler)); }
    int getAdet(Urun urun) { return urunler.getOrDefault(urun, 0); }

    void ekle(Urun urun, int adet) {
        if (urun == null || adet < 1) throw new IllegalArgumentException("Geçerli ürün ve adet girin.");
        urunler.put(urun, getAdet(urun) + adet);
    }

    void cikar(Urun urun, int adet) {
        if (urun == null || adet < 1 || getAdet(urun) < adet) {
            throw new IllegalArgumentException("Envanterde yeterli ürün yok.");
        }
        int kalan = getAdet(urun) - adet;
        if (kalan == 0) urunler.remove(urun);
        else urunler.put(urun, kalan);
    }
}
