import java.util.ArrayList;
import java.util.List;

// Görsel saat, kayıtlı kargo hareketlerini okur. İşlem veya teslimat yapmaz.
final class PaketYolculugu {
    enum Asama {
        KAYIT("Kabul ve tartım", 3), BANT("Barkod tarama", 3), AYRIM("Ayrıştırma", 3),
        RAF("Rafa yerleştirme", 4), YUKLE("Kamyon yükleme", 4), CIKIS("Depodan çıkış", 3),
        YOL("Şubeler arası transfer", 4), VARIS("Varış deposu", 5),
        KURYE("Kurye dağıtımı", 5), TESLIM("Teslim edildi", 5),
        SUBE("Şubede bekliyor", 3), SUBE_TESLIM("Şubeden teslim", 4), BEKLE("Teslimat bekliyor", 3),
        DONUS("İade yolunda", 4), IADE("Göndericiye iade", 3), DUR("İşlem kapandı", 2);

        final String ad;
        final int saniye;
        Asama(String ad, int saniye) { this.ad = ad; this.saniye = saniye; }
    }

    record Adim(Asama sahne, KargoHareketi kayit) {}
    private final List<Adim> adimlar = new ArrayList<>();
    private int sira;
    private double sure;

    static PaketYolculugu ornek() {
        var tur = new PaketYolculugu();
        for (Asama a : Asama.values()) {
            tur.ekle(null, a);
            if (a == Asama.TESLIM) break;
        }
        return tur;
    }

    static PaketYolculugu gecmis(Kargo k) {
        var tur = new PaketYolculugu();
        KargoDurumu onceki = null;
        for (var h : k.getHareketler()) {
            var durum = h.getDurum();
            String metin = h.getAciklama();
            if (metin.startsWith("Teslim edilemedi:")) tur.ekle(h, Asama.BEKLE);
            else if (metin.startsWith("Kargo şube dolabında")) tur.ekle(h,Asama.SUBE);
            else if (metin.startsWith("Yeniden dağıtıma")) tur.ekle(h, Asama.KURYE);
            else if (metin.startsWith("Teslimat doğrulanmadı.") || metin.startsWith("İkinci deneme başarısız."))
                tur.ekle(h, Asama.SUBE);
            else if (durum != onceki) {
                switch (durum) {
                    case HAZIRLANIYOR -> tur.ekle(h, Asama.KAYIT);
                    case KABUL_EDILDI -> tur.ekle(h, Asama.BANT, Asama.AYRIM, Asama.RAF);
                    case TRANSFERDE -> tur.ekle(h, Asama.YUKLE, Asama.CIKIS, Asama.YOL);
                    case VARIS_SUBESINDE -> tur.ekle(h, Asama.VARIS);
                    case DAGITIMDA -> {
                        if (onceki == KargoDurumu.TRANSFERDE) tur.ekle(h, Asama.VARIS);
                        tur.ekle(h, metin.contains("Kurye paketi") ? Asama.KURYE : Asama.SUBE);
                    }
                    case TESLIM_EDILDI -> tur.ekle(h,
                        k.getTeslimatTercihi()==TeslimatTercihi.SUBEDEN ? Asama.SUBE_TESLIM : Asama.TESLIM);
                    case IADE_YOLUNDA -> tur.ekle(h, Asama.DONUS);
                    case IADE_EDILDI -> tur.ekle(h, Asama.IADE);
                    case IPTAL, TAZMIN -> tur.ekle(h, Asama.DUR);
                }
            }
            onceki = durum;
        }
        return tur;
    }

    private void ekle(KargoHareketi h, Asama... sahneler) {
        for (Asama a : sahneler) adimlar.add(new Adim(a, h));
    }

    Adim adim() { return adimlar.get(sira); }
    int sira() { return sira; }
    int adet() { return adimlar.size(); }
    double oran() { return sure / adim().sahne().saniye; }
    boolean bitti() { return sira == adet()-1 && oran() >= 1; }

    void git(int hedef) {
        sira = Math.clamp(hedef, 0, adet()-1);
        sure = 0;
    }

    void sonHareketeGit() {
        int i=adet()-1;
        while(i>0 && adimlar.get(i-1).kayit()==adimlar.get(i).kayit())i--;
        git(i);
    }

    void ilerle(double saniye) {
        sure += saniye;
        while (sure >= adim().sahne().saniye) {
            if (sira == adet()-1) {
                sure = adim().sahne().saniye;
                return;
            }
            sure -= adim().sahne().saniye;
            sira++;
        }
    }
}
