import java.util.ArrayList;
import java.util.List;

// Başarısız teslimat hâlâ zimmettedir, ancak yeniden dağıtıma çıkana kadar sırası yoktur.
record KuryeRotasi(Kurye kurye, List<Durak> duraklar, List<Kargo> atananlar) {
    record Durak(Kargo kargo, YolRotasi.Nokta hedef, int sira, boolean bekliyor) {
        String numara() { return sira==0 ? "!" : Integer.toString(sira); }
        String durum() {
            if(sira==0) return kargo.kuryeDurumu();
            if(bekliyor) return "Beklemede";
            return sira==1 ? "Sıradaki" : "Planlandı";
        }
    }

    static KuryeRotasi olustur(KargoSistemi sistem, Hesap hesap) {
        var gorevler=sistem.gorevler(hesap);
        var duraklar=new ArrayList<Durak>();
        for(var k:sistem.sim().duraklar(hesap.getKurye())) {
            var son=new YolRotasi.Nokta(sistem.getRota(k).getLast());
            duraklar.add(new Durak(k,son,duraklar.size()+1,sistem.sim().beklemede(k)));
        }
        for(var k:gorevler) if(k.zimmetli() && k.teslimatBasarisizMi()) {
            var son=new YolRotasi.Nokta(sistem.getRota(k).getLast());
            duraklar.add(new Durak(k,son,0,true));
        }
        return new KuryeRotasi(hesap.getKurye(),List.copyOf(duraklar),
            gorevler.stream().filter(k->!k.zimmetli()).toList());
    }

    boolean kapsar(CanliAkis.Sefer t) {
        return t.k().zimmetli() && kurye.equals(t.k().getKurye());
    }
}
