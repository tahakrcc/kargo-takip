import java.util.*;

final class Olaylar implements java.io.Serializable {
    private static final long serialVersionUID=1L;
    static final List<String> TIP=List.of("Kayıp","Hasar","Adres hatası","Yanlış teslim","Teslim reddi");
    record Dosya(String no,String tur,String aciklama,String tarih,String sonuc,int tl) implements java.io.Serializable {
        public String toString(){return no+" · "+tur+" · "+tarih+" · "+aciklama+" · "+sonuc+" · "+tl+" TL";}
    }
    private final Map<String,Dosya> dosyalar=new LinkedHashMap<>();
    private final KargoSistemi s;
    Olaylar(KargoSistemi s){this.s=s;}
    List<Dosya> liste(Hesap h){Yonetim.personel(h);return List.copyOf(dosyalar.values());}
    boolean bekliyor(Kargo k){
        var d=dosyalar.get(k.getTakipNumarasi());
        return d!=null && d.sonuc().equals("İncelemede");
    }
    void kontrol(Kargo k){if(bekliyor(k)) throw new IllegalStateException("Önce açık tutanağı sonuçlandırın.");}
    void ac(Hesap h,String no,String tip,String not){
        Kargo k=s.kargoBul(no);
        if(h.getRol()==HesapRolu.KURYE){
            if(!s.gorevler(h).contains(k)) throw new IllegalArgumentException("Görev size ait değil.");
        } else Yonetim.personel(h);
        kontrol(k);
        if(k.getDurum()==KargoDurumu.HAZIRLANIYOR && !tip.equals("Adres hatası")) throw new IllegalStateException("Önce depoya kabul edin.");
        if(!TIP.contains(tip) || not.strip().length()<4 || k.iadedeMi() || s.iadeKargosuMu(k)
            || (tip.equals("Yanlış teslim") ? k.getDurum()!=KargoDurumu.TESLIM_EDILDI : k.kapandiMi())
            || tip.equals("Teslim reddi") && !k.zimmetli()) throw new IllegalArgumentException("Olay, aşama ve açıklamayı kontrol edin.");
        no=k.getTakipNumarasi();
        if(dosyalar.containsKey(no) && dosyalar.get(no).tl()>0) throw new IllegalStateException("Tazminat ödenmiş.");
        dosyalar.put(no,new Dosya(no,tip,not,SunumSaati.tarih(),"İncelemede",0));
        s.yonetim().kaydet(h.getAd(),dosyalar.get(no).toString());
        s.kargoBildir(k,tip+" tutanağı açıldı.");
    }
    void kapat(Hesap h,String no,String karar,String bilgi,int tl){
        Yonetim.yetki(h);
        Kargo k=s.kargoBul(no);
        no=k.getTakipNumarasi();
        Dosya d=dosyalar.get(no);
        if(!bekliyor(k) || bilgi.isBlank() || tl<0 || !karar.equals("Tazmin et") && tl!=0)
            throw new IllegalArgumentException("Açık tutanak, açıklama ve uygun tutar gerekli.");
        switch(karar) {
            case "Tazmin et" -> {
                var alim=s.alim().kaynak(k);
                int limit=alim==null ? k.getUcret() : Math.max(k.getUcret(),alim.teklif().deger());
                if(!List.of("Kayıp","Hasar").contains(d.tur()) || tl<1 || tl>limit)
                    throw new IllegalArgumentException("Hasar veya kayıp için üst sınır "+limit+" TL.");
                Hesap kim=alim==null ? s.sahip(k) : alim.gonderen();
                if(kim!=null) kim.paraYukle(tl,no+" · Tazminat");
                else bilgi+=" · Şube nakit ödemesi";
                s.kapatilanKayip(k);
            }
            case "Göndericiye döndür" -> {
                if(!d.tur().equals("Teslim reddi")) throw new IllegalArgumentException("Teslim reddi gerekli.");
                s.reddedildi(k,h);
            }
            case "Adres düzelt" -> {
                if(!d.tur().equals("Adres hatası")) throw new IllegalArgumentException("Adres tutanağı gerekli.");
                Adres.ayir(bilgi);
                if(k.zimmetli() || k.depoSubesi()!=Sube.adresten(bilgi) && (k.getDurum()==KargoDurumu.VARIS_SUBESINDE || k.getDurum()==KargoDurumu.DAGITIMDA))
                    s.raflar().yerKontrol(Sube.adresten(bilgi));
                s.temizle(k);
                s.dagitim().dolapIptal(k);
                k.duzelt(bilgi);
            }
            case "Geri topla" -> {
                if(!d.tur().equals("Yanlış teslim")) throw new IllegalArgumentException("Yanlış teslim tutanağı gerekli.");
                var geri=s.kargoOlustur(new Gorevli(h.getAd(),h.getTelefon()),
                    new Gonderici(k.getAlici().getAd(),k.getAlici().getTelefon()),
                    new Alici(k.getGonderici().getAd(),k.getGonderici().getTelefon(),"Şube / "+k.cikisSubesi()),
                    "Geri toplama · "+no,k.getAgirlikKg(),k.getPaket().turDegistir(new StandartKargo()));
                geri.cikisSec(k.varisSubesi());
                s.kargoKaydiBildir(geri);
                bilgi+=" · "+geri.getTakipNumarasi();
            }
            case "İncelemeyi bitir" -> {}
            default -> throw new IllegalArgumentException("Karar seçin.");
        }
        dosyalar.put(no,new Dosya(no,d.tur(),d.aciklama(),d.tarih(),karar+" · "+bilgi,tl));
        s.yonetim().kaydet(h.getAd(),dosyalar.get(no).toString());
        s.kargoBildir(k,karar+" · "+tl+" TL");
    }
}
