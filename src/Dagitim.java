import java.util.*;
import java.time.format.DateTimeFormatter;

final class Dagitim implements java.io.Serializable {
    private static final long serialVersionUID=1L;
    private final KargoSistemi s;
    private final Map<String, Kurye> bolgeler=new LinkedHashMap<>();
    private final Map<String,List<String>> sohbet=new HashMap<>();
    private final Map<String,String> talimat=new HashMap<>();
    private final Map<String,String> yetkili=new HashMap<>();
    private final Set<String> dolap=new HashSet<>();
    Dagitim(KargoSistemi s){this.s=s;}

    static String mahalle(Kargo k) {
        String yer=k.getAlici().getAdres();
        return Adres.gecerli(yer) ? Adres.ayir(yer).mahalle() : k.varisSubesi().toString();
    }
    private String anahtar(String m){return m.strip().toLowerCase(Locale.forLanguageTag("tr"));}
    void bolge(Hesap h,String m,Kurye k) {
        Yonetim.personel(h);
        if(m.isBlank() || !s.yonetim().ekipte(k)) throw new IllegalArgumentException("Mahalle ve kurye seçin.");
        bolgeler.put(anahtar(m),k);
        s.yonetim().kaydet(h.getAd(),m+" · "+k);
    }
    Kurye oner(Hesap h,Kargo k) {
        Yonetim.personel(h);
        Kurye aday=bolgeler.get(anahtar(mahalle(k)));
        return aday!=null && s.filo().uygun(aday) ? aday : s.kuryeOner(h);
    }
    static double km(Konum a,Konum b) {
        return Math.hypot((a.getEnlem()-b.getEnlem())*111,(a.getBoylam()-b.getBoylam())*87);
    }
    List<Kargo> rota(Kurye kurye) {
        List<Kargo> kalan=new ArrayList<>(), sonuc=new ArrayList<>();
        if(kurye==null) return List.of();
        for(Kargo k:s.kargolariGetir()) if(kurye.equals(k.getKurye()) && k.zimmetli() && !k.teslimatBasarisizMi()) kalan.add(k);
        if(kalan.isEmpty()) return List.of();
        var noktalar=new HashMap<Kargo,Konum>();
        for(var k:kalan) noktalar.put(k,s.getRota(k).getLast());
        Konum simdi=s.sim().cikis(kalan.getFirst());
        while(!kalan.isEmpty()) {
            final Konum merkez=simdi;
            var siradaki=kalan.stream().min(Comparator.comparing(Kargo::randevuBekliyor)
                .thenComparingDouble(k->km(merkez,noktalar.get(k)))).orElseThrow();
            kalan.remove(siradaki);
            sonuc.add(siradaki);
            simdi=noktalar.get(siradaki);
        }
        return List.copyOf(sonuc);
    }
    String sira(Kargo k) {
        if(!k.zimmetli() || k.randevuBekliyor()) return k.getTahminiTeslimat();
        var tahmin=s.akis().tahmin(k);
        if(tahmin==null) return k.getTahminiTeslimat();
        String sira="Önünüzde "+tahmin.onceki()+" teslimat · ";
        if(tahmin.dakika()==null) return sira+"Teslimat beklemede";
        if(tahmin.dakika()==0) return sira+"Teslim onayı bekleniyor";
        return sira+"Tahmini "+SunumSaati.simdi().plusMinutes(tahmin.dakika())
            .format(DateTimeFormatter.ofPattern("dd.MM HH:mm"));
    }
    private Kargo alici(Hesap h,String no) {
        Kargo k=s.kargoBul(h,no);
        if(h.getRol()!=HesapRolu.MUSTERI || !h.getTelefon().equals(k.getAlici().getTelefon()) ||
            k.kapandiMi() || k.iadedeMi() || s.iadeKargosuMu(k)) throw new IllegalArgumentException("Açık alıcı gönderisi seçin.");
        return k;
    }
    void adres(Hesap h,String no,String adres) {
        Kargo k=alici(h,no);
        s.olaylar().kontrol(k);
        Adres.ayir(adres);
        if(!k.getDurum().transferOncesi()) throw new IllegalStateException("Adres yalnızca sevkten önce değişebilir.");
        k.adresDegistir(adres);
        s.kargoBildir(k,"Teslimat adresi güncellendi.");
    }
    void tercih(Hesap h,String no,String not,String kisi) {
        Kargo k=alici(h,no);
        if(not.isBlank() || not.length()>140 || !kisi.isBlank() && !kisi.matches("[\\p{L} '-]{2,60}"))
            throw new IllegalArgumentException("Talimatı ve yetkilinin adını kontrol edin.");
        talimat.put(k.getTakipNumarasi(),not.strip());
        yetkili.put(k.getTakipNumarasi(),kisi.strip());
        k.notEkle("Teslimat talimatı güncellendi.");
    }
    String bilgi(Kargo k){
        String n=k.getTakipNumarasi(), ad=yetkili.getOrDefault(n,"");
        return talimat.getOrDefault(n,"")+(ad.isBlank()?"":" · Yetkili "+ad)+(dolap.contains(n)?" · Kargo dolabı":"");
    }
    void kontrol(Kargo k,String ad) {
        String kisi=yetkili.getOrDefault(k.getTakipNumarasi(),"");
        if(!kisi.isEmpty() && !kisi.equalsIgnoreCase(ad) && !k.getAlici().getAd().equalsIgnoreCase(ad))
            throw new IllegalArgumentException("Yalnız alıcı veya yetkilisi teslim alabilir.");
    }
    void dolap(Hesap h,String no){
        Kargo k=alici(h,no);
        if(s.kasa().tutar(k)>0) throw new IllegalStateException("Tahsilatlı paket dolaba bırakılamaz.");
        s.olaylar().kontrol(k);
        if(dolapta(k) || k.teslimatBasarisizMi()) throw new IllegalStateException("Dolap talebi uygun değil.");
        if(s.sim().kriz.bekliyor(k)) throw new IllegalStateException("Önce krizi çözün.");
        int goz=bosGoz(k,k.varisSubesi());
        if(!k.zimmetli()) s.teslimatTercihiDegistir(h,no,k.getTakipKodu(),TeslimatTercihi.SUBEDEN);
        k.dolapSec(goz);
        dolap.add(k.getTakipNumarasi());
        k.notEkle("Şube dolabından teslim seçildi.");
        if(hazir(k)) yerlesti(k);
        s.akis().yenile();
    }
    int bosGoz(Kargo k,Sube sube){
        int ilk=Filo.hacim(k)<=3?1:Filo.hacim(k)<=10?5:9;
        boolean[] dolu=new boolean[13];
        for(var t:s.kargolariGetir()) if(t.varisSubesi()==sube && t!=k && !t.kapandiMi() && !t.iadedeMi())
            dolu[t.dolapGoz()]=true;
        for(int i=ilk;i<=12;i++) if(!dolu[i]) return i;
        throw new IllegalStateException("Uygun dolap gözü kalmadı.");
    }
    boolean hazir(Kargo k){
        return dolapta(k) && k.getDurum()==KargoDurumu.DAGITIMDA && !k.zimmetli() && !k.subeSuresiDoldu();
    }
    void birak(Hesap h,String no,String etiket){
        Kargo k=s.gorevBul(h,etiket);
        if(!k.getTakipNumarasi().equals(no) || !dolapta(k)) throw new IllegalArgumentException("Dolap talebine ait etiketi okutun.");
        s.olaylar().kontrol(k);
        s.filo().hareket(k);
        s.raflar().yerKontrol(k.varisSubesi());
        k.dolabaBirak(h.getAd());
        s.temizle(k);
        yerlesti(k);
        s.yonetim().kaydet(h.getAd(),no+" · Dolaba bırakıldı");
        s.akis().yenile();
        s.yaklasmalariKontrolEt(h.getKurye());
    }
    void yerlesti(Kargo k){
        k.kapakAc();
        s.dolapBildir(k);
    }
    boolean dolapta(Kargo k){return dolap.contains(k.getTakipNumarasi());}
    void dolapIptal(Kargo k){k.dolapSec(0);dolap.remove(k.getTakipNumarasi());}
    void dolaptanAl(Hesap h,String no,String kod){
        Kargo k=alici(h,no);
        if(!hazir(k) || kod==null || kod.isBlank())
            throw new IllegalStateException("Dolapta alınabilir paket yok veya kod eksik.");
        s.kargoIlerlet(new Gorevli("Kargo dolabı",h.getTelefon()),no,kod,h.getAd());
    }
    List<String> mesaj(Hesap h,String no,String metin) {
        Kargo k=s.kargoBul(no);
        if(h.getRol()==HesapRolu.KURYE) {
            if(!s.gorevler(h).contains(k)) throw new IllegalArgumentException("Görev size ait değil.");
        } else alici(h,no);
        if(k.getKurye()==null || metin.length()>300) throw new IllegalArgumentException("Atanmış kurye ve en çok 300 karakter gerekli.");
        var liste=sohbet.computeIfAbsent(k.getTakipNumarasi(),n->new ArrayList<>());
        if(!metin.isBlank()) {
            liste.add(SunumSaati.tarih()+" · "+h.getAd()+" · "+metin.strip());
            if(h.getRol()==HesapRolu.KURYE) s.kargoBildir(k,"Yeni kurye mesajı var.");
        }
        return List.copyOf(liste);
    }
}
