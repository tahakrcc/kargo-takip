import java.util.*;

final class KararDestegi {
    private final KargoSistemi s;
    KararDestegi(KargoSistemi sistem,Hesap h){Yonetim.yetki(h);s=sistem;}

    String yarin(){
        var sonuc=new StringJoiner("\n");
        var bugun=SunumSaati.simdi().toLocalDate();
        for(var b:Sube.values()){
            int gelen=0,acik=0;
            for(var k:s.kargolariGetir()){
                if(k.varisSubesi()!=b || k.getTeslimatTercihi()!=TeslimatTercihi.ADRESE || k.iadedeMi() || k.getDurum()==KargoDurumu.IPTAL) continue;
                var gun=k.getHareketler().getFirst().getZamanDegeri().toLocalDate();
                if(gun.isAfter(bugun.minusDays(7)) && !gun.isAfter(bugun)) gelen++;
                if(!k.kapandiMi()) acik++;
            }
            long tahmin=acik+Math.round(gelen/7.);
            sonuc.add(b+"    ·    "+tahmin+" paket    /    "+Math.ceilDiv(tahmin,25)+" kurye");
        }
        return sonuc.add("Açık adres teslimleri + 7 günlük ortalama yeni kayıt. Kurye başına 25 paket varsayımı.").toString();
    }
    String risk(){
        var simdi=SunumSaati.simdi();
        var liste=new ArrayList<String>();
        for(var k:s.kargolariGetir()) if(!k.kapandiMi() && !k.iadedeMi() && k.getTeslimatTercihi()==TeslimatTercihi.ADRESE){
            var eta=s.akis().tahmin(k);
            boolean bekliyor=s.sim().beklemede(k) || eta!=null && eta.dakika()==null;
            if(bekliyor || simdi.plusMinutes(eta==null?60:eta.dakika()).isAfter(k.sonSaat()))
                liste.add(k.getTakipNumarasi()+"   ·   "+(bekliyor?"Beklemede":k.gecikti(simdi)?"Gecikti":"Hedef saat yakın"));
        }
        return liste.isEmpty()?"Riskli gönderi yok":String.join("\n",liste);
    }
    String verim(){
        var liste=new ArrayList<String>();
        var ekip=new ArrayList<>(s.yonetim().kayitliEkip());
        ekip.sort(Comparator.comparingDouble(k->{
            var r=s.filo().arac(k);
            return r.km()>0 && r.litre()>0 ? (double)r.litre()/r.km() : Double.MAX_VALUE;
        }));
        for(var k:ekip){
            var r=s.filo().arac(k);
            long adet=s.kargolariGetir().stream().filter(t->t.getDurum()==KargoDurumu.TESLIM_EDILDI && k.equals(t.getKurye())).count();
            String oran=r.km()>0 && r.litre()>0?String.format("%.1f L/100 km",100.*r.litre()/r.km()):"Sayaç eksik";
            liste.add(k.ad()+" · "+adet+" teslim · "+k.plaka()+" · "+oran+String.format(" · %d L · %.1f kg CO₂",r.litre(),2.65*r.litre()));
        }
        return String.join("\n",liste)+"\nDüşük tüketimden yükseğe. Simülasyon katsayısı 2,65 kg CO₂/L. Güncel araç sayaçları kullanılır.";
    }
}
