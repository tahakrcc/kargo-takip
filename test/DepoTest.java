import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DepoTest {
    private final KargoSistemi s = new KargoSistemi();
    private final HesapServisi servis = new HesapServisi();
    private final Hesap admin = servis.girisYap("admin","admin123");
    private final Hesap ece = servis.girisYap("ece","kurye123");
    private final Hesap ali = servis.girisYap("ali","kurye123");
    private final Hesap musteri = servis.musteriBul("taha");
    private final Kargo k = s.kargoBul("TK-1001");
    private final String no = k.getTakipNumarasi();
    private final Sube sube = k.varisSubesi();

    private void hazirla() {
        s.depoIslemi(admin,sube,no,DepoIslemi.VARIS);
        s.kuryeAta(admin,no,ece.getKurye());
    }

    @Test void subelerArasiTransferVeTekrarOkutma() {
        var g = new Gorevli("Faruk","05550000001");
        var yeni = s.kargoOlustur(g,k.getGonderici(),new Alici("Deniz","05550000002",
            "Fırat Mahallesi Çınar Sokak No 9 / Battalgazi / Malatya"),"Kutu",1.4);
        String barkod = "takip/" + yeni.getTakipNumarasi();
        Sube a = Sube.YESILYURT, b = Sube.BATTALGAZI;
        s.depoIslemi(admin,a,barkod,DepoIslemi.KABUL);
        assertEquals(a,yeni.cikisSubesi());
        assertEquals(1.4,s.depo(admin,a).agirlik(),0.001);
        assertThrows(IllegalStateException.class,()->s.depoIslemi(admin,a,barkod,DepoIslemi.KABUL));
        assertThrows(IllegalArgumentException.class,()->s.depoIslemi(admin,b,barkod,DepoIslemi.SEVK));
        s.depoIslemi(admin,a,barkod,DepoIslemi.SEVK);
        assertTrue(s.depo(admin,a).stok().isEmpty());
        assertTrue(s.depo(admin,b).gelen().contains(yeni));
        assertEquals(a,yeni.zimmetler().getLast().sube());
        assertThrows(IllegalArgumentException.class,()->s.depoIslemi(admin,a,barkod,DepoIslemi.VARIS));
        s.depoIslemi(admin,b,barkod,DepoIslemi.VARIS);
        assertThrows(IllegalStateException.class,()->s.depoIslemi(admin,b,barkod,DepoIslemi.VARIS));
        assertTrue(s.depo(admin,b).stok().contains(yeni));
        assertEquals(b,yeni.zimmetler().getLast().sube());
    }

    @Test void kuryeVeMusteriYetkileri() {
        hazirla();
        assertThrows(IllegalArgumentException.class,()->s.depo(ece,sube));
        assertThrows(IllegalArgumentException.class,()->s.depoIslemi(musteri,sube,no,DepoIslemi.VARIS));
        assertThrows(IllegalArgumentException.class,()->s.gorevler(admin));
        assertThrows(IllegalArgumentException.class,()->s.getSiparisler(ali));
        assertThrows(IllegalArgumentException.class,()->s.kargoBul(ali,no,""));
        assertThrows(IllegalArgumentException.class,()->s.yonetim().talepler(ece));
        assertThrows(IllegalArgumentException.class,()->s.zimmetAl(ali,no));
        assertTrue(s.kargolariGetir(ali).isEmpty());
        assertEquals(1,s.gorevler(ece).size());
        assertThrows(IllegalStateException.class,()->s.kuryeTeslimEt(ece,no,"1234","Taha"));
        assertThrows(UnsupportedOperationException.class,()->k.zimmetler().clear());
    }

    @Test void kuryeDegisimiVeTeslim() {
        hazirla();
        assertTrue(s.depo(admin,sube).stok().contains(k));
        s.kuryeAta(admin,no,ali.getKurye());
        assertTrue(s.gorevler(ece).isEmpty());
        s.zimmetAl(ali,no);
        assertFalse(s.depo(admin,sube).stok().contains(k));
        assertTrue(s.depo(admin,sube).sahada().contains(k));
        assertThrows(IllegalStateException.class,()->s.zimmetAl(ali,no));
        assertThrows(IllegalStateException.class,()->s.kuryeAta(admin,no,ece.getKurye()));
        assertThrows(IllegalStateException.class,()->servis.ekipDuzenle(admin,s,ali.getKurye(),null));
        assertThrows(IllegalArgumentException.class,()->s.kuryeTeslimEt(ece,no,"1234","Taha"));
        assertThrows(IllegalArgumentException.class,()->s.kuryeTeslimEt(ali,no,"1111","Taha"));
        s.kuryeTeslimEt(ali,no,"1234","Taha");
        assertFalse(k.zimmetli());
        assertTrue(s.gorevler(ali).isEmpty());
        assertEquals(ali.getAd(),k.zimmetler().getLast().yapan());
        assertThrows(IllegalArgumentException.class,()->s.kuryeTeslimEt(ali,no,"1234","Taha"));
    }

    @Test void geriAlimVeYeniZimmet() {
        hazirla();
        s.zimmetAl(ece,no);
        assertThrows(IllegalStateException.class,()->s.depoIslemi(admin,sube,no,DepoIslemi.GERI_AL));
        s.kuryeTeslimEdemedi(ece,no,"Alıcı evde yok");
        assertTrue(k.zimmetli());
        s.depoIslemi(admin,sube,no,DepoIslemi.GERI_AL);
        assertNull(k.getKurye());
        assertEquals(1,k.getTeslimatDenemesi());
        s.kuryeAta(admin,no,ali.getKurye());
        s.zimmetAl(ali,no);
        s.kuryeTeslimEdemedi(ali,no,"Tekrar yok");
        assertThrows(IllegalStateException.class,()->s.kuryeYenidenDene(ali,no));
        s.depoIslemi(admin,sube,no,DepoIslemi.GERI_AL);
        assertEquals(TeslimatTercihi.SUBEDEN,k.getTeslimatTercihi());
        assertFalse(k.atanabilir());
        assertTrue(s.depo(admin,sube).stok().contains(k));
    }

    @Test void yenidenAcilincaZimmetKorunur(@TempDir Path dizin) throws Exception {
        hazirla();
        s.zimmetAl(ece,no);
        VeriDeposu dosya = new VeriDeposu(dizin.resolve("veri.dat"));
        dosya.kaydet(new UygulamaVerisi(s,servis));
        var v = dosya.yukle();
        Hesap h = v.getHesapServisi().girisYap("ece","kurye123");
        Kargo ayni = v.getKargoSistemi().gorevler(h).getFirst();
        assertTrue(ayni.zimmetli());
        assertEquals(k.zimmetler(),ayni.zimmetler());
        v.getKargoSistemi().kuryeTeslimEt(h,no,"1234","Taha");
        assertTrue(ayni.kapandiMi());
    }

    @Test void varisDeposundaSubeTercihiAtamayiKapatir() {
        hazirla();
        s.teslimatTercihiDegistir(musteri,no,k.getTakipKodu(),TeslimatTercihi.SUBEDEN);
        assertTrue(s.gorevler(ece).isEmpty());
        assertTrue(k.getSubeBeklemeBilgisi().contains("3 gün"));
        assertTrue(s.depo(admin,sube).stok().contains(k));
        assertThrows(IllegalArgumentException.class,()->s.zimmetAl(ece,no));
        assertThrows(IllegalStateException.class,()->s.kuryeAta(admin,no,ali.getKurye()));
    }

    @Test void ilceSecimiOtomatikSubeninOnuneGecer() {
        var adres = new Adres("Fırat","Menekşe","11","3");
        assertEquals(Sube.BATTALGAZI,Sube.adresten(adres.toString()));
        for (Sube ilce : Sube.values()) {
            var yer = adres.subeIle(ilce);
            assertTrue(Adres.gecerli(yer));
            assertEquals(ilce,Sube.adresten(yer));
        }
    }

    @Test void yeniKuryeHesabiVeEkipGuncelleme() {
        Kurye ilk = new Kurye("Deniz Test","Araç","44AB103");
        Kurye yeni = new Kurye("Deniz Test","Araç","44AB104");
        servis.ekipDuzenle(admin,s,null,ilk);
        Hesap h = servis.kuryeHesabiAc(admin,s,ilk,"deniz","test","05550000088");
        assertThrows(IllegalArgumentException.class,()->servis.kuryeHesabiAc(admin,s,ilk,"deniz2","test","05550000099"));
        servis.ekipDuzenle(admin,s,ilk,yeni);
        assertEquals(yeni,h.getKurye());
        servis.ekipDuzenle(admin,s,yeni,null);
        assertThrows(IllegalArgumentException.class,()->servis.girisYap("deniz","test"));
    }
}
