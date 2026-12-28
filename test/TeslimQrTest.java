import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Path;
import java.util.Map;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TeslimQrTest {
    private final KargoSistemi sistem = new KargoSistemi();
    private final HesapServisi hesaplar = new HesapServisi();
    private final Hesap alici = hesaplar.girisYap("taha", "fenerbahçe1907");
    private final Hesap ece = hesaplar.girisYap("ece", "kurye123");
    private final Kargo k = sistem.kargoBul("TK-1001");
    private final String etiket = "takip/TK-1001";

    private void zimmeteAl() {
        Hesap admin = hesaplar.girisYap("admin", "admin123");
        sistem.depoIslemi(admin, k.varisSubesi(), etiket, DepoIslemi.VARIS);
        sistem.kuryeAta(admin, k.getTakipNumarasi(), Kurye.ECE);
        sistem.zimmetAl(ece, etiket);
    }

    @Test void paketEtiketiGoreviAcarTeslimatiOnaylamaz() {
        assertNull(sistem.teslimQr(alici, k));
        zimmeteAl();
        assertSame(k, sistem.gorevBul(ece, etiket));
        assertNull(sistem.teslimQr(ece, k));
        assertNull(sistem.teslimQr(new Hesap("ada","parola123","Ada Kaya","05000000005",HesapRolu.MUSTERI), k));
        String qr = sistem.teslimQr(alici, k);
        assertEquals(qr, sistem.teslimQr(alici, k));
        assertThrows(IllegalArgumentException.class, () -> sistem.kuryeTeslimEt(ece, etiket, etiket, "Ada Kaya"));
        assertThrows(IllegalArgumentException.class, () -> sistem.kuryeTeslimEt(ece, etiket, qr.replace("1001", "1002"), "Ada Kaya"));
        Hesap ali = hesaplar.girisYap("ali", "kurye123");
        assertThrows(IllegalArgumentException.class, () -> sistem.kuryeTeslimEt(ali, etiket, qr, "Ada Kaya"));
        assertTrue(k.zimmetli());
        sistem.kuryeTeslimEt(ece, etiket, qr, alici.getAd());
        assertNull(sistem.teslimQr(alici, k));
        assertEquals(KargoDurumu.TESLIM_EDILDI, k.getDurum());
        assertThrows(IllegalArgumentException.class, () -> sistem.kuryeTeslimEt(ece, etiket, qr, alici.getAd()));
    }

    @Test void yeniDenemeVeYenidenBaslatmaEskiKoduGecersizKilar(@TempDir Path dizin) throws Exception {
        zimmeteAl();
        String eski = sistem.teslimQr(alici, k);
        sistem.kuryeTeslimEdemedi(ece, etiket, "Alıcı adreste yok");
        assertNull(sistem.teslimQr(alici, k));
        sistem.kuryeYenidenDene(ece, etiket);
        String yeni = sistem.teslimQr(alici, k);
        assertNotEquals(eski, yeni);
        assertThrows(IllegalArgumentException.class, () -> sistem.kuryeTeslimEt(ece, etiket, eski, alici.getAd()));
        var depo = new VeriDeposu(dizin.resolve("test.dat"));
        depo.kaydet(new UygulamaVerisi(sistem, hesaplar));
        var acilan = depo.yukle().getKargoSistemi();
        assertNotEquals(yeni, acilan.teslimQr(alici, acilan.kargoBul("TK-1001")));
        assertThrows(IllegalArgumentException.class, () -> acilan.kuryeTeslimEt(ece, etiket, yeni, alici.getAd()));
    }

    @Test void masaustuQrMobildeTeslimEdilir() throws Exception {
        zimmeteAl();
        SwingUtilities.invokeAndWait(() -> {
            var mobil = new MobilIslemler(new UygulamaVerisi(sistem, hesaplar), null);
            try {
                String oturum = (String) mobil.yanit(Map.of("islem","giris","eslesme",mobil.eslesme,
                    "ad","ece","parola","kurye123"), "test").get("oturum");
                var panel = new MobilPanel(sistem);
                String no = k.getTakipNumarasi();
                var kurye = (Map<?,?>)panel.getir(ece, no, "").get("detay");
                assertFalse(kurye.containsKey("teslimQr"));
                assertFalse(kurye.containsKey("kod"));
                assertFalse(panel.getir(alici, no, "").containsKey("detay"));
                var detay = (Map<?,?>)panel.getir(alici, no, no).get("detay");
                assertNotNull(detay.get("paketQr"));
                assertNotNull(detay.get("teslimQr"));
                mobil.yanit(Map.of("islem","teslim","oturum",oturum,"no",no,
                    "kod",sistem.teslimQr(alici,k),"alan",alici.getAd()), "test");
                assertTrue(sistem.gorevler(ece).isEmpty());
                var teslim = (Map<?,?>)panel.getir(alici, no, no).get("detay");
                assertFalse(teslim.containsKey("teslimQr"));
                assertEquals("TESLIM_EDILDI", teslim.get("asama"));
            } finally {
                sistem.akis().mobilBaglanti(false);
            }
        });
    }
}
