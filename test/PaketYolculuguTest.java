import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PaketYolculuguTest {
    private final KargoSistemi sistem=new KargoSistemi();
    private final HesapServisi hesaplar=new HesapServisi();
    private final Hesap admin=hesaplar.girisYap("admin","admin123");
    private final Hesap kurye=hesaplar.girisYap("ece","kurye123");
    private final Hesap alici=hesaplar.musteriBul("taha");
    private final Gorevli personel=new Gorevli("Görevli","05555550000");
    private final Kargo k=sistem.kargoBul("TK-1001");

    @AfterEach void sifirla() { SunumSaati.sifirla(); }

    private PaketYolculugu.Asama son() {
        var tur=PaketYolculugu.gecmis(k);
        tur.ilerle(3600);
        return tur.adim().sahne();
    }

    @Test void ornekTurHizVeAtlama() {
        var tur=PaketYolculugu.ornek();
        assertEquals(10,tur.adet());
        tur.ilerle(16);
        assertEquals(PaketYolculugu.Asama.YUKLE,tur.adim().sahne());
        assertEquals(.75,tur.oran(),.0001);
        tur.git(-1);
        assertEquals(0,tur.sira());
        tur.ilerle(3*16);
        assertTrue(tur.bitti());
        assertEquals(PaketYolculugu.Asama.TESLIM,tur.adim().sahne());
        assertNull(tur.adim().kayit());
    }

    @Test void gecmisKayitSinirindaDurur() {
        var log=k.getHareketler();
        var tur=PaketYolculugu.gecmis(k);
        tur.sonHareketeGit();
        assertEquals(PaketYolculugu.Asama.YUKLE,tur.adim().sahne());
        tur.ilerle(100);
        assertSame(log.getLast(),tur.adim().kayit());
        assertEquals(PaketYolculugu.Asama.YOL,tur.adim().sahne());
        assertEquals(KargoDurumu.TRANSFERDE,k.getDurum());
        assertEquals(log,k.getHareketler());
    }

    @Test void zimmetTekrarDenemeVeTeslim() {
        sistem.depoIslemi(admin,k.varisSubesi(),"TK-1001",DepoIslemi.VARIS);
        assertEquals(PaketYolculugu.Asama.VARIS,son());
        sistem.kuryeAta(admin,"TK-1001",Kurye.ECE);
        sistem.zimmetAl(kurye,"TK-1001");
        assertEquals(PaketYolculugu.Asama.KURYE,son());
        sistem.kuryeTeslimEdemedi(kurye,"TK-1001","Evde yok");
        assertEquals(PaketYolculugu.Asama.BEKLE,son());
        sistem.kuryeYenidenDene(kurye,"TK-1001");
        assertThrows(IllegalArgumentException.class,()->sistem.kuryeTeslimEt(kurye,"TK-1001","0000",alici.getAd()));
        assertEquals(PaketYolculugu.Asama.KURYE,son());
        sistem.kuryeTeslimEt(kurye,"TK-1001",sistem.teslimQr(alici,k),alici.getAd());
        assertEquals(PaketYolculugu.Asama.TESLIM,son());
    }

    private void subeyeBirak() {
        sistem.teslimatTercihiDegistir(alici,"TK-1001",k.getTakipKodu(),TeslimatTercihi.SUBEDEN);
        sistem.kargoIlerlet(personel,"TK-1001");
        assertEquals(PaketYolculugu.Asama.SUBE,son());
    }

    @Test void subedeTeslimEveGosterilmez() {
        subeyeBirak();
        sistem.kargoIlerlet(personel,"TK-1001",k.getTeslimKodu());
        assertEquals(PaketYolculugu.Asama.SUBE_TESLIM,son());
    }

    @Test void iadeSahneleri() {
        subeyeBirak();
        SunumSaati.dakika(60*24*4);
        sistem.kargoIlerlet(personel,"TK-1001");
        assertEquals(PaketYolculugu.Asama.DONUS,son());
        sistem.kargoIlerlet(personel,"TK-1001");
        assertEquals(PaketYolculugu.Asama.IADE,son());
    }

    @Test void rafHareketiGercekPlaniIzler() {
        sistem.depoIslemi(admin,k.varisSubesi(),"TK-1001",DepoIslemi.VARIS);
        sistem.raflar().tasi(admin,"TK-1001","J-10");
        var depo=sistem.depo(admin,k.varisSubesi());
        assertSame(k,sistem.raflar().onizle(depo).get("J-10"));
        assertEquals(99,DepoSahnesi.goz("J-10"));
        assertEquals(259,DepoSahnesi.goz("Z-10"));
    }
}
