import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SunumTest {
    private final Hesap admin = new Hesap("yonetici","test","Yönetici","05550000000",HesapRolu.YONETICI);
    private final Gorevli gorevli = new Gorevli("Görevli","05550000001");

    @AfterEach
    void kapat() { SunumSaati.sifirla(); }

    @Test
    void sunumdaTeslimVeOtomatikIade() {
        var veri = SunumSaati.ornekler();
        var sistem = veri.getKargoSistemi();
        var musteri = veri.getHesapServisi().musteriBul("taha");
        var siparis = sistem.getSiparisler(musteri).getFirst();
        var u = sistem.getUrunler().get(2);
        var k = sistem.kargoBul("TK-1003");
        var ilk = sistem.kargoBul("TK-1001");
        int bakiye = musteri.getBakiye(), stok = u.getStok();
        var bugun = LocalDate.now();
        sistem.gunIlerlet(admin,1);
        assertEquals(KargoDurumu.DAGITIMDA,ilk.getDurum());
        assertEquals(bugun.plusDays(1),k.getHareketler().getLast().getZamanDegeri().toLocalDate());
        assertTrue(k.getSubeBeklemeBilgisi().contains("3 gün"));
        sistem.kargoIlerlet(gorevli,"TK-1001",ilk.getTeslimKodu());
        sistem.gunIlerlet(admin,2);
        assertTrue(k.getSubeBeklemeBilgisi().contains("1 gün"));
        assertThrows(IllegalArgumentException.class,()->sistem.kargoIlerlet(gorevli,"TK-1003","yanlış"));
        sistem.gunIlerlet(admin,1);
        assertEquals(KargoDurumu.IADE_YOLUNDA,k.getDurum());
        assertEquals(SiparisDurumu.IADE_YOLUNDA,siparis.getDurum());
        assertTrue(k.getSubeBeklemeBilgisi().isEmpty());
        assertEquals(bakiye,musteri.getBakiye());
        assertEquals(stok,u.getStok());
        assertThrows(IllegalStateException.class,()->sistem.kargoIlerlet(gorevli,"TK-1003",k.getTeslimKodu()));
        assertTrue(sistem.gunIlerlet(admin,1).stream().anyMatch(a -> a.contains("484 TL")));
        assertEquals(KargoDurumu.IADE_EDILDI,k.getDurum());
        assertEquals(SiparisDurumu.IADE_EDILDI,siparis.getDurum());
        assertEquals("Gönderici",sistem.getRota(k).get(k.getKonumSirasi()).getAd());
        assertTrue(k.kapandiMi());
        assertEquals(0,musteri.getEnvanterAdet(u));
        assertEquals(KargoDurumu.TESLIM_EDILDI,ilk.getDurum());
        assertThrows(IllegalStateException.class,()->sistem.kargoIlerlet(gorevli,"TK-1003"));
        sistem.gunIlerlet(admin,7);
        assertEquals(stok+1,u.getStok());
        assertEquals(bakiye+siparis.getGenelToplam(),musteri.getBakiye());
        assertTrue(sistem.bildirimleriGetir(musteri).stream().anyMatch(b -> b.getMesaj().contains("484 TL döndü")));
    }

    @Test
    void adresteKodGirilmezseSubedenTeslimAlinabilir() {
        var s = new KargoSistemi();
        var k = s.kargoBul("TK-1001");
        s.gunIlerlet(admin,1);
        assertThrows(IllegalArgumentException.class,()->s.kargoIlerlet(gorevli,"TK-1001","9999"));
        s.gunIlerlet(admin,1);
        assertEquals(TeslimatTercihi.SUBEDEN,k.getTeslimatTercihi());
        assertEquals(1,k.getTeslimatDenemesi());
        assertTrue(k.getSubeBeklemeBilgisi().contains("3 gün"));
        s.gunIlerlet(admin,2);
        s.kargoIlerlet(gorevli,"TK-1001",k.getTeslimKodu());
        s.gunIlerlet(admin,6);
        assertEquals(KargoDurumu.TESLIM_EDILDI,k.getDurum());
        assertEquals(KargoDurumu.IADE_EDILDI,s.kargoBul("TK-1002").getDurum());
    }

    @Test
    void karsidanOdemedeUrunVeUcretDogruKisiyeDoner() {
        var s = new KargoSistemi();
        var u = s.getUrunler().getFirst();
        var g = new HesapServisi().musteriBul("taha");
        var a = new Hesap("alici","test","Deniz","05550000009",HesapRolu.MUSTERI);
        g.envantereEkle(u,1);
        a.paraYukle(500,"Bakiye");
        var talep = s.gonderiTalebiOlustur(g,a,u,1,"",OdemeTipi.ALICI);
        s.aliciOnayla(a,talep.getNumara(),new Adres("Fırat","Çınar","11","5").toString());
        var k = s.gonderiKabulEt(gorevli,talep.getNumara());
        s.gunIlerlet(admin,7);
        assertEquals(GonderiDurumu.IADE_EDILDI,talep.getDurum());
        assertEquals(1,g.getEnvanterAdet(u));
        assertEquals(0,a.getEnvanterAdet(u));
        assertEquals(500,a.getBakiye());
        assertEquals(2500,g.getBakiye());
        assertFalse(s.iptalOlur(k.getTakipNumarasi()));
    }

    @Test
    void randevuGecmedenDagitimaCikmaz() {
        var s = new KargoSistemi();
        var k = s.kargoBul("TK-1001");
        k.randevuAl(LocalDate.now().plusDays(5).atTime(12,0));
        s.gunIlerlet(admin,4);
        assertEquals(KargoDurumu.TRANSFERDE,k.getDurum());
        s.gunIlerlet(admin,2);
        assertEquals(KargoDurumu.DAGITIMDA,k.getDurum());
    }

    @Test
    void yetkisizVeyaGecersizIstekSunumuBaslatmaz() {
        var s = new KargoSistemi();
        var h = new HesapServisi().musteriBul("taha");
        assertThrows(IllegalArgumentException.class,()->s.gunIlerlet(h,1));
        assertThrows(IllegalArgumentException.class,()->s.gunIlerlet(admin,0));
        assertThrows(IllegalArgumentException.class,()->s.gunIlerlet(admin,31));
        assertFalse(SunumSaati.aktif());
        assertEquals(KargoDurumu.TRANSFERDE,s.kargoBul("TK-1001").getDurum());
    }

    @Test
    void kaliciKayitDegismez(@TempDir Path dizin) throws Exception {
        Path dosya = dizin.resolve("test.dat");
        VeriDeposu depo = new VeriDeposu(dosya);
        var veri = depo.yukle();
        depo.kaydet(veri);
        var ilk = Files.readAllBytes(dosya);
        veri.getKargoSistemi().gunIlerlet(admin,7);
        depo.kaydet(veri);
        assertArrayEquals(ilk,Files.readAllBytes(dosya));
        SunumSaati.sifirla();
        assertEquals(KargoDurumu.TRANSFERDE,depo.yukle().getKargoSistemi().kargoBul("TK-1001").getDurum());
    }
}
