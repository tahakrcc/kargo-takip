import java.util.*;

final class Filo implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    record Arac(int kg, int desi, int km, int litre, String durum) implements java.io.Serializable {
        Arac {
            if (kg < 1 || kg > 30000 || desi < 1 || desi > 30000 || km < 0 || litre < 0 ||
                !List.of("Hazır","Bakım","Arıza").contains(durum)) throw new IllegalArgumentException("Araç bilgilerini kontrol edin.");
        }
        public String toString() { return durum+" · "+kg+" kg / "+desi+" desi · "+km+" km · "+litre+" L"; }
    }
    private final KargoSistemi s;
    private final Map<String,Arac> araclar = new LinkedHashMap<>();
    private final Map<String,String> sevkler = new HashMap<>();

    Filo(KargoSistemi s) { this.s=s; }
    Arac arac(Kurye k) { return araclar.getOrDefault(k.plaka(),new Arac(250,350,0,0,"Hazır")); }
    String plaka(Kargo k) { return k.zimmetli() ? k.getKurye().plaka() : sevkler.get(k.getTakipNumarasi()); }
    List<Kargo> yuk(Kurye k) {
        return s.kargolariGetir().stream().filter(t -> k.plaka().equals(plaka(t))).toList();
    }
    static double hacim(Kargo k) {
        return k.getPaket().desi() > 0 ? k.getPaket().desi() : Math.max(1,k.getAgirlikKg());
    }
    private void sigar(Arac a,List<Kargo> liste) {
        sigar(a,liste,0,0);
    }
    void alimKontrol(Kurye k, double kg, double desi) {
        if (!uygun(k)) throw new IllegalStateException("Araç veya kurye müsait değil.");
        sigar(arac(k),yuk(k),kg,desi);
    }
    private void sigar(Arac a,List<Kargo> liste, double kg, double desi) {
        if (kg + liste.stream().mapToDouble(Kargo::getAgirlikKg).sum() > a.kg()+1e-8 ||
            desi + liste.stream().mapToDouble(Filo::hacim).sum() > a.desi()+1e-8)
            throw new IllegalStateException("Araç ağırlık veya hacim sınırı aşılıyor.");
    }
    void ayarla(Hesap h,Kurye k,Arac yeni) {
        Yonetim.yetki(h);
        if (!s.yonetim().ekipte(k) || yeni.km()<arac(k).km() || yeni.litre()<arac(k).litre())
            throw new IllegalArgumentException("Araç veya sayaç bilgisi geçersiz.");
        sigar(yeni,yuk(k));
        araclar.put(k.plaka(),yeni);
        s.yonetim().kaydet(h.getAd(),k.plaka()+" · "+yeni);
    }
    void kontrol(Kurye k,List<Kargo> ek) {
        s.mesai().kontrol(k);
        if (!s.yonetim().ekipte(k) || !arac(k).durum().equals("Hazır")) throw new IllegalStateException("Araç hizmet dışı.");
        List<Kargo> tum = new ArrayList<>(yuk(k));
        tum.addAll(ek);
        sigar(arac(k),tum);
    }
    void sevk(Hesap h,Kurye k,List<String> nos) {
        Yonetim.personel(h);
        var liste=nos.stream().map(s::kargoBul).toList();
        if (liste.isEmpty() || new HashSet<>(liste).size()!=liste.size()) throw new IllegalArgumentException("Farklı paketler seçin.");
        for (Kargo t:liste) {
            s.olaylar().kontrol(t);
            if (t.getDurum()!=KargoDurumu.KABUL_EDILDI || t.cikisSubesi()!=liste.getFirst().cikisSubesi())
                throw new IllegalStateException("Aynı çıkış deposunda kabul edilmiş paketler seçin.");
        }
        kontrol(k,liste);
        for (Kargo t:liste) {
            s.depoIslemi(h,t.cikisSubesi(),t.getTakipNumarasi(),DepoIslemi.SEVK);
            sevkler.put(t.getTakipNumarasi(),k.plaka());
            t.notEkle("Sevk aracı · "+k.plaka());
        }
        s.yonetim().kaydet(h.getAd(),k.plaka()+" · Toplu sevk "+nos);
    }
    void indir(Kargo k) { sevkler.remove(k.getTakipNumarasi()); }
    void devret(Hesap h,Kurye eski,Kurye yeni) {
        Yonetim.personel(h);
        if (eski.equals(yeni) || yuk(eski).isEmpty()) throw new IllegalStateException("Yüklü araç ve farklı bir hedef seçin.");
        var liste=yuk(eski);
        kontrol(yeni,liste);
        for (Kargo k:liste) {
            s.temizle(k);
            if (k.zimmetli()) k.devir(yeni,h.getAd());
            else sevkler.put(k.getTakipNumarasi(),yeni.plaka());
            k.notEkle("Araç değişti · "+eski.plaka()+" → "+yeni.plaka());
            s.kargoBildir(k,"Yeni araç · "+yeni.plaka());
        }
        s.yaklasmalariKontrolEt(yeni);
        s.yonetim().kaydet(h.getAd(),"Yük devri · "+eski+" → "+yeni);
    }
    boolean uygun(Kurye k){
        return s.yonetim().ekipte(k) && s.mesai().uygun(k) && arac(k).durum().equals("Hazır");
    }
    void hareket(Kargo t){
        String p=plaka(t);
        if(p!=null && s.yonetim().kayitliEkip().stream().noneMatch(k->p.equals(k.plaka()) && uygun(k)))
            throw new IllegalStateException("Araç veya kurye müsait değil. Yükü devredin.");
    }
    void dagit(Hesap h,Kurye eski,Kurye yeni){
        Yonetim.personel(h);
        if(eski.equals(yeni)) throw new IllegalArgumentException("Farklı bir kurye seçin.");
        kontrol(yeni,yuk(eski));
        if(!yuk(eski).isEmpty()) devret(h,eski,yeni);
        for(var k:s.kargolariGetir()) if(eski.equals(k.getKurye()) && k.atanabilir() && !s.olaylar().bekliyor(k))
            s.kuryeAta(h,k.getTakipNumarasi(),yeni);
        for(var t:s.alim().liste(h)) if(eski.equals(t.kurye()) && t.takip().isEmpty()) s.alim().ata(h,t.no(),yeni);
    }

}
