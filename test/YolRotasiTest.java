import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;
import java.util.*;
import java.nio.file.*;

class YolRotasiTest {
    @AfterEach void kapat(){SunumSaati.sifirla();}

    @Test void donusteKoseyiKesmez(){
        // Bir derece doğuya, ardından iki derece kuzeye.
        var yol=new YolRotasi("???_ibE_seK?");
        assertEquals(3,yol.adet());
        var donus=yol.konum(1.0/3);
        assertEquals(181.0/360,donus.x,1e-6);
        assertEquals(.5,donus.y,1e-6);
        assertEquals(181.0/360,yol.konum(.75).x,1e-9);
        assertEquals(.5,yol.konum(.2).y,1e-9);
        assertEquals(yol.konum(0),yol.konum(-1));
        assertEquals(yol.konum(1),yol.konum(2));
    }

    @Test void osrmVeGecersizYanit(){
        assertEquals("??\\?",YolServisi.koduBul("{\"geometry\": \"??\\\\?\"}"));
        assertThrows(IllegalArgumentException.class,()->YolServisi.koduBul("{\"code\":\"NoRoute\"}"));
        assertThrows(IllegalArgumentException.class,()->new YolRotasi("????_"));
        assertThrows(IllegalArgumentException.class,()->new YolRotasi("1234"));
    }

    @Test void ornekHatlarYolAginda()throws Exception{
        var servis=new YolServisi(()->{});
        try{
            var satirlar=Files.readAllLines(Path.of("harita/rotalar.txt"));
            assertEquals(12,satirlar.size());
            for(String satir:satirlar){
                var v=satir.split("[,; ]");
                var a=new YolRotasi.Nokta(Double.parseDouble(v[1]),Double.parseDouble(v[0]));
                var b=new YolRotasi.Nokta(Double.parseDouble(v[3]),Double.parseDouble(v[2]));
                var yol=servis.bul(new YolRotasi.Hat(a,b));
                assertNotNull(yol);
                assertTrue(yol.adet()>15);
                assertTrue(yol.konum(0).distance(a.x(),a.y())*40075017<350);
                assertTrue(yol.konum(1).distance(b.x(),b.y())*40075017<350);
            }
            var hat=new YolRotasi.Hat(Sube.MERKEZ.konum(),Sube.ISTANBUL.konum());
            var yol=servis.bul(hat);
            assertTrue(yol.adet()>10000);
            assertEquals(1106,yol.uzunluk()/1000,5);
            assertNull(servis.bul(new YolRotasi.Hat(hat.son(),hat.bas())));
        }finally{servis.kapat();}
    }

    @Test void konumVeSimulasyonAyniDuragiIzler(){
        var v=SunumSaati.ornekler();var hs=v.getHesapServisi();var s=v.getKargoSistemi();
        var a=hs.girisYap("admin","admin123");var sim=s.sim();
        sim.baslat(a,hs);
        var k=sim.duraklar(Kurye.ECE).getFirst();
        var hat=new YolRotasi.Hat(sim.cikis(k),s.getRota(k).getLast());
        var servis=new YolServisi(()->{});
        var yol=servis.bul(hat);
        servis.kapat();
        assertNotNull(yol);
        var p=yol.konum(sim.oran(k,.42));
        assertEquals(p,yol.konum(sim.oran(k,.42)));
        assertNotEquals(p,yol.konum(sim.oran(k,.75)));
        sim.ayarla(a,"Kar","Kilitli",false,false);
        sim.ileri(a,hs,15);
        assertSame(k,sim.duraklar(Kurye.ECE).getFirst());
        assertTrue(sim.oran(k,0)>0);
        assertEquals(.5,sim.oran(s.kargoBul("TK-1001"),.87));
    }
}
