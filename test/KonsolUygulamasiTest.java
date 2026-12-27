import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class KonsolUygulamasiTest {
    private static final String PERSONEL = "1\nfaruk\nweghkraldır\n";
    private static final String MUSTERI = "1\ntaha\nfenerbahçe1907\n";

    @Test
    void yanlisTakipKoduDetayGostermez() {
        String cikti = calistir(new KargoSistemi(), "2\nTK-1001\n000000\n0\n0\n");
        assertTrue(cikti.contains("hatalı"));
        assertFalse(cikti.contains("KARGO NEREDE?"));
    }

    @Test
    void dogruKodlaGirisYapmadanTakipAcilirVeKisiselBilgiMaskelenir() {
        KargoSistemi sistem = new KargoSistemi();
        String kod = sistem.kargoBul("TK-1001").getTakipKodu();
        String cikti = calistir(sistem, "2\nTK-1001\n" + kod + "\n0\n");
        assertTrue(cikti.contains("KARGO NEREDE?"));
        assertTrue(cikti.contains("MALATYA") || cikti.contains("Malatya"));
        assertFalse(cikti.contains("Taha Göktuğ Karaca"));
        assertFalse(cikti.contains("05000000001"));
    }

    @Test
    void gorevliFormuGecersizTelefonVeAdresiYenidenIster() {
        KargoSistemi sistem = new KargoSistemi();
        String giris = PERSONEL + "3\n1\nAli Veli\n123\n05555555555\n"
            + "Ayşe Yılmaz\n05555555556\nKısa adres\n"
            + "Malatya Battalgazi Fırat Mahallesi Atatürk Sokak No 15\nKitap\n1,5\nE\n0\n0\n0\n";
        String cikti = calistir(sistem, giris);
        assertTrue(cikti.contains("05 ile başlayan 11 haneli"));
        assertTrue(cikti.contains("Adres en az 20 harf içermeli"));
        assertTrue(cikti.contains("Bilgiler doğru mu?"));
        assertTrue(cikti.contains("Kargo oluşturuldu"));
        assertEquals(3, sistem.kargolariGetir().size());
    }

    @Test
    void musteriKonsoldaKuponluSiparisVerirVeIptalEder() {
        KargoSistemi sistem = new KargoSistemi();
        Hesap yonetici = new Hesap("yonetici", "test", "Yetkili", "05550001111", HesapRolu.YONETICI);
        sistem.yonetim().kuponAyarla(yonetici,"YAZ",10);
        String giris = MUSTERI
            + "1\nTermos\n3\n1\n0\n2\n1\nMalatya Battalgazi Mahallesi Çınar Sokak No 11\n"
            + "2\nYAZ\nE\n13\n1\nS-101\nE\n0\n0\n";
        String cikti = calistir(sistem,giris);
        assertTrue(cikti.contains("480 TL ödenecek"));
        assertTrue(cikti.contains("10 × 10 × 30 cm"));
        assertFalse(cikti.contains("Kutu ölçüsü girecek misiniz?"));
        Siparis siparis = sistem.getSiparisler().getFirst();
        assertEquals(SiparisDurumu.IPTAL,siparis.getDurum());
        assertEquals(2500,siparis.getHesap().getBakiye());
        assertEquals(50,sistem.getUrunler().get(2).getStok());
    }

    @Test
    void bildirimdenTakipKodGirilmedenAcilmaz() {
        KargoSistemi sistem = new KargoSistemi();
        String cikti = calistir(sistem,MUSTERI + "7\nK1\n0\n0\n0\n");
        assertTrue(cikti.contains("6 haneli doğrulama kodu"));
        assertFalse(cikti.contains("KARGO NEREDE?"));
        String kod = sistem.kargoBul("TK-1001").getTakipKodu();
        assertTrue(calistir(sistem,MUSTERI + "7\nK1\n" + kod + "\n0\n0\n").contains("KARGO NEREDE?"));
    }

    @Test
    void gorevliKayitliKisiVeAlanliAdresKullanir() {
        KargoSistemi sistem = new KargoSistemi();
        var servis = new HesapServisi();
        var h = servis.musteriBul("taha");
        String cikti = calistir(sistem,servis,PERSONEL + "3\n1\n@taha\nDeniz Yılmaz\n05552224488\n"
            + "\nFırat\nİnönü Caddesi\n14\n9\nKitap\n1\nE\n0\n0\n0\n");
        assertTrue(cikti.contains("Kargo oluşturuldu"));
        var k = sistem.kargolariGetir().getLast();
        assertEquals(h.getAd(),k.getGonderici().getAd());
        assertEquals(h.getTelefon(),k.getGonderici().getTelefon());
        assertEquals("9",Adres.ayir(k.getAlici().getAdres()).daire());
    }

    @Test
    void aliciListedenSecipVarsayilanAdresiyleOnaylar() {
        KargoSistemi sistem = new KargoSistemi();
        var servis = new HesapServisi();
        var alici = servis.musteriBul("taha");
        String ev = new Adres("Fırat","Çınar","7","4").toString();
        alici.adresEkle(ev);
        var gonderici = new Hesap("deniz","test","Deniz Kaya","05551112345",HesapRolu.MUSTERI);
        Urun u = sistem.getUrunler().getFirst();
        gonderici.envantereEkle(u,1);
        var t = sistem.gonderiTalebiOlustur(gonderici,alici,u,1,"",OdemeTipi.ALICI);
        int once = alici.getBakiye();
        String cikti = calistir(sistem,servis,MUSTERI + "6\n1\nE\n\nH\n0\n0\n");
        assertTrue(cikti.contains(ev) && cikti.contains("Ödeme sonrası"));
        assertFalse(cikti.contains(gonderici.getTelefon()));
        assertEquals(once,alici.getBakiye());
        assertEquals(GonderiDurumu.ALICI_ONAYI,t.getDurum());
        calistir(sistem,servis,MUSTERI + "6\n1\nE\n\nE\n0\n0\n");
        assertEquals(GonderiDurumu.GOREVLI_ONAYI,t.getDurum());
        assertEquals(ev,t.getAdres());
        assertEquals(once-t.getUcret(),alici.getBakiye());
    }

    @Test
    void depodanKuryeyeVeTeslimata() {
        var s = new KargoSistemi();
        var servis = new HesapServisi();
        String cikti = calistir(s,servis,PERSONEL + "3\n16\n1\n3\nTK-1001\n0\n11\nTK-1001\nE\n0\n0\n"
            + "1\nece\nkurye123\n1\ntakip/TK-1001\n2\nTK-1001\n1234\nTaha Karaca\n0\n0\n");
        assertTrue(cikti.contains("KURYE PANELİ"));
        assertTrue(cikti.contains("Zimmetimde"));
        assertEquals(KargoDurumu.TESLIM_EDILDI,s.kargoBul("TK-1001").getDurum());
    }

    @Test
    void hataliTeslimKoduKargoyuKuryeninZimmetindeBirakir() {
        KargoSistemi sistem = new KargoSistemi();
        HesapServisi hesaplar = new HesapServisi();
        Hesap yonetici = hesaplar.girisYap("admin", "admin123");
        Kargo kargo = sistem.kargoBul("TK-1001");
        sistem.depoIslemi(yonetici, kargo.varisSubesi(), "TK-1001", DepoIslemi.VARIS);
        sistem.kuryeAta(yonetici, "TK-1001", Kurye.ECE);

        String giris = "1\nece\nkurye123\n";
        String zimmet = "1\nTK-1001\n";
        String teslim = "2\nTK-1001\n9999\nTaha Karaca\n";
        String cikti = calistir(sistem, hesaplar, giris + zimmet + teslim + "0\n0\n");

        assertTrue(cikti.contains("Teslimat kodu hatalı"));
        assertEquals(KargoDurumu.DAGITIMDA, kargo.getDurum());
        assertTrue(kargo.zimmetli());
    }

    private String calistir(KargoSistemi sistem, String giris) {
        return calistir(sistem,new HesapServisi(),giris);
    }

    private String calistir(KargoSistemi sistem, HesapServisi servis, String giris) {
        InputStream eskiGiris = System.in;
        PrintStream eskiCikis = System.out;
        ByteArrayOutputStream cikti = new ByteArrayOutputStream();
        try {
            System.setIn(new ByteArrayInputStream(giris.getBytes(StandardCharsets.UTF_8)));
            System.setOut(new PrintStream(cikti, true, StandardCharsets.UTF_8));
            new KonsolUygulamasi(sistem, servis).baslat();
            return cikti.toString(StandardCharsets.UTF_8);
        } finally {
            System.setIn(eskiGiris);
            System.setOut(eskiCikis);
        }
    }
    @Test void operasyonUzerindenAlim(){
        var s=new KargoSistemi();
        var hs=new HesapServisi();
        var a=hs.girisYap("admin","admin123");
        hs.kullaniciOlustur(a,"deniz","test","Deniz Kaya","05555559999",HesapRolu.MUSTERI);
        var adres="Çınar Mahallesi, Lale Sokak No 5 / Ankara";
        var cikti=calistir(s,hs,MUSTERI+"14\n1\n2\n2\n2\n3\n1\n0\ndeniz\n"+adres+"\n"+adres+"\nKitap\n0\n0\n"+
            PERSONEL+"4\n5\n2\n1\n1\n0\n0\n1\nece\nkurye123\n5\n3\n2\n1\n0\n0\n0\n");
        assertTrue(cikti.contains("A-101 talebi oluşturuldu"));
        assertEquals(2,s.depo(a,Sube.ANKARA).stok().size());
    }

}
