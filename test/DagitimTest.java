import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class DagitimTest {
    final KargoSistemi s = new KargoSistemi();
    final HesapServisi hesaplar = new HesapServisi();
    final Hesap ece = hesaplar.girisYap("ece","kurye123");
    final Hesap admin = hesaplar.girisYap("admin","admin123");
    final Gorevli g = new Gorevli("Personel","05550000001");

    @AfterEach void kapat() { SunumSaati.sifirla(); }

    @Test void kuryeZorunluVeIkiDenemedenSonraSubede() {
        var no = "TK-1001";
        var k = s.kargoBul(no);
        s.kargoIlerlet(g,no);
        assertThrows(IllegalStateException.class, () -> s.kargoIlerlet(g,no));
        assertEquals(KargoDurumu.VARIS_SUBESINDE,k.getDurum());
        s.kuryeAta(admin,no,s.kuryeOner(admin));
        assertThrows(IllegalStateException.class, () -> s.kargoIlerlet(g,no));
        s.zimmetAl(ece,no);
        s.teslimEdilemedi(g,no,"Alıcı evde yok");
        s.yenidenDagitimaCikar(g,no);
        s.teslimEdilemedi(g,no,"Alıcı evde yok");
        assertEquals(2,k.getTeslimatDenemesi());
        assertThrows(IllegalStateException.class, () -> s.yenidenDagitimaCikar(g,no));
        s.depoIslemi(admin,k.varisSubesi(),no,DepoIslemi.GERI_AL);
        assertTrue(k.getSubeBeklemeBilgisi().contains("3 gün"));
        assertThrows(IllegalStateException.class, () -> s.yenidenDagitimaCikar(g,no));
        s.kargoIlerlet(g,no,k.getTeslimKodu());
        assertEquals(KargoDurumu.TESLIM_EDILDI,k.getDurum());
    }

    @Test void basarisizIadeDigerleriniEngellemez() {
        var h = hesaplar.musteriBul("taha");
        var urun = s.getUrunler().getFirst();
        h.sepeteEkle(urun,1);
        var sip = s.sepettenSiparisOlustur(h,new Adres("Fırat","Çınar","5","").toString());
        var k = s.siparisKabulEt(g,sip.getNumara());
        String no = k.getTakipNumarasi();
        s.kuryeAta(admin,no,s.kuryeOner(admin));
        s.kargoIlerlet(g,no);
        s.kargoIlerlet(g,no);
        s.zimmetAl(ece,no);
        s.kargoIlerlet(g,no,k.getTeslimKodu());
        var i = s.iadeTalebiOlustur(h,sip.getNumara(),"Hasarlı ürün");
        var donus = s.iadeKabulEt(g,i.getNumara());
        String ref = donus.getTakipNumarasi();
        s.kuryeAta(admin,ref,s.kuryeOner(admin));
        s.kargoIlerlet(g,ref);
        s.kargoIlerlet(g,ref);
        s.zimmetAl(ece,ref);
        s.teslimEdilemedi(g,ref,"Mağaza kapalı");
        var diger = s.kargoOlustur(g,k.getGonderici(),k.getAlici(),"Kitap");
        int bakiye = h.getBakiye();
        s.gunIlerlet(admin,1);
        assertEquals(KargoDurumu.TRANSFERDE,diger.getDurum());
        assertTrue(donus.teslimatBasarisizMi());
        s.yenidenDagitimaCikar(g,ref);
        s.teslimEdilemedi(g,ref,"Mağaza kapalı");
        s.depoIslemi(admin,donus.varisSubesi(),ref,DepoIslemi.GERI_AL);
        s.gunIlerlet(admin,5);
        assertTrue(donus.magazaTeslimiBekliyor());
        assertEquals(bakiye,h.getBakiye());
        s.kargoIlerlet(g,ref);
        assertEquals(bakiye+i.getIadeTutari(),h.getBakiye());
        assertThrows(IllegalStateException.class,()->s.kargoIlerlet(g,ref));
        assertEquals(50,urun.getStok());
    }

    @Test void rotaAdreseGoreDegisir() {
        var ilk = s.kargoBul("TK-1001");
        var k = s.kargoOlustur(g,ilk.getGonderici(),new Alici("Deniz","05550000008",
            "İnönü Mahallesi Çınar Sokak No 11 / Yeşilyurt / Malatya"),"Kitap");
        assertEquals(Sube.YESILYURT,k.varisSubesi());
        assertNotEquals(s.getRota(ilk).getLast().getBoylam(),s.getRota(k).getLast().getBoylam());
        var farkli = s.kargoOlustur(g,ilk.getGonderici(),new Alici("Deniz","05550000008",
            "İnönü Mahallesi Çınar Sokak No 12 / Yeşilyurt / Malatya"),"Kitap");
        assertNotEquals(s.getRota(k).getLast().getEnlem(),s.getRota(farkli).getLast().getEnlem());
    }
}
