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
    private final List<Urun> urunler = List.of(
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
    private final List<Konum> subeRotasi = List.of(
        new Konum("TK Mağaza", 38.356, 38.256),
        new Konum("Kargo kabul", 38.361, 38.279),
        new Konum("Malatya aktarma", 38.355, 38.309),
        new Konum("Malatya teslim şubesi", 38.346, 38.338),
        new Konum("Şubeden teslim", 38.346, 38.338)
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

    public List<Urun> getUrunler() {
        return urunler;
    }

    @Override
    public List<Konum> getRota() {
        return rota;
    }

    public List<Konum> getRota(Kargo kargo) {
        if (iadeKargosuMu(kargo)) return iadeRotasi;
        return kargo.getTeslimatTercihi() == TeslimatTercihi.SUBEDEN ? subeRotasi : rota;
    }

    public void teslimatTercihiDegistir(Hesap hesap, String takipNumarasi,
                                       String takipKodu, TeslimatTercihi tercih) {
        musteriKontrol(hesap);
        Kargo kargo = kargoBul(hesap, takipNumarasi, takipKodu);
        if (!kargo.getAlici().getTelefon().equals(hesap.getTelefon())) {
            throw new IllegalArgumentException("Teslimat tercihini yalnızca alıcı değiştirebilir.");
        }
        if (iadeKargosuMu(kargo)) throw new IllegalStateException("İade kargosunun teslimat tercihi değiştirilemez.");
        TeslimatTercihi onceki = kargo.getTeslimatTercihi();
        kargo.teslimatTercihiDegistir(tercih, getRota(kargo).get(kargo.getKonumSirasi()).getAd());
        if (onceki != tercih) kargoBildir(kargo, "Teslimat tercihi: " + tercih.getBaslik());
    }

    public Siparis sepettenSiparisOlustur(Hesap hesap, String adres) {
        if (hesap == null || hesap.sepetBosMu()) {
            throw new IllegalArgumentException("Sepetiniz boş.");
        }
        Siparis siparis = siparisKaydet(hesap, hesap.getSepetKalemleri(), adres);
        hesap.sepetiTemizle();
        return siparis;
    }

    private Siparis siparisKaydet(Hesap hesap, List<SepetKalemi> kalemler, String adres) {
        musteriKontrol(hesap);
        adresKontrol(adres);
        double agirlik = kalemler.stream().mapToDouble(SepetKalemi::getAgirlikKg).sum();
        int kargoUcreti = new UcretHesaplayici().hesapla(agirlik);
        Siparis siparis = new Siparis("S-" + sonrakiSiparis, hesap, kalemler,
            new Alici(hesap.getAd(), hesap.getTelefon(), adres.trim()), kargoUcreti);
        hesap.odemeYap(siparis.getGenelToplam(), siparis.getNumara() + " mağaza siparişi");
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
        if (hesap.getRol() != HesapRolu.MUSTERI) return getSiparisler();
        return siparisler.values().stream()
            .filter(siparis -> siparis.getHesap() == hesap)
            .toList();
    }

    public List<Bildirim> bildirimleriGetir(Hesap hesap) {
        if (hesap == null) throw new IllegalArgumentException("Önce giriş yapın.");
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
        Kargo kargo = kargoOlustur(gorevli, new Gonderici("TK Mağaza", "0000000000"),
            siparis.getAlici(), siparis.getOzet(), siparis.getAgirlikKg());
        siparis.kabulEt(kargo.getTakipNumarasi());
        kargo.ilerlet(rota);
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
        siparis.reddet();
        siparis.getHesap().paraYukle(siparis.getGenelToplam(), siparis.getNumara() + " iadesi");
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
        Kargo kargo = kargoOlustur(gorevli,
            new Gonderici(siparis.getHesap().getAd(), siparis.getHesap().getTelefon()),
            new Alici("TK Mağaza İade Birimi", "0000000000", "Malatya Merkez TK Mağaza İade Birimi"),
            "İade " + siparis.getNumara() + ": " + siparis.getOzet(), siparis.getAgirlikKg());
        talep.kabulEt(kargo.getTakipNumarasi());
        kargo.ilerlet(iadeRotasi);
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
        return new KargoFisi().olustur(kargo, odeme);
    }

    public List<Urun> urunAra(String arama) {
        String metin = arama == null ? "" : arama.trim().toLowerCase();
        return urunler.stream().filter(urun -> urun.getAd().toLowerCase().contains(metin)).toList();
    }

    public GonderiTalebi gonderiTalebiOlustur(Hesap gonderici, Hesap alici, Urun urun,
                                               int adet, String adres, OdemeTipi odemeTipi) {
        musteriKontrol(gonderici);
        musteriKontrol(alici);
        if (gonderici == alici) throw new IllegalArgumentException("Kendinize kargo gönderemezsiniz.");
        if (odemeTipi == null) throw new IllegalArgumentException("Ödeyecek kişiyi seçin.");
        adresKontrol(adres);
        if (urun == null || !urunler.contains(urun) || adet < 1) {
            throw new IllegalArgumentException("Envanterden geçerli ürün ve adet seçin.");
        }
        if (gonderici.getEnvanterAdet(urun) < adet) {
            throw new IllegalArgumentException("Envanterde yeterli ürün yok.");
        }
        int ucret = new UcretHesaplayici().hesapla(urun.getAgirlikKg() * adet);
        GonderiTalebi talep = new GonderiTalebi("G-" + sonrakiGonderi, gonderici, alici,
            adres.trim(), urun, adet, odemeTipi, ucret);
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
        GonderiTalebi talep = gonderiBul(numara);
        if (talep.getAlici() != alici) throw new IllegalArgumentException("Bu gönderi size ait değil.");
        if (talep.getDurum() != GonderiDurumu.ALICI_ONAYI) throw new IllegalStateException("Alıcı onayı bekleyen gönderi yok.");
        alici.odemeYap(talep.getUcret(), talep.getNumara() + " karşı ödemeli kargo");
        talep.aliciOnayla();
        bildirimler.add(new Bildirim(talep.getGonderici().getTelefon(), talep.getNumara() + " alıcı tarafından onaylandı."));
    }

    public void aliciReddet(Hesap alici, String numara) {
        GonderiTalebi talep = gonderiBul(numara);
        if (talep.getAlici() != alici) throw new IllegalArgumentException("Bu gönderi size ait değil.");
        if (talep.getDurum() != GonderiDurumu.ALICI_ONAYI) throw new IllegalStateException("Alıcı onayı bekleyen gönderi yok.");
        talep.reddet();
        talep.getGonderici().envantereEkle(talep.getUrun(), talep.getAdet());
        bildirimler.add(new Bildirim(talep.getGonderici().getTelefon(), talep.getNumara() + " alıcı tarafından reddedildi. Ürün envantere döndü."));
    }

    public Kargo gonderiKabulEt(Gorevli gorevli, String numara) {
        GonderiTalebi talep = gonderiBul(numara);
        if (talep.getDurum() != GonderiDurumu.GOREVLI_ONAYI) throw new IllegalStateException("Gönderi görevli onayında değil.");
        Kargo kargo = kargoOlustur(gorevli,
            new Gonderici(talep.getGonderici().getAd(), talep.getGonderici().getTelefon()),
            new Alici(talep.getAlici().getAd(), talep.getAlici().getTelefon(), talep.getAdres()),
            talep.getUrun().getAd() + " x" + talep.getAdet(), talep.getUrun().getAgirlikKg() * talep.getAdet());
        talep.kabulEt(kargo.getTakipNumarasi());
        kargo.ilerlet(rota);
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
        talep.reddet();
        talep.getGonderici().envantereEkle(talep.getUrun(), talep.getAdet());
        Hesap odeyen = talep.getOdemeTipi() == OdemeTipi.GONDERICI ? talep.getGonderici() : talep.getAlici();
        odeyen.paraYukle(talep.getUcret(), talep.getNumara() + " kargo iadesi");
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
        bildirimler.add(new Bildirim(kargo.getAlici().getTelefon(), mesaj));
        if (!kargo.getGonderici().getTelefon().equals(kargo.getAlici().getTelefon())) {
            bildirimler.add(new Bildirim(kargo.getGonderici().getTelefon(), mesaj));
        }
    }

    Kargo kargoBul(Hesap hesap, String takipNumarasi) {
        if (hesap == null) throw new IllegalArgumentException("Önce giriş yapın.");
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
        IadeTalebi iade = iadeBulKargodan(kargo);
        String kod = iade != null && kargo.getDurum() == KargoDurumu.DAGITIMDA && teslimKodu == null
            ? kargo.getTeslimKodu() : teslimKodu;
        kargo.ilerlet(getRota(kargo), kod, teslimAlan == null ? kargo.getAlici().getAd() : teslimAlan);
        if (kargo.getDurum() == KargoDurumu.TESLIM_EDILDI) {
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
                bildirimler.add(new Bildirim(iade.getSiparis().getHesap().getTelefon(), iade.getNumara()
                    + " tamamlandı. " + iade.getIadeTutari() + " TL cüzdanınıza iade edildi."));
            }
        }
        String mesaj = kargo.getGorunenDurum();
        if (!kargo.getSubeBeklemeBilgisi().isEmpty()) mesaj += ". " + kargo.getSubeBeklemeBilgisi();
        kargoBildir(kargo, mesaj);
    }

    public void teslimEdilemedi(Gorevli gorevli, String takipNumarasi, String neden) {
        if (gorevli == null) throw new IllegalArgumentException("Görevli gerekli.");
        Kargo kargo = kargoBul(takipNumarasi);
        kargo.teslimEdilemedi(neden, getRota(kargo).get(kargo.getKonumSirasi()).getAd());
        kargoBildir(kargo, "Teslim edilemedi. Neden: " + neden.trim());
    }

    public void yenidenDagitimaCikar(Gorevli gorevli, String takipNumarasi) {
        if (gorevli == null) throw new IllegalArgumentException("Görevli gerekli.");
        Kargo kargo = kargoBul(takipNumarasi);
        kargo.yenidenDagitimaCikar(getRota(kargo).get(kargo.getKonumSirasi()).getAd());
        kargoBildir(kargo, "Yeniden dağıtıma çıkarıldı");
    }

    private void kargoBildir(Kargo kargo, String mesaj) {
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
        if (adres == null || adres.codePoints().filter(Character::isLetter).count() < 20) {
            throw new IllegalArgumentException("Adres en az 20 harf içermeli.");
        }
    }
}
