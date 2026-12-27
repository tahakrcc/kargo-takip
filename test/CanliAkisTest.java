import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;
import javax.swing.SwingUtilities;
import java.util.LinkedHashSet;

class CanliAkisTest {
    private final UygulamaVerisi v=SunumSaati.ornekler();
    private final KargoSistemi s=v.getKargoSistemi();
    private final HesapServisi hesaplar=v.getHesapServisi();
    private final Hesap admin=hesaplar.girisYap("admin","admin123");
    private final CanliAkis akis=s.akis();

    @AfterEach void kapat(){SunumSaati.sifirla();}

    @Test void ikiEkranAyniEtaptaKalir() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            var k=s.kargoBul("TK-1001");
            var yonetim=new HaritaPaneli(s,null,b->{},()->{});
            var takip=new HaritaPaneli(s,k,null,()->{});
            akis.bagla(yonetim);
            try {
                akis.zamanEkle(30);
                var ilk=akis.arac(k);
                var yol=akis.yollar().bul(ilk.hat());
                assertNotNull(yol);
                assertEquals(yol.konum(.25),akis.konum(ilk));
                akis.bagla(takip);
                var secim=new LinkedHashSet<YolRotasi.Hat>();
                takip.istekler(secim);
                assertEquals(java.util.Set.of(ilk.hat()),secim);
                yonetim.istekler(secim);
                assertTrue(secim.size()>1);
                assertEquals(akis.konum(ilk),akis.konum(akis.arac(k)));
                akis.zamanEkle(30);
                assertEquals(yol.konum(.50),akis.konum(akis.arac(k)));
                akis.ayir(yonetim);
                akis.ayir(takip);
                assertNull(akis.yollar());
                akis.bagla(takip);
                assertEquals(yol.konum(.50),akis.konum(akis.arac(k)));
                akis.zamanEkle(80);
                assertEquals(yol.konum(1),akis.konum(akis.arac(k)));
                assertEquals(KargoDurumu.TRANSFERDE,k.getDurum());
                s.depoIslemi(admin,k.varisSubesi(),k.getTakipNumarasi(),DepoIslemi.VARIS);
                akis.yenile();
                assertNull(akis.arac(k));
                secim.clear();
                takip.istekler(secim);
                assertTrue(secim.isEmpty());
            } finally {
                if(akis.yollar()!=null) akis.ayir(takip);
                if(akis.yollar()!=null) akis.ayir(yonetim);
            }
        });
    }

    @Test void tekKuryeIkiPaketVeSonrakiDurak(){
        var ece=hesaplar.girisYap("ece","kurye123");
        var a=s.kargoBul("TK-1001");
        var b=s.kargoBul("TK-1002");
        s.depoIslemi(admin,b.cikisSubesi(),"TK-1002",DepoIslemi.SEVK);
        for(var k:java.util.List.of(a,b)){
            String no=k.getTakipNumarasi();
            s.depoIslemi(admin,k.varisSubesi(),no,DepoIslemi.VARIS);
            s.kuryeAta(admin,no,ece.getKurye());
            s.zimmetAl(ece,no);
        }
        akis.yenile();
        assertNotNull(akis.arac(a));
        assertSame(akis.arac(a),akis.arac(b));
        var ilk=akis.arac(a).k();
        var diger=ilk==a?b:a;
        s.kuryeTeslimEt(ece,ilk.getTakipNumarasi(),ilk.getTeslimKodu(),ilk.getAlici().getAd());
        akis.yenile();
        assertNull(akis.arac(ilk));
        assertSame(diger,akis.arac(diger).k());
        assertEquals(new YolRotasi.Nokta(s.getRota(ilk).getLast()),akis.arac(diger).hat().bas());
        assertEquals(0,akis.oran(akis.arac(diger)));
    }

    @Test void ornekAkisDuraklatmaVeDevam(){
        akis.baslat(admin,hesaplar);
        var k=s.sim().duraklar(Kurye.ECE).getFirst();
        var t=akis.arac(k);
        akis.zamanEkle(2);
        double once=akis.oran(t);
        assertTrue(once>0);
        akis.duraklat();
        akis.zamanEkle(20);
        assertEquals(once,akis.oran(akis.arac(k)));
        akis.baslat(admin,hesaplar);
        akis.zamanEkle(1);
        assertTrue(akis.oran(akis.arac(k))>once);
        akis.zamanEkle(3);
        assertTrue(k.kapandiMi() || akis.oran(akis.arac(k))>once);
    }

    @Test void ornekRotadaSureTrafikleDegisirVeDuraklatilincaSabitKalir(){
        akis.baslat(admin,hesaplar);
        var k=s.sim().duraklar(Kurye.ECE).getFirst();
        int normal=akis.tahmin(k).dakika();
        s.sim().ayarla(admin,"Kar","Kilitli",false,false);
        akis.yenile();
        int yogun=akis.tahmin(k).dakika();
        assertTrue(yogun>normal);
        akis.zamanEkle(2);
        var kalan=akis.tahmin(k);
        assertEquals(yogun-5,kalan.dakika());
        akis.duraklat();
        akis.zamanEkle(8);
        assertEquals(kalan,akis.tahmin(k));
    }
}
