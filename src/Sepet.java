import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class Sepet implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final Map<Urun, Integer> urunler = new LinkedHashMap<>();

    void ekle(Urun urun, int adet) {
        if (urun == null) throw new IllegalArgumentException("Ürün seçin.");
        if (adet < 1 || adet > 20) throw new IllegalArgumentException("Ürün adedi 1 ile 20 arasında olmalı.");
        adetAyarla(urun, urunler.getOrDefault(urun, 0) + adet);
    }

    void adetAyarla(Urun urun, int toplamAdet) {
        if (urun == null) throw new IllegalArgumentException("Ürün seçin.");
        if (toplamAdet == 0) {
            cikar(urun);
            return;
        }
        if (toplamAdet < 1 || toplamAdet > 20) throw new IllegalArgumentException("Bir üründen en fazla 20 adet eklenebilir.");
        urun.stokKontrol(toplamAdet);
        double yeniAgirlik = urunler.entrySet().stream().filter(k -> !k.getKey().equals(urun))
            .mapToDouble(k -> k.getKey().getAgirlikKg() * k.getValue()).sum() + urun.getAgirlikKg() * toplamAdet;
        new UcretHesaplayici().hesapla(yeniAgirlik);
        urunler.put(urun, toplamAdet);
    }

    void cikar(Urun urun) { urunler.remove(urun); }
    void temizle() { urunler.clear(); }
    boolean bosMu() { return urunler.isEmpty(); }

    List<SepetKalemi> getKalemler() {
        List<SepetKalemi> kalemler = new ArrayList<>();
        for (Map.Entry<Urun, Integer> kayit : urunler.entrySet()) {
            kalemler.add(new SepetKalemi(kayit.getKey(), kayit.getValue()));
        }
        return List.copyOf(kalemler);
    }

    int getUrunTutari() {
        int toplam = 0;
        for (SepetKalemi kalem : getKalemler()) toplam += kalem.getTutar();
        return toplam;
    }

    double getAgirlikKg() {
        double toplam = 0;
        for (Map.Entry<Urun, Integer> kayit : urunler.entrySet()) {
            toplam += kayit.getKey().getAgirlikKg() * kayit.getValue();
        }
        return toplam;
    }

    int getKargoUcreti() {
        return bosMu() ? 0 : Tarife.standart().hesapla(getAgirlikKg(), Kutu.sepet(getKalemler()).paket(new StandartKargo()));
    }

    int getGenelToplam() { return getUrunTutari() + getKargoUcreti(); }
}
