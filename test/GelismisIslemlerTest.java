import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GelismisIslemlerTest {
    private final KargoSistemi sistem = new KargoSistemi();
    private final HesapServisi servis = new HesapServisi();
    private final Hesap musteri = servis.musteriBul("taha");
    private final Hesap yonetici = servis.girisYap("admin", "admin123");
    private final Hesap diger = servis.kullaniciOlustur(yonetici, "testuser", "test", "Test Alıcı", "05550000003", HesapRolu.MUSTERI);
    private final Gorevli gorevli = new Gorevli("Test Görevlisi", "05550000002");
    private final Urun urun = sistem.getUrunler().getFirst();
    private final String adres = "Malatya Battalgazi Mahallesi Çınar Sokak No 11";
    private final Paket ekspres = new Paket(new EkspresKargo(), 30, 20, 20, true);

    private Siparis siparisVer() {
        musteri.sepeteEkle(urun, 1);
        return sistem.sepettenSiparisOlustur(musteri, adres, ekspres, "");
    }

    @Test
    void otomatikKutuAdetVeUrunlerleGuncellenir() {
        musteri.sepeteEkle(urun, 1);
        assertEquals(new Kutu(12,15,8,false), musteri.getSepetKutusu());
        assertEquals(65, sistem.sepetKargo(musteri));
        musteri.sepetAdediAyarla(urun,2);
        assertEquals(new Kutu(12,15,16,false), musteri.getSepetKutusu());
        Urun termos = sistem.getUrunler().get(2);
        musteri.sepeteEkle(termos,1);
        assertEquals(new Kutu(12,30,26,true), musteri.getSepetKutusu());
        assertEquals(130, sistem.sepetKargo(musteri));
        int toplam = sistem.sepetToplam(musteri);
        Siparis siparis = sistem.sepettenSiparisOlustur(musteri,adres);
        assertEquals(toplam, siparis.getGenelToplam());
        Kargo k = sistem.siparisKabulEt(gorevli,siparis.getNumara());
        assertEquals(3.12, k.getPaket().desi(), 0.001);
        assertTrue(k.getPaket().hassas());
        assertEquals(130,k.getUcret());
    }

    @Test
    void ozelKutuVeHacimSiniri() {
        Kutu kutu = new Kutu(30,40,20,true);
        sistem.urunDuzenle(yonetici,urun,urun.getAd(),urun.getAciklama(),100,10,true,kutu);
        musteri.sepeteEkle(urun,4);
        int bakiye = musteri.getBakiye();
        assertThrows(IllegalArgumentException.class,()->sistem.sepettenSiparisOlustur(musteri,adres));
        assertEquals(bakiye,musteri.getBakiye());
        assertEquals(10,urun.getStok());
        musteri.sepetAdediAyarla(urun,1);
        assertEquals(190,sistem.sepetKargo(musteri));
        musteri.envantereEkle(urun,2);
        var g = sistem.gonderiTalebiOlustur(musteri,diger,urun,2,adres,OdemeTipi.GONDERICI);
        assertEquals(16,g.getPaket().desi());
        assertEquals(310,g.getUcret());
    }

    @Test
    void desiVeHizmetFarki() {
        assertEquals(4, ekspres.desi());
        assertEquals(165, sistem.tarife().hesapla(1, ekspres));
        assertEquals(180, sistem.tarife().hesapla(4.1, ekspres));
        assertEquals(140, sistem.tarife().hesapla(1, new Paket(new AyniGunKargo(), 0, 0, 0, false)));
        assertThrows(IllegalArgumentException.class, () -> new Paket(new StandartKargo(), 40, 0, 15, true));
        assertThrows(IllegalArgumentException.class, () -> new Paket(new EkspresKargo(), 60, 60, 60, true));
        assertThrows(IllegalArgumentException.class, () -> sistem.tarife().hesapla(Double.NaN, ekspres));
    }

    @Test
    void fiyatVeIndirimSiparisAnindaSabitlenir() {
        sistem.yonetim().kuponAyarla(yonetici,"YAZ25",25);
        musteri.sepeteEkle(urun,1);
        int once = musteri.getBakiye();
        Siparis s = sistem.sepettenSiparisOlustur(musteri,adres,ekspres,"yaz25");
        assertEquals(199, s.getIndirim());
        assertEquals(765, s.getGenelToplam());
        assertEquals(once-765, musteri.getBakiye());
        String eskiOzet = s.getOzet();
        sistem.urunDuzenle(yonetici,urun,"Kablosuz kulaklık","Yeni açıklama",320,14,true);
        assertEquals(eskiOzet,s.getOzet());
        sistem.yonetim().tarifeDegistir(yonetici,new Tarife(75,20,50,100,30));
        Kargo k = sistem.siparisKabulEt(gorevli,s.getNumara());
        assertEquals(165,k.getUcret());
        assertEquals(799,s.getKalemler().getFirst().getTutar());
        assertEquals(s.getTarih().plusHours(24),k.sonSaat());
        for (int i=0; i<3; i++) assertEquals(765L,new SatisRaporu(sistem,yonetici,i).gelir().values().stream().mapToLong(x->x).sum());
        sistem.iptalEt(musteri,s.getNumara());
        assertEquals(once,musteri.getBakiye());
        assertEquals(15,urun.getStok());
        assertTrue(new SatisRaporu(sistem,yonetici,0).urunler().isEmpty());
        assertThrows(IllegalStateException.class,()-> sistem.kargoIlerlet(gorevli,k.getTakipNumarasi()));
        assertThrows(IllegalStateException.class,()-> sistem.iptalEt(musteri,s.getNumara()));
        assertEquals(once,musteri.getBakiye());
    }

    @Test
    void kuponStokVeBakiyeHatasindaYanEtkiOlmaz() {
        musteri.sepeteEkle(urun,1);
        int once = musteri.getBakiye();
        assertThrows(IllegalArgumentException.class,()-> sistem.sepettenSiparisOlustur(musteri,adres,ekspres,"YOK"));
        sistem.urunDuzenle(yonetici,urun,10000,2,true);
        assertThrows(IllegalArgumentException.class,()-> sistem.sepettenSiparisOlustur(musteri,adres));
        assertEquals(2,urun.getStok());
        sistem.urunDuzenle(yonetici,urun,100,0,true);
        assertThrows(IllegalStateException.class,()-> sistem.sepettenSiparisOlustur(musteri,adres));
        assertFalse(musteri.sepetBosMu());
        assertEquals(once,musteri.getBakiye());
        assertTrue(sistem.getSiparisler().isEmpty());
    }

    @Test
    void tekrarSiparisVeRetStogu() {
        Siparis s = siparisVer();
        assertEquals(49,urun.getStok());
        sistem.siparisReddet(gorevli,s.getNumara());
        assertEquals(50,urun.getStok());
        assertThrows(IllegalArgumentException.class,()-> sistem.tekrarSepeteEkle(diger,s.getNumara()));
        sistem.tekrarSepeteEkle(musteri,s.getNumara());
        assertEquals(1,musteri.getSepetKalemleri().size());
        sistem.urunDuzenle(yonetici,urun,799,50,false);
        assertFalse(sistem.getUrunler().contains(urun));
        assertThrows(IllegalStateException.class,()-> sistem.tekrarSepeteEkle(musteri,s.getNumara()));
        assertEquals(1,musteri.getSepetKalemleri().getFirst().getAdet());
    }

    @Test
    void karsiOdemeIptalindeDogruKisiyeIade() {
        musteri.envantereEkle(urun,2);
        diger.paraYukle(500,"Test");
        int eski = diger.getBakiye();
        GonderiTalebi t = sistem.gonderiTalebiOlustur(musteri,diger,urun,2,adres,OdemeTipi.ALICI,ekspres);
        sistem.aliciOnayla(diger,t.getNumara());
        assertEquals(eski-165,diger.getBakiye());
        Kargo k = sistem.gonderiKabulEt(gorevli,t.getNumara());
        assertEquals(165,k.getUcret());
        assertThrows(IllegalStateException.class,()-> sistem.iptalEt(diger,t.getNumara()));
        sistem.iptalEt(musteri,t.getNumara());
        assertEquals(eski,diger.getBakiye());
        assertEquals(2,musteri.getEnvanterAdet(urun));
        assertEquals(KargoDurumu.IPTAL,k.getDurum());
        assertThrows(IllegalStateException.class,()-> sistem.iptalEt(musteri,t.getNumara()));
    }

    @Test
    void randevuTeslimatPuanVeIade() {
        Siparis s = siparisVer();
        Kargo k = sistem.siparisKabulEt(gorevli,s.getNumara());
        String no = k.getTakipNumarasi();
        Kurye kurye = sistem.yonetim().ekip(yonetici).getFirst();
        assertThrows(IllegalArgumentException.class,()-> sistem.kuryeAta(musteri,no,kurye));
        sistem.kuryeAta(yonetici,no,kurye);
        LocalDateTime saat = LocalDate.now().plusDays(2).atTime(12,0);
        assertThrows(IllegalArgumentException.class,()-> sistem.randevuAl(diger,no,saat));
        sistem.randevuAl(musteri,no,saat);
        assertEquals(saat.plusHours(3),k.sonSaat());
        sistem.kargoIlerlet(gorevli,no);
        assertThrows(IllegalStateException.class,()-> sistem.iptalEt(musteri,s.getNumara()));
        sistem.kargoIlerlet(gorevli,no);
        sistem.zimmetAl(servis.girisYap("ece","kurye123"),no);
        assertThrows(IllegalStateException.class,()-> sistem.randevuAl(musteri,no,saat));
        assertThrows(IllegalStateException.class,()-> sistem.puanla(musteri,no,4,""));
        sistem.kargoIlerlet(gorevli,no,k.getTeslimKodu());
        sistem.puanla(musteri,no,5,"Hızlı");
        assertThrows(IllegalStateException.class,()-> sistem.puanla(musteri,no,1,""));
        assertTrue(new SatisRaporu(sistem,yonetici,0).kuryeler().getFirst().contains("1 teslim"));
        IadeTalebi iade = sistem.iadeTalebiOlustur(musteri,s.getNumara(),"Yanlış ürün");
        Kargo donus = sistem.iadeKabulEt(gorevli,iade.getNumara());
        assertEquals(ekspres.desi(),donus.getPaket().desi());
        assertTrue(donus.getPaket().hassas());
        assertInstanceOf(StandartKargo.class,donus.getPaket().tur());
        String iadeNo = donus.getTakipNumarasi();
        sistem.kuryeAta(yonetici,iadeNo,kurye);
        for (int i=0; i<2; i++) sistem.kargoIlerlet(gorevli,iadeNo);
        sistem.zimmetAl(servis.girisYap("ece","kurye123"),iadeNo);
        sistem.kargoIlerlet(gorevli,iadeNo);
        assertEquals(50,urun.getStok());
        assertTrue(new SatisRaporu(sistem,yonetici,0).urunler().isEmpty());
    }

    @Test
    void gecikmeTekBildirimGonderir() {
        sistem.gecikmeleriKontrolEt(LocalDateTime.now().plusDays(4));
        int adet = sistem.bildirimleriGetir(musteri).size();
        assertTrue(sistem.bildirimleriGetir(musteri).stream().anyMatch(b->b.getMesaj().contains("saati geçti")));
        sistem.gecikmeleriKontrolEt(LocalDateTime.now().plusDays(5));
        assertEquals(adet,sistem.bildirimleriGetir(musteri).size());
    }

    @Test
    void destekVeYetkiKontrolu() {
        Yonetim y = sistem.yonetim();
        assertThrows(IllegalArgumentException.class,()-> y.kuponAyarla(musteri,"KUPON",20));
        assertThrows(IllegalArgumentException.class,()-> sistem.urunEkle(musteri,"Saat","",1,20,2));
        assertThrows(IllegalArgumentException.class,()-> y.gunluk(musteri));
        y.talepAc(musteri,"Sipariş nerede?");
        assertTrue(y.talepler(diger).isEmpty());
        var t = y.talepler(yonetici).getFirst();
        assertThrows(IllegalArgumentException.class,()-> sistem.yanitla(diger,t,"İşlemde"));
        sistem.yanitla(yonetici,t,"Yolda");
        assertFalse(t.acikMi());
        assertTrue(sistem.bildirimleriGetir(musteri).getLast().getMesaj().contains("Yolda"));
        assertFalse(y.gunluk(yonetici).isEmpty());
    }

    @Test
    void profilDegisimiKargoVeBildirimleriKorur() {
        String eski = diger.getTelefon();
        diger.sepeteEkle(urun,1);
        Siparis sip = sistem.sepettenSiparisOlustur(diger,adres);
        Kargo k = sistem.siparisKabulEt(gorevli,sip.getNumara());
        int bildirim = sistem.bildirimleriGetir(diger).size();
        assertThrows(IllegalArgumentException.class,()->servis.profilGuncelle(diger,"test","Deneme",musteri.getTelefon(),"",sistem));
        assertThrows(IllegalArgumentException.class,()->servis.profilGuncelle(diger,"hata","Deneme","05551110000","",sistem));
        servis.profilGuncelle(diger,"test","Yeni Ad","05551110000","yeniparola",sistem);
        assertSame(diger,servis.girisYap("testuser","yeniparola"));
        assertTrue(sistem.kargolariGetir(diger).contains(k));
        assertEquals(bildirim,sistem.bildirimleriGetir(diger).size());
        Hesap baska = servis.kullaniciOlustur(yonetici,"baska","test","Başka Kişi",eski,HesapRolu.MUSTERI);
        assertTrue(sistem.kargolariGetir(baska).isEmpty());
        assertTrue(sistem.bildirimleriGetir(baska).isEmpty());
    }

    @Test
    void bagliKargoGorevliTarafindanIptalEdilemez() {
        Siparis s = siparisVer();
        Kargo k = sistem.siparisKabulEt(gorevli,s.getNumara());
        assertThrows(IllegalStateException.class,()-> sistem.kayitIptal(yonetici,k.getTakipNumarasi()));
        assertThrows(IllegalArgumentException.class,()-> sistem.kayitIptal(musteri,"TK-1002"));
        sistem.kayitIptal(yonetici,"TK-1002");
        assertEquals(KargoDurumu.IPTAL,sistem.kargoBul("TK-1002").getDurum());
        assertThrows(IllegalStateException.class,()-> sistem.kargoIlerlet(gorevli,"TK-1002"));
    }

    @Test
    void kaliciHesapVeIsletmeVerisi(@TempDir Path yol) throws Exception {
        musteri.adresEkle(adres);
        musteri.favoriDegistir(urun);
        Siparis s = siparisVer();
        sistem.yonetim().kuponAyarla(yonetici,"TEST",10);
        sistem.yonetim().talepAc(musteri,"Teslim ne zaman?");
        VeriDeposu depo = new VeriDeposu(yol.resolve("veri.dat"));
        depo.kaydet(new UygulamaVerisi(sistem,servis));
        var veri = depo.yukle();
        var h = veri.getHesapServisi().musteriBul("taha");
        var yeni = veri.getKargoSistemi();
        assertEquals(adres,h.getAdresler().getFirst());
        assertSame(yeni.getUrunler().getFirst(),h.getFavoriler().getFirst());
        assertEquals(10,yeni.yonetim().indirim("TEST",100));
        assertEquals(1,yeni.yonetim().talepler(h).size());
        assertEquals(4,yeni.siparisKabulEt(gorevli,s.getNumara()).getPaket().desi());
    }
}
