import java.util.ArrayList;
import java.util.List;
import java.time.LocalDateTime;

public class Kargo implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final String takipNumarasi;
    private final Gonderici gonderici;
    private Alici alici;
    private final String icerik;
    private final String teslimKodu;
    private transient String teslimQr;
    private final String takipKodu;
    private final double agirlikKg;
    private Paket paket;
    private int ucret;

    private Kurye kurye;
    private Sube cikis;
    private List<Zimmet> zimmetler = new ArrayList<>();
    private Sube yonlendirme;
    private final List<KargoHareketi> hareketler = new ArrayList<>();
    private KargoDurumu durum = KargoDurumu.HAZIRLANIYOR;
    private int konumSirasi;
    private TeslimatTercihi teslimatTercihi = TeslimatTercihi.ADRESE;
    private LocalDateTime subeyeVaris;
    private int dolapGoz;
    private long kapakZamani;
    int dolapGoz(){return dolapGoz;}
    long kapakZamani(){return kapakZamani;}
    void dolapSec(int goz){dolapGoz=goz;}
    void kapakAc(){kapakZamani=System.currentTimeMillis();}

    void dolabaBirak(String yapan){
        if(!zimmetli() || teslimatBasarisiz) throw new IllegalStateException("Aktif zimmet gerekli.");
        kurye=null;
        teslimQr=null;
        randevu=null;
        teslimatTercihi=TeslimatTercihi.SUBEDEN;
        subeyeVaris=SunumSaati.simdi();
        zimmetKaydet("Dolaba bırakıldı",yapan);
        notEkle("Kargo şube dolabında üç gün bekleyecek.");
    }
    private LocalDateTime randevu;
    private LocalDateTime hedef;

    private boolean teslimatBasarisiz;
    private int teslimatDenemesi;
    private String teslimAlan;
    private boolean magazaTeslimiBekliyor;
    private int puan;
    private String yorum;
    private boolean gecikmeBildirildi;
    private Bildirim sonYaklasma;

    public Kargo(String takipNumarasi, Gonderici gonderici, Alici alici, String icerik,
                 String teslimKodu, String takipKodu, double agirlikKg) {
        if (teslimKodu == null || !teslimKodu.matches("[0-9]{4}")) {
            throw new IllegalArgumentException("Teslimat kodu 4 haneli olmalı.");
        }
        if (takipKodu == null || !takipKodu.matches("[0-9]{6}")) {
            throw new IllegalArgumentException("Takip doğrulama kodu 6 haneli olmalı.");
        }
        this.takipNumarasi = takipNumarasi;
        this.gonderici = gonderici;
        this.alici = alici;
        this.icerik = icerik;
        this.teslimKodu = teslimKodu;
        this.takipKodu = takipKodu;
        this.agirlikKg = agirlikKg;
        this.ucret = new UcretHesaplayici().hesapla(agirlikKg);
        hareketler.add(new KargoHareketi(durum, "Kayıt noktası", "Kargo kaydı oluşturuldu."));
    }

    public Paket getPaket() { return paket == null ? Paket.standart() : paket; }
    public Sube cikisSubesi() { return cikis == null ? Sube.MERKEZ : cikis; }
    public List<Zimmet> zimmetler() { return List.copyOf(zimmetler); }
    public Sube varisSubesi() { return yonlendirme!=null ? yonlendirme : Sube.adresten(alici.getAdres()); }
    public boolean magazaTeslimiBekliyor() { return magazaTeslimiBekliyor; }
    public Kurye getKurye() { return kurye; }
    public int getPuan() { return puan; }
    public String getYorum() { return yorum == null ? "" : yorum; }
    public String getTakipNumarasi() { return takipNumarasi; }
    public Gonderici getGonderici() { return gonderici; }
    public Alici getAlici() { return alici; }
    public String getIcerik() { return icerik; }
    String getTeslimKodu() { return teslimKodu; }
    String getTakipKodu() { return takipKodu; }
    public double getAgirlikKg() { return agirlikKg; }
    public int getUcret() { return ucret; }
    public KargoDurumu getDurum() { return durum; }
    public TeslimatTercihi getTeslimatTercihi() { return teslimatTercihi; }
    public int getKonumSirasi() { return konumSirasi; }
    public List<KargoHareketi> getHareketler() { return List.copyOf(hareketler); }
    public boolean teslimatBasarisizMi() { return teslimatBasarisiz; }
    public int getTeslimatDenemesi() { return teslimatDenemesi; }
    public String getTeslimAlan() { return teslimAlan; }

    public boolean zimmetli() {
        return durum == KargoDurumu.DAGITIMDA && teslimatTercihi == TeslimatTercihi.ADRESE && kurye != null;
    }

    // Aynı dağıtım denemesinde masaüstü ve telefon aynı QR'ı gösterir.
    String teslimQr(Hesap aliciHesabi) {
        if (dolapGoz>0 || aliciHesabi.getRol() != HesapRolu.MUSTERI || !alici.getTelefon().equals(aliciHesabi.getTelefon())
                || !zimmetli() || teslimatBasarisiz) return null;
        if (teslimQr == null)
            teslimQr = "teslim/" + takipNumarasi + "/" + java.util.UUID.randomUUID().toString().replace("-", "");
        return teslimQr;
    }

    String kuryeKodu(String giris) {
        if (giris == null || giris.matches("[0-9]{4}")) return giris;
        if (giris.equals(teslimQr) && zimmetli() && !teslimatBasarisiz) return teslimKodu;
        throw new IllegalArgumentException("Bu paketin teslimat QR kodunu okutun veya dört haneli kodu girin.");
    }

    public boolean atanabilir() {
        return !kapandiMi() && !iadedeMi() && !zimmetli() && teslimatTercihi == TeslimatTercihi.ADRESE;
    }

    public String kuryeDurumu() { return KargoMetni.kuryeDurumu(this); }
    public String sorumlu() { return KargoMetni.sorumlu(this); }
    public String depoOzeti() { return KargoMetni.depoOzeti(this); }

    public Sube depoSubesi() {
        if (durum == KargoDurumu.KABUL_EDILDI) return cikisSubesi();
        if (durum == KargoDurumu.VARIS_SUBESINDE ||
            durum == KargoDurumu.DAGITIMDA && teslimatTercihi == TeslimatTercihi.SUBEDEN) return varisSubesi();
        return null;
    }

    void cikisSec(Sube sube) {
        if (durum != KargoDurumu.HAZIRLANIYOR || sube == null) throw new IllegalStateException("Kayıt aşamasında şube seçin.");
        cikis = sube;
    }

    void zimmetKaydet(String islem, String yapan) {
        Sube sube = durum.transferOncesi() || durum == KargoDurumu.TRANSFERDE || durum == KargoDurumu.IADE_EDILDI
            ? cikisSubesi() : varisSubesi();
        zimmetler.add(new Zimmet(SunumSaati.simdi(),sube,kurye,islem,yapan));
    }

    void evdenIadeAl(Kurye secilen, String adres) {
        if (durum != KargoDurumu.HAZIRLANIYOR) throw new IllegalStateException("Paket zaten alındı.");
        kurye = secilen;
        durum = KargoDurumu.DAGITIMDA;
        konumSirasi = 3;
        zimmetKaydet("QR ile evden alındı", kurye.ad());
        hareketler.add(new KargoHareketi(durum,adres,"İade paketi mağazaya götürülüyor."));
    }

    void zimmetAl(Kurye secilen, String yapan) {
        if (durum != KargoDurumu.VARIS_SUBESINDE || kurye == null || !kurye.equals(secilen)
                || teslimatTercihi != TeslimatTercihi.ADRESE)
            throw new IllegalStateException("Atanmış paket varış deposunda olmalı.");
        teslimQr = null;
        durum = KargoDurumu.DAGITIMDA;
        sonYaklasma = null;
        zimmetKaydet("Depodan teslim alındı",yapan);
        hareketler.add(new KargoHareketi(durum,varisSubesi().konum().getAd(),"Kurye paketi teslim aldı."));
    }

    void depoyaDon(String yapan, boolean iade) {
        if (!zimmetli() || !teslimatBasarisiz) throw new IllegalStateException("Başarısız teslimat kaydı gerekli.");
        String konum = varisSubesi().konum().getAd();
        zimmetKaydet("Şubeye geri alındı",yapan);
        kurye = null;
        if (teslimatDenemesi >= 2) {
            if (iade) magazaOnayinaBirak(konum);
            else subeyeBirak(konum);
        } else {
            teslimatBasarisiz = false;
            durum = KargoDurumu.VARIS_SUBESINDE;
            hareketler.add(new KargoHareketi(durum,konum,"Depoya döndü. Yeni kurye ataması bekleniyor."));
        }
    }

    void eskiKaydiUyarla(List<Kurye> ekip, boolean iade) {
        if (zimmetler != null) return;
        zimmetler = new ArrayList<>();
        if (kapandiMi()) return;
        if (teslimatTercihi == TeslimatTercihi.SUBEDEN || kurye != null && !ekip.contains(kurye)) kurye = null;
        if (durum == KargoDurumu.DAGITIMDA && teslimatTercihi == TeslimatTercihi.ADRESE) {
            durum = KargoDurumu.VARIS_SUBESINDE;
            teslimatBasarisiz = false;
            if (teslimatDenemesi >= 2) {
                durum = KargoDurumu.DAGITIMDA;
                teslimatBasarisiz = true;
                if (iade) magazaOnayinaBirak(varisSubesi().konum().getAd());
                else subeyeBirak(varisSubesi().konum().getAd());
            }
            zimmetKaydet("Eski kayıt depoya aktarıldı","Sistem");
        }
    }

    Bildirim yaklasmaBildirimi(int onceki) {
        if (onceki != 0 && onceki != 3) return null;
        if (sonYaklasma != null && sonYaklasma.oncekiTeslimat() <= onceki) return null;
        sonYaklasma = Bildirim.yaklasma(this, onceki);
        return sonYaklasma;
    }

    boolean guncelYaklasma(Bildirim bildirim) {
        return sonYaklasma == bildirim && zimmetli() && !teslimatBasarisiz;
    }

    void fiyatlandir(Paket paket, int ucret, LocalDateTime tarih) {
        this.paket = paket;
        this.ucret = ucret;
        hedef = paket.tur().varis(tarih == null ? hareketler.getFirst().getZamanDegeri() : tarih);
    }

    public boolean kapandiMi() { return durum==KargoDurumu.TAZMIN || durum == KargoDurumu.TESLIM_EDILDI || durum == KargoDurumu.IPTAL || durum == KargoDurumu.IADE_EDILDI; }

    void kuryeAta(Kurye kurye) {
        if (!atanabilir())
            throw new IllegalStateException("Yalnızca açık adres teslimatına kurye atanabilir.");
        if (kurye == null || kurye.equals(this.kurye)) throw new IllegalArgumentException("Farklı bir kurye seçin.");
        this.kurye = kurye;
    }

    void degerlendir(int puan, String yorum) {
        if (durum != KargoDurumu.TESLIM_EDILDI || this.puan != 0)
            throw new IllegalStateException("Teslim edilen kargoyu yalnızca bir kez değerlendirebilirsiniz.");
        if (puan < 1 || puan > 5) throw new IllegalArgumentException("Puan 1–5 arasında olmalı.");
        this.puan = puan;
        this.yorum = yorum == null ? "" : yorum.strip();
    }

    void iptalEt(String yapan) {
        if (!durum.transferOncesi())
            throw new IllegalStateException("Yalnızca transfer öncesinde iptal edilebilir.");
        zimmetKaydet("Kayıt iptal edildi",yapan);
        kurye = null;
        durum = KargoDurumu.IPTAL;
        hareketler.add(new KargoHareketi(durum, hareketler.getLast().getKonum(), "Kargo iptal edildi."));
    }

    public LocalDateTime sonSaat() {
        if (randevu != null) return randevu.plusHours(3);
        return (hedef == null ? getPaket().tur().varis(hareketler.getFirst().getZamanDegeri()) : hedef)
            .plusHours(cikisSubesi().saat(varisSubesi()));
    }

    void randevuAl(LocalDateTime saat) {
        if (!durum.dagitimOncesi() || teslimatTercihi != TeslimatTercihi.ADRESE)
            throw new IllegalStateException("Randevu için dağıtım öncesinde adrese teslimi seçin.");
        if (saat == null || saat.getMinute() != 0 || saat.getSecond() != 0 || saat.getNano() != 0
                || !Randevu.saatler(saat.toLocalDate(),SunumSaati.simdi()).contains(saat.getHour()))
            throw new IllegalArgumentException("Önümüzdeki 14 günden uygun bir saat seçin (09, 12, 15, 18).");
        randevu = saat;
        gecikmeBildirildi = false;
        hareketler.add(new KargoHareketi(durum, hareketler.getLast().getKonum(), "Randevu · " + getTahminiTeslimat()));
    }

    boolean gecikti(LocalDateTime simdi) {
        return !kapandiMi() && !magazaTeslimiBekliyor && subeyeVaris == null && simdi.isAfter(sonSaat());
    }

    boolean gecikmeVar(LocalDateTime simdi) {
        if (gecikmeBildirildi || !gecikti(simdi)) return false;
        gecikmeBildirildi = true;
        return true;
    }

    public String kalanSure() {
        if (kapandiMi() || magazaTeslimiBekliyor || subeyeVaris != null || teslimatBasarisiz) return getTahminiTeslimat();
        return KargoMetni.kalanSure(sonSaat());
    }

    public String getGorunenDurum() {
        if (magazaTeslimiBekliyor) return "Mağaza teslimi bekliyor";
        if(dolapGoz>0 && durum==KargoDurumu.DAGITIMDA) return zimmetli()?"Dolaba gidiyor":"Dolapta bekliyor";
        if (durum == KargoDurumu.DAGITIMDA && teslimatTercihi == TeslimatTercihi.SUBEDEN) return "Şubede bekliyor";
        return teslimatBasarisiz ? "Teslim edilemedi" : durum.getBaslik();
    }

    void teslimatTercihiDegistir(TeslimatTercihi tercih, String konum) {
        if (tercih == null) throw new IllegalArgumentException("Teslimat tercihi seçin.");
        if (!durum.dagitimOncesi()) {
            throw new IllegalStateException("Kargo dağıtım aşamasına geçtiği için tercih değiştirilemez.");
        }
        if (teslimatTercihi == tercih) return;
        teslimatTercihi = tercih;
        if (tercih == TeslimatTercihi.SUBEDEN) {
            randevu = null;
            if (kurye != null) zimmetKaydet("Şube tercihiyle atama kaldırıldı",alici.getAd());
            kurye = null;
            if (durum == KargoDurumu.VARIS_SUBESINDE) {
                durum = KargoDurumu.DAGITIMDA;
                subeyeVaris = SunumSaati.simdi();
            }
        }
        hareketler.add(new KargoHareketi(durum, konum, "Teslimat tercihi: " + tercih.getBaslik()));
    }

    public String getSubeBeklemeBilgisi() {
        if (teslimatTercihi != TeslimatTercihi.SUBEDEN || subeyeVaris == null
                || durum != KargoDurumu.DAGITIMDA) return "";
        return KargoMetni.subeBekleme(subeyeVaris.plusDays(3));
    }

    public String getTeslimZamani() {
        if (durum != KargoDurumu.TESLIM_EDILDI) return "";
        return hareketler.getLast().getZaman();
    }

    public String getTahminiTeslimat() {
        if (iadedeMi() || durum==KargoDurumu.TAZMIN) return durum.getBaslik();
        if (durum == KargoDurumu.TESLIM_EDILDI) return "Teslim edildi";
        if (magazaTeslimiBekliyor) return "Mağazadan teslim onayı bekleniyor";
        if (subeyeVaris != null) return "Şubeden alınmayı bekliyor";
        if (teslimatBasarisiz) return teslimatDenemesi >= 2 ? "Şubeye dönüş bekleniyor" : "Yeniden dağıtım bekleniyor";
        if (durum == KargoDurumu.IPTAL) return "İptal edildi";
        return KargoMetni.teslimatSaati(randevu, sonSaat());
    }

    void teslimEdilemedi(String neden, String konum) {
        if (teslimatTercihi == TeslimatTercihi.SUBEDEN) {
            throw new IllegalStateException("Şubeden alınacak kargo için adres teslimat denemesi yapılamaz.");
        }
        if (durum != KargoDurumu.DAGITIMDA || teslimatBasarisiz) {
            throw new IllegalStateException("Teslimat denemesi için kargo dağıtımda olmalı.");
        }
        if (neden == null || neden.codePoints().filter(Character::isLetter).count() < 5) {
            throw new IllegalArgumentException("Teslim edilememe nedenini en az 5 harfle yazın.");
        }
        teslimQr = null;
        teslimatDenemesi++;
        teslimatBasarisiz = true;
        hareketler.add(new KargoHareketi(durum, konum, "Teslim edilemedi: " + neden.trim()));
    }

    void yenidenDagitimaCikar(String konum) {
        if (teslimatDenemesi >= 2) throw new IllegalStateException("İki teslimat denemesi doldu.");
        if (!teslimatBasarisiz) throw new IllegalStateException("Yeniden dağıtıma çıkarılacak kargo yok.");
        teslimatBasarisiz = false;
        sonYaklasma = null;
        hareketler.add(new KargoHareketi(durum, konum, "Yeniden dağıtıma çıkarıldı."));
    }

    void ilerlet(List<Konum> rota) {
        ilerlet(rota, null);
    }

    void ilerlet(List<Konum> rota, String girilenKod) {
        ilerlet(rota, girilenKod, alici.getAd());
    }

    void ilerlet(List<Konum> rota, String girilenKod, String teslimAlan) {
        ilerlemeyiKontrolEt();
        if (durum == KargoDurumu.DAGITIMDA) teslimatiKontrolEt(girilenKod, teslimAlan);

        teslimQr = null;
        durum = durum.sonraki();
        if (durum == KargoDurumu.VARIS_SUBESINDE && teslimatTercihi == TeslimatTercihi.SUBEDEN) {
            durum = KargoDurumu.DAGITIMDA;
            subeyeVaris = SunumSaati.simdi();
        }
        konumSirasi++;
        String konum = rota.get(konumSirasi).getAd();
        hareketEkle(konum, teslimAlan);
    }

    private void ilerlemeyiKontrolEt() {
        if (kapandiMi() || iadedeMi()) {
            throw new IllegalStateException("Kapalı kargo ilerletilemez.");
        }
        if (durum == KargoDurumu.VARIS_SUBESINDE)
            throw new IllegalStateException("Kurye atayın ve paketi kurye panelinden zimmete alın.");
        if (durum == KargoDurumu.DAGITIMDA && teslimatTercihi == TeslimatTercihi.ADRESE && !zimmetli())
            throw new IllegalStateException("Adrese dağıtım ve teslim için önce kurye atayın.");
        if (subeSuresiDoldu()) throw new IllegalStateException("Şubeden alım süresi doldu. Kargo iade edilmeli.");
        if (teslimatBasarisiz) throw new IllegalStateException("Önce kargoyu yeniden dağıtıma çıkarın.");
    }

    private void teslimatiKontrolEt(String girilenKod, String teslimAlan) {
        if (!teslimKodu.equals(girilenKod)) {
            throw new IllegalArgumentException("Teslimat kodu hatalı. Kargo teslim edildi olarak işaretlenmedi.");
        }
        if (teslimAlan == null || teslimAlan.codePoints().filter(Character::isLetter).count() < 2) {
            throw new IllegalArgumentException("Teslim alan kişinin adını girin.");
        }
    }

    private void hareketEkle(String konum, String teslimAlan) {
        String aciklama = "Konuma ulaştı.";
        if (durum == KargoDurumu.TESLIM_EDILDI) {
            magazaTeslimiBekliyor = false;
            this.teslimAlan = teslimAlan.trim();
            aciklama = "Teslim alan: " + this.teslimAlan;
        } else if (subeyeVaris != null && durum == KargoDurumu.DAGITIMDA) {
            aciklama = "Şubeye ulaştı. Üç gün içinde teslim alınabilir.";
        }
        hareketler.add(new KargoHareketi(durum, konum, aciklama));
    }

    boolean randevuBekliyor() {
        return randevu != null && SunumSaati.simdi().isBefore(randevu);
    }

    boolean subeSuresiDoldu() {
        return durum == KargoDurumu.DAGITIMDA && subeyeVaris != null
            && !SunumSaati.simdi().isBefore(subeyeVaris.plusDays(3));
    }

    boolean iadedeMi() {
        return durum == KargoDurumu.IADE_YOLUNDA || durum == KargoDurumu.IADE_EDILDI;
    }

    void magazaOnayinaBirak(String konum) {
        teslimatBasarisiz = false;
        magazaTeslimiBekliyor = true;
        kurye = null;
        teslimatTercihi = TeslimatTercihi.SUBEDEN;
        hareketler.add(new KargoHareketi(durum,konum,"İkinci deneme başarısız. Mağaza teslim onayı bekleniyor."));
    }

    void subeyeBirak(String konum) {
        if (durum != KargoDurumu.DAGITIMDA || subeyeVaris != null) throw new IllegalStateException("Kargo dağıtımda olmalı.");
        if (!teslimatBasarisiz) teslimatDenemesi++;
        teslimatBasarisiz = false;
        kurye = null;
        teslimatTercihi = TeslimatTercihi.SUBEDEN;
        subeyeVaris = SunumSaati.simdi();
        hareketler.add(new KargoHareketi(durum,konum,"Teslimat doğrulanmadı. Kargo üç gün şubede bekleyecek."));
    }

    void iadeBaslat(String konum) {
        if (!subeSuresiDoldu()) throw new IllegalStateException("Şube süresi dolmadı.");
        durum = KargoDurumu.IADE_YOLUNDA;
        konumSirasi = 1;
        hareketler.add(new KargoHareketi(durum,konum,"Üç gün içinde alınmadı. Göndericiye iade başladı."));
    }

    void iadeTamamla(String konum) {
        if (durum != KargoDurumu.IADE_YOLUNDA) throw new IllegalStateException("Kargo iade yolunda değil.");
        durum = KargoDurumu.IADE_EDILDI;
        konumSirasi = 4;
        hareketler.add(new KargoHareketi(durum,konum,"Kargo göndericiye geri verildi."));
    }

    void notEkle(String metin) {
        hareketler.add(new KargoHareketi(durum,hareketler.getLast().getKonum(),metin));
    }

    void devir(Kurye yeni,String ad) {
        if (!zimmetli()) throw new IllegalStateException("Açık zimmet bulunmuyor.");
        zimmetKaydet("Devreden",ad);
        kurye=yeni;
        zimmetKaydet("Devralan",ad);
    }

    void yonlendir(Sube hedef,String yapan){
        yonlendirme=hedef;
        kurye=null;
        notEkle("Yeni varış şubesi · "+hedef);
        zimmetKaydet("Yönlendirme · "+hedef,yapan);
    }

    void adresDegistir(String adres){
        alici=new Alici(alici.getAd(),alici.getTelefon(),adres);
        kurye=null;
        yonlendirme=null;
        notEkle("Alıcı adresi değiştirdi.");
    }

    void duzelt(String adres){
        adresDegistir(adres);
        if(durum==KargoDurumu.DAGITIMDA){
            durum=KargoDurumu.VARIS_SUBESINDE;
            teslimatBasarisiz=false;
            subeyeVaris=null;
            teslimatTercihi=TeslimatTercihi.ADRESE;
        }
        zimmetKaydet("Adres düzeltildi","Yönetici");
    }

    void tazmin(){
        durum=KargoDurumu.TAZMIN;
        teslimatBasarisiz=false;
        notEkle("Tazminat ile kapatıldı.");
    }

    void reddedildi(){
        durum=KargoDurumu.IADE_YOLUNDA;
        teslimatBasarisiz=false;
        kurye=null;
        konumSirasi=1;
        notEkle("Alıcı reddetti, göndericiye dönüyor.");
    }
}
