import java.util.*;

final class RafSistemi implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final KargoSistemi s;
    private final Map<Sube,Integer> kapasite = new EnumMap<>(Sube.class);
    private final Map<String,String> yerler = new HashMap<>();
    private final List<String> sayimlar=new ArrayList<>();
    RafSistemi(KargoSistemi s){this.s=s;}
    int sinir(Sube b){return kapasite.getOrDefault(b,100);}
    int adet(Sube b){return (int)s.kargolariGetir().stream().filter(k->k.depoSubesi()==b).count();}
    void yerKontrol(Sube b) {
        s.mesai().kontrol(b);
        if (adet(b)>=sinir(b)) throw new IllegalStateException(b+" deposu dolu. Başka bir şubeye yönlendirin.");
    }
    void ayarla(Hesap h,Sube b,int adet) {
        Yonetim.yetki(h);
        if (adet<1 || adet>260 || adet<adet(b)) throw new IllegalArgumentException("Kapasite 1–260 arasında ve stoktan az olmamalı.");
        kapasite.put(b,adet);
        yerlestir(b);
    }
    String kod(int i){return "%c-%02d".formatted((char)('A'+i/10),i%10+1);}
    private void yerlestir(Sube b) {
        var stok=s.kargolariGetir().stream().filter(k->k.depoSubesi()==b).toList();
        yerlestir(b, stok, yerler);
    }
    private void yerlestir(Sube b, List<Kargo> stok, Map<String,String> yerler) {
        var bos=new LinkedHashSet<String>();
        for(int i=0;i<sinir(b);i++) bos.add(kod(i));
        for(var k:stok) {
            String n=k.getTakipNumarasi();
            if(!bos.remove(yerler.get(n))) yerler.remove(n);
        }
        for(var k:stok) if(!yerler.containsKey(k.getTakipNumarasi()) && !bos.isEmpty())
            yerler.put(k.getTakipNumarasi(),bos.removeFirst());
    }
    Map<String,Kargo> plan(Depo depo){
        return plan(depo, yerler);
    }
    // Canlandırma için yerleşimi kayıt dosyasını değiştirmeden hesapla.
    Map<String,Kargo> onizle(Depo depo) {
        return plan(depo, new HashMap<>(yerler));
    }
    private Map<String,Kargo> plan(Depo depo, Map<String,String> yerler) {
        yerlestir(depo.sube(), depo.stok(), yerler);
        Map<String,Kargo> raflar = new LinkedHashMap<>();
        for (var k:depo.stok()) {
            String kod=yerler.get(k.getTakipNumarasi());
            if(kod!=null) raflar.put(kod,k);
        }
        return raflar;
    }
    String raf(Kargo k){
        if (k.depoSubesi()==null) return "—";
        yerlestir(k.depoSubesi());
        return yerler.getOrDefault(k.getTakipNumarasi(),"Taşma");
    }
    void tasi(Hesap h,String no,String kod){
        Yonetim.personel(h);
        Kargo k=s.kargoBul(no);
        Sube b=k.depoSubesi();
        if(b==null) throw new IllegalStateException("Paket depoda değil.");
        yerlestir(b);
        if(!java.util.stream.IntStream.range(0,sinir(b)).anyMatch(i->kod(i).equals(kod)))
            throw new IllegalArgumentException("Geçersiz raf. Örneğin A-01.");
        if(s.kargolariGetir().stream().anyMatch(t->t.depoSubesi()==b && kod.equals(yerler.get(t.getTakipNumarasi()))))
            throw new IllegalStateException("Raf dolu.");
        yerler.put(k.getTakipNumarasi(),kod);
        s.yonetim().kaydet(h.getAd(),no+" · "+b+" · "+kod);
    }
    List<String> gecmis(){return List.copyOf(sayimlar.reversed());}
    String say(Hesap h,Sube b,List<String> okutulan){
        Yonetim.personel(h);
        Set<String> beklenen=new TreeSet<>(), fazla=new TreeSet<>(), tekrar=new TreeSet<>(), okunan=new HashSet<>();
        for(var k:s.depo(h,b).stok()) beklenen.add(k.getTakipNumarasi());
        for(String kod:okutulan){
            String no=new TakipBaglantisi().numara(kod);
            if(!okunan.add(no)) tekrar.add(no);
            else if(!beklenen.remove(no)) fazla.add(no);
        }
        String sonuc=SunumSaati.tarih()+" · "+b+" · "+h.getAd()+" · Eksik "+beklenen+" · Fazla "+fazla+" · Tekrar "+tekrar;
        sayimlar.add(sonuc);
        s.yonetim().kaydet(h.getAd(),sonuc);
        return sonuc;
    }
    void yonlendir(Hesap h,String no,Sube hedef){
        Yonetim.personel(h);
        Kargo k=s.kargoBul(no);
        s.olaylar().kontrol(k);
        if(k.getDurum()!=KargoDurumu.TRANSFERDE || s.iadeKargosuMu(k) || hedef==null || k.varisSubesi()==hedef)
            throw new IllegalStateException("Transferdeki gönderi için farklı bir varış şubesi seçin.");
        yerKontrol(hedef);
        if(k.dolapGoz()>0) k.dolapSec(s.dagitim().bosGoz(k,hedef));
        k.yonlendir(hedef,h.getAd());
        s.kargoBildir(k,"Yeni varış şubesi · "+hedef);
        s.yonetim().kaydet(h.getAd(),no+" yönlendirildi · "+hedef);
    }
}
