import java.util.*;

final class Simulasyon {
    static final List<String> HAVA=List.of("Açık","Yağmur","Kar","Sis");
    static final List<String> TRAFIK=List.of("Akıcı","Yoğun","Kilitli");
    private final KargoSistemi s;
    private final Set<String> ornek=new LinkedHashSet<>();
    private final Map<Kurye,Kargo> sonDurak=new HashMap<>();
    private final Map<String,Integer> yol=new HashMap<>();
    private final List<Hesap> demolar=new ArrayList<>();
    private final Random rastgele=new Random();
    private String hava="Açık", trafik="Akıcı";
    private boolean kampanya, olay;
    private int adim;
    private String son="Örnek akış ile başlayabilirsiniz.";
    final Kriz kriz;
    Simulasyon(KargoSistemi sistem){s=sistem;kriz=new Kriz(s);}
    void etabiSifirla(Kargo k){yol.remove(k.getTakipNumarasi());}
    String hava(){return hava;}
    String trafik(){return trafik;}
    boolean kampanya(){return kampanya;}
    boolean olay(){return olay;}
    boolean ornekMi(Kargo k){return ornek.contains(k.getTakipNumarasi());}
    boolean basladi(){return !ornek.isEmpty();}
    String son(){return son;}
    void ayarla(Hesap a,String h,String t,boolean yogun,boolean rastgeleOlay){
        Yonetim.yetki(a);
        if(!HAVA.contains(h) || !TRAFIK.contains(t)) throw new IllegalArgumentException("Hava veya trafik seçimi geçersiz.");
        hava=h; trafik=t; kampanya=yogun; olay=rastgeleOlay;
    }
    int hiz(){
        var saat=SunumSaati.simdi();
        int ceza=HAVA.indexOf(hava)+TRAFIK.indexOf(trafik);
        if(saat.getHour()<6 || saat.getHour()>=22) ceza++;
        if(saat.getDayOfWeek().getValue()>5) ceza++;
        return Math.max(3,15-2*ceza);
    }
    private Hesap musteri(Hesap a,HesapServisi hs){
        var liste=hs.hesaplariGetir(a);
        if(demolar.size()<20){
            for(int i=1;i<=2*liste.size()+1;i++){
                String ad="demo"+i,tel="05990%06d".formatted(i);
                if(liste.stream().noneMatch(h->h.getTelefon().equals(tel)||h.getKullaniciAdi().equals(ad))){
                    var yeni=hs.kullaniciOlustur(a,ad,"demo123",List.of("Deniz","Bora","Selin","Elif","Ege").get(rastgele.nextInt(5))+" Yılmaz",tel,HesapRolu.MUSTERI);
                    demolar.add(yeni);
                    return yeni;
                }
            }
        }
        if(demolar.isEmpty()) throw new IllegalStateException("Demo müşterisi bulunamadı.");
        return demolar.get(rastgele.nextInt(demolar.size()));
    }
    private Kargo uret(Hesap a,HesapServisi hs,int i){
        var m=musteri(a,hs);
        var b=Sube.values()[i%Sube.values().length];
        // İlk durakların yol geometrileri çevrimdışı sunum için projede bulunur.
        String bina=switch(ornek.size()){
            case 0,1,2,5,6,7 -> "11";
            default -> Integer.toString(12+rastgele.nextInt(79));
        };
        String adres=new Adres(List.of("Fırat","Çamlık","Çınar","Yenişehir").get(i%4),"Lale",bina,"").subeIle(b);
        Kargo k=s.kargoOlustur(new Gorevli(a.getAd(),a.getTelefon()),new Gonderici("Demo Mağaza","05008889999"),
            new Alici(m.getAd(),m.getTelefon(),adres),"Deneme kolisi "+(ornek.size()+1),1+rastgele.nextInt(10));
        ornek.add(k.getTakipNumarasi());
        return k;
    }
    String baslat(Hesap a,HesapServisi hs){
        Yonetim.yetki(a);
        if(!ornek.isEmpty()) throw new IllegalStateException("Örnek akış zaten açık.");
        SunumSaati.dakika(0);
        int eksik=0;
        for(int i=0;i<12;i++){
            try{
                Kargo k=uret(a,hs,new int[]{1,2,0,1,2,3,4,5,1,0,0,2}[i]);
                int asama=i<2?4:i<5?3:i<9?2:1;
                for(int j=0;j<asama;j++) ilerle(a,hs,k,new HashSet<>(),true);
                if(asama==2) yol.put(k.getTakipNumarasi(),sure(k)*(i==8?1:2)/5);
            }catch(IllegalArgumentException|IllegalStateException e){eksik++;}
        }
        s.bildirimleriKontrolEt(SunumSaati.simdi());
        return son=ornek.size()+" örnek gönderi · "+eksik+" bekleyen işlem";
    }
    void yeniTur(Kurye kurye){sonDurak.remove(kurye);}
    void teslimEdildi(Kargo k){sonDurak.put(k.getKurye(),k);}
    Konum cikis(Kargo k){
        var iade = s.iadeBulKargodan(k);
        if (iade != null && iade.kurye() != null && k.getTeslimatDenemesi() == 0)
            return s.getRota(k).getFirst();
        Kargo onceki=sonDurak.get(k.getKurye());
        if(onceki!=null && onceki.varisSubesi().il().equals(k.varisSubesi().il()))
            return s.getRota(onceki).getLast();
        return k.varisSubesi().konum();
    }
    List<Kargo> duraklar(Kurye kurye){
        return RotaPlani.kisalt(s,normal(kurye),this::oncelik);
    }
    private int oncelik(Kargo k){
        if(kriz.bekliyor(k)) return 4;
        if(k.randevuBekliyor()) return 3;
        if(!ornekMi(k) || s.olaylar().bekliyor(k) || s.kasa().tutar(k)>0) return 2;
        return yol.containsKey(k.getTakipNumarasi())?0:1;
    }
    List<Kargo> normal(Kurye kurye){
        var rota=new ArrayList<>(s.dagitim().rota(kurye));
        // Önce devam eden durağı bitir. Yeni paketler aracı yolun başına döndürmesin.
        rota.sort(Comparator.comparingInt(this::oncelik));
        return rota;
    }
    boolean beklemede(Kargo k){
        if(kriz.bekliyor(k) || s.olaylar().bekliyor(k) || k.randevuBekliyor()) return true;
        if(k.zimmetli()) return !s.filo().uygun(k.getKurye()) || s.kasa().tutar(k)>0;
        String plaka=s.filo().plaka(k);
        return plaka!=null && s.yonetim().kayitliEkip().stream().noneMatch(a->a.plaka().equals(plaka) && s.filo().uygun(a));
    }
    int sure(Kargo k){
        return k.getDurum()==KargoDurumu.TRANSFERDE ? Math.max(30,(int)Dagitim.km(k.cikisSubesi().konum(),k.varisSubesi().konum())) : 15;
    }
    double oran(Kargo k,double ara){
        if(!ornek.contains(k.getTakipNumarasi())) return .5;
        return Math.min(1,(yol.getOrDefault(k.getTakipNumarasi(),0)+ara*hiz())/sure(k));
    }
    double durakDakikasi(Kargo k,double ara,boolean onayDahil){
        double adim=(sure(k)-yol.getOrDefault(k.getTakipNumarasi(),0))/(double)hiz();
        // Önceki teslimatların onayı 15 dakikalık adımın sonunda verilir.
        if(onayDahil) adim=Math.ceil(adim);
        return 15*Math.max(0,adim-ara);
    }
    private boolean ilerle(Hesap a,HesapServisi hs,Kargo k,Set<Kurye> kullanilan,boolean hazirla){
        String n=k.getTakipNumarasi();
        if(k.kapandiMi() || s.olaylar().bekliyor(k) || k.randevuBekliyor()) return false;
        var g=new Gorevli(a.getAd(),a.getTelefon());
        switch(k.getDurum()){
            case HAZIRLANIYOR, KABUL_EDILDI, TRANSFERDE -> s.kargoIlerlet(g,n);
            case VARIS_SUBESINDE -> {
                Kurye secim=k.getKurye()==null?s.dagitim().oner(a,k):k.getKurye();
                if(secim==null || hs.kuryeHesabi(secim)==null) return false;
                if(k.getKurye()==null) s.kuryeAta(a,n,secim);
                s.zimmetAl(hs.kuryeHesabi(secim),n);
            }
            case DAGITIMDA -> {
                if(hazirla || !k.zimmetli() || k.teslimatBasarisizMi() || s.kasa().tutar(k)>0 ||
                    !kullanilan.add(k.getKurye())) return false;
                s.kuryeTeslimEt(hs.kuryeHesabi(k.getKurye()),n,k.getTeslimKodu(),k.getAlici().getAd());
                var r=s.filo().arac(k.getKurye());
                s.filo().ayarla(a,k.getKurye(),new Filo.Arac(r.kg(),r.desi(),r.km()+5,r.litre()+(r.km()%10<5?0:1),r.durum()));
            }
            default -> {return false;}
        }
        yol.remove(n);
        return true;
    }
    private String olayUret(Hesap a){
        var ekip=s.yonetim().kayitliEkip();
        if(ekip.isEmpty()) return "";
        var k=ekip.get(rastgele.nextInt(ekip.size()));
        switch(rastgele.nextInt(4)){
            case 0 -> {var r=s.filo().arac(k); s.filo().ayarla(a,k,new Filo.Arac(r.kg(),r.desi(),r.km(),r.litre(),"Arıza"));return k.plaka()+" arızalandı";}
            case 1 -> {s.mesai().ayarla(a,k,new Mesai.Plan(0,24,true,"Raporlu"));return k.ad()+" raporlu";}
            case 2 -> hava=HAVA.get(rastgele.nextInt(HAVA.size()));
            default -> trafik=TRAFIK.get(rastgele.nextInt(TRAFIK.size()));
        }
        return hava+" · "+trafik;
    }
    String ileri(Hesap a,HesapServisi hs,int dakika){
        Yonetim.yetki(a);
        if(!List.of(15,60,360).contains(dakika)) throw new IllegalArgumentException("15, 60 veya 360 dakika seçin.");
        int hareket=0,ek=0;
        String not="";
        for(int j=0;j<dakika/15;j++){
            SunumSaati.dakika(15);
            adim++;
            if(olay && adim%8==0) not=olayUret(a);
            Set<Kurye> kullanilan=new HashSet<>();
            Set<Kargo> sirada=new HashSet<>();
            for(Kurye kurye:s.yonetim().kayitliEkip()){
                duraklar(kurye).stream().filter(k->ornek.contains(k.getTakipNumarasi()) && !beklemede(k))
                    .findFirst().ifPresent(sirada::add);
            }
            for(String no:ornek){
                Kargo k=s.kargoBul(no);
                if(k.kapandiMi() || beklemede(k) || k.zimmetli() && !sirada.contains(k)) continue;
                if((k.zimmetli() || k.getDurum()==KargoDurumu.TRANSFERDE) && yol.merge(no,hiz(),Integer::sum)<sure(k)) continue;
                try{if(ilerle(a,hs,k,kullanilan,false)) hareket++;}
                catch(IllegalArgumentException|IllegalStateException hata){not=hata.getMessage();}
            }
            if(!ornek.isEmpty() && ornek.size()<300 && adim%(kampanya?1:3)==0){
                uret(a,hs,rastgele.nextInt(Sube.values().length)); ek++;
            }
            s.bildirimleriKontrolEt(SunumSaati.simdi());
        }
        return son=hareket+" hareket · "+ek+" yeni kargo"+(not.isEmpty()?"":" · "+not);
    }
}
