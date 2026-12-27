import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

final class SunumSaati {
    private static int gun, dakika;
    private static boolean aktif;

    private SunumSaati() {}

    static LocalDateTime simdi() {
        return LocalDateTime.now().plusDays(gun).plusMinutes(dakika);
    }

    static String tarih() {
        return simdi().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"));
    }

    static boolean aktif() { return aktif; }

    static void ileri() {
        aktif = true;
        gun++;
    }

    static void sifirla() {
        aktif = false;
        gun = dakika = 0;
    }

    static UygulamaVerisi ornekler() {
        gun = dakika = 0;
        aktif = true;
        HesapServisi hesaplar = new HesapServisi();
        KargoSistemi sistem = new KargoSistemi();
        hesaplar.kullaniciOlustur(hesaplar.girisYap("admin","admin123"),"deniz","demo123",
            "Deniz Kaya","05004400303",HesapRolu.MUSTERI);
        Hesap musteri = hesaplar.musteriBul("taha");
        Gorevli gorevli = new Gorevli("TK Görevli","0000000000");
        String adres = new Adres("Fırat","Çınar","11","5").toString();
        musteri.adresEkle(adres);
        musteri.sepeteEkle(sistem.getUrunler().get(2),1);
        Siparis siparis = sistem.sepettenSiparisOlustur(musteri,adres);
        Kargo k = sistem.siparisKabulEt(gorevli,siparis.getNumara());
        sistem.teslimatTercihiDegistir(musteri,k.getTakipNumarasi(),k.getTakipKodu(),TeslimatTercihi.SUBEDEN);
        sistem.kargoIlerlet(gorevli,k.getTakipNumarasi());
        return new UygulamaVerisi(sistem,hesaplar);
    }
    static void dakika(int miktar){aktif=true;dakika=Math.addExact(dakika,miktar);}

}
