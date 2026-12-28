import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class GorselAkisTest {
    private final KargoSistemi sistem = new KargoSistemi();
    private final HesapServisi hesaplar = new HesapServisi();
    private final Hesap admin = hesaplar.girisYap("admin","admin123");
    private final Kargo k = sistem.kargoBul("TK-1001");

    @Test void otomatikTemaYalnizGeceKoyudur(){
        assertFalse(Tema.karanlik(0,23));
        assertTrue(Tema.karanlik(1,10));
        assertTrue(Tema.karanlik(2,6));
        assertFalse(Tema.karanlik(2,7));
        assertFalse(Tema.karanlik(2,18));
        assertTrue(Tema.karanlik(2,19));
    }

    @Test void gecikmeSayaciBildirimiTuketmez(){
        var son=k.sonSaat();
        assertFalse(k.gecikti(son));
        assertTrue(k.gecikti(son.plusSeconds(1)));
        assertTrue(k.gecikmeVar(son.plusSeconds(1)));
        assertTrue(k.gecikti(son.plusSeconds(2)));
        assertFalse(k.gecikmeVar(son.plusSeconds(2)));
    }

    @Test void planGercekRafiGosterir(){
        var sube=k.varisSubesi();
        var raflar=sistem.raflar();
        sistem.depoIslemi(admin,sube,k.getTakipNumarasi(),DepoIslemi.VARIS);
        raflar.tasi(admin,k.getTakipNumarasi(),"J-10");
        var plan=raflar.plan(sistem.depo(admin,sube));
        assertSame(k,plan.get("J-10"));
        assertEquals(raflar.adet(sube),plan.size());
        assertEquals("A-01",raflar.kod(0));
        assertEquals("Z-10",raflar.kod(259));
    }

    @Test void kutuYalnizOnayliTeslimdenSonraAcilir(){
        var alici=hesaplar.girisYap("taha","fenerbahçe1907");
        var kurye=hesaplar.girisYap("ece","kurye123");
        String no=k.getTakipNumarasi();
        sistem.depoIslemi(admin,k.varisSubesi(),no,DepoIslemi.VARIS);
        sistem.kuryeAta(admin,no,Kurye.ECE);
        sistem.zimmetAl(kurye,no);
        var mobil=new MobilPanel(sistem);
        var once=(Map<?,?>)mobil.getir(alici,no,no).get("detay");
        assertNotNull(once.get("teslimQr"));
        assertEquals("DAGITIMDA",once.get("asama"));
        assertEquals("Ece",once.get("kuryeAdi"));
        assertFalse(once.containsKey("adres"));
        sistem.kuryeTeslimEt(kurye,no,sistem.teslimQr(alici,k),alici.getAd());
        var sonra=(Map<?,?>)mobil.getir(alici,no,no).get("detay");
        assertEquals("TESLIM_EDILDI",sonra.get("asama"));
        assertEquals(once.get("paketQr"),sonra.get("paketQr"));
        assertFalse(sonra.containsKey("urunResmi"));
        assertNull(sonra.get("teslimQr"));
        assertNull(sonra.get("kod"));
    }
}
