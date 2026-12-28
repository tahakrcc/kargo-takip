import org.junit.jupiter.api.Test;
import java.io.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class BulutKaydiTest {
    private final UygulamaVerisi veri = new UygulamaVerisi(new KargoSistemi(),new HesapServisi());

    @Test void parolaGizlenirVeEskiOturumYeniKayittaCalisir() throws IOException {
        var mobil = new MobilIslemler(veri,null);
        var oturum = mobil.yanit(Map.of("islem","giris","ad","ece","parola","kurye123",
            "eslesme",mobil.eslesme),"test").get("oturum").toString();
        byte[] ham = BulutKaydi.yaz(veri);
        assertFalse(new String(ham,java.nio.charset.StandardCharsets.ISO_8859_1).contains("kurye123"));
        var kopya = VeriDeposu.oku(new ByteArrayInputStream(ham));
        assertThrows(IllegalArgumentException.class,()->kopya.getHesapServisi().girisYap("ece","yanlis"));
        assertEquals(HesapRolu.KURYE,kopya.getHesapServisi().girisYap("ece","kurye123").getRol());
        mobil.yenile(kopya);
        assertEquals(true,mobil.yanit(Map.of("islem","panel","oturum",oturum),"test").get("kurye"));
        kopya.getKargoSistemi().akis().mobilBaglanti(false);
    }

    @Test void aracIlerlemesiEsitlenir() throws Exception {
        var sistem = veri.getKargoSistemi();
        var a = sistem.akis();
        var b = new KargoSistemi().akis();
        a.yenile();
        b.yenile();
        a.zamanEkle(28);
        b.aracKonumlariniAl(a.aracKonumlari());
        assertFalse(a.aracKonumlari().isBlank());
        assertEquals(a.aracKonumlari(), b.aracKonumlari());
    }

    @Test void uzunTelefonAdresiIcinDahaBuyukKareSecilir() {
        var kare = TelefonBaglantisi.kare("test-telefon-sunucusu.trycloudflare.com", "a".repeat(24));
        assertEquals((37+8)*6,kare.getWidth());
        assertThrows(IllegalArgumentException.class,()->new TakipKaresi("a".repeat(107),true));
    }

    @Test void gpsSadeceBellekteVeGecici() throws Exception {
        var gps = veri.getKargoSistemi().akis().gps;
        long t = System.currentTimeMillis();
        gps.guncelle(Kurye.ECE,this,Map.of("enlem","38.35","boylam","38.3","dogruluk","10","zaman",""+t),t);
        var kopya = VeriDeposu.oku(new ByteArrayInputStream(BulutKaydi.yaz(veri)));
        var ekran = kopya.getKargoSistemi().akis().gps;
        assertNull(ekran.bul(Kurye.ECE,t));
        ekran.al(List.of(Kurye.ECE),gps.aktar());
        assertEquals(38.35,ekran.bul(Kurye.ECE,t).getEnlem());
        assertNull(ekran.bul(Kurye.ECE,t+30_000));
    }
}
