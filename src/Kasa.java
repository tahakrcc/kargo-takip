import java.util.*;

final class Kasa implements java.io.Serializable {
    private static final long serialVersionUID=1L;
    private final KargoSistemi s;
    private final Map<String,Integer> fiyat=new HashMap<>();
    private final Map<String,String> onay=new HashMap<>();
    private final Map<String,Kurye> bekleyen=new LinkedHashMap<>();
    private final List<String> defter=new ArrayList<>();
    private final Set<String> odenen=new HashSet<>();
    private long nakit;
    private boolean acik;
    Kasa(KargoSistemi s){this.s=s;}
    int tutar(Kargo k){return fiyat.getOrDefault(k.getTakipNumarasi(),0);}
    void belirle(Hesap h,String no,int tl){
        Yonetim.personel(h);
        Kargo k=s.kargoBul(no);
        s.olaylar().kontrol(k);
        if(tl<0 || tl>100000 || (!s.elleKayit(k) && s.alim().kaynak(k)==null) ||
            !(k.getDurum().transferOncesi() || k.getDurum()==KargoDurumu.TRANSFERDE) || s.dagitim().dolapta(k))
            throw new IllegalArgumentException("Açık manuel veya adresten alım gönderisi ve 0–100000 TL seçin.");
        fiyat.put(k.getTakipNumarasi(),tl);
        s.kargoBildir(k,"Teslimde tahsil edilecek tutar "+tl+" TL.");
        kayit(h,no+" teslimde ödeme "+tl+" TL");
    }
    private String sorumlu(Kargo k){return k.zimmetli()?k.getKurye().plaka():"Şube";}
    void dogrula(Hesap h,String no,int tl){
        Kargo k=s.kargoBul(no);
        if(k.zimmetli()){
            if(h.getRol()!=HesapRolu.KURYE || !s.gorevler(h).contains(k)) throw new IllegalArgumentException("Zimmet sahibi gerekli.");
        } else {Yonetim.personel(h); acikMi();}
        if(tl<=0 || tutar(k)!=tl || k.getDurum()!=KargoDurumu.DAGITIMDA || k.teslimatBasarisizMi())
            throw new IllegalArgumentException("Teslim aşamasını ve tam tutarı kontrol edin.");
        onay.put(k.getTakipNumarasi(),sorumlu(k));
    }
    void kontrol(Kargo k){
        if(k.getDurum()!=KargoDurumu.DAGITIMDA || tutar(k)==0) return;
        if(!sorumlu(k).equals(onay.get(k.getTakipNumarasi()))) throw new IllegalStateException("Önce "+tutar(k)+" TL tahsilatı doğrulayın.");
        if(!k.zimmetli()) acikMi();
    }
    void tamamla(Kargo k){
        if(tutar(k)==0) return;
        String no=k.getTakipNumarasi(),kim=onay.remove(no);
        if("Şube".equals(kim)) nakit+=tutar(k);
        else bekleyen.put(no,k.getKurye());
        defter.add(SunumSaati.tarih()+" · "+kim+" · "+no+" · Tahsilat "+tutar(k)+" TL");
    }
    void sifirla(Kargo k){onay.remove(k.getTakipNumarasi());}
    long borc(Kurye k){return bekleyen.entrySet().stream().filter(e->k.equals(e.getValue())).mapToLong(e->fiyat.get(e.getKey())).sum();}
    private void kayit(Hesap h,String metin){
        defter.add(SunumSaati.tarih()+" · "+h.getAd()+" · "+metin);
        s.yonetim().kaydet(h.getAd(),metin);
    }
    private void acikMi(){if(!acik) throw new IllegalStateException("Önce kasa açın.");}
    void say(Hesap h,boolean ac,long tl){
        Yonetim.yetki(h);
        if(ac==acik || tl<0 || tl>Integer.MAX_VALUE || !ac && tl!=nakit)
            throw new IllegalStateException("Kasa durumunu ve sayılan tutarı kontrol edin.");
        nakit=tl; acik=ac;
        kayit(h,(ac?"Açılış ":"Kapanış ")+tl+" TL");
    }
    void teslim(Hesap h,Kurye k,long tl){
        Yonetim.yetki(h); acikMi();
        if(tl<=0 || tl!=borc(k)) throw new IllegalArgumentException("Kurye bakiyesi ile eşleşmiyor.");
        nakit+=tl;
        bekleyen.values().removeIf(k::equals);
        kayit(h,k.plaka()+" · Kasaya teslim "+tl+" TL");
    }
    String ozet(Hesap h){
        Yonetim.yetki(h);
        StringBuilder b=new StringBuilder((acik?"Açık":"Kapalı")+" · "+nakit+" TL\n");
        for(Kurye k:s.yonetim().kayitliEkip()) b.append(k.ad()+" · "+borc(k)+" TL\n");
        for(Kargo k:s.kargolariGetir()) if(odenebilir(k))
            b.append("Göndericiye ödenecek "+k.getTakipNumarasi()+" · "+tutar(k)+" TL\n");
        return b+"\n"+String.join("\n",defter.reversed());
    }
    private boolean odenebilir(Kargo k){
        return k.getDurum()==KargoDurumu.TESLIM_EDILDI && tutar(k)>0 &&
            !bekleyen.containsKey(k.getTakipNumarasi()) && !odenen.contains(k.getTakipNumarasi());
    }
    void aktar(Hesap a,String no){
        Yonetim.yetki(a);acikMi();
        Kargo k=s.kargoBul(no);
        s.olaylar().kontrol(k);
        if(!odenebilir(k) || nakit<tutar(k)) throw new IllegalStateException("Kasada yeterli tutar veya bekleyen gönderici ödemesi yok.");
        var talep=s.alim().kaynak(k);
        if(talep!=null) talep.gonderen().paraYukle(tutar(k),no+" · Kapıda ödeme");
        nakit-=tutar(k);
        odenen.add(k.getTakipNumarasi());
        kayit(a,k.getTakipNumarasi()+" · Göndericiye "+(talep==null?"nakit":"cüzdana")+" ödeme "+tutar(k)+" TL");
        s.kargoBildir(k,"Tahsilat göndericiye aktarıldı.");
    }

}
