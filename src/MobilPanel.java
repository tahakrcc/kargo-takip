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
        panel.put("saat", SunumSaati.simdi().getHour());
        panel.put("hava", sistem.sim().hava());
        boolean kurye = hesap.getRol() == HesapRolu.KURYE;
        panel.put("kurye", kurye);
        var liste = new ArrayList<Map<String, Object>>();
        if (kurye) {
            panel.put("alimlar",sistem.iadeAlimlari(hesap).stream().map(i -> Map.of(
                "no",i.getNumara(),"ad",i.getSiparis().getHesap().getAd(),"adres",sistem.iadeAdresi(i.getSiparis()),
                "urun",i.ozet(),"siparis",i.getSiparis().getNumara())).toList());
            panel.put("kuyrukAd",BulutKaydi.ozet(hesap.getKullaniciAdi()+"|"+hesap.getTelefon()+"|"+hesap.getKurye().plaka()));
            panel.put("arac", hesap.getKurye().toString());
            var yuk=YukPlani.olustur(sistem,hesap.getKurye());
            panel.put("doluluk",yuk.doluluk());
            panel.put("yuk",yuk.yerler().stream().filter(y->y.k().zimmetli()).map(y->
                Map.of("no",y.k().getTakipNumarasi(),"bolme",y.bolme(),"ust",y.ust(),"yer",y.etiket())).toList());
            panel.put("plan",RotaPlani.ozet(sistem,hesap.getKurye()));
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
            panel.put("iadeler",sistem.getIadeler(hesap).reversed().stream().map(i -> iadeKarti(hesap,i)).toList());
            panel.put("secenekler",sistem.getSiparisler(hesap).reversed().stream()
                .flatMap(s -> IadeSecimi.liste(sistem,s).stream()).map(o -> Map.of(
                    "siparis",o.siparis().getNumara(),"secim",o.kod(),"urun",o.ozet(),
                    "adres",sistem.iadeAdresi(o.siparis()),"son",o.tarih(),"tutar",o.tutar())).toList());
            panel.put("bakiye", hesap.getBakiye());
        }
        panel.put("liste", liste);
        if (!takip.isBlank() && (kurye || takip.equals(dogrulanmis))) {
            Kargo k = kurye ? sistem.gorevBul(hesap, takip) : sistem.kargoBul(hesap, takip);
            if(kurye && k.zimmetli()) akis.secilenPaket.put(hesap.getKurye(),k.getTakipNumarasi());
            var detay = kurye ? gorev(k, 0) : musteriDetayi(hesap, k);
            harita(detay, k, kurye);
            panel.put("detay", detay);
        }
        return panel;
    }

    private Map<String,Object> iadeKarti(Hesap h,IadeTalebi i) {
        var kart = new LinkedHashMap<String,Object>();
        kart.put("no",i.getNumara());
        kart.put("siparis",i.getSiparis().getNumara());
        kart.put("urun",i.ozet());
        kart.put("tutar",i.getIadeTutari());
        kart.put("durum",i.getDurum().getBaslik());
        kart.put("takip",i.getTakipNumarasi());
        String kod = i.alimQr(h);
        if (kod != null) {
            kart.put("qr",png(new TakipKaresi(kod,true).resim()));
            kart.put("kurye",i.kurye().ad());
            kart.put("adres",sistem.iadeAdresi(i.getSiparis()));
        }
        return kart;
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

    static String surum(Kargo k){
        var kayit=k.getHareketler();
        return kayit.getFirst().getZamanDegeri()+"-"+kayit.size()+"-"+k.zimmetler().size();
    }
    private Map<String, Object> gorev(Kargo k, int sira) {
        var kart = ozet(k);
        kart.put("ad", k.getAlici().getAd());
        kart.put("adres", k.getAlici().getAdres());
        kart.put("telefon", k.getAlici().getTelefon());
        kart.put("sira", sira);
        kart.put("surum",surum(k));
        kart.put("zimmet", k.zimmetli());
        kart.put("iade", sistem.iadeKargosuMu(k));
        kart.put("sorun", k.teslimatBasarisizMi());
        kart.put("deneme", k.getTeslimatDenemesi());
        kart.put("tutar", sistem.kasa().tutar(k));
        if(k.zimmetli() && k.dolapGoz()>0) kart.put("goz",k.dolapGoz());
        kart.put("bilgi", sistem.dagitim().bilgi(k));
        if (k.zimmetli()) kart.put("hedef", nokta(sistem.getRota(k).getLast()));
        return kart;
    }

    private String png(java.awt.image.BufferedImage resim) {
        var veri = new java.io.ByteArrayOutputStream();
        try {
            javax.imageio.ImageIO.write(resim, "png", veri);
            return java.util.Base64.getEncoder().encodeToString(veri.toByteArray());
        } catch (java.io.IOException hata) {
            throw new IllegalStateException("QR görseli hazırlanamadı.", hata);
        }
    }

    private Map<String, Object> musteriDetayi(Hesap hesap, Kargo k) {
        var kart = ozet(k);
        boolean alici = hesap.getTelefon().equals(k.getAlici().getTelefon());
        if (alici && !k.kapandiMi() && !k.iadedeMi()) kart.put("kod", k.getTeslimKodu());
        var paket=k.getPaket();
        kart.put("olcu",java.util.List.of(paket.en(),paket.boy(),paket.yukseklik()));
        if(k.getKurye()!=null && k.zimmetli()){
            kart.put("kuryeAdi",k.getKurye().ad().split(" ")[0]);
            kart.put("arac",k.getKurye().arac());
        }
        kart.put("paketQr", png(KargoEtiketi.paket(k.getTakipNumarasi())));
        String teslim = sistem.teslimQr(hesap, k);
        if (teslim != null) kart.put("teslimQr", png(new TakipKaresi(teslim, true).resim()));
        if(alici && !k.kapandiMi() && !k.iadedeMi()){
            kart.put("dolap",sistem.dagitim().dolapta(k));
            kart.put("goz",k.dolapGoz());
            kart.put("hazir",sistem.dagitim().hazir(k));
            kart.put("dolapSec",!sistem.dagitim().dolapta(k) && sistem.kasa().tutar(k)==0 && !sistem.iadeKargosuMu(k)
                && (k.getDurum().dagitimOncesi() || k.zimmetli() && !k.teslimatBasarisizMi()));
        }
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
        kart.put("gps", akis.telefonKonumu(sefer) != null);
        kart.put("bekliyor", sefer.bekliyor());
        var yol = akis.yollar().bul(sefer.hat());
        // Başka müşterinin teslimat adresini ve durak listesini paylaşma.
        if (yol != null && (kurye || sefer.k() == k)) kart.put("yol", yol.mobilCizgi());
        if (k.zimmetli()) kart.put("hedef", nokta(rota.getLast()));
    }
}
