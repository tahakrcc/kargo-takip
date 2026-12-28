import static org.junit.jupiter.api.Assertions.*;
import java.net.InetAddress;
import java.util.Map;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

class MobilKonumTest {
    private Map<String, String> nokta(long zaman) {
        return Map.of("gps", "ac", "enlem", "38.35661", "boylam", "38.28312",
            "dogruluk", "8", "zaman", Long.toString(zaman));
    }

    @Test void eskiGecersizVeKapatilanKonumGosterilmez() {
        KuryeKonumlari gps = new KuryeKonumlari();
        Object oturum = new Object();
        long simdi = System.currentTimeMillis();
        assertThrows(IllegalArgumentException.class,
            () -> gps.guncelle(Kurye.ECE, oturum, nokta(simdi-30000), simdi));
        var gecersiz = new java.util.HashMap<>(nokta(simdi));
        gecersiz.put("enlem", "NaN");
        assertThrows(IllegalArgumentException.class, () -> gps.guncelle(Kurye.ECE, oturum, gecersiz, simdi));
        gps.guncelle(Kurye.ECE, oturum, nokta(simdi), simdi);
        assertNull(gps.bul(Kurye.ALI, simdi));
        assertNotNull(gps.bul(Kurye.ECE, simdi));
        assertNull(gps.bul(Kurye.ECE, simdi + 26000));
        gps.guncelle(Kurye.ECE, oturum, nokta(simdi), simdi);
        gps.durdur(oturum);
        assertNull(gps.bul(Kurye.ECE, simdi));
    }

    @Test void yalnizZimmetliKuryeKonumGonderirVePanellerAyniNoktayiGorur() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var sistem = new KargoSistemi();
            var hesaplar = new HesapServisi();
            var mobil = new MobilIslemler(new UygulamaVerisi(sistem, hesaplar), null);
            try {
                var admin = hesaplar.girisYap("admin","admin123");
                var k = sistem.kargoBul("TK-1001");
                sistem.depoIslemi(admin, k.varisSubesi(), "TK-1001", DepoIslemi.VARIS);
                sistem.kuryeAta(admin, "TK-1001", Kurye.ECE);
                String ece = giris(mobil,"ece","kurye123");
                String musteri = giris(mobil,"taha","fenerbahçe1907");
                var veri = new java.util.HashMap<>(nokta(System.currentTimeMillis()));
                veri.put("islem","panel");
                veri.put("oturum",musteri);
                assertThrows(IllegalArgumentException.class, () -> mobil.yanit(veri,"test"));
                veri.put("oturum",ece);
                veri.put("no","TK-1001");
                mobil.yanit(veri,"test");
                assertNull(sistem.akis().gps.bul(Kurye.ECE, System.currentTimeMillis()));
                sistem.zimmetAl(hesaplar.girisYap("ece","kurye123"),"TK-1001");
                var kurye = (Map<?,?>)mobil.yanit(veri,"test").get("detay");
                var alici = (Map<?,?>)mobil.yanit(Map.of("islem","takip","oturum",musteri,
                    "no","TK-1001","kod",k.getTakipKodu()),"test").get("detay");
                var nokta = sistem.akis().konum(sistem.akis().arac(k));
                assertEquals(true, alici.get("gps"));
                assertArrayEquals((double[])kurye.get("konum"), (double[])alici.get("konum"));
                assertArrayEquals(new double[]{nokta.x,nokta.y}, (double[])alici.get("konum"));
                mobil.yanit(Map.of("islem","cikis","oturum",ece),"test");
                assertNull(sistem.akis().telefonKonumu(sistem.akis().arac(k)));
            } finally {
                sistem.akis().mobilBaglanti(false);
            }
        });
    }

    private String giris(MobilIslemler mobil, String ad, String parola) {
        return (String)mobil.yanit(Map.of("islem","giris","ad",ad,"parola",parola,
            "eslesme",mobil.eslesme),"test").get("oturum");
    }

    @Test void gpsKayitDosyasinaYazilmaz(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dizin) throws Exception {
        var depo = new VeriDeposu(dizin.resolve("kayit.dat"));
        var veri = depo.yukle();
        long simdi = System.currentTimeMillis();
        var gps = veri.getKargoSistemi().akis().gps;
        gps.guncelle(Kurye.ECE, new Object(), nokta(simdi), simdi);
        depo.kaydet(veri);
        assertNotNull(gps.bul(Kurye.ECE, simdi));
        assertNull(depo.yukle().getKargoSistemi().akis().gps.bul(Kurye.ECE, simdi));
        gps.ayikla(java.util.Set.of(Kurye.ALI), simdi);
        assertNull(gps.bul(Kurye.ECE, simdi));
    }

    @Test void telefonKoduUzunAdresleBasarkenKargoEtiketiKucukKalir() {
        var kare = TelefonBaglantisi.kare("192.168.101.121", "0123456789abcdef01234567");
        assertEquals((29 + 8) * 6, kare.getWidth());
        assertEquals(kare.getWidth(), kare.getHeight());
        assertEquals(21, new TakipKaresi("takip/TK-1001").boyut);
    }

    @Test void ozelAgVeUzakAdresKontrolu() throws Exception {
        assertTrue(TelefonBaglantisi.ozelAg(InetAddress.getByName("100.64.0.1")));
        assertTrue(TelefonBaglantisi.ozelAg(InetAddress.getByName("100.127.255.254")));
        assertFalse(TelefonBaglantisi.ozelAg(InetAddress.getByName("100.128.0.1")));
        assertFalse(TelefonBaglantisi.ozelAg(InetAddress.getByName("203.0.113.1")));
        assertTrue(UzakBaglanti.komut("203.0.113.1","tk-demo").contains("203.0.113.1:8787:127.0.0.1:8787"));
        assertThrows(IllegalArgumentException.class, () -> UzakBaglanti.komut("0.0.0.0","tk-demo"));
        assertThrows(IllegalArgumentException.class, () -> UzakBaglanti.komut("203.0.113.1","-hedef"));
    }
}
