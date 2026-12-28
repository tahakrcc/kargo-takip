import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.*;

class YeniOperasyonTest {
    final KargoSistemi s=new KargoSistemi();
    final HesapServisi hs=new HesapServisi();
    final Hesap a=hs.girisYap("admin","admin123"), e=hs.girisYap("ece","kurye123"), m=hs.musteriBul("taha");
    final Gorevli g=new Gorevli(a.getAd(),a.getTelefon());
    final Kargo k=s.kargoBul("TK-1001");
    final String n=k.getTakipNumarasi();
    @AfterEach void bitir(){SunumSaati.sifirla();}
    void zimmet(Kargo t){
        String no=t.getTakipNumarasi();
        while(t.getDurum()!=KargoDurumu.VARIS_SUBESINDE) s.kargoIlerlet(g,no);
        s.kuryeAta(a,no,e.getKurye());
        s.zimmetAl(e,no);
    }
    @Test void duraklarVeYuk(){
        for(int i=1;i<=8;i++){
            var adres=new Adres("Fırat","Lale",""+i,"").subeIle(Sube.MERKEZ);
            zimmet(s.kargoOlustur(g,k.getGonderici(),new Alici("Deniz Kaya","05007001001",adres),"Test",i,
                new Paket(new StandartKargo(),12,10,15,i%3==0)));
        }
        var x=e.getKurye();
        var ilk=s.sim().normal(x);
        var son=s.sim().duraklar(x);
        assertSame(ilk.getFirst(),son.getFirst());
        assertEquals(new HashSet<>(ilk),new HashSet<>(son));
        assertTrue(RotaPlani.km(s,son)<=RotaPlani.km(s,ilk)+1e-6);
        var plan=YukPlani.olustur(s,x);
        assertEquals(8,plan.yerler().size());
        assertTrue(plan.doluluk()>0);
        var yerler=new HashSet<String>();
        for(var y:plan.yerler()){
            assertTrue(yerler.add(y.bolme()+":"+y.ust()));
            assertSame(son.get(y.durak()-1),y.k());
            if(y.k().getPaket().hassas())assertTrue(y.ust());
        }
    }
    @Test void dolapKaydi() throws Exception {
        zimmet(k);
        s.dagitim().dolap(m,n);
        s.dagitim().birak(e,n,n);
        var veri=BulutKaydi.yaz(new UygulamaVerisi(s,hs));
        var okunan=VeriDeposu.oku(new java.io.ByteArrayInputStream(veri)).getKargoSistemi();
        var paket=okunan.kargoBul(n);
        assertEquals(k.dolapGoz(),paket.dolapGoz());
        assertTrue(okunan.dagitim().hazir(paket));
    }
    @Test void sunumTeslimi(){
        var tur=new SunumTuru();
        var hat=new SunumHatti();
        tur.ilerle(8);
        assertTrue(tur.kargo.zimmetli());
        assertFalse(tur.qr.isBlank());
        hat.yayinla(tur.qr);
        assertFalse(hat.tara("yanlis"));
        assertTrue(hat.tara(tur.qr));
        tur.ilerle(9);
        assertThrows(IllegalArgumentException.class,()->tur.teslim("yanlis"));
        tur.teslim(hat.onay());
        assertTrue(tur.kargo.kapandiMi());
        assertThrows(IllegalArgumentException.class,()->tur.teslim(hat.onay()));
        assertTrue(s.getSiparisler().isEmpty());
        assertFalse(SunumSaati.aktif());
    }
    @Test void karar(){
        var karar=new KararDestegi(s,a);
        assertThrows(IllegalArgumentException.class,()->new KararDestegi(s,m));
        var net=s.finans().gunlukNet(a);
        assertEquals(7,net.size());
        s.finans().gider(a,Sube.MERKEZ,"Yakıt",999,"Depo");
        var gun=SunumSaati.tarih().split(" ")[0];
        assertEquals(net.get(gun)-999,s.finans().gunlukNet(a).get(gun));
        assertTrue(karar.yarin().contains("Merkez"));
        assertTrue(karar.verim().contains("44TK101"));
    }
    @Test void krizler(){
        s.sim().baslat(a,hs);
        var kriz=s.sim().kriz;
        assertThrows(IllegalArgumentException.class,()->kriz.baslat(m,0,k));
        for(int i=0;i<6;i++){
            boolean depo=i==3;
            var t=s.kargolariGetir().stream().filter(b->s.sim().ornekMi(b) &&
                (depo?b.getDurum()==KargoDurumu.TRANSFERDE:b.zimmetli())).findFirst().orElseThrow();
            var eski=t.getKurye();
            var sube=t.varisSubesi();
            kriz.baslat(a,i,t);
            assertTrue(s.sim().beklemede(t));
            if(!depo) assertNull(s.akis().tahmin(t).dakika());
            assertFalse(kriz.oner().isEmpty());
            kriz.bitir(a,true);
            if(depo) assertNotEquals(sube,t.varisSubesi());
            else assertNotEquals(eski,t.getKurye());
            assertFalse(s.sim().beklemede(t));
        }
    }
    @Test void dolap(){
        zimmet(k);
        s.dagitim().dolap(m,n);
        assertFalse(s.dagitim().hazir(k));
        assertThrows(IllegalStateException.class,()->s.dagitim().dolaptanAl(m,n,k.getTeslimKodu()));
        assertThrows(IllegalArgumentException.class,()->s.dagitim().birak(e,n,"TK-1002"));
        s.dagitim().birak(e,n,"takip/"+n);
        assertTrue(s.dagitim().hazir(k));
        assertFalse(k.zimmetli());
        assertTrue(k.kapakZamani()>0);
        s.dagitim().dolaptanAl(m,n,k.getTeslimKodu());
        assertTrue(k.kapandiMi());
        assertThrows(IllegalArgumentException.class,()->s.dagitim().dolaptanAl(m,n,k.getTeslimKodu()));
    }
}
