import java.util.*;

record YukPlani(List<Yer> yerler,int doluluk) {
    record Yer(Kargo k,int durak,int bolme,boolean ust){
        String etiket(){return "Kapıdan "+bolme+". bölme · "+(ust?"Üst":"Alt")+" raf"+(k.getPaket().hassas()?" · Hassas":"");}
        public String toString(){return (durak>0?durak+". durak":"Ek yük")+"   "+k.getTakipNumarasi()+"   "+etiket();}
    }
    static YukPlani olustur(KargoSistemi s,Kurye kurye){
        var sira=s.sim().duraklar(kurye);
        var liste=new ArrayList<>(sira);
        for(var k:s.filo().yuk(kurye)) if(!liste.contains(k)) liste.add(k);
        var arac=s.filo().arac(kurye);
        double kg=liste.stream().mapToDouble(Kargo::getAgirlikKg).sum();
        double desi=liste.stream().mapToDouble(Filo::hacim).sum();
        var yerler=new ArrayList<Yer>();
        int bolme=1;
        for(int i=0;i<liste.size();){
            var a=liste.get(i++);
            var b=i<liste.size()?liste.get(i):null;
            if(b!=null && a.getPaket().hassas() && b.getPaket().hassas()) b=null;
            boolean ust=a.getPaket().hassas() || b!=null && !b.getPaket().hassas() && a.getAgirlikKg()<b.getAgirlikKg();
            yerler.add(new Yer(a,sira.indexOf(a)+1,bolme,ust));
            if(b!=null){
                yerler.add(new Yer(b,sira.indexOf(b)+1,bolme,!ust));
                i++;
            }
            bolme++;
        }
        return new YukPlani(List.copyOf(yerler),(int)Math.round(100*Math.max(kg/arac.kg(),desi/arac.desi())));
    }
}
