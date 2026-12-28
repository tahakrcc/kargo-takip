import static org.junit.jupiter.api.Assertions.*;
import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Map;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class EvdenIadeTest {
    final KargoSistemi s = new KargoSistemi();
    final HesapServisi hs = new HesapServisi();
    final UygulamaVerisi veri = new UygulamaVerisi(s,hs);
    final Hesap h = hs.musteriBul("taha");
    final Hesap admin = hs.girisYap("admin","admin123");
    final Hesap ece = hs.kuryeHesabi(Kurye.ECE);
    final Hesap ali = hs.kuryeHesabi(Kurye.ALI);
    final Urun termos = s.getUrunler().get(2);
    final String neden = "Ürün hasarlı";
    final MobilIslemler mobil = new MobilIslemler(veri,null);

    @AfterEach void kapat() {
        s.akis().mobilBaglanti(false);
        SunumSaati.sifirla();
    }

    Siparis teslim() {
        h.paraYukle(2000,"Test");
        h.sepeteEkle(termos,2);
        h.sepeteEkle(s.getUrunler().get(1),1);
        var sip = s.sepettenSiparisOlustur(h,new Adres("Fırat","Çınar","11","5").toString());
        assertTrue(IadeSecimi.liste(s,sip).isEmpty());
        assertEquals("",veri.eceyeHazirla(admin));
        var no = sip.getTakipNumarasi();
        s.zimmetAl(ece,no);
        s.kuryeTeslimEt(ece,no,s.kargoBul(no).getTeslimKodu(),h.getAd());
        return sip;
    }

    String giris(String ad,String parola) {
        return (String)mobil.yanit(Map.of("islem","giris","ad",ad,"parola",parola,
            "eslesme",mobil.eslesme),"test").get("oturum");
    }

    @Test void mobilTalepOnayQrVeMagazaTeslimi() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var sip = teslim();
            int bakiye = h.getBakiye(), stok = termos.getStok();
            var musteri = giris("taha","fenerbahçe1907");
            var kurye = giris("ece","kurye123");
            var istek = Map.of("islem","iadeIste","oturum",musteri,"no",sip.getNumara(),
                "secim",termos.getId()+"-1","neden",neden);
            var panel = mobil.yanit(istek,"test");
            assertEquals(1,((List<?>)panel.get("iadeler")).size());
            var i = s.getIadeler().getFirst();
            assertEquals(1,h.getEnvanterAdet(termos));
            assertThrows(IllegalStateException.class,()->mobil.yanit(istek,"test"));
            assertNull(i.alimQr(h));
            assertTrue(s.iadeAlimlari(ece).isEmpty());
            assertThrows(IllegalArgumentException.class,()->s.evdenIadeOnayla(h,i.getNumara()));
            s.evdenIadeOnayla(admin,i.getNumara());
            assertEquals(IadeDurumu.ALIM_BEKLIYOR,i.getDurum());
            assertThrows(IllegalStateException.class,()->s.evdenIadeOnayla(admin,i.getNumara()));
            var gorev = mobil.yanit(Map.of("islem","panel","oturum",kurye),"test");
            assertEquals(1,((List<?>)gorev.get("alimlar")).size());
            assertTrue(s.iadeAlimlari(ali).isEmpty());
            assertFalse(gorev.toString().contains(i.alimQr(h)));
            assertNull(i.alimQr(ece));
            var musteriPanel = mobil.yanit(Map.of("islem","panel","oturum",musteri),"test");
            var kart = (Map<?,?>)((List<?>)musteriPanel.get("iadeler")).getFirst();
            assertTrue(kart.get("qr").toString().startsWith("iVBOR"));
            assertThrows(IllegalArgumentException.class,()->s.evdenIadeAl(ali,i.getNumara(),i.alimQr(h)));
            assertThrows(IllegalArgumentException.class,()->s.evdenIadeAl(ece,i.getNumara(),"yanlış"));
            var al = Map.of("islem","iadeAl","oturum",kurye,"no",i.getNumara(),"qr",i.alimQr(h));
            mobil.yanit(al,"test");
            assertNull(i.alimQr(h));
            assertTrue(s.iadeAlimlari(ece).isEmpty());
            assertEquals(IadeDurumu.KARGODA,i.getDurum());
            assertTrue(s.kargoBul(i.getTakipNumarasi()).zimmetli());
            assertThrows(IllegalArgumentException.class,()->mobil.yanit(al,"test"));
            assertEquals(bakiye,h.getBakiye());
            assertEquals(stok,termos.getStok());
            mobil.yanit(Map.of("islem","teslim","oturum",kurye,"no",i.getTakipNumarasi(),
                "alan","TK Mağaza İade Birimi"),"test");
            assertEquals(IadeDurumu.TAMAMLANDI,i.getDurum());
            assertEquals(bakiye+i.getIadeTutari(),h.getBakiye());
            assertEquals(stok+1,termos.getStok());
        });
    }

    @Test void sureIlkTeslimdenBaslarVeRetUrunuGeriVerir() {
        var sip = teslim();
        SunumSaati.dakika(14*24*60-1);
        s.kargoBul(sip.getTakipNumarasi()).notEkle("Ek bilgi");
        var i = s.iadeTalebiOlustur(h,sip.getNumara(),neden);
        assertEquals(0,h.getEnvanterAdet(termos));
        s.iadeReddet(new Gorevli("Görevli","05550001122"),i.getNumara());
        assertEquals(2,h.getEnvanterAdet(termos));
        assertFalse(IadeSecimi.liste(s,sip).isEmpty());
        SunumSaati.dakika(2);
        assertTrue(IadeSecimi.liste(s,sip).isEmpty());
        assertThrows(IllegalStateException.class,()->s.iadeTalebiOlustur(h,sip.getNumara(),neden));
    }

    @Test void parcaParcaIadedeToplamOdemeAsilmaz() {
        var sip = teslim();
        int bakiye = h.getBakiye();
        for (var urun : List.of(termos,s.getUrunler().get(1),termos)) {
            var i = s.iadeTalebiOlustur(h,sip.getNumara(),urun.getId()+"-1",neden);
            s.evdenIadeOnayla(admin,i.getNumara());
            var k = s.evdenIadeAl(ece,i.getNumara(),i.alimQr(h));
            s.kuryeTeslimEt(ece,k.getTakipNumarasi(),null,"TK Mağaza İade Birimi");
        }
        assertEquals(bakiye+sip.getGenelToplam(),h.getBakiye());
        assertTrue(new SatisRaporu(s,admin,0).urunler().isEmpty());
        h.envantereEkle(termos,2);
        assertTrue(IadeSecimi.liste(s,sip).isEmpty());
    }

    @Test void degisenAdresVeTamIndirimliUrununIadesi() {
        s.urunEkle(admin,"Kalem","Mavi",0.1,1,5);
        var kalem = s.getUrunler().getLast();
        s.yonetim().kuponAyarla(admin,"HEDIYE",100);
        h.sepeteEkle(kalem,1);
        h.sepeteEkle(termos,2);
        var sip = s.sepettenSiparisOlustur(h,new Adres("Fırat","Çınar","11","5").toString(),
            h.getSepetKutusu().paket(h.sepetTuru()),"HEDIYE");
        var k = s.siparisKabulEt(new Gorevli(admin.getAd(),admin.getTelefon()),sip.getNumara());
        var adres = new Adres("Fırat","Çınar","22","7").toString();
        var no = k.getTakipNumarasi();
        s.dagitim().adres(h,no,adres);
        s.depoIslemi(admin,k.cikisSubesi(),no,DepoIslemi.SEVK);
        s.depoIslemi(admin,k.varisSubesi(),no,DepoIslemi.VARIS);
        s.kuryeAta(admin,no,Kurye.ECE);
        s.zimmetAl(ece,no);
        s.kuryeTeslimEt(ece,no,k.getTeslimKodu(),h.getAd());
        var i = s.iadeTalebiOlustur(h,sip.getNumara(),kalem.getId()+"-1",neden);
        assertEquals(0,i.getIadeTutari());
        s.evdenIadeOnayla(admin,i.getNumara());
        var panel = new MobilPanel(s).getir(ece,"","");
        var al = (Map<?,?>)((List<?>)panel.get("alimlar")).getFirst();
        assertEquals(adres,al.get("adres"));
        var donus = s.evdenIadeAl(ece,i.getNumara(),i.alimQr(h));
        s.kuryeTeslimEt(ece,donus.getTakipNumarasi(),null,"TK Mağaza İade Birimi");
        assertEquals(IadeDurumu.TAMAMLANDI,i.getDurum());
        assertEquals(5,kalem.getStok());
    }

    @Test void yenidenYuklemedeAtamaVeQrKorunur() throws Exception {
        var sip = teslim();
        var diger = hs.kullaniciOlustur(admin,"deniz","demo123","Deniz Kaya","05004400303",HesapRolu.MUSTERI);
        assertThrows(IllegalArgumentException.class,()->s.iadeTalebiOlustur(diger,sip.getNumara(),neden));
        var i = s.iadeTalebiOlustur(h,sip.getNumara(),neden);
        s.evdenIadeOnayla(admin,i.getNumara());
        assertNull(i.alimQr(diger));
        var kopya = VeriDeposu.oku(new ByteArrayInputStream(BulutKaydi.yaz(veri)));
        var kurye = kopya.getHesapServisi().kuryeHesabi(Kurye.ECE);
        var sistem = kopya.getKargoSistemi();
        assertEquals(1,sistem.iadeAlimlari(kurye).size());
        sistem.evdenIadeAl(kurye,i.getNumara(),i.alimQr(h));
    }
}
