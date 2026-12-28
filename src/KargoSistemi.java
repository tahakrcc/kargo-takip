import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public class KargoSistemi implements KargoIslemleri, java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final Map<String, Kargo> kargolar = new LinkedHashMap<>();
    private final Map<String, Siparis> siparisler = new LinkedHashMap<>();
    private final Map<String, GonderiTalebi> gonderiler = new LinkedHashMap<>();
    private final Map<String, IadeTalebi> iadeler = new LinkedHashMap<>();
    private final List<Bildirim> bildirimler = new ArrayList<>();
    private Yonetim yonetim;
    private Filo filo;
    private RafSistemi raflar;
    private Dagitim dagitim;
    private AlimServisi alim;
    private Olaylar olaylar;
    private Kasa kasa;
    private Mesai mesai;
    private transient CanliAkis akis;
    private transient Simulasyon sim;
    private Finans finans;
    private TeslimBelgesi belge;
    private transient BildirimMerkezi merkez;
    private transient MagazaIslemleri magaza;
    private transient SahaIslemleri saha;
    private transient TeslimatIslemleri teslimat;

    private List<Urun> urunler = List.of(
        new Urun(1, "Kulaklık", "Günlük kullanım için", 799, 0.4),
        new Urun(2, "Sırt Çantası", "Şehir yaşamına uygun", 649, 0.8),
        new Urun(3, "Termos", "Sıcak ve soğuk içecekler", 399, 0.6)
    );
    private final List<Konum> rota = List.of(
        new Konum("TK Mağaza", 38.356, 38.256),
        new Konum("Kargo kabul", 38.361, 38.279),
        new Konum("Malatya aktarma", 38.355, 38.309),
        new Konum("Dağıtım merkezi", 38.346, 38.338),
        new Konum("Teslimat noktası", 38.338, 38.366)
    );
    private final List<Konum> iadeRotasi = List.of(
        new Konum("Müşteri iade noktası", 38.338, 38.366),
        new Konum("İade kabul", 38.346, 38.338),
        new Konum("Malatya aktarma", 38.355, 38.309),
        new Konum("Mağaza dağıtım", 38.361, 38.279),
        new Konum("TK Mağaza iade birimi", 38.356, 38.256)
    );
    private int sonrakiKargo = 1001;
    private int sonrakiSiparis = 101;
    private int sonrakiGonderi = 201;
    private int sonrakiIade = 301;

    public KargoSistemi() {
        Gorevli gorevli = new Gorevli("TK Görevli", "0000000000");
        Kargo ilk = kargoOlustur(gorevli, new Gonderici("TK Mağaza", "0000000000"),
            new Alici("Taha Göktuğ Karaca", "05000000001", "Malatya Merkez"), "Kulaklık", "1234", 0.4);
        kargoIlerlet(gorevli, ilk.getTakipNumarasi());
        kargoIlerlet(gorevli, ilk.getTakipNumarasi());
        kargoKaydiBildir(ilk);
        Kargo ikinci = kargoOlustur(gorevli, new Gonderici("TK Mağaza", "0000000000"),
            new Alici("Mehmet Kaya", "05000000002", "Malatya Merkez"), "Termos", "5678", 0.6);
        kargoIlerlet(gorevli, ikinci.getTakipNumarasi());
        kargoKaydiBildir(ikinci);
    }

    private Object readResolve() {
        if (yonetim == null) {
            yonetim = new Yonetim();
            for (Siparis s : siparisler.values()) {
                if (s.getDurum() == SiparisDurumu.REDDEDILDI || iadeler.values().stream().anyMatch(i ->
                        i.getSiparis() == s && i.getDurum() == IadeDurumu.TAMAMLANDI)) continue;
                for (SepetKalemi k : s.getKalemler()) {
                    Urun urun = k.getUrun();
                    urun.stokDegistir(-Math.min(urun.getStok(),k.getAdet()));
                }
            }
        }
        var ekip = yonetim().kayitliEkip();
        for (Kargo k : kargolar.values()) k.eskiKaydiUyarla(ekip, iadeKargosuMu(k));
        return this;
    }

    List<Bildirim> tumBildirimler() { return List.copyOf(bildirimler); }
    List<Urun> tumUrunler() { return List.copyOf(urunler); }

    public List<Urun> getUrunler() {
        return urunler.stream().filter(Urun::aktifMi).toList();
    }

    @Override
    public List<Konum> getRota() {
        return rota;
    }

    @Override
    public List<Konum> getRota(Kargo kargo) {
        if (kargo.iadedeMi()) return KargoRotasi.gondericiyeDonus(kargo, iadeRotasi);
        IadeTalebi iade = iadeBulKargodan(kargo);
        if (iade == null) return KargoRotasi.dagitim(kargo, rota);
        return KargoRotasi.magazaIadesi(kargo, iadeRotasi, iadeAdresi(iade.getSiparis()));
    }

    String iadeAdresi(Siparis siparis) {
        return kargoBul(siparis.getTakipNumarasi()).getAlici().getAdres();
    }

    public void teslimatTercihiDegistir(Hesap hesap, String takipNumarasi,
                                       String takipKodu, TeslimatTercihi tercih) {
        musteriKontrol(hesap);
        Kargo kargo = kargoBul(hesap, takipNumarasi, takipKodu);
        if (!kargo.getAlici().getTelefon().equals(hesap.getTelefon())) {
            throw new IllegalArgumentException("Teslimat tercihini yalnızca alıcı değiştirebilir.");
        }
        if (iadeKargosuMu(kargo)) throw new IllegalStateException("İade kargosunun teslimat tercihi değiştirilemez.");
        olaylar().kontrol(kargo);
        TeslimatTercihi onceki = kargo.getTeslimatTercihi();
        kargo.teslimatTercihiDegistir(tercih, getRota(kargo).get(kargo.getKonumSirasi()).getAd());
        if(tercih==TeslimatTercihi.ADRESE) dagitim().dolapIptal(kargo);
        if (onceki != tercih) {
            String bilgi = tercih == TeslimatTercihi.SUBEDEN
                ? kargo.varisSubesi().konum().getAd() + " " + kargo.getSubeBeklemeBilgisi() : tercih.getBaslik();
            kargoBildir(kargo,"Teslimat tercihi: " + bilgi.strip());
        }
    }

    public Siparis sepettenSiparisOlustur(Hesap hesap, String adres) {
        if (hesap == null) throw new IllegalArgumentException("Önce giriş yapın.");
        return sepettenSiparisOlustur(hesap, adres, hesap.getSepetKutusu().paket(hesap.sepetTuru()), "");
    }

    public Siparis sepettenSiparisOlustur(Hesap hesap, String adres, Paket paket, String kupon) {
        Siparis kayit = magaza().sepettenSiparisOlustur(hesap, adres, paket, kupon, sonrakiSiparis);
        sonrakiSiparis++;
        return kayit;
    }

    List<Siparis> getSiparisler() {
        return magaza().getSiparisler();
    }

    public List<Siparis> getSiparisler(Hesap hesap) {
        return magaza().getSiparisler(hesap);
    }

    private BildirimMerkezi bildirimMerkezi() {
        if (merkez == null) merkez = new BildirimMerkezi(this, kargolar, bildirimler);
        return merkez;
    }

    public List<Bildirim> bildirimleriGetir(Hesap hesap) {
        return bildirimMerkezi().bildirimleriGetir(hesap);
    }

    public int okunmamisBildirimSayisi(Hesap hesap) {
        return bildirimMerkezi().okunmamisBildirimSayisi(hesap);
    }

    public void bildirimiOku(Hesap hesap, int sira) {
        bildirimMerkezi().bildirimiOku(hesap, sira);
    }

    public void tumBildirimleriOku(Hesap hesap) {
        bildirimMerkezi().tumBildirimleriOku(hesap);
    }

    void dolapBildir(Kargo k){
        bildirimler.add(new Bildirim(k.getAlici().getTelefon(),k.getTakipNumarasi()+" · "+k.varisSubesi()+
            " şube dolabı · Göz "+k.dolapGoz()+" · Teslimat kodu: "+k.getTeslimKodu()));
    }

    void kargoBildir(Kargo kargo, String mesaj) {
        bildirimMerkezi().kargoBildir(kargo, mesaj);
    }

    boolean bildirimleriKontrolEt(java.time.LocalDateTime simdi) {
        return bildirimMerkezi().bildirimleriKontrolEt(simdi);
    }

    void yaklasmalariKontrolEt(Kurye kurye) {
        bildirimMerkezi().yaklasmalariKontrolEt(kurye);
    }

    List<TelefonBildirimi> telefonBildirimleri(HesapServisi hesaplar) {
        return bildirimMerkezi().telefonBildirimleri(hesaplar);
    }

    int bildirimSayisi() { return bildirimler.size(); }

    Bildirim yeniYaklasma(Hesap hesap, int baslangic) {
        return bildirimMerkezi().yeniYaklasma(hesap, baslangic);
    }

    boolean yaklasmaGuncel(Hesap hesap, Bildirim b) {
        return bildirimMerkezi().yaklasmaGuncel(hesap, b);
    }

    boolean gecikmeleriKontrolEt(java.time.LocalDateTime simdi) {
        return bildirimMerkezi().gecikmeleriKontrolEt(simdi);
    }

    public String bildirimTakipNo(Hesap h, Bildirim b) {
        return bildirimMerkezi().bildirimTakipNo(h, b);
    }

    public Kargo siparisKabulEt(Gorevli gorevli, String siparisNumarasi) {
        return magaza().siparisKabulEt(gorevli, siparisNumarasi);
    }

    public void siparisReddet(Gorevli gorevli, String siparisNumarasi) {
        magaza().siparisReddet(gorevli, siparisNumarasi);
    }

    public IadeTalebi iadeTalebiOlustur(Hesap hesap, String siparisNumarasi, String neden) {
        return iadeTalebiOlustur(hesap,siparisNumarasi,"hepsi",neden);
    }

    IadeTalebi iadeTalebiOlustur(Hesap hesap, String siparisNumarasi, String secim, String neden) {
        IadeTalebi kayit = magaza().iadeTalebiOlustur(hesap, siparisNumarasi, secim, neden, sonrakiIade);
        sonrakiIade++;
        return kayit;
    }

    List<IadeTalebi> getIadeler() {
        return magaza().getIadeler();
    }

    public List<IadeTalebi> getIadeler(Hesap hesap) {
        return magaza().getIadeler(hesap);
    }

    public Kargo iadeKabulEt(Gorevli gorevli, String numara) {
        return magaza().iadeKabulEt(gorevli, numara);
    }

    void evdenIadeOnayla(Hesap personel, String no) {
        magaza().evdenIadeOnayla(personel,no);
    }

    List<IadeTalebi> iadeAlimlari(Hesap h) {
        if (h.getRol() != HesapRolu.KURYE || h.getKurye()==null) return List.of();
        return iadeler.values().stream().filter(i -> i.gorevi(h.getKurye())).toList();
    }

    Kargo evdenIadeAl(Hesap kurye, String no, String qr) {
        return magaza().evdenIadeAl(kurye,no,qr);
    }

    public void iadeReddet(Gorevli gorevli, String numara) {
        magaza().iadeReddet(gorevli, numara);
    }

    public String fisMetni(Hesap hesap, String takipNumarasi, String takipKodu) {
        Kargo kargo = kargoBul(hesap, takipNumarasi, takipKodu);
        String odeme = magaza().odemeBilgisi(kargo);
        boolean gizle = hesap.getRol() == HesapRolu.MUSTERI && !kargo.getAlici().getTelefon().equals(hesap.getTelefon());
        return new KargoFisi().olustur(kargo, odeme, gizle);
    }

    public List<Urun> urunAra(String arama) {
        String metin = arama == null ? "" : arama.trim().toLowerCase();
        return getUrunler().stream().filter(urun -> urun.getAd().toLowerCase().contains(metin)).toList();
    }

    public GonderiTalebi gonderiTalebiOlustur(Hesap gonderici, Hesap alici, Urun urun,
                                               int adet, String adres, OdemeTipi odemeTipi) {
        if (urun == null) throw new IllegalArgumentException("Ürün seçin.");
        Paket paket = urun.getKutu().cogalt(adet).paket(new StandartKargo());
        return gonderiTalebiOlustur(gonderici, alici, urun, adet, adres, odemeTipi, paket);
    }

    public GonderiTalebi gonderiTalebiOlustur(Hesap gonderici, Hesap alici, Urun urun, int adet,
                                              String adres, OdemeTipi odemeTipi, Paket paket) {
        GonderiTalebi kayit = magaza().gonderiTalebiOlustur(gonderici, alici, urun, adet, adres, odemeTipi, paket, sonrakiGonderi);
        sonrakiGonderi++;
        return kayit;
    }

    List<GonderiTalebi> getGonderiler() {
        return magaza().getGonderiler();
    }

    public List<GonderiTalebi> getGonderiler(Hesap hesap) {
        return magaza().getGonderiler(hesap);
    }

    public void aliciOnayla(Hesap alici, String numara) {
        magaza().aliciOnayla(alici, numara);
    }

    public void aliciOnayla(Hesap alici, String numara, String adres) {
        magaza().aliciOnayla(alici, numara, adres);
    }

    public void aliciReddet(Hesap alici, String numara) {
        magaza().aliciReddet(alici, numara);
    }

    public Kargo gonderiKabulEt(Gorevli gorevli, String numara) {
        return magaza().gonderiKabulEt(gorevli, numara);
    }

    public void gonderiReddet(Gorevli gorevli, String numara) {
        magaza().gonderiReddet(gorevli, numara);
    }

    @Override
    public Kargo kargoOlustur(Gorevli gorevli, Gonderici gonderici, Alici alici, String icerik) {
        return kargoOlustur(gorevli, gonderici, alici, icerik, 0.5);
    }

    @Override
    public Kargo kargoOlustur(Gorevli gorevli, Gonderici gonderici, Alici alici, String icerik, double agirlikKg) {
        String kod = String.valueOf(ThreadLocalRandom.current().nextInt(1000, 10000));
        return kargoOlustur(gorevli, gonderici, alici, icerik, kod, agirlikKg);
    }

    private Kargo kargoOlustur(Gorevli gorevli, Gonderici gonderici, Alici alici,
                              String icerik, String teslimKodu, double agirlikKg) {
        if (gorevli == null || gonderici == null || alici == null || bos(icerik)) {
            throw new IllegalArgumentException("Kargo bilgileri eksik.");
        }
        String takipKodu = String.valueOf(ThreadLocalRandom.current().nextInt(100000, 1000000));
        Kargo kargo = new Kargo("TK-" + sonrakiKargo, gonderici, alici, icerik.trim(),
            teslimKodu, takipKodu, agirlikKg);
        kargo.fiyatlandir(Paket.standart(), tarife().hesapla(agirlikKg, Paket.standart()), null);
        yonetim().kaydet(gorevli.getAd(), kargo.getTakipNumarasi() + " oluşturuldu");
        sonrakiKargo++;
        kargolar.put(kargo.getTakipNumarasi(), kargo);
        return kargo;
    }

    Kargo kargoBul(String takipNumarasi) {
        Kargo kargo = kargolar.get(takipNumarasi == null ? "" : takipNumarasi.trim().toUpperCase());
        if (kargo == null) {
            throw new IllegalArgumentException("Takip numarası bulunamadı.");
        }
        return kargo;
    }

    Kargo girissizTakip(String baglanti, String kod) {
        String numara;
        try {
            numara = new TakipBaglantisi().numara(baglanti);
        } catch (IllegalArgumentException hata) {
            throw new IllegalArgumentException("Takip bağlantısı veya doğrulama kodu hatalı.");
        }
        Kargo kargo = kargolar.get(numara);
        if (kargo == null || kod == null || !kargo.getTakipKodu().equals(kod.trim())) {
            throw new IllegalArgumentException("Takip bağlantısı veya doğrulama kodu hatalı.");
        }
        return kargo;
    }

    public String takipBilgisi(Hesap hesap, String takipNumarasi) {
        Kargo kargo = kargoBul(hesap, takipNumarasi);
        return "Bağlantı: " + new TakipBaglantisi().olustur(kargo.getTakipNumarasi())
            + "  ·  Doğrulama kodu: " + kargo.getTakipKodu();
    }

    void kargoKaydiBildir(Kargo kargo) {
        bildirimMerkezi().kargoKaydiBildir(kargo);
    }

    Kargo kargoBul(Hesap hesap, String takipNumarasi) {
        if (hesap == null) throw new IllegalArgumentException("Önce giriş yapın.");
        if (hesap.getRol() == HesapRolu.KURYE) throw new IllegalArgumentException("Kurye panelini kullanın.");
        Kargo kargo = kargoBul(takipNumarasi);
        if (hesap.getRol() != HesapRolu.MUSTERI
                || kargo.getAlici().getTelefon().equals(hesap.getTelefon())
                || kargo.getGonderici().getTelefon().equals(hesap.getTelefon())) return kargo;
        throw new IllegalArgumentException("Bu kargo hesabınıza ait değil.");
    }

    @Override
    public Kargo kargoBul(Hesap hesap, String takipNumarasi, String takipKodu) {
        Kargo kargo = kargoBul(hesap, takipNumarasi);
        if (hesap.getRol() == HesapRolu.MUSTERI && !kargo.getTakipKodu().equals(takipKodu)) {
            throw new IllegalArgumentException("Takip doğrulama kodu hatalı.");
        }
        return kargo;
    }

    @Override
    public void kargoIlerlet(Gorevli gorevli, String takipNumarasi) {
        kargoIlerlet(gorevli, takipNumarasi, null);
    }

    @Override
    public void kargoIlerlet(Gorevli gorevli, String takipNumarasi, String teslimKodu) {
        kargoIlerlet(gorevli, takipNumarasi, teslimKodu, null);
    }

    @Override
    public void kargoIlerlet(Gorevli gorevli, String takipNumarasi, String teslimKodu, String teslimAlan) {
        teslimat().kargoIlerlet(gorevli, takipNumarasi, teslimKodu, teslimAlan);
    }

    public void teslimEdilemedi(Gorevli gorevli, String takipNumarasi, String neden) {
        teslimat().teslimEdilemedi(gorevli, takipNumarasi, neden);
    }

    public void yenidenDagitimaCikar(Gorevli gorevli, String takipNumarasi) {
        teslimat().yenidenDagitimaCikar(gorevli, takipNumarasi);
    }

    void simulasyonaBildir(Kargo kargo) {
        if (sim != null && kargo.getKurye() != null) sim.teslimEdildi(kargo);
    }

    List<Kargo> kargolariGetir() {
        return Collections.unmodifiableList(new ArrayList<>(kargolar.values()));
    }

    @Override
    public List<Kargo> kargolariGetir(Hesap hesap) {
        if (hesap == null) throw new IllegalArgumentException("Önce giriş yapın.");
        if (hesap.getRol() == HesapRolu.KURYE) return gorevler(hesap);
        if (hesap.getRol() != HesapRolu.MUSTERI) return kargolariGetir();
        return kargolar.values().stream()
            .filter(kargo -> kargo.getAlici().getTelefon().equals(hesap.getTelefon())
                || kargo.getGonderici().getTelefon().equals(hesap.getTelefon()))
            .toList();
    }

    private boolean bos(String metin) {
        return metin == null || metin.isBlank();
    }

    IadeTalebi iadeBulKargodan(Kargo kargo) {
        for (IadeTalebi talep : iadeler.values()) {
            if (kargo.getTakipNumarasi().equals(talep.getTakipNumarasi())) return talep;
        }
        return null;
    }

    public boolean iadeKargosuMu(Kargo kargo) { return iadeBulKargodan(kargo) != null; }

    void musteriKontrol(Hesap hesap) {
        if (hesap == null || hesap.getRol() != HesapRolu.MUSTERI) {
            throw new IllegalArgumentException("Bu işlem için müşteri girişi gerekli.");
        }
    }

    boolean urunKayitli(Urun urun) {
        return urunler.contains(urun);
    }

    private MagazaIslemleri magaza() {
        if (magaza == null) magaza = new MagazaIslemleri(this, siparisler, iadeler, gonderiler, bildirimler);
        return magaza;
    }

    private TeslimatIslemleri teslimat() {
        if (teslimat == null) teslimat = new TeslimatIslemleri(this, magaza());
        return teslimat;
    }

    private SahaIslemleri saha() {
        if (saha == null) saha = new SahaIslemleri(this);
        return saha;
    }

    @Override
    public Fiyatlandirma fiyatlandirma() { return yonetim(); }

    @Override
    public Kargo kayitAc(Gorevli gorevli, Gonderici gonderici, Alici alici, String icerik, double kg, Paket paket) {
        Kargo kargo = kargoOlustur(gorevli, gonderici, alici, icerik, kg, paket);
        kargoKaydiBildir(kargo);
        return kargo;
    }

    public Tarife tarife() { return yonetim().tarife(); }

    public int sepetKargo(Hesap h) {
        return h.sepetBosMu() ? 0 : tarife().hesapla(h.getSepetAgirligi(), h.getSepetKutusu().paket(h.sepetTuru()));
    }

    public int sepetToplam(Hesap h) { return h.getSepetUrunTutari() + sepetKargo(h); }

    public Kargo kargoOlustur(Gorevli g, Gonderici kimden, Alici kime, String icerik, double kg, Paket paket) {
        paket.zamanKontrol();
        int tutar = tarife().hesapla(kg, paket);
        Kargo kargo = kargoOlustur(g, kimden, kime, icerik, kg);
        kargo.fiyatlandir(paket, tutar, null);
        return kargo;
    }

    public List<Urun> katalog(Hesap h) {
        Yonetim.yetki(h);
        return List.copyOf(urunler);
    }

    public void urunEkle(Hesap h, String ad, String aciklama, double kg, int fiyat, int stok) {
        urunEkle(h, ad, aciklama, kg, fiyat, stok, Kutu.varsayilan(0));
    }

    public void urunEkle(Hesap h, String ad, String aciklama, double kg, int fiyat, int stok, Kutu kutu) {
        Yonetim.yetki(h);
        tarife().hesapla(kg, Paket.standart());
        if (ad == null || ad.strip().length() < 2 || urunler.stream().anyMatch(u -> u.getAd().equalsIgnoreCase(ad.strip())))
            throw new IllegalArgumentException("Farklı bir ürün adı girin.");
        Urun urun = new Urun(urunler.size()+1, ad.strip(), aciklama.strip(), fiyat, kg);
        urun.kutuAyarla(kutu);
        urun.duzenle(fiyat, stok, true);
        urunler = new ArrayList<>(urunler);
        urunler.add(urun);
        yonetim().kaydet(h.getAd(), ad + " eklendi");
    }

    public void urunDuzenle(Hesap h, Urun urun, int fiyat, int stok, boolean aktif) {
        urunDuzenle(h, urun, urun.getAd(), urun.getAciklama(), fiyat, stok, aktif);
    }

    public void urunDuzenle(Hesap h, Urun urun, String ad, String aciklama, int fiyat, int stok, boolean aktif) {
        urunDuzenle(h, urun, ad, aciklama, fiyat, stok, aktif, urun.getKutu());
    }

    public void urunDuzenle(Hesap h, Urun urun, String ad, String aciklama, int fiyat, int stok, boolean aktif, Kutu kutu) {
        Yonetim.yetki(h);
        if (!urunler.contains(urun)) throw new IllegalArgumentException("Ürün bulunamadı.");
        if (ad == null || ad.strip().length() < 2 || aciklama == null
                || urunler.stream().anyMatch(u -> u != urun && u.getAd().equalsIgnoreCase(ad.strip())))
            throw new IllegalArgumentException("Farklı bir ürün adı girin.");
        if (kutu == null || kutu.siniriAsiyor()) throw new IllegalArgumentException("Ürün kutusu en fazla 30 desi olabilir.");
        urun.duzenle(fiyat, stok, aktif);
        urun.kutuAyarla(kutu);
        urun.bilgileriGuncelle(ad, aciklama);
        yonetim().kaydet(h.getAd(), "Ürün güncellendi · " + urun);
    }

    public void tekrarSepeteEkle(Hesap h, String no) {
        magaza().tekrarSepeteEkle(h, no);
    }

    public boolean iptalOlur(String takipNo) {
        return magaza().iptalOlur(takipNo);
    }

    public void iptalEt(Hesap h, String no) {
        magaza().iptalEt(h, no);
    }

    public Depo depo(Hesap personel, Sube sube) {
        return saha().depo(personel, sube);
    }

    public void depoIslemi(Hesap personel, Sube sube, String barkod, DepoIslemi islem) {
        saha().depoIslemi(personel, sube, barkod, islem);
    }

    public List<Kargo> gorevler(Hesap hesap) {
        return saha().gorevler(hesap);
    }

    Kargo gorevBul(Hesap hesap, String barkod) {
        return saha().gorevBul(hesap, barkod);
    }

    public void zimmetAl(Hesap h, String barkod) {
        saha().zimmetAl(h, barkod);
    }

    String teslimQr(Hesap hesap, Kargo kargo) {
        return iadeKargosuMu(kargo) ? null : kargo.teslimQr(hesap);
    }

    public void kuryeTeslimEt(Hesap h, String no, String kod, String alan) {
        saha().kuryeTeslimEt(h, no, kod, alan);
    }

    public void kuryeTeslimEdemedi(Hesap h, String no, String neden) {
        saha().kuryeTeslimEdemedi(h, no, neden);
    }

    public void kuryeYenidenDene(Hesap h, String no) {
        saha().kuryeYenidenDene(h, no);
    }

    public void kuryeAta(Hesap h, String no, Kurye kurye) {
        saha().kuryeAta(h, no, kurye);
    }

    public void randevuAl(Hesap h, String no, java.time.LocalDateTime saat) {
        musteriKontrol(h);
        Kargo k = kargoBul(h, no);
        if (!k.getAlici().getTelefon().equals(h.getTelefon())) throw new IllegalArgumentException("Yalnızca alıcı randevu alabilir.");
        k.randevuAl(saat);
        kargoBildir(k, "Randevu · " + k.getTahminiTeslimat());
    }

    public void puanla(Hesap h, String no, int puan, String yorum) {
        musteriKontrol(h);
        Kargo k = kargoBul(h, no);
        if (!k.getAlici().getTelefon().equals(h.getTelefon())) throw new IllegalArgumentException("Yalnızca alıcı puan verebilir.");
        k.degerlendir(puan, yorum);
    }

    public String mesafe(Kargo k) { return mesafe(k, getRota(k)); }

    public static String mesafe(Kargo k, List<Konum> yol) {
        return KargoRotasi.mesafe(k, yol);
    }

    void telefonTasi(String eski, String yeni) {
        if (kargolar.values().stream().anyMatch(k -> yeni.equals(k.getGonderici().getTelefon()) || yeni.equals(k.getAlici().getTelefon()))
                || bildirimler.stream().anyMatch(b -> b.getTelefon().equals(yeni)))
            throw new IllegalArgumentException("Yeni telefon başka kargo kayıtlarına bağlı.");
        for (Kargo k : kargolar.values()) {
            k.getAlici().telefonTasi(eski, yeni);
            k.getGonderici().telefonTasi(eski, yeni);
        }
        for (Siparis s : siparisler.values()) s.getAlici().telefonTasi(eski, yeni);
        for (Bildirim b : bildirimler) b.telefonTasi(eski, yeni);
    }

    public void yanitla(Hesap h, DestekTalebi talep, String yanit) {
        bildirimler.add(yonetim().yanitla(h, talep, yanit));
    }

    boolean elleKayit(Kargo k) {
        String no = k.getTakipNumarasi();
        return alim().kaynak(k)==null && !iadeKargosuMu(k) && siparisler.values().stream().noneMatch(s -> no.equals(s.getTakipNumarasi()))
            && gonderiler.values().stream().noneMatch(g -> no.equals(g.getTakipNumarasi()));
    }

    public void kayitIptal(Hesap h, String no) {
        Yonetim.personel(h);
        Kargo k = kargoBul(no);
        if (!elleKayit(k)) throw new IllegalStateException("Bu kargo başka bir işleme bağlı.");
        olaylar().kontrol(k);
        k.iptalEt(h.getAd());
        kargoBildir(k, "Kayıt görevli tarafından iptal edildi.");
        yonetim().kaydet(h.getAd(),no + " iptal edildi");
    }

    public Kurye kuryeOner(Hesap personel) {
        return saha().kuryeOner(personel);
    }

    boolean iadeUygun(Siparis s) {
        return magaza().iadeUygun(s);
    }

    public List<String> gunIlerlet(Hesap yonetici, int gun) {
        return saha().gunIlerlet(yonetici, gun);
    }

    String geriGonder(Kargo k, Gorevli gorevli) {
        return teslimat().geriGonder(k, gorevli);
    }

    public Yonetim yonetim() {
        if (yonetim == null) yonetim = new Yonetim();
        return yonetim;
    }

    Filo filo() {
        if (filo == null) filo = new Filo(this);
        return filo;
    }

    RafSistemi raflar() {
        if (raflar == null) raflar = new RafSistemi(this);
        return raflar;
    }

    Dagitim dagitim() {
        if (dagitim == null) dagitim = new Dagitim(this);
        return dagitim;
    }

    AlimServisi alim() {
        if (alim == null) alim = new AlimServisi(this);
        return alim;
    }

    Olaylar olaylar() {
        if (olaylar == null) olaylar = new Olaylar(this);
        return olaylar;
    }

    Hesap sahip(Kargo k) {
        for (var s : siparisler.values())
            if (k.getTakipNumarasi().equals(s.getTakipNumarasi())) return s.getHesap();
        for (var t : gonderiler.values())
            if (k.getTakipNumarasi().equals(t.getTakipNumarasi())) return t.getGonderici();
        return null;
    }

    void kapatilanKayip(Kargo k) {
        for (var s : siparisler.values())
            if (k.getTakipNumarasi().equals(s.getTakipNumarasi())) s.iptalEt();
        for (var t : gonderiler.values())
            if (k.getTakipNumarasi().equals(t.getTakipNumarasi())) t.iptalEt();
        filo().indir(k);
        k.tazmin();
    }

    void reddedildi(Kargo k, Hesap h) {
        for (var s : siparisler.values())
            if (k.getTakipNumarasi().equals(s.getTakipNumarasi())) s.iadeBaslat();
        for (var t : gonderiler.values())
            if (k.getTakipNumarasi().equals(t.getTakipNumarasi())) t.iadeBaslat();
        k.zimmetKaydet("Teslim reddi", h.getAd());
        k.reddedildi();
    }

    Kasa kasa() {
        if (kasa == null) kasa = new Kasa(this);
        return kasa;
    }

    Mesai mesai() {
        if (mesai == null) mesai = new Mesai();
        return mesai;
    }

    CanliAkis akis() {
        if (akis == null) akis = new CanliAkis(this);
        return akis;
    }

    Simulasyon sim() {
        if (sim == null) sim = new Simulasyon(this);
        return sim;
    }

    Finans finans() {
        if (finans == null) finans = new Finans(this);
        return finans;
    }

    TeslimBelgesi belge() {
        if (belge == null) belge = new TeslimBelgesi(this);
        return belge;
    }

    void temizle(Kargo k) {
        kasa().sifirla(k);
        belge().temizle(k);
    }
}
