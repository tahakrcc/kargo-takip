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

    public Yonetim yonetim() {
        if (yonetim == null) yonetim = new Yonetim();
        return yonetim;
    }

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

    public List<Urun> getUrunler() {
        return urunler.stream().filter(Urun::aktifMi).toList();
    }

    @Override
    public List<Konum> getRota() {
        return rota;
    }

    public List<Konum> getRota(Kargo kargo) {
        if (kargo.iadedeMi()) {
            Konum cikis = kargo.cikisSubesi().konum();
            Konum varis = kargo.varisSubesi().konum();
            return List.of(varis,new Konum("İade kabul",varis.getEnlem(),varis.getBoylam()),kargo.cikisSubesi().aktarma(kargo.varisSubesi(),iadeRotasi.get(2)),
                cikis,new Konum("Gönderici",cikis.getEnlem(),cikis.getBoylam()));
        }
        IadeTalebi iade = iadeBulKargodan(kargo);
        if (iade != null) {
            Konum ev = kargo.cikisSubesi().teslimNoktasi(kargoBul(iade.getSiparis().getTakipNumarasi()).getAlici().getAdres());
            Konum son = kargo.magazaTeslimiBekliyor() ? Sube.MERKEZ.konum() : iadeRotasi.getLast();
            return List.of(new Konum("İade noktası",ev.getEnlem(),ev.getBoylam()),kargo.cikisSubesi().konum(),
                kargo.cikisSubesi().aktarma(kargo.varisSubesi(),iadeRotasi.get(2)),Sube.MERKEZ.konum(),son);
        }
        Sube sube = kargo.varisSubesi();
        Konum varis = sube.konum();
        Konum son = kargo.getTeslimatTercihi() == TeslimatTercihi.SUBEDEN
            ? new Konum("Şubeden teslim",varis.getEnlem(),varis.getBoylam())
            : sube.teslimNoktasi(kargo.getAlici().getAdres());
        Konum ilk=kargo.cikisSubesi()==Sube.MERKEZ?rota.getFirst():kargo.cikisSubesi().konum();
        return List.of(ilk,kargo.cikisSubesi().konum(),kargo.cikisSubesi().aktarma(sube,rota.get(2)),varis,son);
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
        if (hesap == null || hesap.sepetBosMu()) {
            throw new IllegalArgumentException("Sepetiniz boş.");
        }
        Siparis siparis = siparisKaydet(hesap, hesap.getSepetKalemleri(), adres, paket, kupon);
        hesap.sepetiTemizle();
        return siparis;
    }

    private Siparis siparisKaydet(Hesap hesap, List<SepetKalemi> kalemler, String adres, Paket paket, String kupon) {
        musteriKontrol(hesap);
        adresKontrol(adres);
        double agirlik = kalemler.stream().mapToDouble(SepetKalemi::getAgirlikKg).sum();
        paket.zamanKontrol();
        for (SepetKalemi kalem : kalemler) {
            if (!urunler.contains(kalem.getUrun())) throw new IllegalArgumentException("Ürün katalogda yok.");
            kalem.getUrun().stokKontrol(kalem.getAdet());
        }
        int kargoUcreti = tarife().hesapla(agirlik, paket);
        Siparis siparis = new Siparis("S-" + sonrakiSiparis, hesap, kalemler,
            new Alici(hesap.getAd(), hesap.getTelefon(), adres.trim()), kargoUcreti);
        siparis.fiyatlandir(paket, yonetim().indirim(hesap, kupon, siparis.getUrunTutari()));
        hesap.odemeYap(siparis.getGenelToplam(), siparis.getNumara() + " mağaza siparişi");
        for (SepetKalemi kalem : kalemler) kalem.getUrun().stokDegistir(-kalem.getAdet());
        sonrakiSiparis++;
        siparisler.put(siparis.getNumara(), siparis);
        bildirimler.add(new Bildirim(hesap.getTelefon(), siparis.getNumara() + " siparişiniz alındı. Tutar: "
            + siparis.getGenelToplam() + " TL. Görevli onayı bekleniyor."));
        return siparis;
    }

    List<Siparis> getSiparisler() {
        return List.copyOf(siparisler.values());
    }

    public List<Siparis> getSiparisler(Hesap hesap) {
        if (hesap == null) throw new IllegalArgumentException("Önce giriş yapın.");
        if (hesap.getRol() != HesapRolu.MUSTERI) { Yonetim.personel(hesap); return getSiparisler(); }
        return siparisler.values().stream()
            .filter(siparis -> siparis.getHesap() == hesap)
            .toList();
    }

    public List<Bildirim> bildirimleriGetir(Hesap hesap) {
        if (hesap == null) throw new IllegalArgumentException("Önce giriş yapın.");
        gecikmeleriKontrolEt(SunumSaati.simdi());
        kargolar.values().stream().filter(k -> k.zimmetli() && k.getAlici().getTelefon().equals(hesap.getTelefon()))
            .map(Kargo::getKurye).distinct().forEach(this::yaklasmalariKontrolEt);
        List<Bildirim> sonuc = new ArrayList<>();
        for (Bildirim bildirim : bildirimler) {
            if (bildirim.getTelefon().equals(hesap.getTelefon())) {
                sonuc.add(bildirim);
            }
        }
        return List.copyOf(sonuc);
    }

    public int okunmamisBildirimSayisi(Hesap hesap) {
        if (hesap == null) throw new IllegalArgumentException("Önce giriş yapın.");
        return (int) bildirimleriGetir(hesap).stream().filter(b -> !b.okunduMu()).count();
    }

    public void bildirimiOku(Hesap hesap, int sira) {
        if (hesap == null) throw new IllegalArgumentException("Önce giriş yapın.");
        List<Bildirim> liste = bildirimleriGetir(hesap);
        if (sira < 1 || sira > liste.size()) throw new IllegalArgumentException("Bildirim numarası geçersiz.");
        liste.get(sira - 1).okunduIsaretle();
    }

    public void tumBildirimleriOku(Hesap hesap) {
        if (hesap == null) throw new IllegalArgumentException("Önce giriş yapın.");
        for (Bildirim bildirim : bildirimleriGetir(hesap)) bildirim.okunduIsaretle();
    }

    public Kargo siparisKabulEt(Gorevli gorevli, String siparisNumarasi) {
        Siparis siparis = siparisBul(siparisNumarasi);
        if (siparis.getDurum() != SiparisDurumu.BEKLIYOR) {
            throw new IllegalStateException("Bu sipariş zaten işlem görmüş.");
        }
        raflar().yerKontrol(Sube.MERKEZ);
        Kargo kargo = kargoOlustur(gorevli, new Gonderici("TK Mağaza", "0000000000"),
            siparis.getAlici(), siparis.getOzet(), siparis.getAgirlikKg());
        kargo.fiyatlandir(siparis.getPaket(), siparis.getKargoUcreti(), siparis.getTarih());
        yonetim().kaydet(gorevli.getAd(), siparisNumarasi + " onaylandı");
        siparis.kabulEt(kargo.getTakipNumarasi());
        kargo.ilerlet(getRota(kargo));
        kargo.zimmetKaydet("Depoya alındı",gorevli.getAd());
        bildirimler.add(new Bildirim(siparis.getAlici().getTelefon(),
            siparis.getNumara() + " kabul edildi. Takip bağlantısı: " + new TakipBaglantisi().olustur(kargo.getTakipNumarasi())
                + ". Takip doğrulama kodunuz: " + kargo.getTakipKodu()
                + ". Teslimat kodunuz: " + kargo.getTeslimKodu()));
        return kargo;
    }

    public void siparisReddet(Gorevli gorevli, String siparisNumarasi) {
        if (gorevli == null) {
            throw new IllegalArgumentException("Görevli gerekli.");
        }
        Siparis siparis = siparisBul(siparisNumarasi);
        if (siparis.getDurum() != SiparisDurumu.BEKLIYOR) throw new IllegalStateException("Bu sipariş zaten işlem görmüş.");
        siparis.getHesap().paraYukle(siparis.getGenelToplam(), siparis.getNumara() + " iadesi");
        siparis.reddet();
        stokIade(siparis);
        yonetim().kaydet(gorevli.getAd(), siparisNumarasi + " reddedildi");
        bildirimler.add(new Bildirim(siparis.getAlici().getTelefon(),
            siparis.getNumara() + " numaralı sipariş reddedildi. " + siparis.getGenelToplam() + " TL iade edildi."));
    }

    private Siparis siparisBul(String numara) {
        Siparis siparis = siparisler.get(numara);
        if (siparis == null) {
            throw new IllegalArgumentException("Sipariş bulunamadı.");
        }
        return siparis;
    }

    public IadeTalebi iadeTalebiOlustur(Hesap hesap, String siparisNumarasi, String neden) {
        musteriKontrol(hesap);
        Siparis siparis = siparisBul(siparisNumarasi);
        if (siparis.getHesap() != hesap) throw new IllegalArgumentException("Bu sipariş hesabınıza ait değil.");
        if (siparis.getTakipNumarasi() == null
                || kargoBul(siparis.getTakipNumarasi()).getDurum() != KargoDurumu.TESLIM_EDILDI) {
            throw new IllegalStateException("Yalnızca teslim edilmiş sipariş iade edilebilir.");
        }
        if (neden == null || neden.codePoints().filter(Character::isLetter).count() < 5) {
            throw new IllegalArgumentException("İade nedenini en az 5 harfle yazın.");
        }
        for (IadeTalebi onceki : iadeler.values()) {
            if (onceki.getSiparis() == siparis) throw new IllegalStateException("Bu sipariş için iade talebi zaten var.");
        }
        for (SepetKalemi kalem : siparis.getKalemler()) {
            if (hesap.getEnvanterAdet(kalem.getUrun()) < kalem.getAdet()) {
                throw new IllegalStateException("İade için ürünlerin tamamı envanterinizde olmalı.");
            }
        }
        for (SepetKalemi kalem : siparis.getKalemler()) {
            hesap.envanterdenCikar(kalem.getUrun(), kalem.getAdet());
        }
        IadeTalebi talep = new IadeTalebi("I-" + sonrakiIade++, siparis, neden.trim());
        iadeler.put(talep.getNumara(), talep);
        bildirimler.add(new Bildirim(hesap.getTelefon(), talep.getNumara() + " iade talebiniz alındı. Görevli onayı bekleniyor."));
        return talep;
    }

    List<IadeTalebi> getIadeler() { return List.copyOf(iadeler.values()); }

    public List<IadeTalebi> getIadeler(Hesap hesap) {
        musteriKontrol(hesap);
        return iadeler.values().stream().filter(talep -> talep.getSiparis().getHesap() == hesap).toList();
    }

    public Kargo iadeKabulEt(Gorevli gorevli, String numara) {
        IadeTalebi talep = iadeBul(numara);
        if (talep.getDurum() != IadeDurumu.BEKLIYOR) throw new IllegalStateException("İade onay beklemiyor.");
        Siparis siparis = talep.getSiparis();
        Sube baslangic=kargoBul(siparis.getTakipNumarasi()).varisSubesi();
        raflar().yerKontrol(baslangic);
        Paket donus = siparis.getPaket().turDegistir(new StandartKargo());
        Kargo kargo = kargoOlustur(gorevli,
            new Gonderici(siparis.getHesap().getAd(), siparis.getHesap().getTelefon()),
            new Alici("TK Mağaza İade Birimi", "0000000000", "Malatya Merkez TK Mağaza İade Birimi"),
            "İade " + siparis.getNumara() + ": " + siparis.getOzet(), siparis.getAgirlikKg(), donus);
        talep.kabulEt(kargo.getTakipNumarasi());
        yonetim().kaydet(gorevli.getAd(), numara + " onaylandı");
        kargo.cikisSec(baslangic);
        kargo.ilerlet(getRota(kargo));
        kargo.zimmetKaydet("İade depoya alındı",gorevli.getAd());
        bildirimler.add(new Bildirim(siparis.getHesap().getTelefon(), talep.getNumara()
            + " onaylandı. Dönüş takip bağlantısı: " + new TakipBaglantisi().olustur(kargo.getTakipNumarasi())
            + ". Takip kodu: " + kargo.getTakipKodu()));
        return kargo;
    }

    public void iadeReddet(Gorevli gorevli, String numara) {
        if (gorevli == null) throw new IllegalArgumentException("Görevli gerekli.");
        IadeTalebi talep = iadeBul(numara);
        if (talep.getDurum() != IadeDurumu.BEKLIYOR) throw new IllegalStateException("İade onay beklemiyor.");
        talep.reddet();
        yonetim().kaydet(gorevli.getAd(), numara + " reddedildi");
        for (SepetKalemi kalem : talep.getSiparis().getKalemler()) {
            talep.getSiparis().getHesap().envantereEkle(kalem.getUrun(), kalem.getAdet());
        }
        bildirimler.add(new Bildirim(talep.getSiparis().getHesap().getTelefon(), talep.getNumara()
            + " reddedildi. Ürünler envanterinize döndü."));
    }

    private IadeTalebi iadeBul(String numara) {
        IadeTalebi talep = iadeler.get(numara == null ? "" : numara.trim().toUpperCase());
        if (talep == null) throw new IllegalArgumentException("İade talebi bulunamadı.");
        return talep;
    }

    public String fisMetni(Hesap hesap, String takipNumarasi, String takipKodu) {
        Kargo kargo = kargoBul(hesap, takipNumarasi, takipKodu);
        String odeme = "Görevli kaydı: belirtilmedi";
        for (Siparis siparis : siparisler.values()) {
            if (kargo.getTakipNumarasi().equals(siparis.getTakipNumarasi())) {
                odeme = siparis.getHesap().getAd() + " (sipariş cüzdanı)";
            }
        }
        for (GonderiTalebi talep : gonderiler.values()) {
            if (kargo.getTakipNumarasi().equals(talep.getTakipNumarasi())) {
                Hesap odeyen = talep.getOdemeTipi() == OdemeTipi.GONDERICI ? talep.getGonderici() : talep.getAlici();
                odeme = odeyen.getAd() + " (" + talep.getOdemeTipi().getBaslik() + ")";
            }
        }
        if (iadeKargosuMu(kargo)) odeme = "TK Mağaza (iade kargosu)";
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
        musteriKontrol(gonderici);
        musteriKontrol(alici);
        if (gonderici == alici) throw new IllegalArgumentException("Kendinize kargo gönderemezsiniz.");
        if (odemeTipi == null) throw new IllegalArgumentException("Ödeyecek kişiyi seçin.");
        if (adres == null) adres = "";
        if (!adres.isBlank()) adresKontrol(adres);
        if (urun == null || !urunler.contains(urun) || adet < 1) {
            throw new IllegalArgumentException("Envanterden geçerli ürün ve adet seçin.");
        }
        if (gonderici.gonderilebilirAdet(urun) < adet) {
            throw new IllegalArgumentException("Adet envanteri veya paket sınırını aşıyor.");
        }
        paket.zamanKontrol();
        int ucret = tarife().hesapla(urun.getAgirlikKg() * adet, paket);
        GonderiTalebi talep = new GonderiTalebi("G-" + sonrakiGonderi, gonderici, alici,
            adres.trim(), urun, adet, odemeTipi, ucret);
        talep.paketSec(paket);
        if (odemeTipi == OdemeTipi.GONDERICI) {
            gonderici.odemeYap(ucret, talep.getNumara() + " kargo ücreti");
        }
        gonderici.envanterdenCikar(urun, adet);
        sonrakiGonderi++;
        gonderiler.put(talep.getNumara(), talep);
        bildirimler.add(new Bildirim(alici.getTelefon(), talep.getNumara() + ": " + urun.getAd()
            + " x" + adet + " gönderisi. " + talep.getDurum().getBaslik()
            + ". Ücret: " + ucret + " TL (" + odemeTipi.getBaslik() + ")."));
        return talep;
    }

    List<GonderiTalebi> getGonderiler() { return List.copyOf(gonderiler.values()); }

    public List<GonderiTalebi> getGonderiler(Hesap hesap) {
        musteriKontrol(hesap);
        return gonderiler.values().stream()
            .filter(talep -> talep.getGonderici() == hesap || talep.getAlici() == hesap).toList();
    }

    public void aliciOnayla(Hesap alici, String numara) {
        aliciOnayla(alici, numara, gonderiBul(numara).getAdres());
    }

    public void aliciOnayla(Hesap alici, String numara, String adres) {
        GonderiTalebi talep = gonderiBul(numara);
        if (talep.getAlici() != alici) throw new IllegalArgumentException("Bu gönderi size ait değil.");
        if (talep.getDurum() != GonderiDurumu.ALICI_ONAYI) throw new IllegalStateException("Alıcı onayı bekleyen gönderi yok.");
        adresKontrol(adres);
        if (talep.getOdemeTipi() == OdemeTipi.ALICI)
            alici.odemeYap(talep.getUcret(), talep.getNumara() + " karşı ödemeli kargo");
        talep.aliciOnayla(adres.strip());
        bildirimler.add(new Bildirim(talep.getGonderici().getTelefon(), talep.getNumara() + " alıcı tarafından onaylandı."));
    }

    public void aliciReddet(Hesap alici, String numara) {
        GonderiTalebi talep = gonderiBul(numara);
        if (talep.getAlici() != alici) throw new IllegalArgumentException("Bu gönderi size ait değil.");
        if (talep.getDurum() != GonderiDurumu.ALICI_ONAYI) throw new IllegalStateException("Alıcı onayı bekleyen gönderi yok.");
        if (talep.getOdemeTipi() == OdemeTipi.GONDERICI)
            talep.getGonderici().paraYukle(talep.getUcret(), numara + " kargo iadesi");
        talep.reddet();
        talep.getGonderici().envantereEkle(talep.getUrun(), talep.getAdet());
        bildirimler.add(new Bildirim(talep.getGonderici().getTelefon(), talep.getNumara() + " alıcı tarafından reddedildi. Ürün envantere döndü."));
    }

    public Kargo gonderiKabulEt(Gorevli gorevli, String numara) {
        GonderiTalebi talep = gonderiBul(numara);
        if (talep.getDurum() != GonderiDurumu.GOREVLI_ONAYI) throw new IllegalStateException("Gönderi görevli onayında değil.");
        raflar().yerKontrol(Sube.MERKEZ);
        Kargo kargo = kargoOlustur(gorevli,
            new Gonderici(talep.getGonderici().getAd(), talep.getGonderici().getTelefon()),
            new Alici(talep.getAlici().getAd(), talep.getAlici().getTelefon(), talep.getAdres()),
            talep.getUrunAdi() + " x" + talep.getAdet(), talep.getUrun().getAgirlikKg() * talep.getAdet());
        kargo.fiyatlandir(talep.getPaket(), talep.getUcret(), talep.getTarih());
        talep.kabulEt(kargo.getTakipNumarasi());
        yonetim().kaydet(gorevli.getAd(), numara + " onaylandı");
        kargo.ilerlet(getRota(kargo));
        kargo.zimmetKaydet("Depoya alındı",gorevli.getAd());
        String baglanti = new TakipBaglantisi().olustur(kargo.getTakipNumarasi());
        bildirimler.add(new Bildirim(talep.getAlici().getTelefon(), talep.getNumara() + " kabul edildi. Takip bağlantısı: "
            + baglanti + ". Takip kodu: " + kargo.getTakipKodu() + ". Teslimat kodu: " + kargo.getTeslimKodu()));
        bildirimler.add(new Bildirim(talep.getGonderici().getTelefon(), talep.getNumara() + " kabul edildi. Takip bağlantısı: "
            + baglanti + ". Takip kodu: " + kargo.getTakipKodu()));
        return kargo;
    }

    public void gonderiReddet(Gorevli gorevli, String numara) {
        if (gorevli == null) throw new IllegalArgumentException("Görevli gerekli.");
        GonderiTalebi talep = gonderiBul(numara);
        if (talep.getDurum() != GonderiDurumu.GOREVLI_ONAYI) throw new IllegalStateException("Gönderi görevli onayında değil.");
        Hesap odeyen = talep.getOdemeTipi() == OdemeTipi.GONDERICI ? talep.getGonderici() : talep.getAlici();
        odeyen.paraYukle(talep.getUcret(), talep.getNumara() + " kargo iadesi");
        talep.reddet();
        yonetim().kaydet(gorevli.getAd(), numara + " reddedildi");
        talep.getGonderici().envantereEkle(talep.getUrun(), talep.getAdet());
        bildirimler.add(new Bildirim(talep.getGonderici().getTelefon(), talep.getNumara() + " görevli tarafından reddedildi. Ürün ve ücret iade edildi."));
        bildirimler.add(new Bildirim(talep.getAlici().getTelefon(), talep.getNumara() + " görevli tarafından reddedildi."));
    }

    private GonderiTalebi gonderiBul(String numara) {
        GonderiTalebi talep = gonderiler.get(numara == null ? "" : numara.trim().toUpperCase());
        if (talep == null) throw new IllegalArgumentException("Gönderi talebi bulunamadı.");
        return talep;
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
        String mesaj = kargo.getTakipNumarasi() + " oluşturuldu. Takip bağlantısı: "
            + new TakipBaglantisi().olustur(kargo.getTakipNumarasi())
            + ". Doğrulama kodu: " + kargo.getTakipKodu();
        bildirimler.add(new Bildirim(kargo.getAlici().getTelefon(), mesaj + ". Teslimat kodu: " + kargo.getTeslimKodu()));
        if (!kargo.getGonderici().getTelefon().equals(kargo.getAlici().getTelefon())) {
            bildirimler.add(new Bildirim(kargo.getGonderici().getTelefon(), mesaj));
        }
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

    public void kargoIlerlet(Gorevli gorevli, String takipNumarasi, String teslimKodu, String teslimAlan) {
        if (gorevli == null) {
            throw new IllegalArgumentException("Görevli gerekli.");
        }
        Kargo kargo = kargoBul(takipNumarasi);
        olaylar().kontrol(kargo);
        if (kargo.subeSuresiDoldu() || kargo.getDurum() == KargoDurumu.IADE_YOLUNDA) {
            if (teslimKodu != null) throw new IllegalStateException("Teslim alma süresi doldu. Kargo iade edilmeli.");
            geriGonder(kargo,gorevli);
            return;
        }
        IadeTalebi iade = iadeBulKargodan(kargo);
        String kod = iade != null && kargo.getDurum() == KargoDurumu.DAGITIMDA && teslimKodu == null
            ? kargo.getTeslimKodu() : teslimKodu;
        if(kargo.getDurum()==KargoDurumu.HAZIRLANIYOR) raflar().yerKontrol(kargo.cikisSubesi());
        if(kargo.getDurum()==KargoDurumu.TRANSFERDE) raflar().yerKontrol(kargo.varisSubesi());
        if (kargo.getDurum()==KargoDurumu.DAGITIMDA && teslimAlan!=null) dagitim().kontrol(kargo,teslimAlan);
        if(kargo.getDurum()==KargoDurumu.KABUL_EDILDI) mesai().kontrol(kargo.cikisSubesi());
        if(kargo.getDurum()==KargoDurumu.DAGITIMDA && !kargo.zimmetli() && !dagitim().dolapta(kargo))
            mesai().kontrol(kargo.varisSubesi());
        filo().hareket(kargo);
        kasa().kontrol(kargo);
        if(kargo.getDurum()==KargoDurumu.DAGITIMDA) belge().kontrol(kargo,teslimAlan==null?kargo.getAlici().getAd():teslimAlan);
        kargo.ilerlet(getRota(kargo), kod, teslimAlan == null ? kargo.getAlici().getAd() : teslimAlan);
        if (kargo.getDurum()!=KargoDurumu.TRANSFERDE) filo().indir(kargo);
        kargo.zimmetKaydet(kargo.getGorunenDurum(),gorevli.getAd());
        yonetim().kaydet(gorevli.getAd(), takipNumarasi + " · " + kargo.getGorunenDurum());
        if (kargo.getDurum() == KargoDurumu.TESLIM_EDILDI) {
            if (sim!=null && kargo.getKurye()!=null) sim.teslimEdildi(kargo);
            kasa().tamamla(kargo);
            for (Siparis siparis : siparisler.values()) {
                if (kargo.getTakipNumarasi().equals(siparis.getTakipNumarasi())) {
                    for (SepetKalemi kalem : siparis.getKalemler()) {
                        siparis.getHesap().envantereEkle(kalem.getUrun(), kalem.getAdet());
                    }
                }
            }
            for (GonderiTalebi talep : gonderiler.values()) {
                if (kargo.getTakipNumarasi().equals(talep.getTakipNumarasi())) {
                    talep.getAlici().envantereEkle(talep.getUrun(), talep.getAdet());
                    talep.teslimEt();
                }
            }
            if (iade != null) {
                iade.getSiparis().getHesap().paraYukle(iade.getIadeTutari(),
                    iade.getNumara() + " tamamlanan iade");
                iade.tamamla();
                stokIade(iade.getSiparis());
                bildirimler.add(new Bildirim(iade.getSiparis().getHesap().getTelefon(), iade.getNumara()
                    + " tamamlandı. " + iade.getIadeTutari() + " TL cüzdanınıza iade edildi."));
            }
        }
        String mesaj = kargo.getGorunenDurum();
        if (!kargo.getSubeBeklemeBilgisi().isEmpty())
            mesaj += ". " + kargo.varisSubesi().konum().getAd() + " · " + kargo.getSubeBeklemeBilgisi();
        kargoBildir(kargo, mesaj);
        if (kargo.getDurum() == KargoDurumu.TESLIM_EDILDI) yaklasmalariKontrolEt(kargo.getKurye());
    }

    public void teslimEdilemedi(Gorevli gorevli, String takipNumarasi, String neden) {
        if (gorevli == null) throw new IllegalArgumentException("Görevli gerekli.");
        Kargo kargo = kargoBul(takipNumarasi);
        olaylar().kontrol(kargo);
        filo().hareket(kargo);
        kargo.teslimEdilemedi(neden, getRota(kargo).get(kargo.getKonumSirasi()).getAd());
        temizle(kargo);
        kargo.zimmetKaydet("Teslim edilemedi",gorevli.getAd());
        yonetim().kaydet(gorevli.getAd(), takipNumarasi + " · " + kargo.getGorunenDurum());
        kargoBildir(kargo, "Teslim edilemedi. Neden: " + neden.trim() + " · " + kargo.getTahminiTeslimat()
            + " " + kargo.getSubeBeklemeBilgisi());
        yaklasmalariKontrolEt(kargo.getKurye());
    }

    public void yenidenDagitimaCikar(Gorevli gorevli, String takipNumarasi) {
        if (gorevli == null) throw new IllegalArgumentException("Görevli gerekli.");
        Kargo kargo = kargoBul(takipNumarasi);
        olaylar().kontrol(kargo);
        filo().hareket(kargo);
        kargo.yenidenDagitimaCikar(getRota(kargo).get(kargo.getKonumSirasi()).getAd());
        yonetim().kaydet(gorevli.getAd(), takipNumarasi + " · " + kargo.getGorunenDurum());
        kargo.zimmetKaydet("Yeniden dağıtım",gorevli.getAd());
        kargoBildir(kargo, "Yeniden dağıtıma çıkarıldı");
        yaklasmalariKontrolEt(kargo.getKurye());
    }

    void kargoBildir(Kargo kargo, String mesaj) {
        String tamMesaj = kargo.getTakipNumarasi() + ": " + mesaj;
        bildirimler.add(new Bildirim(kargo.getAlici().getTelefon(), tamMesaj));
        if (!kargo.getGonderici().getTelefon().equals(kargo.getAlici().getTelefon())) {
            bildirimler.add(new Bildirim(kargo.getGonderici().getTelefon(), tamMesaj));
        }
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

    private IadeTalebi iadeBulKargodan(Kargo kargo) {
        for (IadeTalebi talep : iadeler.values()) {
            if (kargo.getTakipNumarasi().equals(talep.getTakipNumarasi())) return talep;
        }
        return null;
    }

    public boolean iadeKargosuMu(Kargo kargo) { return iadeBulKargodan(kargo) != null; }

    private void musteriKontrol(Hesap hesap) {
        if (hesap == null || hesap.getRol() != HesapRolu.MUSTERI) {
            throw new IllegalArgumentException("Bu işlem için müşteri girişi gerekli.");
        }
    }

    private void adresKontrol(String adres) {
        Adres.ayir(adres);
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

    private void stokIade(Siparis siparis) {
        for (SepetKalemi kalem : siparis.getKalemler()) kalem.getUrun().stokDegistir(kalem.getAdet());
    }

    public void tekrarSepeteEkle(Hesap h, String no) {
        musteriKontrol(h);
        Siparis siparis = siparisBul(no);
        if (h != siparis.getHesap()) throw new IllegalArgumentException("Sipariş size ait değil.");
        Sepet kontrol = new Sepet();
        for (SepetKalemi k : h.getSepetKalemleri()) kontrol.ekle(k.getUrun(), k.getAdet());
        for (SepetKalemi k : siparis.getKalemler()) kontrol.ekle(k.getUrun(), k.getAdet());
        for (SepetKalemi k : siparis.getKalemler()) h.sepeteEkle(k.getUrun(), k.getAdet());
        h.tekrarSec(siparis);
    }

    public boolean iptalOlur(String takipNo) {
        return takipNo == null || !olaylar().bekliyor(kargoBul(takipNo)) && kargoBul(takipNo).getDurum().transferOncesi();
    }

    public void iptalEt(Hesap h, String no) {
        musteriKontrol(h);
        no = no.strip().toUpperCase(java.util.Locale.ROOT);
        String takip;
        if (no.startsWith("S-")) {
            Siparis s = siparisBul(no);
            takip = s.getTakipNumarasi();
            if (s.getHesap() != h || !iptalOlur(takip) ||
                    s.getDurum() != SiparisDurumu.BEKLIYOR && s.getDurum() != SiparisDurumu.KABUL_EDILDI)
                throw new IllegalStateException("Bu siparişi iptal edemezsiniz.");
            h.paraYukle(s.getGenelToplam(), no + " iptal iadesi");
            stokIade(s);
            s.iptalEt();
        } else {
            GonderiTalebi t = gonderiBul(no);
            takip = t.getTakipNumarasi();
            if (t.getGonderici() != h || !iptalOlur(takip) || t.getDurum() == GonderiDurumu.IPTAL
                    || t.getDurum() == GonderiDurumu.REDDEDILDI) throw new IllegalStateException("Bu gönderiyi iptal edemezsiniz.");
            if (t.getDurum() != GonderiDurumu.ALICI_ONAYI || t.getOdemeTipi() == OdemeTipi.GONDERICI) {
                Hesap odeyen = t.getOdemeTipi() == OdemeTipi.GONDERICI ? h : t.getAlici();
                odeyen.paraYukle(t.getUcret(), no + " iptal iadesi");
            }
            h.envantereEkle(t.getUrun(), t.getAdet());
            t.iptalEt();
            bildirimler.add(new Bildirim(t.getAlici().getTelefon(), no + " iptal edildi."));
        }
        if (takip != null) kargoBul(takip).iptalEt(h.getAd());
        yonetim().kaydet(h.getAd(), no + " iptal edildi");
        bildirimler.add(new Bildirim(h.getTelefon(), no + " iptal edildi."));
    }

    public Depo depo(Hesap personel, Sube sube) {
        Yonetim.personel(personel);
        return new Depo(sube,kargolariGetir());
    }

    public void depoIslemi(Hesap personel, Sube sube, String barkod, DepoIslemi islem) {
        Yonetim.personel(personel);
        Kargo k = kargoBul(new TakipBaglantisi().numara(barkod));
        String no = k.getTakipNumarasi();
        olaylar().kontrol(k);
        if (islem == null || islem != DepoIslemi.beklenen(k))
            throw new IllegalStateException("Bu paket seçilen depo işlemine uygun değil.");
        if (k.getDurum() == KargoDurumu.HAZIRLANIYOR) { raflar().yerKontrol(sube); k.cikisSec(sube); }
        if ((k.getDurum().transferOncesi() ? k.cikisSubesi() : k.varisSubesi()) != sube)
            throw new IllegalArgumentException("Bu gönderi seçili şubeye ait değil.");
        if (k.teslimatBasarisizMi()) {
            raflar().yerKontrol(sube);
            k.depoyaDon(personel.getAd(),iadeKargosuMu(k));
            yonetim().kaydet(personel.getAd(),no + " · Şubeye geri alındı · " + sube);
            kargoBildir(k,sube + " şubesine döndü. " + k.getGorunenDurum() + " " + k.getSubeBeklemeBilgisi());
        } else if (k.getDurum().transferOncesi() || k.getDurum() == KargoDurumu.TRANSFERDE) {
            kargoIlerlet(new Gorevli(personel.getAd(),personel.getTelefon()),no);
        } else throw new IllegalStateException("Bu paket için depo hareketi beklenmiyor.");
    }

    private Kurye ekipUyesi(Hesap h) {
        if (h == null || h.getRol() != HesapRolu.KURYE || h.getKurye() == null || !yonetim().ekipte(h.getKurye()))
            throw new IllegalArgumentException("Aktif kurye hesabı gerekli.");
        return h.getKurye();
    }

    public List<Kargo> gorevler(Hesap h) {
        Kurye kurye = ekipUyesi(h);
        return kargolar.values().stream().filter(k -> kurye.equals(k.getKurye()) && !k.kapandiMi()).toList();
    }

    private Kargo gorev(Hesap h, String barkod) {
        String no = new TakipBaglantisi().numara(barkod);
        return gorevler(h).stream().filter(k -> k.getTakipNumarasi().equals(no)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Bu gönderi görev listenizde yok."));
    }

    private void zimmeteVer(Kargo k, Kurye kurye, String yapan) {
        olaylar().kontrol(k);
        filo().kontrol(kurye,List.of(k));
        mesai().kontrol(k.varisSubesi());
        boolean yeniTur = sim!=null && dagitim().rota(kurye).isEmpty();
        k.zimmetAl(kurye,yapan);
        if (yeniTur) sim.yeniTur(kurye);
        yonetim().kaydet(yapan,k.getTakipNumarasi() + " · Zimmete alındı · " + kurye);
        kargoBildir(k,"Kurye paketi teslim aldı. Dağıtımda.");
    }

    public void zimmetAl(Hesap h, String barkod) {
        zimmeteVer(gorev(h,barkod),h.getKurye(),h.getAd());
    }

    private Kargo zimmetKontrol(Hesap h, String no) {
        Kargo k = gorev(h,no);
        if (!k.zimmetli()) throw new IllegalStateException("Önce depodan zimmete alın.");
        return k;
    }

    public void kuryeTeslimEt(Hesap h, String no, String kod, String alan) {
        Kargo k = zimmetKontrol(h,no);
        kargoIlerlet(new Gorevli(h.getAd(),h.getTelefon()),k.getTakipNumarasi(),
            iadeKargosuMu(k) ? null : kod, alan == null ? "" : alan);
    }

    public void kuryeTeslimEdemedi(Hesap h, String no, String neden) {
        Kargo k = zimmetKontrol(h,no);
        teslimEdilemedi(new Gorevli(h.getAd(),h.getTelefon()),k.getTakipNumarasi(),neden);
    }

    public void kuryeYenidenDene(Hesap h, String no) {
        Kargo k = zimmetKontrol(h,no);
        yenidenDagitimaCikar(new Gorevli(h.getAd(),h.getTelefon()),k.getTakipNumarasi());
    }

    public void kuryeAta(Hesap h, String no, Kurye kurye) {
        if (kurye == null || !yonetim().ekip(h).contains(kurye)) throw new IllegalArgumentException("Kayıtlı bir kurye seçin.");
        Kargo k = kargoBul(no);
        olaylar().kontrol(k);
        filo().kontrol(kurye,List.of());
        k.kuryeAta(kurye);
        k.zimmetKaydet("Kurye atandı",h.getAd());
        yonetim().kaydet(h.getAd(), no + " · " + kurye);
        kargoBildir(k, "Kurye atandı · " + kurye);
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

    boolean bildirimleriKontrolEt(java.time.LocalDateTime simdi) {
        int once = bildirimler.size();
        gecikmeleriKontrolEt(simdi);
        kargolar.values().stream().filter(Kargo::zimmetli).map(Kargo::getKurye).distinct()
            .forEach(this::yaklasmalariKontrolEt);
        return bildirimler.size() != once;
    }

    void yaklasmalariKontrolEt(Kurye kurye) {
        if (kurye == null) return;
        var duraklar = sim().duraklar(kurye);
        for (int i = 0; i < duraklar.size() && i <= 3; i++) {
            Kargo k = duraklar.get(i);
            if (sim().beklemede(k)) break;
            Bildirim yeni = k.yaklasmaBildirimi(i);
            if (yeni != null) bildirimler.add(yeni);
        }
    }

    List<TelefonBildirimi> telefonBildirimleri(HesapServisi hesaplar) {
        if (SunumSaati.aktif()) return List.of();
        var bagli = hesaplar.bagliTelefonlar();
        if (bagli.isEmpty()) return List.of();
        var sonuc = new ArrayList<TelefonBildirimi>();
        for (Bildirim b : bildirimler) {
            if (b.oncekiTeslimat() == null) continue;
            Hesap h = bagli.get(b.getTelefon());
            if (h == null) continue;
            var ileti = h.telefonaHazirla(b);
            if (ileti != null && yaklasmaGuncel(h, b)) sonuc.add(ileti);
        }
        return List.copyOf(sonuc);
    }

    int bildirimSayisi() { return bildirimler.size(); }

    Bildirim yeniYaklasma(Hesap hesap, int baslangic) {
        for (int i = bildirimler.size() - 1; i >= baslangic; i--) {
            Bildirim b = bildirimler.get(i);
            if (b.ekrandaGosterilsin() && yaklasmaGuncel(hesap, b)) return b;
        }
        return null;
    }

    boolean yaklasmaGuncel(Hesap hesap, Bildirim b) {
        Kargo k = kargolar.get(bildirimTakipNo(hesap, b));
        if (k == null || !k.guncelYaklasma(b)) return false;
        var rota = sim().duraklar(k.getKurye());
        int onceki = b.oncekiTeslimat();
        return rota.indexOf(k) == onceki && rota.subList(0, onceki + 1).stream().noneMatch(sim()::beklemede);
    }

    boolean gecikmeleriKontrolEt(java.time.LocalDateTime simdi) {
        boolean degisti = false;
        for (Kargo k : kargolar.values()) {
            if (k.gecikmeVar(simdi)) {
                kargoBildir(k, "Tahmini teslimat saati geçti. Yeni hareketler takip ekranına yansıyacak.");
                degisti = true;
            }
        }
        return degisti;
    }

    public String mesafe(Kargo k) { return mesafe(k, getRota(k)); }

    public static String mesafe(Kargo k, List<Konum> yol) {
        if (k.kapandiMi()) return k.getGorunenDurum();
        double km = 0;
        for (int i = k.getKonumSirasi()+1; i < yol.size(); i++) {
            Konum a = yol.get(i-1), b = yol.get(i);
            km += Math.hypot((a.getEnlem()-b.getEnlem()) * 111.2,
                (a.getBoylam()-b.getBoylam()) * 111.2 * Math.cos(Math.toRadians(a.getEnlem())));
        }
        return String.format("≈ %.1f km", km);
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
        return yonetim().ekip(personel).stream().filter(filo()::uygun).min(java.util.Comparator.comparingLong(kurye ->
            kargolar.values().stream().filter(k -> !k.kapandiMi() && kurye.equals(k.getKurye())).count())).orElse(null);
    }

    public String bildirimTakipNo(Hesap h, Bildirim b) {
        if (b == null || !b.getTelefon().equals(h.getTelefon())) return null;
        var arama = java.util.regex.Pattern.compile("TK-[0-9]+").matcher(b.getMesaj());
        while (arama.find()) {
            Kargo k = kargolar.get(arama.group());
            if (k != null && (h.getTelefon().equals(k.getAlici().getTelefon())
                    || h.getTelefon().equals(k.getGonderici().getTelefon()))) return k.getTakipNumarasi();
        }
        return null;
    }


    boolean iadeUygun(Siparis s) {
        return s.getTakipNumarasi() != null && kargoBul(s.getTakipNumarasi()).getDurum() == KargoDurumu.TESLIM_EDILDI
            && iadeler.values().stream().noneMatch(i -> i.getSiparis() == s)
            && s.getKalemler().stream().allMatch(k -> s.getHesap().getEnvanterAdet(k.getUrun()) >= k.getAdet());
    }


    public List<String> gunIlerlet(Hesap yonetici, int gun) {
        Yonetim.yetki(yonetici);
        if (gun < 1 || gun > 30) throw new IllegalArgumentException("1 ile 30 arasında gün seçin.");
        Gorevli gorevli = new Gorevli(yonetici.getAd(),yonetici.getTelefon());
        List<String> sonuc = new ArrayList<>();
        for (int i=0; i<gun; i++) {
            SunumSaati.ileri();
            for (Kargo k : kargolar.values()) {
                if (k.kapandiMi()) continue;
                String degisim;
                try { degisim=gunuIsle(k,gorevli,yonetici); }
                catch (IllegalStateException hata) { degisim="Bekliyor · "+hata.getMessage(); }
                if (degisim != null) sonuc.add(SunumSaati.tarih().substring(0,5) + "  " + k.getTakipNumarasi() + "  ·  " + degisim);
            }
        }
        yonetim().kaydet(yonetici.getAd(), "Sunum " + gun + " gün ilerletildi.");
        if (sonuc.isEmpty()) sonuc.add("Bu sürede değişen kargo yok.");
        return List.copyOf(sonuc);
    }

    private String gunuIsle(Kargo k, Gorevli gorevli, Hesap yonetici) {
        String no = k.getTakipNumarasi();
        olaylar().kontrol(k);
        if (k.subeSuresiDoldu() || k.getDurum() == KargoDurumu.IADE_YOLUNDA) {
            return geriGonder(k,gorevli);
        }
        if (k.getDurum() == KargoDurumu.DAGITIMDA) {
            filo().hareket(k);
            if (iadeKargosuMu(k)) {
                if (k.teslimatBasarisizMi() || k.magazaTeslimiBekliyor()) return k.getTahminiTeslimat();
                kargoIlerlet(gorevli,no);
                return "Mağazaya ulaştı. Ücret iade edildi.";
            }
            if (k.getTeslimatTercihi() == TeslimatTercihi.SUBEDEN) return k.getSubeBeklemeBilgisi();
            raflar().yerKontrol(k.varisSubesi());
            k.zimmetKaydet("Şubeye geri alındı", "Sunum · " + gorevli.getAd());
            temizle(k);
            k.subeyeBirak(k.varisSubesi().konum().getAd());
            String mesaj = "Teslimat doğrulanmadı. Şubede 3 gün bekleyecek.";
            kargoBildir(k,mesaj + " " + k.getSubeBeklemeBilgisi());
            yonetim().kaydet(gorevli.getAd(),no + " · " + mesaj);
            return mesaj;
        }
        if (k.getDurum() == KargoDurumu.HAZIRLANIYOR) kargoIlerlet(gorevli,no);
        boolean hazir = k.getDurum() == KargoDurumu.TRANSFERDE || k.getDurum() == KargoDurumu.VARIS_SUBESINDE;
        if (!hazir) kargoIlerlet(gorevli,no);
        if (k.randevuBekliyor()) return "Randevu bekleniyor  ·  " + k.getTahminiTeslimat();
        if (!hazir && SunumSaati.simdi().isBefore(k.sonSaat())) return k.getGorunenDurum();
        if (k.getDurum() == KargoDurumu.TRANSFERDE) kargoIlerlet(gorevli,no);
        if (k.getDurum() == KargoDurumu.VARIS_SUBESINDE) {
            if (k.getKurye() == null) {
                Kurye secim = dagitim().oner(yonetici,k);
                if (secim == null) return "Kurye bekleniyor";
                kuryeAta(yonetici,no,secim);
            }
            zimmeteVer(k,k.getKurye(),"Sunum · " + yonetici.getAd());
        }
        if (k.getDurum() != KargoDurumu.DAGITIMDA) return k.getGorunenDurum();
        if (iadeKargosuMu(k)) return "İade mağazaya gidiyor.";
        if (k.getTeslimatTercihi() == TeslimatTercihi.SUBEDEN) return "Şubede  ·  " + k.getSubeBeklemeBilgisi();
        return "Dağıtımda  ·  4 haneli teslimat kodu bekleniyor.";
    }

    private String geriGonder(Kargo k, Gorevli gorevli) {
        String no = k.getTakipNumarasi();
        boolean basliyor = k.subeSuresiDoldu();
        mesai().kontrol(basliyor?k.varisSubesi():k.cikisSubesi());
        String sonuc = basliyor ? "Şubeden alınmadı. İade yolunda." : "Göndericiye iade edildi.";
        for (Siparis s : siparisler.values()) {
            if (!no.equals(s.getTakipNumarasi())) continue;
            if (basliyor) s.iadeBaslat();
            else {
                s.getHesap().paraYukle(s.getGenelToplam(),no + " teslim alınmayan sipariş iadesi");
                stokIade(s);
                s.iadeTamamla();
                sonuc += " Cüzdana " + s.getGenelToplam() + " TL döndü.";
            }
        }
        for (GonderiTalebi t : gonderiler.values()) {
            if (!no.equals(t.getTakipNumarasi())) continue;
            if (basliyor) t.iadeBaslat();
            else {
                Hesap odeyen = t.getOdemeTipi() == OdemeTipi.ALICI ? t.getAlici() : t.getGonderici();
                odeyen.paraYukle(t.getUcret(),no + " teslim alınmayan gönderi iadesi");
                t.getGonderici().envantereEkle(t.getUrun(),t.getAdet());
                t.iadeTamamla();
                sonuc += " Ürün ve kargo ücreti geri verildi.";
            }
        }
        if (basliyor) k.iadeBaslat(k.varisSubesi().konum().getAd());
        else k.iadeTamamla("Gönderici");
        k.zimmetKaydet(k.getGorunenDurum(),gorevli.getAd());
        yonetim().kaydet(gorevli.getAd(),no + " · " + sonuc);
        kargoBildir(k,sonuc);
        return sonuc;
    }


    private Filo filo;
    Filo filo() {
        if (filo==null) filo=new Filo(this);
        return filo;
    }


    private RafSistemi raflar;
    RafSistemi raflar() {
        if (raflar==null) raflar=new RafSistemi(this);
        return raflar;
    }


    private Dagitim dagitim;
    Dagitim dagitim(){
        if(dagitim==null) dagitim=new Dagitim(this);
        return dagitim;
    }

    private AlimServisi alim;
    AlimServisi alim(){
        if(alim==null) alim=new AlimServisi(this);
        return alim;
    }

    private Olaylar olaylar;
    Olaylar olaylar(){
        if(olaylar==null) olaylar=new Olaylar(this);
        return olaylar;
    }
    Hesap sahip(Kargo k){
        for(var s:siparisler.values()) if(k.getTakipNumarasi().equals(s.getTakipNumarasi())) return s.getHesap();
        for(var t:gonderiler.values()) if(k.getTakipNumarasi().equals(t.getTakipNumarasi())) return t.getGonderici();
        return null;
    }
    void kapatilanKayip(Kargo k){
        for(var s:siparisler.values()) if(k.getTakipNumarasi().equals(s.getTakipNumarasi())) s.iptalEt();
        for(var t:gonderiler.values()) if(k.getTakipNumarasi().equals(t.getTakipNumarasi())) t.iptalEt();
        filo().indir(k);
        k.tazmin();
    }
    void reddedildi(Kargo k,Hesap h){
        for(var s:siparisler.values()) if(k.getTakipNumarasi().equals(s.getTakipNumarasi())) s.iadeBaslat();
        for(var t:gonderiler.values()) if(k.getTakipNumarasi().equals(t.getTakipNumarasi())) t.iadeBaslat();
        k.zimmetKaydet("Teslim reddi",h.getAd());
        k.reddedildi();
    }
    private Kasa kasa;
    Kasa kasa(){if(kasa==null) kasa=new Kasa(this);return kasa;}

    private Mesai mesai;
    Mesai mesai(){if(mesai==null) mesai=new Mesai();return mesai;}

    private transient CanliAkis akis;
    CanliAkis akis(){if(akis==null) akis=new CanliAkis(this);return akis;}
    private transient Simulasyon sim;
    Simulasyon sim(){if(sim==null) sim=new Simulasyon(this);return sim;}

    private Finans finans;
    Finans finans(){if(finans==null) finans=new Finans(this);return finans;}

    private TeslimBelgesi belge;
    TeslimBelgesi belge(){if(belge==null) belge=new TeslimBelgesi(this);return belge;}
    void temizle(Kargo k){kasa().sifirla(k);belge().temizle(k);}

}
