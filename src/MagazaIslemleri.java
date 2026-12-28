import java.util.List;
import java.util.Map;

final class MagazaIslemleri {
    private final KargoSistemi sistem;
    private final Map<String, Siparis> siparisler;
    private final Map<String, IadeTalebi> iadeler;
    private final Map<String, GonderiTalebi> gonderiler;
    private final List<Bildirim> bildirimler;

    MagazaIslemleri(KargoSistemi sistem, Map<String, Siparis> siparisler,
                    Map<String, IadeTalebi> iadeler, Map<String, GonderiTalebi> gonderiler,
                    List<Bildirim> bildirimler) {
        this.sistem = sistem;
        this.siparisler = siparisler;
        this.iadeler = iadeler;
        this.gonderiler = gonderiler;
        this.bildirimler = bildirimler;
    }

    Siparis sepettenSiparisOlustur(Hesap hesap, String adres, Paket paket, String kupon, int sonrakiSiparis) {
        if (hesap == null || hesap.sepetBosMu()) {
            throw new IllegalArgumentException("Sepetiniz boş.");
        }
        Siparis siparis = siparisKaydet(hesap, hesap.getSepetKalemleri(), adres, paket, kupon, sonrakiSiparis);
        hesap.sepetiTemizle();
        return siparis;
    }

    private Siparis siparisKaydet(Hesap hesap, List<SepetKalemi> kalemler, String adres, Paket paket, String kupon, int sonrakiSiparis) {
        sistem.musteriKontrol(hesap);
        Adres.ayir(adres);
        double agirlik = kalemler.stream().mapToDouble(SepetKalemi::getAgirlikKg).sum();
        paket.zamanKontrol();
        for (SepetKalemi kalem : kalemler) {
            if (!sistem.urunKayitli(kalem.getUrun())) throw new IllegalArgumentException("Ürün katalogda yok.");
            kalem.getUrun().stokKontrol(kalem.getAdet());
        }
        int kargoUcreti = sistem.tarife().hesapla(agirlik, paket);
        Siparis siparis = new Siparis("S-" + sonrakiSiparis, hesap, kalemler,
            new Alici(hesap.getAd(), hesap.getTelefon(), adres.trim()), kargoUcreti);
        siparis.fiyatlandir(paket, sistem.yonetim().indirim(hesap, kupon, siparis.getUrunTutari()));
        hesap.odemeYap(siparis.getGenelToplam(), siparis.getNumara() + " mağaza siparişi");
        for (SepetKalemi kalem : kalemler) kalem.getUrun().stokDegistir(-kalem.getAdet());
        siparisler.put(siparis.getNumara(), siparis);
        bildirimler.add(new Bildirim(hesap.getTelefon(), siparis.getNumara() + " siparişiniz alındı. Tutar: "
            + siparis.getGenelToplam() + " TL. Görevli onayı bekleniyor."));
        return siparis;
    }

    List<Siparis> getSiparisler() {
        return List.copyOf(siparisler.values());
    }

    List<Siparis> getSiparisler(Hesap hesap) {
        if (hesap == null) throw new IllegalArgumentException("Önce giriş yapın.");
        if (hesap.getRol() != HesapRolu.MUSTERI) { Yonetim.personel(hesap); return getSiparisler(); }
        return siparisler.values().stream()
            .filter(siparis -> siparis.getHesap() == hesap)
            .toList();
    }

    Kargo siparisKabulEt(Gorevli gorevli, String siparisNumarasi) {
        Siparis siparis = siparisBul(siparisNumarasi);
        if (siparis.getDurum() != SiparisDurumu.BEKLIYOR) {
            throw new IllegalStateException("Bu sipariş zaten işlem görmüş.");
        }
        sistem.raflar().yerKontrol(Sube.MERKEZ);
        Kargo kargo = sistem.kargoOlustur(gorevli, new Gonderici("TK Mağaza", "0000000000"),
            siparis.getAlici(), siparis.getOzet(), siparis.getAgirlikKg());
        kargo.fiyatlandir(siparis.getPaket(), siparis.getKargoUcreti(), siparis.getTarih());
        sistem.yonetim().kaydet(gorevli.getAd(), siparisNumarasi + " onaylandı");
        siparis.kabulEt(kargo.getTakipNumarasi());
        kargo.ilerlet(sistem.getRota(kargo));
        kargo.zimmetKaydet("Depoya alındı",gorevli.getAd());
        bildirimler.add(new Bildirim(siparis.getAlici().getTelefon(),
            siparis.getNumara() + " kabul edildi. Takip bağlantısı: " + new TakipBaglantisi().olustur(kargo.getTakipNumarasi())
                + ". Takip doğrulama kodunuz: " + kargo.getTakipKodu()
                + ". Teslimat kodunuz: " + kargo.getTeslimKodu()));
        return kargo;
    }

    void siparisReddet(Gorevli gorevli, String siparisNumarasi) {
        if (gorevli == null) {
            throw new IllegalArgumentException("Görevli gerekli.");
        }
        Siparis siparis = siparisBul(siparisNumarasi);
        if (siparis.getDurum() != SiparisDurumu.BEKLIYOR) throw new IllegalStateException("Bu sipariş zaten işlem görmüş.");
        siparis.getHesap().paraYukle(siparis.getGenelToplam(), siparis.getNumara() + " iadesi");
        siparis.reddet();
        stokIade(siparis);
        sistem.yonetim().kaydet(gorevli.getAd(), siparisNumarasi + " reddedildi");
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

    IadeTalebi iadeTalebiOlustur(Hesap hesap, String siparisNumarasi, String kod, String neden, int sonrakiIade) {
        sistem.musteriKontrol(hesap);
        Siparis siparis = siparisBul(siparisNumarasi);
        if (siparis.getHesap() != hesap) throw new IllegalArgumentException("Bu sipariş hesabınıza ait değil.");
        if (neden == null || neden.length() > 200 || neden.codePoints().filter(Character::isLetter).count() < 5)
            throw new IllegalArgumentException("İade nedeni en az 5 harf ve en fazla 200 karakter olmalı.");
        var secim = IadeSecimi.liste(sistem, siparis).stream().filter(o -> o.kod().equals(kod)).findFirst()
            .orElseThrow(() -> new IllegalStateException("İade için 14 günlük süreyi, envanteri ve mevcut talepleri kontrol edin."));
        for (var k : secim.kalemler()) hesap.envanterdenCikar(k.getUrun(), k.getAdet());
        var talep = new IadeTalebi("I-" + sonrakiIade, secim, neden.strip());
        iadeler.put(talep.getNumara(), talep);
        bildirimler.add(new Bildirim(hesap.getTelefon(), talep.getNumara() + " iade talebiniz alındı. Görevli onayı bekleniyor."));
        return talep;
    }

    List<IadeTalebi> getIadeler() { return List.copyOf(iadeler.values()); }

    List<IadeTalebi> getIadeler(Hesap hesap) {
        sistem.musteriKontrol(hesap);
        return iadeler.values().stream().filter(talep -> talep.getSiparis().getHesap() == hesap).toList();
    }

    void evdenIadeOnayla(Hesap personel, String no) {
        Yonetim.personel(personel);
        var i = iadeBul(no);
        if (!sistem.yonetim().ekipte(Kurye.ECE)) throw new IllegalStateException("Ece ekipte bulunamadı.");
        i.evdenAlim(Kurye.ECE);
        sistem.yonetim().kaydet(personel.getAd(), no + " · Evden iade alımı · " + i.kurye().ad());
        bildirimler.add(new Bildirim(i.getSiparis().getHesap().getTelefon(), no +
            " onaylandı. Paketi teslim ederken " + i.kurye().ad() + " için İadelerim ekranındaki QR kodunu açın."));
    }

    Kargo evdenIadeAl(Hesap h, String no, String qr) {
        var i = iadeBul(no);
        i.dogrula(h,qr);
        var kurye = h.getKurye();
        sistem.filo().alimKontrol(kurye, i.agirlik(), i.paket().desi());
        boolean yeniTur = sistem.dagitim().rota(kurye).isEmpty();
        var k = donusOlustur(new Gorevli(h.getAd(), h.getTelefon()), i);
        k.evdenIadeAl(kurye, sistem.iadeAdresi(i.getSiparis()));
        if (yeniTur) sistem.sim().yeniTur(kurye);
        sistem.yonetim().kaydet(h.getAd(), no + " · QR ile evden alındı · " + k.getTakipNumarasi());
        return k;
    }

    Kargo iadeKabulEt(Gorevli gorevli, String numara) {
        var i = iadeBul(numara);
        if (i.getDurum() != IadeDurumu.BEKLIYOR) throw new IllegalStateException("İade onay beklemiyor.");
        sistem.raflar().yerKontrol(sistem.kargoBul(i.getSiparis().getTakipNumarasi()).varisSubesi());
        var k = donusOlustur(gorevli,i);
        k.ilerlet(sistem.getRota(k));
        k.zimmetKaydet("İade depoya alındı",gorevli.getAd());
        return k;
    }

    private Kargo donusOlustur(Gorevli gorevli, IadeTalebi i) {
        var siparis = i.getSiparis();
        var musteri = siparis.getHesap();
        var kargo = sistem.kargoOlustur(gorevli,
            new Gonderici(musteri.getAd(), musteri.getTelefon()),
            new Alici("TK Mağaza İade Birimi", "0000000000", "Malatya Merkez TK Mağaza İade Birimi"),
            "İade " + siparis.getNumara() + ": " + i.ozet(), i.agirlik(), i.paket());
        i.kabulEt(kargo.getTakipNumarasi());
        sistem.yonetim().kaydet(gorevli.getAd(), i.getNumara() + " · Dönüş kargosu oluşturuldu");
        kargo.cikisSec(sistem.kargoBul(siparis.getTakipNumarasi()).varisSubesi());
        bildirimler.add(new Bildirim(musteri.getTelefon(), i.getNumara()
            + " teslim alındı. Dönüş takip bağlantısı: " + new TakipBaglantisi().olustur(kargo.getTakipNumarasi())
            + ". Takip kodu: " + kargo.getTakipKodu()));
        return kargo;
    }

    void iadeReddet(Gorevli gorevli, String numara) {
        if (gorevli == null) throw new IllegalArgumentException("Görevli gerekli.");
        IadeTalebi talep = iadeBul(numara);
        if (talep.getDurum() != IadeDurumu.BEKLIYOR) throw new IllegalStateException("İade onay beklemiyor.");
        talep.reddet();
        sistem.yonetim().kaydet(gorevli.getAd(), numara + " reddedildi");
        for (SepetKalemi kalem : talep.kalemler()) {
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

    GonderiTalebi gonderiTalebiOlustur(Hesap gonderici, Hesap alici, Urun urun, int adet,
                                              String adres, OdemeTipi odemeTipi, Paket paket, int sonrakiGonderi) {
        sistem.musteriKontrol(gonderici);
        sistem.musteriKontrol(alici);
        if (gonderici == alici) throw new IllegalArgumentException("Kendinize kargo gönderemezsiniz.");
        if (odemeTipi == null) throw new IllegalArgumentException("Ödeyecek kişiyi seçin.");
        if (adres == null) adres = "";
        if (!adres.isBlank()) Adres.ayir(adres);
        if (urun == null || !sistem.urunKayitli(urun) || adet < 1) {
            throw new IllegalArgumentException("Envanterden geçerli ürün ve adet seçin.");
        }
        if (gonderici.gonderilebilirAdet(urun) < adet) {
            throw new IllegalArgumentException("Adet envanteri veya paket sınırını aşıyor.");
        }
        paket.zamanKontrol();
        int ucret = sistem.tarife().hesapla(urun.getAgirlikKg() * adet, paket);
        GonderiTalebi talep = new GonderiTalebi("G-" + sonrakiGonderi, gonderici, alici,
            adres.trim(), urun, adet, odemeTipi, ucret);
        talep.paketSec(paket);
        if (odemeTipi == OdemeTipi.GONDERICI) {
            gonderici.odemeYap(ucret, talep.getNumara() + " kargo ücreti");
        }
        gonderici.envanterdenCikar(urun, adet);
        gonderiler.put(talep.getNumara(), talep);
        bildirimler.add(new Bildirim(alici.getTelefon(), talep.getNumara() + ": " + urun.getAd()
            + " x" + adet + " gönderisi. " + talep.getDurum().getBaslik()
            + ". Ücret: " + ucret + " TL (" + odemeTipi.getBaslik() + ")."));
        return talep;
    }

    List<GonderiTalebi> getGonderiler() { return List.copyOf(gonderiler.values()); }

    List<GonderiTalebi> getGonderiler(Hesap hesap) {
        sistem.musteriKontrol(hesap);
        return gonderiler.values().stream()
            .filter(talep -> talep.getGonderici() == hesap || talep.getAlici() == hesap).toList();
    }

    void aliciOnayla(Hesap alici, String numara) {
        aliciOnayla(alici, numara, gonderiBul(numara).getAdres());
    }

    void aliciOnayla(Hesap alici, String numara, String adres) {
        GonderiTalebi talep = gonderiBul(numara);
        if (talep.getAlici() != alici) throw new IllegalArgumentException("Bu gönderi size ait değil.");
        if (talep.getDurum() != GonderiDurumu.ALICI_ONAYI) throw new IllegalStateException("Alıcı onayı bekleyen gönderi yok.");
        Adres.ayir(adres);
        if (talep.getOdemeTipi() == OdemeTipi.ALICI)
            alici.odemeYap(talep.getUcret(), talep.getNumara() + " karşı ödemeli kargo");
        talep.aliciOnayla(adres.strip());
        bildirimler.add(new Bildirim(talep.getGonderici().getTelefon(), talep.getNumara() + " alıcı tarafından onaylandı."));
    }

    void aliciReddet(Hesap alici, String numara) {
        GonderiTalebi talep = gonderiBul(numara);
        if (talep.getAlici() != alici) throw new IllegalArgumentException("Bu gönderi size ait değil.");
        if (talep.getDurum() != GonderiDurumu.ALICI_ONAYI) throw new IllegalStateException("Alıcı onayı bekleyen gönderi yok.");
        if (talep.getOdemeTipi() == OdemeTipi.GONDERICI)
            talep.getGonderici().paraYukle(talep.getUcret(), numara + " kargo iadesi");
        talep.reddet();
        talep.getGonderici().envantereEkle(talep.getUrun(), talep.getAdet());
        bildirimler.add(new Bildirim(talep.getGonderici().getTelefon(), talep.getNumara() + " alıcı tarafından reddedildi. Ürün envantere döndü."));
    }

    Kargo gonderiKabulEt(Gorevli gorevli, String numara) {
        GonderiTalebi talep = gonderiBul(numara);
        if (talep.getDurum() != GonderiDurumu.GOREVLI_ONAYI) throw new IllegalStateException("Gönderi görevli onayında değil.");
        sistem.raflar().yerKontrol(Sube.MERKEZ);
        Kargo kargo = sistem.kargoOlustur(gorevli,
            new Gonderici(talep.getGonderici().getAd(), talep.getGonderici().getTelefon()),
            new Alici(talep.getAlici().getAd(), talep.getAlici().getTelefon(), talep.getAdres()),
            talep.getUrunAdi() + " x" + talep.getAdet(), talep.getUrun().getAgirlikKg() * talep.getAdet());
        kargo.fiyatlandir(talep.getPaket(), talep.getUcret(), talep.getTarih());
        talep.kabulEt(kargo.getTakipNumarasi());
        sistem.yonetim().kaydet(gorevli.getAd(), numara + " onaylandı");
        kargo.ilerlet(sistem.getRota(kargo));
        kargo.zimmetKaydet("Depoya alındı",gorevli.getAd());
        String baglanti = new TakipBaglantisi().olustur(kargo.getTakipNumarasi());
        bildirimler.add(new Bildirim(talep.getAlici().getTelefon(), talep.getNumara() + " kabul edildi. Takip bağlantısı: "
            + baglanti + ". Takip kodu: " + kargo.getTakipKodu() + ". Teslimat kodu: " + kargo.getTeslimKodu()));
        bildirimler.add(new Bildirim(talep.getGonderici().getTelefon(), talep.getNumara() + " kabul edildi. Takip bağlantısı: "
            + baglanti + ". Takip kodu: " + kargo.getTakipKodu()));
        return kargo;
    }

    void gonderiReddet(Gorevli gorevli, String numara) {
        if (gorevli == null) throw new IllegalArgumentException("Görevli gerekli.");
        GonderiTalebi talep = gonderiBul(numara);
        if (talep.getDurum() != GonderiDurumu.GOREVLI_ONAYI) throw new IllegalStateException("Gönderi görevli onayında değil.");
        Hesap odeyen = talep.getOdemeTipi() == OdemeTipi.GONDERICI ? talep.getGonderici() : talep.getAlici();
        odeyen.paraYukle(talep.getUcret(), talep.getNumara() + " kargo iadesi");
        talep.reddet();
        sistem.yonetim().kaydet(gorevli.getAd(), numara + " reddedildi");
        talep.getGonderici().envantereEkle(talep.getUrun(), talep.getAdet());
        bildirimler.add(new Bildirim(talep.getGonderici().getTelefon(), talep.getNumara() + " görevli tarafından reddedildi. Ürün ve ücret iade edildi."));
        bildirimler.add(new Bildirim(talep.getAlici().getTelefon(), talep.getNumara() + " görevli tarafından reddedildi."));
    }

    private GonderiTalebi gonderiBul(String numara) {
        GonderiTalebi talep = gonderiler.get(numara == null ? "" : numara.trim().toUpperCase());
        if (talep == null) throw new IllegalArgumentException("Gönderi talebi bulunamadı.");
        return talep;
    }

    void stokIade(Siparis siparis) {
        for (SepetKalemi kalem : siparis.getKalemler()) kalem.getUrun().stokDegistir(kalem.getAdet());
    }

    void tekrarSepeteEkle(Hesap h, String no) {
        sistem.musteriKontrol(h);
        Siparis siparis = siparisBul(no);
        if (h != siparis.getHesap()) throw new IllegalArgumentException("Sipariş size ait değil.");
        Sepet kontrol = new Sepet();
        for (SepetKalemi k : h.getSepetKalemleri()) kontrol.ekle(k.getUrun(), k.getAdet());
        for (SepetKalemi k : siparis.getKalemler()) kontrol.ekle(k.getUrun(), k.getAdet());
        for (SepetKalemi k : siparis.getKalemler()) h.sepeteEkle(k.getUrun(), k.getAdet());
        h.tekrarSec(siparis);
    }

    boolean iptalOlur(String takipNo) {
        return takipNo == null || !sistem.olaylar().bekliyor(sistem.kargoBul(takipNo)) && sistem.kargoBul(takipNo).getDurum().transferOncesi();
    }

    void iptalEt(Hesap h, String no) {
        sistem.musteriKontrol(h);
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
        if (takip != null) sistem.kargoBul(takip).iptalEt(h.getAd());
        sistem.yonetim().kaydet(h.getAd(), no + " iptal edildi");
        bildirimler.add(new Bildirim(h.getTelefon(), no + " iptal edildi."));
    }

    boolean iadeUygun(Siparis siparis) {
        return IadeSecimi.liste(sistem,siparis).stream().anyMatch(IadeSecimi::hepsi);
    }

    void teslimAlindi(Kargo kargo, IadeTalebi iade) {
        envantereEkle(kargo.getTakipNumarasi());
        if (iade != null) iadeyiTamamla(iade);
    }

    private void envantereEkle(String takipNumarasi) {
        for (Siparis siparis : siparisler.values()) {
            if (!takipNumarasi.equals(siparis.getTakipNumarasi())) continue;
            for (SepetKalemi kalem : siparis.getKalemler()) {
                siparis.getHesap().envantereEkle(kalem.getUrun(), kalem.getAdet());
            }
        }
        for (GonderiTalebi talep : gonderiler.values()) {
            if (!takipNumarasi.equals(talep.getTakipNumarasi())) continue;
            talep.getAlici().envantereEkle(talep.getUrun(), talep.getAdet());
            talep.teslimEt();
        }
    }

    private void iadeyiTamamla(IadeTalebi iade) {
        Hesap musteri = iade.getSiparis().getHesap();
        if (iade.getIadeTutari() > 0)
            musteri.paraYukle(iade.getIadeTutari(), iade.getNumara() + " tamamlanan iade");
        iade.tamamla();
        for (var k : iade.kalemler()) k.getUrun().stokDegistir(k.getAdet());
        bildirimler.add(new Bildirim(musteri.getTelefon(), iade.getNumara()
            + " tamamlandı. " + iade.getIadeTutari() + " TL cüzdanınıza iade edildi."));
    }

    String geriGonder(String no, boolean basliyor) {
        String sonuc = "";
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
        return sonuc;
    }

    String odemeBilgisi(Kargo kargo) {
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
        if (sistem.iadeKargosuMu(kargo)) odeme = "TK Mağaza (iade kargosu)";
        return odeme;
    }
}
