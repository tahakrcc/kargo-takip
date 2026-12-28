import static org.junit.jupiter.api.Assertions.*;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class OtomasyonTest {
    private final KargoSistemi sistem = new KargoSistemi();
    private final HesapServisi servis = new HesapServisi();
    private final Hesap kimden = servis.musteriBul("taha");
    private final Hesap kime = new Hesap("deniz","test","Deniz Kaya","05551112345",HesapRolu.MUSTERI);
    private final Hesap admin = new Hesap("yonetici","test","Yönetici","05550000005",HesapRolu.YONETICI);
    private final Gorevli gorevli = new Gorevli("Görevli","05550000004");
    private final Urun urun = sistem.getUrunler().getFirst();
    private final String ev = new Adres("Fırat","Çınar","11","5").toString();
    private final String is = new Adres("Battalgazi","İnönü Caddesi","3A","").toString();

    private GonderiTalebi gonder(OdemeTipi tip) {
        kimden.envantereEkle(urun,1);
        return sistem.gonderiTalebiOlustur(kimden,kime,urun,1,"",tip);
    }

    @Test
    void binaAdiSiparisteVeAdresDefterindeKorunur() {
        var adres = new Adres("Çınar","1234sokak","Güneş Apartmanı ","15");
        assertEquals("1234 sokak",adres.sokak());
        assertEquals("Güneş Apartmanı",adres.bina());
        assertEquals(adres,Adres.ayir(adres.toString()));
        for (var sube : Sube.values()) {
            String yer = adres.subeIle(sube);
            assertEquals(adres,Adres.ayir(yer));
            assertEquals(sube,Sube.adresten(yer));
        }
        kimden.adresEkle(adres.toString());
        kimden.sepeteEkle(urun,1);
        var siparis = sistem.sepettenSiparisOlustur(kimden,kimden.sepetAdresi());
        assertEquals(adres,Adres.ayir(siparis.getAlici().getAdres()));
    }

    @Test
    void daireIstegeBagliVeNumaralarKontrollu() {
        for (String bina : List.of("Güneş Sitesi A Blok","12A","7")) {
            var adres = new Adres("Fırat","Çınar",bina,"");
            assertEquals(adres,Adres.ayir(adres.toString()));
        }
        assertEquals("15",Adres.ayir("Fırat Mahallesi Çınar Sokak No 12A/15").daire());
        for (String bina : List.of("","0","-1","123456","***","<b>Ev</b>"))
            assertThrows(IllegalArgumentException.class,()->new Adres("Fırat","Çınar",bina,""));
        for (String daire : List.of("0","-1","ABC"))
            assertThrows(IllegalArgumentException.class,()->new Adres("Fırat","Çınar","Çınar Apt.",daire));
    }

    @Test
    void adresAlanlariVeTekrarSiparis() {
        assertEquals("5",Adres.ayir(ev).daire());
        assertEquals(is,Adres.ayir(is).toString());
        assertFalse(Adres.gecerli("asdasdasdasdasdasdasdasdasdasd"));
        assertFalse(Adres.gecerli("Fırat Mahallesi Çınar Sokak No 0"));
        assertThrows(IllegalArgumentException.class,()->new Adres("","Sedir","4",""));
        kimden.adresEkle(ev);
        kimden.adresEkle(is);
        kimden.varsayilanSec(is);
        assertEquals(is,kimden.sepetAdresi());
        kimden.sepeteEkle(urun,1);
        var siparis = sistem.sepettenSiparisOlustur(kimden,ev,urun.getKutu().paket(new EkspresKargo()),"");
        sistem.tekrarSepeteEkle(kimden,siparis.getNumara());
        assertEquals(ev,kimden.sepetAdresi());
        assertInstanceOf(EkspresKargo.class,kimden.sepetTuru());
        assertEquals(siparis.getKargoUcreti(),sistem.sepetKargo(kimden));
        kimden.sepettenCikar(urun);
        assertEquals(is,kimden.sepetAdresi());
        kimden.adresSil(is);
        assertEquals(ev,kimden.varsayilanAdres());
    }

    @Test
    void aliciAdresiOnaylamadanOdemeYok() {
        var t = gonder(OdemeTipi.ALICI);
        assertThrows(IllegalStateException.class,()->sistem.gonderiKabulEt(gorevli,t.getNumara()));
        assertTrue(t.onayOzeti(ev).contains("Eksik bakiye"));
        assertThrows(IllegalArgumentException.class,()->sistem.aliciOnayla(kime,t.getNumara(),ev));
        kime.paraYukle(500,"Yükleme");
        assertThrows(IllegalArgumentException.class,()->sistem.aliciOnayla(kime,t.getNumara(),"yanlış"));
        assertEquals(500,kime.getBakiye());
        assertFalse(t.onayOzeti(ev).contains(kimden.getTelefon()));
        sistem.aliciOnayla(kime,t.getNumara(),ev);
        assertThrows(IllegalStateException.class,()->sistem.aliciOnayla(kime,t.getNumara(),is));
        assertEquals(500-t.getUcret(),kime.getBakiye());
        var k = sistem.gonderiKabulEt(gorevli,t.getNumara());
        assertEquals(ev,k.getAlici().getAdres());
        assertFalse(sistem.fisMetni(kimden,k.getTakipNumarasi(),k.getTakipKodu()).contains(ev));
        assertTrue(sistem.fisMetni(kime,k.getTakipNumarasi(),k.getTakipKodu()).contains(ev));
    }

    @Test
    void pesinOdemeRetVeIptaldeGeriDoner() {
        int bakiye = kimden.getBakiye();
        var t = gonder(OdemeTipi.GONDERICI);
        assertEquals(GonderiDurumu.ALICI_ONAYI,t.getDurum());
        assertEquals(bakiye-t.getUcret(),kimden.getBakiye());
        sistem.aliciReddet(kime,t.getNumara());
        assertThrows(IllegalStateException.class,()->sistem.aliciReddet(kime,t.getNumara()));
        assertEquals(bakiye,kimden.getBakiye());
        assertEquals(1,kimden.getEnvanterAdet(urun));
        sistem.iptalEt(kimden,gonder(OdemeTipi.GONDERICI).getNumara());
        assertEquals(bakiye,kimden.getBakiye());
        var son = gonder(OdemeTipi.GONDERICI);
        sistem.aliciOnayla(kime,son.getNumara(),ev);
        assertEquals(0,kime.getBakiye());
        sistem.gonderiReddet(gorevli,son.getNumara());
        assertEquals(bakiye,kimden.getBakiye());
        assertEquals(3,kimden.getEnvanterAdet(urun));
    }

    @Test
    void kuponSadeceHedefHesabaUygulanir() {
        var y = sistem.yonetim();
        y.kuponAyarla(admin,"YAZ",20);
        y.kuponAyarla(admin,"OZEL",25,kime);
        assertEquals(1,y.uygunKuponlar(kimden).size());
        assertEquals(2,y.uygunKuponlar(kime).size());
        assertEquals(25,y.indirim(kime,"ozel",100));
        kimden.sepeteEkle(urun,1);
        int once = kimden.getBakiye();
        assertThrows(IllegalArgumentException.class,()->sistem.sepettenSiparisOlustur(kimden,ev,Paket.standart(),"OZEL"));
        assertEquals(once,kimden.getBakiye());
        assertFalse(kimden.sepetBosMu());
        y.kuponAyarla(admin,"OZEL",0);
        assertFalse(y.uygunKuponlar(kime).containsKey("OZEL"));
    }

    @Test
    void sadeceGelecekRandevular() {
        var simdi = LocalDateTime.of(2026,12,22,12,0);
        var bugun = simdi.toLocalDate();
        assertEquals(List.of(15,18),Randevu.saatler(bugun,simdi));
        assertEquals(List.of(9,12),Randevu.saatler(bugun.plusDays(14),simdi));
        assertEquals(bugun.plusDays(1),Randevu.gunler(simdi.plusHours(6)).getFirst());
        assertFalse(Randevu.gunler(simdi).contains(bugun.plusDays(15)));
    }

    @Test
    void kuryeOnerisiBildirimVeDestek() {
        var ilk = sistem.kuryeOner(admin);
        sistem.kuryeAta(admin,"TK-1001",ilk);
        assertNotEquals(ilk,sistem.kuryeOner(admin));
        assertThrows(IllegalArgumentException.class,()->sistem.kuryeOner(kimden));
        kimden.sepeteEkle(urun,1);
        var s = sistem.sepettenSiparisOlustur(kimden,ev);
        var k = sistem.siparisKabulEt(gorevli,s.getNumara());
        var b = sistem.bildirimleriGetir(kimden).stream().filter(m -> m.getMesaj().contains(k.getTakipNumarasi())).findFirst().orElseThrow();
        assertNull(sistem.bildirimTakipNo(kime,b));
        assertEquals(k.getTakipNumarasi(),sistem.bildirimTakipNo(kimden,b));
        assertThrows(IllegalArgumentException.class,()->sistem.kargoBul(kimden,k.getTakipNumarasi(),""));
        assertThrows(IllegalArgumentException.class,()->sistem.yonetim().talepAc(kime,s,"Teslimat sorusu"));
        sistem.yonetim().talepAc(kimden,s,"Teslimat sorusu");
        var metin = sistem.yonetim().talepler(admin).getFirst().toString();
        assertTrue(metin.contains(s.getNumara()) && metin.contains(k.getTakipNumarasi()) && metin.contains(urun.getAd()));
    }

    @Test
    void stokVeHacimSiniri() {
        kimden.envantereEkle(urun,3);
        assertEquals(3,kimden.gonderilebilirAdet(urun));
        urun.kutuAyarla(new Kutu(40,40,40,true));
        assertEquals(1,kimden.gonderilebilirAdet(urun));
        assertThrows(IllegalArgumentException.class,()->sistem.gonderiTalebiOlustur(kimden,kime,urun,2,"",OdemeTipi.ALICI,Paket.standart()));
        assertEquals(3,kimden.getEnvanterAdet(urun));
    }

    @Test
    void kayitSonrasiAdresKuponVeBekleyenTalepKorunur(@org.junit.jupiter.api.io.TempDir java.nio.file.Path klasor)
            throws java.io.IOException {
        var depo = new VeriDeposu(klasor.resolve("gecici.dat"));
        kimden.adresEkle(ev);
        kimden.adresEkle(is);
        kimden.varsayilanSec(is);
        sistem.yonetim().kuponAyarla(admin,"KIS",12,kimden);
        var t = gonder(OdemeTipi.GONDERICI);
        depo.kaydet(new UygulamaVerisi(sistem,servis));
        var veri = depo.yukle();
        var h = veri.getHesapServisi().musteriBul("taha");
        var yeni = veri.getKargoSistemi();
        assertEquals(is,h.varsayilanAdres());
        assertEquals(12,yeni.yonetim().indirim(h,"KIS",100));
        assertTrue(yeni.yonetim().uygunKuponlar(kime).isEmpty());
        assertEquals(GonderiDurumu.ALICI_ONAYI,yeni.getGonderiler(h).getFirst().getDurum());
        yeni.iptalEt(h,t.getNumara());
        assertEquals(2500,h.getBakiye());
    }
}
