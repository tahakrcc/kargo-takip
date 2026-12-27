import java.util.*;

final class AlimServisi implements java.io.Serializable {
    private static final long serialVersionUID=1L;
    static final List<String> TUR=List.of("Normal","Kırılabilir","Sıvı","Elektronik","Soğuk zincir");
    record Teklif(double kg,int koli,int desi,String tip,int deger) implements java.io.Serializable {
        Teklif {
            if(!Double.isFinite(kg) || kg<=0 || kg>30 || koli<1 || koli>20 || desi<1 || desi>30 ||
                !TUR.contains(tip) || deger<0 || deger>100000)
                throw new IllegalArgumentException("Koli başına 0–30 kg, 1–30 desi, 1–20 koli ve 0–100000 TL değer girin.");
        }
        Paket paket(){return new Paket(new StandartKargo(),30,20,5*desi,tip.equals("Kırılabilir"));}
    }
    record Talep(String no,Hesap gonderen,Hesap alan,String nereden,String nereye,String icerik,Teklif teklif,
                 int birim,boolean vadeli,Kurye kurye,List<String> takip) implements java.io.Serializable {
        public String toString(){
            return no+" · "+icerik+" · "+teklif.koli()+" koli · "+birim*teklif.koli()+" TL · "+nereden+" · "+
                (!takip.isEmpty()?takip:kurye==null?"Atama bekliyor":kurye.ad());
        }
    }
    private final KargoSistemi s;
    private final Map<String,Talep> talepler=new LinkedHashMap<>();
    private final Map<Hesap,Integer> anlasma=new LinkedHashMap<>();
    private final Map<Hesap,Long> borc=new LinkedHashMap<>();
    AlimServisi(KargoSistemi s){this.s=s;}
    private void musteri(Hesap h){
        if(h==null || h.getRol()!=HesapRolu.MUSTERI) throw new IllegalArgumentException("Müşteri gerekli.");
    }
    void anlas(Hesap a,Hesap h,int oran){
        Yonetim.yetki(a); musteri(h);
        if(oran<0 || oran>50) throw new IllegalArgumentException("İndirim oranı 0–50 olmalı.");
        if(oran==0) anlasma.remove(h); else anlasma.put(h,oran);
        s.yonetim().kaydet(a.getAd(),h.getKullaniciAdi()+" · Sözleşme %"+oran);
    }
    long bakiye(Hesap h){return borc.getOrDefault(h,0L);}
    void ode(Hesap h,int tl){
        musteri(h);
        if(tl<=0 || tl>bakiye(h)) throw new IllegalArgumentException("Borç tutarını kontrol edin.");
        h.odemeYap(tl,"Kurumsal kargo borcu");
        borc.merge(h,-(long)tl,Long::sum);
    }
    int birim(Hesap h,Teklif t){
        int ek=switch(t.tip()){case "Sıvı"->25; case "Elektronik"->35; case "Soğuk zincir"->90; default->0;};
        int fiyat=s.tarife().hesapla(t.kg(),t.paket())+ek;
        return fiyat-fiyat*anlasma.getOrDefault(h,0)/100+(t.deger()+99)/100;
    }
    int teklif(Hesap h,Teklif t,Sube cikis,Sube varis){
        return birim(h,t)+5*cikis.saat(varis);
    }
    String iste(Hesap h,Hesap hedef,String ev,String adres,String icerik,Teklif t){
        musteri(h); musteri(hedef);
        Adres.ayir(ev); Adres.ayir(adres);
        if(h==hedef || icerik.strip().length()<2) throw new IllegalArgumentException("Başka bir alıcı ve içerik girin.");
        String no="A-"+(101+talepler.size());
        talepler.put(no,new Talep(no,h,hedef,ev,adres,icerik,t,teklif(h,t,Sube.adresten(ev),Sube.adresten(adres)),anlasma.containsKey(h),null,List.of()));
        s.yonetim().kaydet(h.getAd(),no+" · Adresten alım");
        return no;
    }
    List<Talep> liste(Hesap h){
        return talepler.values().stream().filter(t->switch(h.getRol()){
            case MUSTERI->t.gonderen()==h;
            case KURYE->h.getKurye()!=null && h.getKurye().equals(t.kurye()) && t.takip().isEmpty();
            default->true;
        }).toList();
    }
    private Talep acik(String no){
        Talep t=talepler.get(no);
        if(t==null || !t.takip().isEmpty()) throw new IllegalStateException("Açık talep bulunamadı.");
        return t;
    }
    void ata(Hesap h,String no,Kurye k){
        Yonetim.personel(h);
        var t=acik(no);
        s.filo().kontrol(k,List.of());
        guncelle(t,k,List.of());
    }
    private void guncelle(Talep t,Kurye k,List<String> nos){
        talepler.put(t.no(),new Talep(t.no(),t.gonderen(),t.alan(),t.nereden(),t.nereye(),t.icerik(),
            t.teklif(),t.birim(),t.vadeli(),k,List.copyOf(nos)));
    }
    Talep kaynak(Kargo k){
        return talepler.values().stream().filter(t->t.takip().contains(k.getTakipNumarasi())).findFirst().orElse(null);
    }
    List<String> topla(Hesap h,String no){
        var t=acik(no);
        if(h.getRol()!=HesapRolu.KURYE || t.kurye()==null || !t.kurye().equals(h.getKurye()))
            throw new IllegalArgumentException("Bu alım görevi size ait değil.");
        Kurye kurye=t.kurye();
        s.filo().kontrol(kurye,List.of());
        Teklif p=t.teklif();
        var arac=s.filo().arac(kurye);
        var yuk=s.filo().yuk(kurye);
        if(yuk.stream().mapToDouble(Kargo::getAgirlikKg).sum()+p.koli()*p.kg()>arac.kg()
            || yuk.stream().mapToDouble(Filo::hacim).sum()+p.koli()*p.desi()>arac.desi())
            throw new IllegalStateException("Araçta yeterli yer yok.");
        Sube b=Sube.adresten(t.nereden());
        s.mesai().kontrol(b);
        if(s.raflar().adet(b)+p.koli()>s.raflar().sinir(b)) throw new IllegalStateException("Depoda yeterli yer yok.");
        int tl=t.birim()*p.koli();
        Hesap kim=t.gonderen(),al=t.alan();
        if(t.vadeli()) borc.merge(kim,(long)tl,Long::sum);
        else kim.odemeYap(tl,no+" adresten alım");
        List<String> nos=new ArrayList<>();
        for(int i=1;i<=p.koli();i++){
            var g=new Gorevli(h.getAd(),h.getTelefon());
            var k=s.kargoOlustur(g,new Gonderici(kim.getAd(),kim.getTelefon()),new Alici(al.getAd(),al.getTelefon(),t.nereye()),
                t.icerik()+" · "+p.tip()+" · "+no+" · "+i+"/"+p.koli(),p.kg(),p.paket());
            k.fiyatlandir(p.paket(),t.birim(),null);
            k.cikisSec(b);
            k.notEkle("Adresten alındı · "+kurye.ad());
            s.kargoIlerlet(g,k.getTakipNumarasi());
            s.kargoKaydiBildir(k);
            nos.add(k.getTakipNumarasi());
        }
        guncelle(t,kurye,nos);
        return List.copyOf(nos);
    }
}
