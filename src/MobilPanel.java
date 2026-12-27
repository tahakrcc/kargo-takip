import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class MobilPanel {
    private final KargoSistemi sistem;
    private final CanliAkis akis;

    MobilPanel(KargoSistemi sistem) {
        this.sistem = sistem;
        akis = sistem.akis();
    }

    Map<String, Object> getir(Hesap hesap, String takip, String dogrulanmis) {
        var panel = new LinkedHashMap<String, Object>();
        panel.put("ad", hesap.getAd());
        panel.put("sunum", SunumSaati.aktif());
        boolean kurye = hesap.getRol() == HesapRolu.KURYE;
        panel.put("kurye", kurye);
        var liste = new ArrayList<Map<String, Object>>();
        if (kurye) {
            panel.put("arac", hesap.getKurye().toString());
            KuryeRotasi rota = KuryeRotasi.olustur(sistem, hesap);
            for (var durak : rota.duraklar()) liste.add(gorev(durak.kargo(), durak.sira()));
            for (Kargo k : rota.atananlar()) liste.add(gorev(k, 0));
        } else {
            for (Kargo k : sistem.kargolariGetir(hesap).reversed()) {
                var kart = ozet(k);
                kart.put("alici", k.getAlici().getTelefon().equals(hesap.getTelefon()));
                liste.add(kart);
            }
            var mesajlar = new ArrayList<Map<String, Object>>();
            for (Bildirim b : sistem.bildirimleriGetir(hesap).reversed()) {
                String no = sistem.bildirimTakipNo(hesap, b);
                mesajlar.add(Map.of("metin", b.getMesaj(), "zaman", b.getZaman(),
                    "okundu", b.okunduMu(), "no", no == null ? "" : no));
            }
            panel.put("mesajlar", mesajlar);
            panel.put("bakiye", hesap.getBakiye());
        }
        panel.put("liste", liste);
        if (!takip.isBlank() && (kurye || takip.equals(dogrulanmis))) {
            Kargo k = kurye ? sistem.gorevBul(hesap, takip) : sistem.kargoBul(hesap, takip);
            var detay = kurye ? gorev(k, 0) : musteriDetayi(hesap, k);
            harita(detay, k, kurye);
            panel.put("detay", detay);
        }
        return panel;
    }

    private Map<String, Object> ozet(Kargo k) {
        var kart = new LinkedHashMap<String, Object>();
        kart.put("no", k.getTakipNumarasi());
        kart.put("durum", k.getGorunenDurum());
        kart.put("asama", k.getDurum().name());
        kart.put("kapali", k.kapandiMi());
        kart.put("sube", k.varisSubesi().toString());
        kart.put("tahmin", k.getTahminiTeslimat());
        kart.put("icerik", k.getIcerik());
        kart.put("kg", k.getAgirlikKg());
        var tahmin = akis.tahmin(k);
        if (tahmin != null) {
            kart.put("onceki", tahmin.onceki());
            kart.put("dakika", tahmin.dakika());
        }
        return kart;
    }

    private Map<String, Object> gorev(Kargo k, int sira) {
        var kart = ozet(k);
        kart.put("ad", k.getAlici().getAd());
        kart.put("adres", k.getAlici().getAdres());
        kart.put("telefon", k.getAlici().getTelefon());
        kart.put("sira", sira);
        kart.put("zimmet", k.zimmetli());
        kart.put("iade", sistem.iadeKargosuMu(k));
        kart.put("sorun", k.teslimatBasarisizMi());
        kart.put("deneme", k.getTeslimatDenemesi());
        kart.put("tutar", sistem.kasa().tutar(k));
        kart.put("bilgi", sistem.dagitim().bilgi(k));
        if (k.zimmetli()) kart.put("hedef", nokta(sistem.getRota(k).getLast()));
        return kart;
    }

    private Map<String, Object> musteriDetayi(Hesap hesap, Kargo k) {
        var kart = ozet(k);
        boolean alici = hesap.getTelefon().equals(k.getAlici().getTelefon());
        if (alici && !k.kapandiMi() && !k.iadedeMi()) kart.put("kod", k.getTeslimKodu());
        kart.put("tercih", k.getTeslimatTercihi().name());
        kart.put("degisebilir", alici && k.getDurum().dagitimOncesi() && !sistem.iadeKargosuMu(k));
        kart.put("puan", k.getPuan());
        kart.put("puanVer", alici && k.getDurum() == KargoDurumu.TESLIM_EDILDI && k.getPuan() == 0);
        var gecmis = new ArrayList<Map<String, String>>();
        for (KargoHareketi h : k.getHareketler().reversed()) {
            gecmis.add(Map.of("yer", h.getKonum(), "zaman", h.getZaman(), "metin", h.getAciklama()));
        }
        kart.put("gecmis", gecmis);
        return kart;
    }

    private double[] nokta(Konum konum) {
        var n = new YolRotasi.Nokta(konum);
        return new double[]{n.x(), n.y()};
    }

    private void harita(Map<String, Object> kart, Kargo k, boolean kurye) {
        List<Konum> rota = sistem.getRota(k);
        var sefer = akis.arac(k);
        if (sefer == null) {
            Konum yer = k.depoSubesi() != null ? k.depoSubesi().konum() : rota.get(k.getKonumSirasi());
            kart.put("konum", nokta(yer));
            return;
        }
        var konum = akis.konum(sefer);
        kart.put("konum", new double[]{konum.x, konum.y});
        kart.put("hareket", true);
        kart.put("bekliyor", sefer.bekliyor());
        var yol = akis.yollar().bul(sefer.hat());
        // Başka müşterinin teslimat adresini ve durak listesini paylaşma.
        if (yol != null && (kurye || sefer.k() == k)) kart.put("yol", yol.mobilCizgi());
        if (k.zimmetli()) kart.put("hedef", nokta(rota.getLast()));
    }
}
