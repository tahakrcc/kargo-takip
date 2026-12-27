import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class KargoAkisTest {
    private KargoSistemi sistem;
    private HesapServisi hesaplar;
    private Hesap musteri;
    private Gorevli gorevli;

    @BeforeEach
    void hazirla() {
        sistem = new KargoSistemi();
        hesaplar = new HesapServisi();
        musteri = hesaplar.girisYap("taha", "fenerbahçe1907");
        gorevli = new Gorevli("Muhammed Faruk Çalışkan", "05000000003");
    }

    @Test
    void sepetAdediDegisinceUcretGuncellenirVeHataliAdetSepetiBozmaz() {
        Urun kulaklik = sistem.getUrunler().getFirst();
        musteri.sepetAdediAyarla(kulaklik, 2);
        assertEquals(65, musteri.getSepetKargoUcreti());
        musteri.sepetAdediAyarla(kulaklik, 3);
        assertEquals(80, musteri.getSepetKargoUcreti());
        assertThrows(IllegalArgumentException.class, () -> musteri.sepetAdediAyarla(kulaklik, 21));
        assertEquals(3 * kulaklik.getFiyat() + 80, musteri.getSepetGenelToplam());
        musteri.sepetAdediAyarla(kulaklik, 0);
        assertTrue(musteri.sepetBosMu());
        assertEquals(0, musteri.getSepetGenelToplam());
    }

    @Test
    void agirlikAsilincaOncekiMiktarlarKorunur() {
        Urun canta = sistem.getUrunler().get(1);
        Urun termos = sistem.getUrunler().get(2);
        Urun kulaklik = sistem.getUrunler().getFirst();
        musteri.sepetAdediAyarla(canta, 20);
        musteri.sepetAdediAyarla(termos, 20);
        musteri.sepetAdediAyarla(kulaklik, 5);
        assertEquals(30.0, musteri.getSepetAgirligi(), 0.0001);
        assertThrows(IllegalArgumentException.class, () -> musteri.sepetAdediAyarla(kulaklik, 6));
        assertEquals(30.0, musteri.getSepetAgirligi(), 0.0001);
    }

    @Test
    void hataliGirisVeYoneticiYetkisi() {
        assertThrows(IllegalArgumentException.class, () -> hesaplar.girisYap("taha", "yanlis"));
        assertThrows(IllegalArgumentException.class, () -> hesaplar.bakiyeYukle(musteri, "taha", 100));
        Hesap yonetici = hesaplar.girisYap("admin", "admin123");
        hesaplar.bakiyeYukle(yonetici, "taha", 100);
        assertEquals(2600, musteri.getBakiye());
    }

    @Test
    void siparisOdemeTeslimVeIadeReddi() {
        Urun urun = sistem.getUrunler().get(0);
        int ilkBakiye = musteri.getBakiye();
        musteri.sepeteEkle(urun, 1);
        Siparis siparis = sistem.sepettenSiparisOlustur(musteri, adres());
        assertTrue(musteri.sepetBosMu());
        assertEquals(ilkBakiye - siparis.getGenelToplam(), musteri.getBakiye());
        assertEquals(1, sistem.getSiparisler(musteri).size());

        Hesap baskaHesap = new Hesap("baska", "sifre", "Başka Kişi", musteri.getTelefon(), HesapRolu.MUSTERI);
        assertTrue(sistem.getSiparisler(baskaHesap).isEmpty());

        Kargo kargo = sistem.siparisKabulEt(gorevli, siparis.getNumara());
        sistem.kargoIlerlet(gorevli, kargo.getTakipNumarasi());
        var personel = hesaplar.girisYap("faruk","weghkraldır");
        sistem.kuryeAta(personel,kargo.getTakipNumarasi(),sistem.kuryeOner(personel));
        sistem.kargoIlerlet(gorevli, kargo.getTakipNumarasi());
        sistem.zimmetAl(hesaplar.girisYap("ece","kurye123"),kargo.getTakipNumarasi());
        assertThrows(IllegalArgumentException.class,
            () -> sistem.kargoIlerlet(gorevli, kargo.getTakipNumarasi(), "0000", "Teslim Alan"));
        assertEquals(KargoDurumu.DAGITIMDA, kargo.getDurum());
        sistem.kargoIlerlet(gorevli, kargo.getTakipNumarasi(), kargo.getTeslimKodu(), "Teslim Alan");
        assertEquals(1, musteri.getEnvanterAdet(urun));

        IadeTalebi iade = sistem.iadeTalebiOlustur(musteri, siparis.getNumara(), "Ürün hasarlı geldi");
        assertEquals(0, musteri.getEnvanterAdet(urun));
        sistem.iadeReddet(gorevli, iade.getNumara());
        assertEquals(1, musteri.getEnvanterAdet(urun));
    }

    @Test
    void reddedilenSiparisinUcretiIadeEdilir() {
        int ilkBakiye = musteri.getBakiye();
        musteri.sepeteEkle(sistem.getUrunler().get(1), 1);
        Siparis siparis = sistem.sepettenSiparisOlustur(musteri, adres());
        sistem.siparisReddet(gorevli, siparis.getNumara());
        assertEquals(ilkBakiye, musteri.getBakiye());
        assertEquals(SiparisDurumu.REDDEDILDI, siparis.getDurum());
        assertThrows(IllegalStateException.class, () -> sistem.siparisReddet(gorevli, siparis.getNumara()));
    }

    @Test
    void karsidanOdemeReddedilinceParaVeUrunGeriDoner() {
        Hesap yonetici = hesaplar.girisYap("admin", "admin123");
        Hesap alici = hesaplar.kullaniciOlustur(yonetici, "deneme", "1234", "Deneme Alıcı",
            "05000000004", HesapRolu.MUSTERI);
        Urun urun = sistem.getUrunler().get(0);
        musteri.envantereEkle(urun, 1);
        int ilkBakiye = alici.getBakiye();
        GonderiTalebi talep = sistem.gonderiTalebiOlustur(musteri, alici, urun, 1, adres(), OdemeTipi.ALICI);
        assertEquals(ilkBakiye, alici.getBakiye());
        assertEquals(0, musteri.getEnvanterAdet(urun));
        assertThrows(IllegalArgumentException.class, () -> sistem.aliciOnayla(musteri, talep.getNumara()));
        sistem.aliciOnayla(alici, talep.getNumara());
        assertEquals(ilkBakiye - talep.getUcret(), alici.getBakiye());
        sistem.gonderiReddet(gorevli, talep.getNumara());
        assertEquals(ilkBakiye, alici.getBakiye());
        assertEquals(1, musteri.getEnvanterAdet(urun));
    }

    @Test
    void girissizTakipKodVeDegistirilemeyenListeler() {
        Kargo kargo = sistem.kargoBul("TK-1001");
        String baglanti = new TakipBaglantisi().olustur(kargo.getTakipNumarasi());
        assertThrows(IllegalArgumentException.class, () -> sistem.girissizTakip(baglanti, "000000"));
        assertSame(kargo, sistem.girissizTakip(baglanti, kargo.getTakipKodu()));
        assertThrows(UnsupportedOperationException.class, () -> kargo.getHareketler().clear());
        assertThrows(UnsupportedOperationException.class, () -> musteri.getEnvanterUrunleri().clear());
        assertThrows(UnsupportedOperationException.class, () -> sistem.bildirimleriGetir(musteri).clear());
    }

    private String adres() {
        return "Malatya Battalgazi Fırat Mahallesi Atatürk Sokak No 15";
    }
}
