import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class YaklasmaBildirimiTest {
    private final KargoSistemi s = new KargoSistemi();
    private final HesapServisi hesaplar = new HesapServisi();
    private final Hesap admin = hesaplar.girisYap("admin", "admin123");
    private final Hesap ece = hesaplar.girisYap("ece", "kurye123");
    private final Hesap alici = hesaplar.musteriBul("taha");
    private final Hesap gonderen = new Hesap("deniz", "deniz123", "Deniz Kaya", "05008889999", HesapRolu.MUSTERI);

    private Kargo paket(String telefon) {
        var g = new Gorevli("Personel", "05550000001");
        var adres = new Adres("Yenişehir", "Lale", "11", "").subeIle(Sube.MERKEZ);
        var k = s.kargoOlustur(g, new Gonderici("Mağaza", gonderen.getTelefon()),
            new Alici("Deniz Kaya", telefon, adres), "Kitap", 1.1);
        String no = k.getTakipNumarasi();
        for (int i = 0; i < 3; i++) s.kargoIlerlet(g, no);
        s.kuryeAta(admin, no, ece.getKurye());
        s.zimmetAl(ece, no);
        return k;
    }

    private void teslim() {
        Kargo k = s.sim().duraklar(ece.getKurye()).getFirst();
        s.kuryeTeslimEt(ece, k.getTakipNumarasi(), k.getTeslimKodu(), k.getAlici().getAd());
    }

    private List<Integer> uyarilar(Hesap h) {
        return s.bildirimleriGetir(h).stream().filter(b -> b.oncekiTeslimat() != null)
            .map(Bildirim::oncekiTeslimat).toList();
    }

    @Test void yalnizAliciyaUcVeSifirdaBirerKez() {
        for (int i = 0; i < 4; i++) paket("0500700100" + i);
        var hedef = paket(alici.getTelefon());
        assertEquals(4, s.akis().tahmin(hedef).onceki());
        assertTrue(uyarilar(alici).isEmpty());
        s.tumBildirimleriOku(alici);
        int once = s.bildirimSayisi();
        teslim();
        Bildirim uc = s.yeniYaklasma(alici, once);
        assertTrue(uc.getMesaj().contains("3 teslimat"));
        assertEquals(hedef.getTakipNumarasi(), s.bildirimTakipNo(alici, uc));
        assertEquals(1, s.okunmamisBildirimSayisi(alici));
        uc.gosterildi();
        assertNull(s.yeniYaklasma(alici, 0));
        for (int i = 2; i >= 1; i--) {
            teslim();
            assertEquals(i, s.akis().tahmin(hedef).onceki());
            assertEquals(List.of(3), uyarilar(alici));
        }
        teslim();
        assertTrue(s.yeniYaklasma(alici, once).getMesaj().contains("Sıradaki sizsiniz"));
        assertEquals(List.of(3, 0), uyarilar(alici));
        assertEquals(2, s.okunmamisBildirimSayisi(alici));
        assertTrue(uyarilar(gonderen).isEmpty());
        teslim();
        assertNull(s.yeniYaklasma(alici, 0));
        assertEquals(List.of(3, 0), uyarilar(alici));
    }

    @Test void engelKalkmadanYaklasmaMesajiYok() {
        paket(alici.getTelefon());
        s.filo().ayarla(admin, Kurye.ECE, new Filo.Arac(250, 350, 0, 0, "Arıza"));
        assertTrue(uyarilar(alici).isEmpty());
        s.filo().ayarla(admin, Kurye.ECE, new Filo.Arac(250, 350, 0, 0, "Hazır"));
        assertTrue(s.bildirimleriKontrolEt(SunumSaati.simdi()));
        assertEquals(List.of(0), uyarilar(alici));
        s.tumBildirimleriOku(alici);
        assertNull(s.yeniYaklasma(alici, 0));
    }

    @Test void basarisizDurakDuserVeYeniDenemedeTekrarBildirir() {
        var ilk = paket("05007001001");
        var hedef = paket(alici.getTelefon());
        assertTrue(uyarilar(alici).isEmpty());
        s.kuryeTeslimEdemedi(ece, ilk.getTakipNumarasi(), "Alıcı evde yok");
        assertEquals(List.of(0), uyarilar(alici));
        s.kuryeTeslimEdemedi(ece, hedef.getTakipNumarasi(), "Alıcı evde yok");
        assertNull(s.yeniYaklasma(alici, 0));
        s.kuryeYenidenDene(ece, hedef.getTakipNumarasi());
        assertEquals(List.of(0, 0), uyarilar(alici));
    }

    @Test void kayitYenidenAcilincaTekrarlamaz(@TempDir Path klasor) throws Exception {
        paket(alici.getTelefon());
        assertEquals(List.of(0), uyarilar(alici));
        s.yeniYaklasma(alici, 0).gosterildi();
        var depo = new VeriDeposu(klasor.resolve("uyari.dat"));
        depo.kaydet(new UygulamaVerisi(s, hesaplar));
        var veri = depo.yukle();
        var sistem = veri.getKargoSistemi();
        var musteri = veri.getHesapServisi().musteriBul("taha");
        assertFalse(sistem.bildirimleriKontrolEt(SunumSaati.simdi()));
        assertEquals(1, sistem.bildirimleriGetir(musteri).stream().filter(b -> b.oncekiTeslimat() != null).count());
        assertNull(sistem.yeniYaklasma(musteri, 0));
    }
}
