import java.awt.geom.Point2D;
import java.util.*;
import javax.swing.Timer;

// Aynı oturumdaki tüm haritalar tek saati, güzergâhı ve araç konumunu kullanır.
final class CanliAkis {
    record Sefer(Kargo k,YolRotasi.Hat hat,boolean aktif,boolean bekliyor) {}
    // Dakika, beklemenin ne zaman biteceği bilinmiyorsa boş kalır.
    record VarisTahmini(int onceki, Integer dakika) {}
    private record Etap(String no,KargoDurumu durum,YolRotasi.Hat hat) {}
    private final KargoSistemi s;
    private final Simulasyon sim;
    private final Set<HaritaPaneli> ekranlar=new LinkedHashSet<>();
    private final Map<Etap,Double> ilerleme=new HashMap<>();
    private final Timer saat=new Timer(50,e->tik());
    private List<Sefer> seferler=List.of();
    private YolServisi yollar;
    private long son;
    private double ara;
    private Runnable sonraki;
    private boolean durdu;

    CanliAkis(KargoSistemi s){this.s=s;sim=s.sim();}
    SunumHatti sunum=new SunumHatti();
    final KuryeKonumlari gps = new KuryeKonumlari();
    final Map<Kurye,String> secilenPaket=new HashMap<>();
    void paketleriAl(String veri){
        secilenPaket.clear();
        var nos=Arrays.asList(veri.split(","));
        for(var k:s.kargolariGetir()) if(k.zimmetli() && nos.contains(k.getTakipNumarasi()))
            secilenPaket.put(k.getKurye(),k.getTakipNumarasi());
    }
    private boolean mobil;

    void mobilBaglanti(boolean acik) {
        mobil = acik;
        if (acik) {
            saatiBaslat();
            yenile();
        } else {
            gps.temizle();
            bosKontrol();
        }
    }

    private void saatiBaslat() {
        if(yollar == null){
            yollar=new YolServisi(()->ekranlar.forEach(HaritaPaneli::yolGeldi));
            son=System.nanoTime();
            saat.start();
        }
    }
    void bagla(HaritaPaneli p){
        saatiBaslat();
        ekranlar.add(p);
        yenile();
    }
    void ayir(HaritaPaneli p){
        if(!ekranlar.remove(p)) return;
        bosKontrol();
    }
    private void bosKontrol() {
        if (yollar == null) return;
        if(ekranlar.isEmpty() && !mobil){
            saat.stop();
            yollar.kapat();
            yollar=null;
        }else istekler();
    }
    private void ciz(){for(var p:ekranlar) p.repaint();}
    boolean oynuyor(){return sonraki!=null && !durdu;}
    boolean durdu(){return durdu;}
    void baslat(Hesap h,HesapServisi hs){
        Yonetim.yetki(h);
        if(!sim.basladi()) sim.baslat(h,hs);
        sonraki=()->sim.ileri(h,hs,15);
        durdu=false;
        yenile();
    }
    void duraklat(){durdu=true;yenile();}
    void ileri(Hesap h,HesapServisi hs,int dk){
        sim.ileri(h,hs,dk);
        ara=0;
        yenile();
    }
    private void tik(){
        long simdi=System.nanoTime();
        double saniye=Math.min(.5,(simdi-son)/1e9);
        son=simdi;
        if(durdu || yollar == null) return;
        try {
            if(zamanEkle(saniye)) ciz();
        } catch (IllegalStateException | IllegalArgumentException hata) {
            duraklat();
            Pencere.bilgi(ekranlar.stream().findFirst().orElse(null),hata.getMessage(),"Simülasyon duraklatıldı",javax.swing.JOptionPane.WARNING_MESSAGE);
        }
    }
    boolean zamanEkle(double saniye){
        if(durdu) return false;
        boolean degisti=false;
        // Elle yönetilen paketlerde yalnızca etap içi konum ilerler. Depo ve teslim onayları otomatik verilmez.
        for(var t:seferler) if(t.aktif && !t.bekliyor && !sim.ornekMi(t.k)){
            var etap=new Etap(t.k.getTakipNumarasi(),t.k.getDurum(),t.hat);
            double sure=t.k.zimmetli()?75:120;
            double once=ilerleme.getOrDefault(etap,0.0);
            if(once>=1) continue;
            ilerleme.put(etap,Math.min(1,once+saniye/sure));
            degisti=true;
        }
        if(oynuyor()){
            ara+=saniye/6;
            degisti=true;
            while(ara>=1){
                sonraki.run();
                ara-=1;
                yenile();
            }
        }
        return degisti;
    }
    void devir(CanliAkis eski) {
        sunum=eski.sunum;
        gps.devir(eski.gps);
        secilenPaket.putAll(eski.secilenPaket);
        ilerleme.putAll(eski.ilerleme);
    }

    String aracKonumlari() {
        var konumlar = new StringBuilder();
        for (var t : seferler) if (t.aktif && !sim.ornekMi(t.k) && konumlar.length()<4000)
            konumlar.append(t.k.getTakipNumarasi()).append('=').append(oran(t)).append(';');
        return konumlar.toString();
    }

    void aracKonumlariniAl(String konumlar) {
        if (konumlar.isEmpty()) return;
        var gelen = new HashMap<String,Double>();
        for (var satir : konumlar.split(";")) {
            var cift = satir.split("=");
            if (cift.length==2) gelen.put(cift[0],Double.parseDouble(cift[1]));
        }
        for (var t : seferler) {
            String no = t.k.getTakipNumarasi();
            if (t.aktif && gelen.containsKey(no))
                ilerleme.put(new Etap(no,t.k.getDurum(),t.hat),gelen.get(no));
        }
    }

    double oran(Sefer t){
        if(!t.aktif) return 0;
        if(sim.ornekMi(t.k)) return sim.oran(t.k,t.bekliyor?0:ara);
        return ilerleme.getOrDefault(new Etap(t.k.getTakipNumarasi(),t.k.getDurum(),t.hat),0.0);
    }
    Konum telefonKonumu(Sefer t) {
        if (t == null || !t.aktif() || !t.k().zimmetli()) return null;
        return gps.bul(t.k().getKurye(), System.currentTimeMillis());
    }

    Point2D.Double konum(Sefer t){
        Konum telefon = telefonKonumu(t);
        if (telefon != null) {
            var nokta = new YolRotasi.Nokta(telefon);
            return new Point2D.Double(nokta.x(), nokta.y());
        }
        var r=yollar.bul(t.hat);
        if(r==null) return new Point2D.Double(t.hat.bas().x(),t.hat.bas().y());
        return r.konum(oran(t));
    }
    YolServisi yollar(){return yollar;}
    List<Sefer> seferler(){return seferler;}
    Sefer arac(Kargo k){
        if(k.teslimatBasarisizMi() || k.kapandiMi()) return null;
        for(var t:seferler) if(t.aktif && (t.k==k || k.zimmetli() && t.k.zimmetli() && k.getKurye().equals(t.k.getKurye()))) return t;
        return null;
    }
    VarisTahmini tahmin(Kargo hedef){
        if(!hedef.zimmetli() || hedef.teslimatBasarisizMi()) return null;
        var kurye=hedef.getKurye();
        var plan=ekranlar.isEmpty() && !mobil?dagitimSeferleri(kurye):seferler;
        int onceki=0;
        double dakika=0;
        boolean bekliyor=false;
        for(var t:plan){
            if(!t.k.zimmetli() || !kurye.equals(t.k.getKurye()) || t.k.teslimatBasarisizMi()) continue;
            bekliyor|=t.bekliyor;
            boolean kendi=t.k==hedef;
            Konum telefon = telefonKonumu(t);
            if (telefon != null) {
                // 20 km/sa ortalama şehir içi hız, sonraki duraklar için 3 dakika işlem süresi.
                double km = Dagitim.km(telefon, s.getRota(t.k()).getLast());
                dakika += km < 0.05 ? 0 : km * 3;
                if (!kendi) dakika += 3;
            } else if(sim.ornekMi(t.k)) dakika+=sim.durakDakikasi(t.k,t.aktif?ara:0,!kendi);
            else dakika+=sim.sure(t.k)*(1-oran(t));
            if(kendi) return new VarisTahmini(onceki,bekliyor?null:(int)Math.ceil(dakika));
            onceki++;
        }
        return null;
    }
    private void istekler(){
        if(yollar==null)return;
        Set<YolRotasi.Hat> secim=new LinkedHashSet<>();
        for(var p:ekranlar) p.istekler(secim);
        if (mobil) {
            for (var sefer : seferler) {
                if (secim.size() >= 64) break;
                if (sefer.aktif()) secim.add(sefer.hat());
            }
        }
        yollar.iste(secim);
    }
    private List<Sefer> dagitimSeferleri(Kurye kurye){
        return etaplar(sim.duraklar(kurye));
    }
    List<Sefer> etaplar(List<Kargo> duraklar){
        var liste=new ArrayList<Sefer>();
        Kargo once=null;
        for(var k:duraklar){
            Konum bas=once==null?sim.cikis(k):once.varisSubesi().il().equals(k.varisSubesi().il())
                ?s.getRota(once).getLast():k.varisSubesi().konum();
            var hat=new YolRotasi.Hat(bas,s.getRota(k).getLast());
            liste.add(new Sefer(k,hat,once==null,sim.beklemede(k)));
            once=k;
        }
        return liste;
    }
    void yenile(){
        var liste=new ArrayList<Sefer>();
        Set<Kurye> sahada = new HashSet<>();
        for (var kurye : s.yonetim().kayitliEkip()) {
            var rota = dagitimSeferleri(kurye);
            if (!rota.isEmpty()) sahada.add(kurye);
            liste.addAll(rota);
        }
        gps.ayikla(sahada, System.currentTimeMillis());
        for(var k:s.kargolariGetir()){
            if(k.getDurum()==KargoDurumu.TRANSFERDE || k.getDurum()==KargoDurumu.IADE_YOLUNDA){
                var bas=k.cikisSubesi()==k.varisSubesi()?s.getRota(k).get(2):k.cikisSubesi().konum();
                var varis=k.varisSubesi().konum();
                var hat=k.iadedeMi()?new YolRotasi.Hat(varis,bas):new YolRotasi.Hat(bas,varis);
                liste.add(new Sefer(k,hat,true,sim.beklemede(k)));
            }
        }
        seferler=List.copyOf(liste);
        Set<String> aktif=new HashSet<>();
        for(var t:seferler) aktif.add(t.k.getTakipNumarasi());
        ilerleme.keySet().removeIf(etap->!aktif.contains(etap.no));
        for(var p:List.copyOf(ekranlar)) p.yenile();
        istekler();
    }
}
