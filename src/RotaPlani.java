import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.function.ToIntFunction;
import javax.swing.*;

final class RotaPlani {
    // 2-opt: aynı öncelikteki bir bölümü ters çevirince sadece iki bağlantı değişir.
    static List<Kargo> kisalt(KargoSistemi s,List<Kargo> rota,ToIntFunction<Kargo> grup){
        if(rota.size()<3) return rota;
        var yer=new HashMap<Kargo,Konum>();
        for(var k:rota) yer.put(k,s.getRota(k).getLast());
        for(int tur=0;tur<4;tur++){
            boolean degisti=false;
            for(int i=1;i<rota.size()-1;i++){
                var ilk=rota.get(i);
                var a=yer.get(rota.get(i-1));
                for(int j=i+1;j<rota.size();j++){
                    var son=rota.get(j);
                    if(ilk.varisSubesi()!=son.varisSubesi() || grup.applyAsInt(ilk)!=grup.applyAsInt(son)) break;
                    if(rota.get(i-1).varisSubesi()!=ilk.varisSubesi() ||
                        j+1<rota.size() && rota.get(j+1).varisSubesi()!=son.varisSubesi()) break;
                    var b=yer.get(rota.get(i));
                    var c=yer.get(son);
                    var d=j+1<rota.size()?yer.get(rota.get(j+1)):null;
                    double kazanc=Dagitim.km(a,b)-Dagitim.km(a,c);
                    if(d!=null) kazanc+=Dagitim.km(c,d)-Dagitim.km(b,d);
                    if(kazanc>.001){
                        Collections.reverse(rota.subList(i,j+1));
                        degisti=true;
                        break;
                    }
                }
            }
            if(!degisti) break;
        }
        return rota;
    }

    static double km(KargoSistemi s,List<Kargo> rota){
        double toplam=0;
        for(var t:s.akis().etaplar(rota)){
            var a=t.hat().bas();
            toplam+=Dagitim.km(new Konum("",a.enlem(),a.boylam()),s.getRota(t.k()).getLast());
        }
        return toplam;
    }

    private static String tahmin(KargoSistemi s,Kurye k,List<Kargo> rota){
        double km=km(s,rota);
        var arac=s.filo().arac(k);
        double oran=arac.km()>0 && arac.litre()>0 ? (double)arac.litre()/arac.km():.08;
        return String.format("%.2f km · %d dk · %.2f L",km,Math.round(3*km)+3*rota.size(),km*oran);
    }

    static String ozet(KargoSistemi s,Kurye k){
        return "Normal "+tahmin(s,k,s.sim().normal(k))+"  →  Plan "+tahmin(s,k,s.sim().duraklar(k));
    }

    static void goster(Component ekran,KargoSistemi s,Kurye k){
        var panel=new JPanel(new BorderLayout(0,10));
        var haritalar=new JPanel(new GridLayout(1,2,12,0));
        for(boolean plan:new boolean[]{false,true}){
            var liste=plan?s.sim().duraklar(k):s.sim().normal(k);
            var noktalar=new ArrayList<KuryeRotasi.Durak>();
            for(var t:liste) noktalar.add(new KuryeRotasi.Durak(t,new YolRotasi.Nokta(s.getRota(t).getLast()),noktalar.size()+1,s.sim().beklemede(t)));
            var harita=new HaritaPaneli(s,new KuryeIsaretleri(new KuryeRotasi(k,noktalar,List.of())),()->{});
            harita.onizle(liste);
            var kutu=new JPanel(new BorderLayout(0,8));
            kutu.add(Sayfa.yazi((plan?"Aktif plan":"En yakın durak")+"   "+tahmin(s,k,liste),14,Font.BOLD,plan?ArayuzStili.YESIL:ArayuzStili.KOYU),BorderLayout.NORTH);
            kutu.add(harita);
            haritalar.add(kutu);
        }
        haritalar.setPreferredSize(new Dimension(860,390));
        panel.add(haritalar);
        panel.add(new JLabel("Tahmin  ·  Kuş uçuşu mesafe, 20 km/sa, durak başına 3 dk. Yakıt verisi yoksa 8 L/100 km."),BorderLayout.SOUTH);
        Pencere.bilgi(ekran,panel,k.ad()+"  /  Rota karşılaştırması",JOptionPane.PLAIN_MESSAGE);
    }
}
