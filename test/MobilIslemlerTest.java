import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Path;
import java.util.Map;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MobilIslemlerTest {
    private final KargoSistemi sistem = new KargoSistemi();
    private final HesapServisi hesaplar = new HesapServisi();
    private final UygulamaVerisi veri = new UygulamaVerisi(sistem, hesaplar);
    private final Hesap admin = hesaplar.girisYap("admin", "admin123");
    private final Kargo kargo = sistem.kargoBul("TK-1001");
    private MobilIslemler mobil = new MobilIslemler(veri, null);

    private Map<String, Object> istek(Map<String, String> form) {
        return mobil.yanit(form, "127.0.0.1");
    }

    private String giris(String ad, String parola) {
        var cevap = istek(Map.of("islem", "giris", "eslesme", mobil.eslesme, "ad", ad, "parola", parola));
        return (String) cevap.get("oturum");
    }

    private void ata() {
        sistem.depoIslemi(admin, kargo.varisSubesi(), "TK-1001", DepoIslemi.VARIS);
        sistem.kuryeAta(admin, "TK-1001", Kurye.ECE);
    }

    @AfterEach void durdur() throws Exception {
        SwingUtilities.invokeAndWait(() -> sistem.akis().mobilBaglanti(false));
    }

    @Test void mobilGirisVeCikis() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            assertThrows(IllegalArgumentException.class, () -> giris("admin", "admin123"));
            assertThrows(IllegalArgumentException.class, () -> giris("ece", "yanlis"));
            assertThrows(IllegalArgumentException.class, () ->
                istek(Map.of("islem","giris","ad","ece","parola","kurye123","eslesme","yanlis")));
            String ece = giris("ece", "kurye123");
            istek(Map.of("islem", "cikis", "oturum", ece));
            assertEquals(Map.of("kapandi", true), istek(Map.of("islem","panel","oturum",ece)));
        });
    }

    @Test void baskaKargoVeRolIleIslemYapilamaz() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ata();
            String musteri = giris("taha", "fenerbahçe1907");
            String ali = giris("ali", "kurye123");
            var panel = istek(Map.of("islem","panel","oturum",musteri,"no","TK-1001"));
            assertFalse(panel.containsKey("detay"));
            assertFalse(MobilJson.yaz(panel).contains("TK-1002"));
            assertThrows(IllegalArgumentException.class, () ->
                istek(Map.of("islem","takip","oturum",musteri,"no","TK-1002","kod",sistem.kargoBul("TK-1002").getTakipKodu())));
            for (String yetkisiz : new String[]{musteri, ali}) {
                assertThrows(IllegalArgumentException.class, () ->
                    istek(Map.of("islem","zimmet","oturum",yetkisiz,"no","TK-1001")));
            }
            assertFalse(kargo.zimmetli());
        });
    }

    @Test void masaustundenAtamaTelefondanTeslimVeKaliciKayit(@TempDir Path klasor) throws Exception {
        var depo = new VeriDeposu(klasor.resolve("ortak.dat"));
        mobil = new MobilIslemler(veri, depo);
        SwingUtilities.invokeAndWait(() -> {
            String musteri = giris("taha", "fenerbahçe1907");
            String ece = giris("ece", "kurye123");
            ata();
            var gorev = Map.of("islem","panel","oturum",ece,"no","TK-1001");
            assertTrue(istek(gorev).containsKey("detay"));
            istek(Map.of("islem","zimmet","oturum",ece,"no","TK-1001"));
            assertTrue(kargo.zimmetli());
            assertThrows(IllegalArgumentException.class, () ->
                istek(Map.of("islem","takip","oturum",musteri,"no","TK-1001","kod","eksik")));
            var cevap = istek(Map.of("islem","takip","oturum",musteri,"no","TK-1001","kod",kargo.getTakipKodu()));
            var takip = (Map<?,?>) cevap.get("detay");
            var kurye = (Map<?,?>) istek(gorev).get("detay");
            assertEquals(0, takip.get("onceki"));
            assertEquals(takip.get("dakika"), kurye.get("dakika"));
            assertArrayEquals((double[])takip.get("konum"), (double[])kurye.get("konum"));
            assertEquals("1234", takip.get("kod"));
            assertFalse(kurye.containsKey("kod"));
            assertThrows(IllegalArgumentException.class, () -> istek(Map.of("islem","teslim",
                "oturum",ece,"no","TK-1001","kod","9999","alan","Taha Karaca")));
            assertTrue(kargo.zimmetli());
            istek(Map.of("islem","teslim","oturum",ece,"no","TK-1001","kod","1234","alan","Taha Karaca"));
            assertEquals(KargoDurumu.TESLIM_EDILDI, kargo.getDurum());
            assertFalse(istek(gorev).containsKey("detay"));
            var guncel = istek(Map.of("islem","panel","oturum",musteri,"no","TK-1001"));
            assertEquals("TESLIM_EDILDI", ((Map<?,?>)guncel.get("detay")).get("asama"));
        });
        assertEquals(KargoDurumu.TESLIM_EDILDI, depo.yukle().getKargoSistemi().kargoBul("TK-1001").getDurum());
    }

    @Test void tercihDegisikligiVeBildirimlerMasaustuneYansir() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            String musteri = giris("taha", "fenerbahçe1907");
            var tercih = Map.of("islem","sube","oturum",musteri,"no","TK-1001");
            assertThrows(IllegalArgumentException.class, () -> istek(tercih));
            istek(Map.of("islem","takip","oturum",musteri,"no","TK-1001","kod",kargo.getTakipKodu()));
            istek(tercih);
            assertEquals(TeslimatTercihi.SUBEDEN, kargo.getTeslimatTercihi());
            istek(Map.of("islem","oku","oturum",musteri));
            assertEquals(0, sistem.okunmamisBildirimSayisi(hesaplar.musteriBul("taha")));
        });
    }

    @Test void basarisizDenemeVeTekrarDagitim() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ata();
            String ece = giris("ece","kurye123");
            istek(Map.of("islem","zimmet","oturum",ece,"no","TK-1001"));
            istek(Map.of("islem","sorun","oturum",ece,"no","TK-1001","neden","Alıcı evde yok"));
            assertTrue(kargo.teslimatBasarisizMi());
            istek(Map.of("islem","tekrar","oturum",ece,"no","TK-1001"));
            assertFalse(kargo.teslimatBasarisizMi());
        });
    }
}
