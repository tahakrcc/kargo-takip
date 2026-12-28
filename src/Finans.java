import java.util.*;
import java.time.Duration;

final class Finans implements java.io.Serializable {
    private static final long serialVersionUID=1L;
    private final KargoSistemi s;
    static final List<String> TUR=List.of("Maaş","Prim","Yakıt","Bakım","Kira","Diğer");
    record Gider(Sube sube,String tur,int tl,String aciklama,String tarih) implements java.io.Serializable {}
    private final List<Gider> giderler=new ArrayList<>();
    Finans(KargoSistemi s){this.s=s;}
    void gider(Hesap h,Sube b,String tur,int tl,String not){
        Yonetim.yetki(h);
        if(!TUR.contains(tur) || tl<=0 || not.isBlank()) throw new IllegalArgumentException("Gider türü, pozitif tutar ve açıklama girin.");
        giderler.add(new Gider(b,tur,tl,not,SunumSaati.tarih()));
        s.yonetim().kaydet(h.getAd(),b+" · "+tur+" · "+tl+" TL · "+not);
    }
    private boolean dahil(Kargo k){
        return k.getDurum()!=KargoDurumu.IPTAL && k.getDurum()!=KargoDurumu.HAZIRLANIYOR;
    }
    private int ucret(Kargo k){
        return s.iadeKargosuMu(k) || k.getDurum()==KargoDurumu.IADE_EDILDI && s.alim().kaynak(k)==null?0:k.getUcret();
    }
    Map<String,Long> gunlukNet(Hesap a){
        Yonetim.yetki(a);
        var sonuc=new LinkedHashMap<String,Long>();
        var gun=java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy");
        for(int i=6;i>=0;i--) sonuc.put(SunumSaati.simdi().minusDays(i).format(gun),0L);
        for(var k:s.kargolariGetir()) if(dahil(k)){
            var kabul=k.getHareketler().stream().filter(h->h.getDurum()==KargoDurumu.KABUL_EDILDI)
                .findFirst().orElse(k.getHareketler().getFirst());
            sonuc.computeIfPresent(kabul.getZamanDegeri().format(gun),(t,tl)->tl+ucret(k));
            if(k.getDurum()==KargoDurumu.TAZMIN)
                for(var d:s.olaylar().liste(a)) if(d.no().equals(k.getTakipNumarasi()))
                    sonuc.computeIfPresent(k.getHareketler().getLast().getZamanDegeri().format(gun),(t,tl)->tl-d.tl());
        }
        for(var g:giderler) sonuc.computeIfPresent(g.tarih().split(" ")[0],(t,tl)->tl-g.tl());
        return sonuc;
    }
    String rapor(Hesap a,HesapServisi hs){
        Yonetim.yetki(a);
        var tazmin=new HashMap<String,Integer>();
        for(var d:s.olaylar().liste(a)) tazmin.put(d.no(),d.tl());
        long gelir=0,gider=0,sure=0,adet=0,gec=0;
        var mahalle=new HashMap<String,Integer>();
        var kurye=new HashMap<String,Integer>();
        StringBuilder o=new StringBuilder("TK Kargo   ·   "+SunumSaati.tarih()+"   ·   Tüm dönemler\n");
        StringBuilder paket=new StringBuilder("\nTakip\tÇıkış\tÜcret TL\tGider payı TL\tNet TL\n");
        o.append("Şube\tPaket\tGelir TL\tGider TL\tNet TL\n");
        for(Sube b:Sube.values()){
            var grup=s.kargolariGetir().stream().filter(k->dahil(k) && k.cikisSubesi()==b).toList();
            long genel=giderler.stream().filter(g->g.sube()==b).mapToLong(Gider::tl).sum();
            long giren=0,cikan=genel;
            int i=0;
            for(Kargo k:grup){
                String no=k.getTakipNumarasi();
                int tl=ucret(k);
                int zarar=tazmin.getOrDefault(no,0);
                long pay=genel/grup.size()+(i++<genel%grup.size()?1:0)+zarar;
                giren+=tl; cikan+=zarar;
                paket.append(no+"\t"+b+"\t"+tl+"\t"+pay+"\t"+(tl-pay)+"\n");
                mahalle.merge(Dagitim.mahalle(k),1,Integer::sum);
                if(k.getDurum()==KargoDurumu.TESLIM_EDILDI){
                    var kayit=k.getHareketler();
                    var son=kayit.stream().filter(z->z.getDurum()==KargoDurumu.TESLIM_EDILDI).findFirst().orElseThrow().getZamanDegeri();
                    sure+=Duration.between(kayit.getFirst().getZamanDegeri(),son).toMinutes();
                    adet++;
                    if(son.isAfter(k.sonSaat())) gec++;
                    if(k.getKurye()!=null) kurye.merge(k.getKurye().ad(),1,Integer::sum);
                }
            }
            gelir+=giren; gider+=cikan;
            o.append(b+"\t"+grup.size()+"\t"+giren+"\t"+cikan+"\t"+(giren-cikan)+"\n");
        }
        o.append("Net "+(gelir-gider)+" TL · Gelir "+gelir+" TL · Gider "+gider+" TL\n");
        o.append("Teslim "+adet+" · Geç teslim "+gec+" · Ortalama "+(adet==0?"—":sure/adet+" dk")+"\n");
        o.append("Süresi geçmiş açık kargo "+s.kargolariGetir().stream().filter(k->!k.kapandiMi() && SunumSaati.simdi().isAfter(k.sonSaat())).count()+"\n");
        o.append("\nKurye\tTeslim\n"); sirala(o,kurye);
        o.append("\nMahalle\tAdet\n"); sirala(o,mahalle);
        o.append("\nKurumsal hesap\tBorç TL\n");
        for(Hesap h:hs.hesaplariGetir(a)) if(s.alim().bakiye(h)>0) o.append(h.getKullaniciAdi()+"\t"+s.alim().bakiye(h)+"\n");
        o.append("\nTarih\tŞube\tGider\tTL\tAçıklama\n");
        for(var g:giderler) o.append(g.tarih()+"\t"+g.sube()+"\t"+g.tur()+"\t"+g.tl()+"\t"+g.aciklama()+"\n");
        return o.append(paket).toString();
    }
    private void sirala(StringBuilder b,Map<String,Integer> sayi){
        sayi.entrySet().stream().sorted(Map.Entry.<String,Integer>comparingByValue().reversed())
            .forEach(e->b.append(e.getKey()+"\t"+e.getValue()+"\n"));
    }
}
