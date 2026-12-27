import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import java.time.*;
import org.junit.jupiter.api.*;

class OperasyonTest {
    final KargoSistemi s=new KargoSistemi();
    final HesapServisi hs=new HesapServisi();
    final Hesap a=hs.girisYap("admin","admin123"), e=hs.girisYap("ece","kurye123"), m=hs.musteriBul("taha");
    final Kurye x=e.getKurye(), y=hs.girisYap("ali","kurye123").getKurye();
    final Gorevli g=new Gorevli(a.getAd(),a.getTelefon());
    final Kargo k=s.kargoBul("TK-1001"), t=s.kargoBul("TK-1002");
    final String n=k.getTakipNumarasi();
    final String adr=new Adres("Fırat","Çınar","5","").toString();
    @AfterEach void bitir(){SunumSaati.sifirla();}
    void dagit(){
        s.kargoIlerlet(g,n);
        s.kuryeAta(a,n,x);
        s.zimmetAl(e,n);
    }
    @Test void topluSevkTekIslem(){
        var f=s.filo();
        f.ayarla(a,x,new Filo.Arac(1,1,0,0,"Hazır"));
        var p=s.kargoOlustur(g,k.getGonderici(),k.getAlici(),"Ek",1);
        s.kargoIlerlet(g,p.getTakipNumarasi());
        var nos=List.of("TK-1002",p.getTakipNumarasi());
        assertThrows(IllegalStateException.class,()->f.sevk(a,x,nos));
        assertEquals(KargoDurumu.KABUL_EDILDI,t.getDurum());
        f.sevk(a,y,nos);
        assertEquals(2,f.yuk(y).size());
        s.kargoIlerlet(g,"TK-1002");
        assertEquals(List.of(p),f.yuk(y));
        assertThrows(IllegalArgumentException.class,()->f.devret(m,y,x));
        f.devret(a,y,x);
        assertEquals(List.of(p),f.yuk(x));
    }

    @Test void rafVeSayim(){
        var r=s.raflar();
        r.tasi(a,"TK-1002","B-01");
        assertEquals("B-01",r.raf(t));
        String sonuc=r.say(a,Sube.MERKEZ,List.of(n,n));
        assertTrue(sonuc.contains("Eksik [TK-1002] · Fazla [TK-1001] · Tekrar [TK-1001]"));
        r.ayarla(a,Sube.MERKEZ,1);
        assertThrows(IllegalStateException.class,()->s.kargoIlerlet(g,n));
        r.yonlendir(a,n,Sube.YESILYURT);
        s.kargoIlerlet(g,n);
        assertEquals(Sube.YESILYURT,k.depoSubesi());
    }

    @Test void mesajVeYetki(){
        s.dagitim().bolge(a,"Merkez",x);
        assertEquals(x,s.dagitim().oner(a,k));
        dagit();
        assertEquals(List.of(k),s.dagitim().rota(x));
        s.dagitim().tercih(m,n,"Güvenliğe bırak","Deniz Kaya");
        s.dagitim().mesaj(m,n,"Merhaba");
        assertEquals(1,s.dagitim().mesaj(e,n,"").size());
        assertThrows(IllegalArgumentException.class,()->s.kuryeTeslimEt(e,n,"1234","Başka kişi"));
        s.kuryeTeslimEt(e,n,"1234","Deniz Kaya");
    }
    @Test void dolapKodlu(){
        s.dagitim().dolap(m,n);
        s.kargoIlerlet(g,n);
        assertThrows(IllegalArgumentException.class,()->s.dagitim().dolaptanAl(m,n,"9999"));
        s.dagitim().dolaptanAl(m,n,"1234");
        assertTrue(k.kapandiMi());
    }

    @Test void adrestenCoklu(){
        var al=hs.kullaniciOlustur(a,"ayse","test","Ayşe","05551112233",HesapRolu.MUSTERI);
        var p=new AlimServisi.Teklif(2,3,4,"Elektronik",2500);
        s.alim().anlas(a,m,20);
        String no=s.alim().iste(m,al,adr,adr,"Telefon",p);
        s.alim().ata(a,no,x);
        assertThrows(IllegalArgumentException.class,()->s.alim().topla(a,no));
        var sonuc=s.alim().topla(e,no);
        assertEquals(3,new HashSet<>(sonuc).size());
        assertEquals(s.alim().birim(m,p)*3,s.alim().bakiye(m));
        assertThrows(IllegalStateException.class,()->s.alim().topla(e,no));
        assertEquals(3,s.depo(a,Sube.BATTALGAZI).stok().size());
    }

    @Test void kayipKilitler(){
        s.olaylar().ac(a,n,"Kayıp","Aktarmada bulunamadı");
        assertThrows(IllegalStateException.class,()->s.kargoIlerlet(g,n));
        s.olaylar().kapat(a,n,"Tazmin et","Ödendi",30);
        assertTrue(k.kapandiMi());
        assertThrows(IllegalArgumentException.class,()->s.olaylar().kapat(a,n,"Tazmin et","Yine",30));
    }
    @Test void retDonus(){
        dagit();
        s.olaylar().ac(e,n,"Teslim reddi","Alıcı istemedi");
        s.olaylar().kapat(a,n,"Göndericiye döndür","Onay",0);
        s.kargoIlerlet(g,n);
        assertEquals(KargoDurumu.IADE_EDILDI,k.getDurum());
    }
    @Test void kapidaOdeme(){
        var b=s.kasa();
        b.belirle(a,n,150);
        assertThrows(IllegalStateException.class,()->s.dagitim().dolap(m,n));
        dagit();
        assertThrows(IllegalStateException.class,()->s.kuryeTeslimEt(e,n,"1234","Taha"));
        b.dogrula(e,n,150);
        assertThrows(RuntimeException.class,()->s.kuryeTeslimEt(e,n,"3456","Taha"));
        assertEquals(0,b.borc(x));
        s.kuryeTeslimEt(e,n,"1234","Taha");
        assertEquals(150,b.borc(x));
        b.say(a,true,10);
        assertThrows(IllegalArgumentException.class,()->b.teslim(a,x,10));
        b.teslim(a,x,150);
        b.say(a,false,160);
        assertEquals(0,b.borc(x));
    }

    @Test void izinVeTatil(){
        dagit();
        s.mesai().ayarla(a,x,new Mesai.Plan(8,18,false,"Raporlu"));
        assertEquals(y,s.kuryeOner(a));
        assertThrows(IllegalStateException.class,()->s.kuryeTeslimEt(e,n,"1234","Taha"));
        s.filo().dagit(a,x,y);
        assertEquals(y,k.getKurye());
        s.mesai().tatil(a,SunumSaati.simdi().toLocalDate(),true);
        assertNull(s.kuryeOner(a));
        assertThrows(IllegalStateException.class,()->s.kargoIlerlet(g,"TK-1002"));
    }

    @Test void senaryoGercekPaketiTeslimEtmez(){
        assertThrows(IllegalArgumentException.class,()->s.sim().baslat(e,hs));
        s.sim().baslat(a,hs);
        assertEquals(14,s.kargolariGetir().size());
        assertTrue(SunumSaati.aktif());
        int hiz=s.sim().hiz();
        s.sim().ayarla(a,"Kar","Yoğun",true,false);
        assertTrue(s.sim().hiz()<hiz);
        s.sim().ileri(a,hs,360);
        assertEquals(KargoDurumu.TRANSFERDE,k.getDurum());
        assertTrue(s.kargolariGetir().stream().anyMatch(t->t.getDurum()==KargoDurumu.TESLIM_EDILDI));
        assertTrue(s.kargolariGetir().size()>20);
    }

    @Test void belgelerVeYedek(@org.junit.jupiter.api.io.TempDir java.nio.file.Path p)throws Exception{
        var v=new UygulamaVerisi(s,hs);
        var d=new VeriDeposu(p.resolve("ornek.dat"));
        s.finans().gider(a,Sube.MERKEZ,"Yakıt",100,"Test & ölçüm");
        d.yedekle(a,v);
        dagit();
        s.kuryeTeslimEt(e,n,"1234","Taha");
        String metin=s.finans().rapor(a,hs);
        assertTrue(metin.contains("Teslim 1"));
        Belge.excel(p.resolve("r.xlsx"),metin);
        Belge.pdf(p.resolve("r.pdf"),metin);
        assertTrue(java.nio.file.Files.size(p.resolve("r.pdf"))>1000);
        try(var z=new java.util.zip.ZipFile(p.resolve("r.xlsx").toFile())){
            assertNotNull(z.getEntry("xl/worksheets/sheet1.xml"));
        }
        assertThrows(IllegalArgumentException.class,()->d.geriYukle(e,v));
        var eski=d.geriYukle(a,v);
        assertEquals(KargoDurumu.TRANSFERDE,eski.getKargoSistemi().kargoBul(n).getDurum());
        assertEquals(KargoDurumu.TESLIM_EDILDI,new VeriDeposu(p.resolve("ornek.dat.onceki")).yukle().getKargoSistemi().kargoBul(n).getDurum());
    }

    @Test void sehirlerArasi(){
        var b=Sube.ISTANBUL;
        var yer=Adres.ayir(adr).subeIle(b);
        assertEquals(b,Sube.adresten(yer));
        var p=s.kargoOlustur(g,k.getGonderici(),new Alici("Taha",m.getTelefon(),adr),"Test",1);
        var once=p.sonSaat();
        s.dagitim().adres(m,p.getTakipNumarasi(),yer);
        assertTrue(p.sonSaat().isAfter(once));
        assertEquals("Şehirler arası hat",s.getRota(p).get(2).getAd());
        assertTrue(s.sim().sure(p)==15);
        s.kargoIlerlet(g,p.getTakipNumarasi());
        s.kargoIlerlet(g,p.getTakipNumarasi());
        assertTrue(s.sim().sure(p)>360);
    }

    @Test void nakitUygunHesabaBirKezAktarilir(){
        var al=hs.kullaniciOlustur(a,"ayse","test","Ayşe","05551112233",HesapRolu.MUSTERI);
        String no=s.alim().iste(m,al,adr,adr,"Kitap",new AlimServisi.Teklif(1,1,2,"Normal",0));
        s.alim().ata(a,no,x);
        var kod=s.alim().topla(e,no).getFirst();
        int once=m.getBakiye();
        s.kasa().belirle(a,kod,99);
        var paket=s.kargoBul(kod);
        s.teslimatTercihiDegistir(al,kod,paket.getTakipKodu(),TeslimatTercihi.SUBEDEN);
        s.kargoIlerlet(g,kod);
        s.kargoIlerlet(g,kod);
        s.kasa().say(a,true,0);
        s.kasa().dogrula(a,kod,99);
        s.kargoIlerlet(g,kod,paket.getTeslimKodu());
        s.kasa().aktar(a,kod);
        assertEquals(once+99,m.getBakiye());
        assertThrows(IllegalStateException.class,()->s.kasa().aktar(a,kod));
        s.kasa().say(a,false,0);
    }

    @Test void kanitVeDevir(@org.junit.jupiter.api.io.TempDir java.nio.file.Path p)throws Exception{
        dagit();
        var dosya=p.resolve("imza.png");
        javax.imageio.ImageIO.write(KargoEtiketi.olustur(n),"png",dosya.toFile());
        s.belge().ekle(e,n,"Deniz Kaya",dosya.toString(),dosya.toString());
        assertThrows(IllegalArgumentException.class,()->s.kuryeTeslimEt(e,n,"1234","Taha"));
        s.filo().devret(a,x,y);
        s.kuryeTeslimEt(hs.kuryeHesabi(y),n,"1234","Taha");
        assertTrue(k.kapandiMi());
        assertThrows(IllegalStateException.class,()->s.belge().aktar(a,n));
    }

    @Test void menuRolleriVeOnizleme()throws Exception{
        var v=new UygulamaVerisi(s,hs);
        for(var h:hs.hesaplariGetir(a)){
            var menu=new OperasyonMenu(v,h,null);
            assertEquals(h==a,menu.gruplar().contains("Kasa"));
            assertEquals(h==a,menu.gruplar().contains("Simülasyon"));
            for(var grup:menu.gruplar()) for(var i:menu.islemler(grup)) if(i.onizle()) assertNotNull(i.uygula());
        }
        assertFalse(SunumSaati.aktif());
        assertEquals(2,s.kargolariGetir().size());
    }

    @Test void ortakKayittaZimmetVeKasa(@org.junit.jupiter.api.io.TempDir java.nio.file.Path p)throws Exception{
        var d=new VeriDeposu(p.resolve("ortak.dat"));
        s.kasa().belirle(a,n,500);
        dagit();
        s.dagitim().mesaj(m,n,"Kapıdayım");
        s.kasa().dogrula(e,n,500);
        d.kaydet(new UygulamaVerisi(s,hs));
        var tekrar=d.yukle();
        var kim=tekrar.getHesapServisi().girisYap("ece","kurye123");
        var sistem=tekrar.getKargoSistemi();
        assertEquals(1,sistem.dagitim().mesaj(kim,n,"").size());
        sistem.kuryeTeslimEt(kim,n,"1234","Taha");
        assertEquals(500,sistem.kasa().borc(kim.getKurye()));
        assertEquals(0,s.kasa().borc(x));
    }

    @Test void kapaliSubedenSevkVeAriza(){
        var plan=new Mesai.Plan(0,24,true,"Kapalı");
        s.mesai().ayarla(a,Sube.MERKEZ,plan);
        assertThrows(IllegalStateException.class,()->s.filo().sevk(a,x,List.of("TK-1002")));
        assertTrue(s.filo().yuk(x).isEmpty());
        s.mesai().ayarla(a,Sube.MERKEZ,new Mesai.Plan(0,24,true,"Aktif"));
        s.filo().sevk(a,x,List.of("TK-1002"));
        s.filo().ayarla(a,x,new Filo.Arac(100,100,0,0,"Arıza"));
        assertThrows(IllegalStateException.class,()->s.kargoIlerlet(g,"TK-1002"));
        s.filo().devret(a,x,y);
        s.kargoIlerlet(g,"TK-1002");
        assertEquals(Sube.MERKEZ,t.depoSubesi());
    }

}
