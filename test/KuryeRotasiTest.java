import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.util.*;
import javax.swing.SwingUtilities;

class KuryeRotasiTest {
    private final KargoSistemi s=new KargoSistemi();
    private final HesapServisi hesaplar=new HesapServisi();
    private final Hesap admin=hesaplar.girisYap("admin","admin123");
    private final Hesap ece=hesaplar.girisYap("ece","kurye123");
    private final Hesap ali=hesaplar.girisYap("ali","kurye123");

    private Kargo ata(Hesap h,String bina) {
        var g=new Gorevli("Personel","05550000001");
        var adres=new Adres("Yenişehir","Lale",bina,"").subeIle(Sube.MERKEZ);
        var k=s.kargoOlustur(g,new Gonderici("Mağaza","05008889999"),
            new Alici("Deniz Kaya","05007001001",adres),"Kutu",1.1);
        for(int i=0;i<3;i++) s.kargoIlerlet(g,k.getTakipNumarasi());
        s.kuryeAta(admin,k.getTakipNumarasi(),h.getKurye());
        return k;
    }

    private Kargo zimmet(Hesap h,String bina) {
        var k=ata(h,bina);
        s.zimmetAl(h,k.getTakipNumarasi());
        return k;
    }

    @Test void yalnizOturumdakiKuryeninZimmetleri() throws Exception {
        var ilk=zimmet(ece,"11");
        var atanan=ata(ece,"20");
        zimmet(ali,"31");
        var rota=KuryeRotasi.olustur(s,ece);
        assertEquals(List.of(atanan),rota.atananlar());
        assertEquals(1,rota.duraklar().size());
        assertSame(ilk,rota.duraklar().getFirst().kargo());
        assertThrows(IllegalArgumentException.class,()->KuryeRotasi.olustur(s,admin));
        assertThrows(IllegalArgumentException.class,()->KuryeRotasi.olustur(s,hesaplar.musteriBul("taha")));
        s.akis().yenile();
        SwingUtilities.invokeAndWait(()->{
            var panel=new HaritaPaneli(s,new KuryeIsaretleri(rota),()->{});
            panel.yenile();
            var istekler=new LinkedHashSet<YolRotasi.Hat>();
            panel.istekler(istekler);
            assertEquals(Set.of(s.akis().arac(ilk).hat()),istekler);
        });
    }

    @Test void operasyonSirasiVeTeslimdenSonraKalanDuraklar(){
        zimmet(ece,"23");
        zimmet(ece,"37");
        zimmet(ece,"12");
        for(int adet=3;adet>0;adet--){
            s.akis().yenile();
            var rota=KuryeRotasi.olustur(s,ece);
            var seferler=s.akis().seferler().stream().filter(rota::kapsar).toList();
            assertEquals(adet,rota.duraklar().size());
            assertEquals(adet,seferler.size());
            for(int i=0;i<adet;i++){
                var durak=rota.duraklar().get(i);
                assertEquals(i+1,durak.sira());
                assertSame(durak.kargo(),seferler.get(i).k());
                assertEquals(durak.hedef(),seferler.get(i).hat().son());
                assertEquals(i==0,seferler.get(i).aktif());
                assertTrue(s.dagitim().sira(durak.kargo()).startsWith("Önünüzde "+i+" teslimat"));
            }
            var k=rota.duraklar().getFirst().kargo();
            s.kuryeTeslimEt(ece,k.getTakipNumarasi(),k.getTeslimKodu(),k.getAlici().getAd());
        }
        assertTrue(KuryeRotasi.olustur(s,ece).duraklar().isEmpty());
    }

    @Test void basarisizPaketYenidenDagitimaKadarNumarasiz(){
        var k=zimmet(ece,"11");
        var diger=zimmet(ece,"14");
        s.kuryeTeslimEdemedi(ece,k.getTakipNumarasi(),"Alıcı evde yok");
        var rota=KuryeRotasi.olustur(s,ece);
        assertSame(diger,rota.duraklar().getFirst().kargo());
        assertEquals(1,rota.duraklar().getFirst().sira());
        assertEquals("!",rota.duraklar().getLast().numara());
        assertSame(k,rota.duraklar().getLast().kargo());
        s.kuryeYenidenDene(ece,k.getTakipNumarasi());
        var yeni=KuryeRotasi.olustur(s,ece);
        assertEquals(List.of(1,2),yeni.duraklar().stream().map(KuryeRotasi.Durak::sira).toList());
    }

    @Test void ayniBinadakiPaketlerAyriSecilir(){
        zimmet(ece,"11");
        zimmet(ece,"11");
        var rota=KuryeRotasi.olustur(s,ece);
        var isaretler=new KuryeIsaretleri(rota);
        var hedef=rota.duraklar().getFirst().hedef();
        var arac=new Point(250,120);
        var g=new BufferedImage(500,320,BufferedImage.TYPE_INT_RGB).createGraphics();
        try {
            isaretler.ciz(g,(int)Math.round(hedef.x()*256)-250,(int)Math.round(hedef.y()*256)-160,
                256,500,320,arac);
        } finally { g.dispose(); }
        assertNull(isaretler.yakin(arac));
        var gorunen=new HashSet<KuryeRotasi.Durak>();
        for(int y=10;y<320;y+=10) for(int x=10;x<500;x+=10){
            var d=isaretler.yakin(new Point(x,y));
            if(d!=null) gorunen.add(d);
        }
        assertEquals(new HashSet<>(rota.duraklar()),gorunen);
    }

    @Test void canliVarisSadeceKendiKuryesininKalanYolunuVeDuraklariniSayar(){
        var akis=s.akis();
        zimmet(ali,"14");
        var bos=ata(ece,"23");
        assertNull(akis.tahmin(bos));
        s.zimmetAl(ece,bos.getTakipNumarasi());
        zimmet(ece,"34");
        akis.yenile();
        var rota=s.sim().duraklar(Kurye.ECE);
        var ilk=rota.getFirst();
        var son=rota.getLast();
        assertEquals(new CanliAkis.VarisTahmini(1,30),akis.tahmin(son));
        akis.zamanEkle(37.5);
        assertEquals(new CanliAkis.VarisTahmini(0,8),akis.tahmin(ilk));
        assertEquals(new CanliAkis.VarisTahmini(1,23),akis.tahmin(son));
        akis.zamanEkle(37.5);
        assertEquals(new CanliAkis.VarisTahmini(0,0),akis.tahmin(ilk));
        assertEquals(new CanliAkis.VarisTahmini(1,15),akis.tahmin(son));
        s.kuryeTeslimEt(ece,ilk.getTakipNumarasi(),ilk.getTeslimKodu(),ilk.getAlici().getAd());
        akis.yenile();
        assertNull(akis.tahmin(ilk));
        assertEquals(new CanliAkis.VarisTahmini(0,15),akis.tahmin(son));
    }

    @Test void bekleyenVeBasarisizTeslimattaYanilticiDakikaGosterilmez(){
        var k=zimmet(ece,"31");
        var diger=zimmet(ece,"32");
        var akis=s.akis();
        s.kuryeTeslimEdemedi(ece,k.getTakipNumarasi(),"Alıcı evde yok");
        akis.yenile();
        assertNull(akis.tahmin(k));
        assertNull(akis.arac(k));
        assertEquals(0,akis.tahmin(diger).onceki());
        s.filo().ayarla(admin,Kurye.ECE,new Filo.Arac(250,350,0,0,"Arıza"));
        akis.yenile();
        assertEquals(new CanliAkis.VarisTahmini(0,null),akis.tahmin(diger));
    }

    @Test void randevuOncesiSureBeklemede(){
        var k=ata(ece,"21");
        k.randevuAl(SunumSaati.simdi().toLocalDate().plusDays(1).atTime(12,0));
        s.zimmetAl(ece,k.getTakipNumarasi());
        s.akis().yenile();
        assertNull(s.akis().tahmin(k).dakika());
    }
}
