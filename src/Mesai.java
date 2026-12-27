import java.time.*;
import java.util.*;

final class Mesai implements java.io.Serializable {
    private static final long serialVersionUID=1L;
    record Plan(int basla,int bitir,boolean haftaSonu,String durum) implements java.io.Serializable {
        Plan {
            if(basla<0 || basla>23 || bitir<1 || bitir>24 || basla==bitir ||
                !List.of("Aktif","İzinli","Raporlu","Kapalı").contains(durum))
                throw new IllegalArgumentException("Başlangıç 0–23, bitiş 1–24 olmalı. Gece vardiyası için bitiş daha küçük olabilir.");
        }
        boolean acik(LocalDateTime t){
            int saat=t.getHour();
            if(!haftaSonu && t.getDayOfWeek().getValue()>5 || !durum.equals("Aktif")) return false;
            return basla<bitir ? saat>=basla && saat<bitir : saat>=basla || saat<bitir;
        }
        public String toString(){return durum+" · "+basla+"–"+bitir+(haftaSonu?" her gün":" hafta içi");}
    }
    private final Map<Object,Plan> planlar=new LinkedHashMap<>();
    private final Set<LocalDate> tatil=new TreeSet<>();
    Plan plan(Object kim){return planlar.getOrDefault(kim,new Plan(0,24,true,"Aktif"));}
    void ayarla(Hesap h,Object kim,Plan p){
        Yonetim.yetki(h);
        if(!(kim instanceof Sube || kim instanceof Kurye)) throw new IllegalArgumentException("Şube veya kurye seçin.");
        planlar.put(kim,p);
    }
    void tatil(Hesap h,LocalDate gun,boolean kapat){
        Yonetim.yetki(h);
        if(kapat) tatil.add(gun); else tatil.remove(gun);
    }
    Set<LocalDate> tatiller(){return Set.copyOf(tatil);}
    boolean uygun(Object kim){
        var t=SunumSaati.simdi();
        return !tatil.contains(t.toLocalDate()) && plan(kim).acik(t);
    }
    void kontrol(Object kim){
        if(!uygun(kim)) throw new IllegalStateException(kim+" mesai dışında veya tatilde.");
    }
}
