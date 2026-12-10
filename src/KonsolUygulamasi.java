import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.io.IOException;

public class KonsolUygulamasi {
    private final KargoSistemi sistem;
    private final HesapServisi hesapServisi;
    private final Scanner giris = new Scanner(System.in);
    private final VeriDeposu veriDeposu;
    private final String ilkBaglanti;
    private Hesap aktifHesap;
    private Gorevli gorevli;

    public KonsolUygulamasi(KargoSistemi sistem, HesapServisi hesapServisi) {
        this(sistem, hesapServisi, null, new String[0]);
    }

    public KonsolUygulamasi(KargoSistemi sistem, HesapServisi hesapServisi,
                            VeriDeposu veriDeposu, String[] args) {
        this.sistem = sistem;
        this.hesapServisi = hesapServisi;
        this.veriDeposu = veriDeposu;
        this.ilkBaglanti = args.length == 1 ? args[0] : "";
    }

    public void baslat() {
        if (!ilkBaglanti.isBlank()) girissizTakip(ilkBaglanti);
        while (true) {
            TerminalGorunumu.temizle();
            TerminalGorunumu.anaBaslik("TK KARGO");
            TerminalGorunumu.secenek("01", "Hesap girişi", "Alışveriş ve gönderi işlemleri");
            TerminalGorunumu.secenek("02", "Kargo takip bağlantısı aç", "Hesap gerekmez");
            TerminalGorunumu.secenek("00", "Çıkış", "");
            String secim = sor("\n  Seçim  ›  ");
            if (secim.equals("0") || secim.equals("00")) {
                System.out.println("\n  Görüşmek üzere.\n");
                return;
            }
            if (secim.equals("2") || secim.equals("02")) {
                girissizTakip("");
                bekle();
            } else if (secim.equals("1") || secim.equals("01")) {
                aktifHesap = girisYap();
                if (aktifHesap == null) continue;
                gorevli = new Gorevli(aktifHesap.getAd(), aktifHesap.getTelefon());
                if (musteriMi()) musteriMenusu();
                else anaMenu();
                aktifHesap = null;
            } else {
                TerminalGorunumu.uyari("Geçerli bir seçenek girin.");
                bekle();
            }
        }
    }

    private void kaydet() {
        if (veriDeposu == null) return;
        try {
            veriDeposu.kaydet(new UygulamaVerisi(sistem, hesapServisi));
        } catch (IOException hata) {
            TerminalGorunumu.uyari("Veriler kaydedilemedi: " + hata.getMessage());
        }
    }

    private void musteriMenusu() {
        while (true) {
            TerminalGorunumu.temizle();
            TerminalGorunumu.anaBaslik(aktifHesap.getAd() + " · Müşteri");
            TerminalGorunumu.secenek("01", "Mağaza", "Ürün ara ve seç");
            TerminalGorunumu.secenek("02", "Sepetim", "Sipariş ver");
            TerminalGorunumu.secenek("03", "Siparişlerim", "Takip bağlantısı ve kod");
            TerminalGorunumu.secenek("04", "Envanterim", "Teslim alınan ürünler");
            TerminalGorunumu.secenek("05", "Kargo gönder", "Envanterden ürün seç");
            TerminalGorunumu.secenek("06", "Gönderilerim", "Onay ve takip bilgileri");
            TerminalGorunumu.secenek("07", "Bildirimlerim", sistem.okunmamisBildirimSayisi(aktifHesap) + " okunmamış");
            TerminalGorunumu.secenek("08", "Cüzdanım", "Bakiye ve hareketler");
            TerminalGorunumu.secenek("09", "İadelerim", "İade talebi ve dönüş bağlantısı");
            TerminalGorunumu.secenek("10", "Kargo fişi", "Kendi gönderilerinin fişi");
            TerminalGorunumu.secenek("11", "Teslimat tercihi", "Adrese veya şubeye teslim");
            TerminalGorunumu.secenek("00", "Oturumu kapat", "");
            String secim = sor("\n  Seçim  ›  ");
            try {
                switch (secim) {
                    case "1", "01" -> magaza();
                    case "2", "02" -> sepet();
                    case "3", "03" -> siparisleriListele();
                    case "4", "04" -> envanteriListele();
                    case "5", "05" -> kargoGonder();
                    case "6", "06" -> gonderilerim();
                    case "7", "07" -> bildirimlerim();
                    case "8", "08" -> cuzdanGoster();
                    case "9", "09" -> iadeMenusu();
                    case "10" -> kargoFisi();
                    case "11" -> teslimatTercihiIslemi();
                    case "0", "00" -> { return; }
                    default -> TerminalGorunumu.uyari("Geçerli bir menü numarası girin.");
                }
            } catch (IllegalArgumentException | IllegalStateException hata) {
                TerminalGorunumu.uyari(hata.getMessage());
            } finally {
                kaydet();
            }
            bekle();
        }
    }

    private Hesap girisYap() {
        while (true) {
            TerminalGorunumu.temizle();
            TerminalGorunumu.anaBaslik("HESAP GİRİŞİ");
            String kullaniciAdi = sor("\n  Kullanıcı adı (0: çıkış)  ›  ");
            if (kullaniciAdi.equals("0")) return null;
            String parola = ParolaGirisi.oku("  Parola                    ›  ", giris);
            try {
                Hesap hesap = hesapServisi.girisYap(kullaniciAdi, parola);
                TerminalGorunumu.basari("Şifre doğru. Sisteme yönlendiriliyorsunuz...");
                try {
                    Thread.sleep(2000);
                } catch (InterruptedException hata) {
                    Thread.currentThread().interrupt();
                }
                return hesap;
            } catch (IllegalArgumentException hata) {
                TerminalGorunumu.uyari(hata.getMessage() + " Tekrar deneyin.");
                bekle();
            }
        }
    }

    private void anaMenu() {
        while (true) {
            TerminalGorunumu.temizle();
            TerminalGorunumu.anaBaslik(aktifHesap.getAd() + " · " + aktifHesap.getRol().getBaslik());
            TerminalGorunumu.secenek("01", "Kargolar", "Tüm kayıtlar");
            TerminalGorunumu.secenek("02", "Kargo sorgula", "Takip numarasıyla aç");
            TerminalGorunumu.secenek("03", "Görevli işlemleri", "Yeni kayıt ve durum güncelleme");
            TerminalGorunumu.secenek("00", "Oturumu kapat", "Giriş ekranına dön");
            String secim = sor("\n  Seçim  ›  ");
            try {
                switch (secim) {
                    case "1", "01" -> { kargolariListele(); bekle(); }
                    case "2", "02" -> { takipSorgula(); bekle(); }
                    case "3", "03" -> gorevliMenusu();
                    case "0", "00" -> { return; }
                    default -> { TerminalGorunumu.uyari("Geçerli bir menü numarası girin."); bekle(); }
                }
            } catch (IllegalArgumentException | IllegalStateException hata) {
                TerminalGorunumu.uyari(hata.getMessage());
                bekle();
            } finally {
                kaydet();
            }
        }
    }

    private void gorevliMenusu() {
        while (true) {
            TerminalGorunumu.temizle();
            TerminalGorunumu.anaBaslik("GÖREVLİ PANELİ");
            TerminalGorunumu.secenek("01", "Yeni kargo oluştur", "Gönderici ve alıcı bilgileri");
            TerminalGorunumu.secenek("02", "Durum güncelle", "Kargoyu bir sonraki aşamaya taşı");
            TerminalGorunumu.secenek("03", "Kargoları listele", "Tüm kayıtlar");
            TerminalGorunumu.secenek("05", "Gönderi talepleri", "Müşterilerin kargo istekleri");
            TerminalGorunumu.secenek("07", "İade talepleri", "Onay bekleyen iadeler");
            TerminalGorunumu.secenek("08", "Kargo fişi", "Fişi görüntüle ve kaydet");
            TerminalGorunumu.secenek("09", "Teslimat denemesi", "Teslim edilemedi veya yeniden dağıtım");
            TerminalGorunumu.secenek("10", "Sipariş talepleri", "Mağaza siparişlerini onayla");
            if (aktifHesap.getRol() == HesapRolu.YONETICI) {
                TerminalGorunumu.secenek("04", "Kullanıcı oluştur", "Müşteri veya görevli hesabı");
                TerminalGorunumu.secenek("06", "Bakiye yükle", "Demo cüzdan işlemi");
            }
            TerminalGorunumu.secenek("00", "Ana menü", "");
            String secim = sor("\n  Seçim  ›  ");
            try {
                switch (secim) {
                    case "1", "01" -> kargoOlustur();
                    case "2", "02" -> kargoIlerlet();
                    case "3", "03" -> kargolariListele();
                    case "5", "05" -> gonderiTalepleri();
                    case "7", "07" -> iadeTalepleri();
                    case "8", "08" -> kargoFisi();
                    case "9", "09" -> teslimatDenemesi();
                    case "10" -> siparisTalepleri();
                    case "6", "06" -> {
                        if (aktifHesap.getRol() == HesapRolu.YONETICI) bakiyeYukle();
                        else TerminalGorunumu.uyari("Bu işlem için yönetici girişi gerekli.");
                    }
                    case "4", "04" -> {
                        if (aktifHesap.getRol() == HesapRolu.YONETICI) kullaniciOlustur();
                        else TerminalGorunumu.uyari("Bu işlem için yönetici girişi gerekli.");
                    }
                    case "0", "00" -> { return; }
                    default -> TerminalGorunumu.uyari("Geçerli bir menü numarası girin.");
                }
            } catch (IllegalArgumentException | IllegalStateException hata) {
                TerminalGorunumu.uyari(hata.getMessage());
            } finally {
                kaydet();
            }
            bekle();
        }
    }

    private boolean musteriMi() { return aktifHesap.getRol() == HesapRolu.MUSTERI; }

    private void erisimUyarisi() { TerminalGorunumu.uyari("Bu işlem için müşteri girişi gerekli."); }

    private void magaza() {
        while (true) {
            TerminalGorunumu.bolum("TK MAĞAZA");
            String arama = sor("  Ürün adıyla ara (0: geri, boş: tümü)  ›  ");
            if (arama.equals("0")) return;
            List<Urun> bulunanlar = sistem.urunAra(arama);
            if (bulunanlar.isEmpty()) {
                TerminalGorunumu.uyari("Ürün bulunamadı.");
                continue;
            }
            for (Urun urun : bulunanlar) {
                System.out.println("  " + urun.getId() + "  " + urun.getAd() + "  ·  " + urun.getFiyat()
                    + " TL  ·  " + urun.getAgirlikKg() + " kg");
            }
            String secim = sor("  Sepete eklenecek ürün numarası (0: yeniden ara)  ›  ");
            if (secim.equals("0")) continue;
            Urun urun = sistem.getUrunler().stream()
                .filter(kayit -> String.valueOf(kayit.getId()).equals(secim) && bulunanlar.contains(kayit))
                .findFirst().orElse(null);
            if (urun == null) {
                TerminalGorunumu.uyari("Listeden bir ürün numarası seçin.");
                continue;
            }
            int adet = adetSor("  Adet (0: iptal)  ›  ");
            if (adet == 0) continue;
            try {
                aktifHesap.sepeteEkle(urun, adet);
                TerminalGorunumu.basari(urun.getAd() + " x" + adet + " sepete eklendi.");
                System.out.println("  Sepet toplamı: " + aktifHesap.getSepetGenelToplam() + " TL");
            } catch (IllegalArgumentException hata) {
                TerminalGorunumu.uyari(hata.getMessage());
            }
        }
    }

    private void sepet() {
        while (true) {
            TerminalGorunumu.bolum("SEPETİM");
            if (aktifHesap.sepetBosMu()) {
                System.out.println("  Sepetiniz boş.");
                return;
            }
            for (SepetKalemi kalem : aktifHesap.getSepetKalemleri()) {
                System.out.println("  " + kalem.getUrun().getId() + "  " + kalem.getUrun().getAd()
                    + " x" + kalem.getAdet() + "  ·  " + kalem.getTutar() + " TL");
            }
            System.out.println("  Ürünler: " + aktifHesap.getSepetUrunTutari() + " TL  ·  Ağırlık: "
                + aktifHesap.getSepetAgirligi() + " kg  ·  Tahmini kargo: " + aktifHesap.getSepetKargoUcreti() + " TL");
            System.out.println("  Genel toplam: " + aktifHesap.getSepetGenelToplam() + " TL  ·  Bakiye: "
                + aktifHesap.getBakiye() + " TL");
            String secim = sor("  [1] Siparişi tamamla  [2] Ürün çıkar  [0] Geri  ›  ");
            if (secim.equals("0")) return;
            if (secim.equals("2")) {
                String id = sor("  Çıkarılacak ürün numarası  ›  ");
                for (SepetKalemi kalem : aktifHesap.getSepetKalemleri()) {
                    if (String.valueOf(kalem.getUrun().getId()).equals(id)) aktifHesap.sepettenCikar(kalem.getUrun());
                }
                continue;
            }
            if (!secim.equals("1")) {
                TerminalGorunumu.uyari("Geçerli bir seçenek girin.");
                continue;
            }
            String adres = adresSor();
            if (adres == null) return;
            if (!sor("  " + aktifHesap.getSepetGenelToplam() + " TL ödenecek. Onaylıyor musunuz? [E/H]  ›  ").equalsIgnoreCase("E")) continue;
            try {
                Siparis siparis = sistem.sepettenSiparisOlustur(aktifHesap, adres);
                TerminalGorunumu.basari("Sipariş alındı: " + siparis.getNumara() + ". Görevli onayı bekleniyor.");
                return;
            } catch (IllegalArgumentException hata) {
                TerminalGorunumu.uyari(hata.getMessage());
            }
        }
    }

    private void siparisleriListele() {
        TerminalGorunumu.bolum("SİPARİŞLERİM");
        if (sistem.getSiparisler(aktifHesap).isEmpty()) System.out.println("  Henüz siparişiniz yok.");
        for (Siparis siparis : sistem.getSiparisler(aktifHesap)) {
            System.out.println("  " + siparis.getNumara() + "  " + siparis.getOzet() + "  ·  "
                + siparis.getGenelToplam() + " TL  ·  " + siparis.getDurum().getBaslik());
            if (siparis.getTakipNumarasi() != null) {
                System.out.println("      " + sistem.takipBilgisi(aktifHesap, siparis.getTakipNumarasi()));
            }
        }
        System.out.println("  Bildirimlerim menüsünde " + sistem.okunmamisBildirimSayisi(aktifHesap) + " okunmamış bildirim var.");
    }

    private void siparisTalepleri() {
        TerminalGorunumu.bolum("SİPARİŞ TALEPLERİ");
        boolean bekleyen = false;
        for (Siparis siparis : sistem.getSiparisler()) {
            if (siparis.getDurum() != SiparisDurumu.BEKLIYOR) continue;
            bekleyen = true;
            System.out.println("  " + siparis.getNumara() + "  " + siparis.getAlici().getAd()
                + "  ·  " + siparis.getOzet() + "  ·  " + siparis.getGenelToplam() + " TL");
        }
        if (!bekleyen) {
            System.out.println("  Bekleyen sipariş yok.");
            return;
        }
        String numara = sor("  İşlem yapılacak sipariş no (0: geri)  ›  ");
        if (numara.equals("0")) return;
        String karar = sor("  [E] Kabul et  [H] Reddet  ›  ");
        if (karar.equalsIgnoreCase("E")) {
            Kargo kargo = sistem.siparisKabulEt(gorevli, numara);
            TerminalGorunumu.basari("Kargo oluşturuldu: " + new TakipBaglantisi().olustur(kargo.getTakipNumarasi()));
        } else if (karar.equalsIgnoreCase("H")) {
            sistem.siparisReddet(gorevli, numara);
            TerminalGorunumu.basari("Sipariş reddedildi; ücret müşterinin cüzdanına döndü.");
        } else TerminalGorunumu.uyari("E veya H girin.");
    }

    private void bildirimlerim() {
        TerminalGorunumu.bolum("BİLDİRİMLERİM");
        List<Bildirim> liste = sistem.bildirimleriGetir(aktifHesap);
        if (liste.isEmpty()) {
            System.out.println("  Henüz bildirim yok.");
            return;
        }
        for (int i = 0; i < liste.size(); i++) {
            Bildirim bildirim = liste.get(i);
            String isaret = bildirim.okunduMu() ? "  " : "● ";
            System.out.println("  " + (i + 1) + " " + isaret + bildirim.getZaman() + "  " + bildirim.getMesaj());
        }
        String secim = sor("\n  Okundu işaretle: numara, T: tümü, 0: geri  ›  ");
        if (secim.equalsIgnoreCase("T")) sistem.tumBildirimleriOku(aktifHesap);
        else if (!secim.equals("0")) {
            try { sistem.bildirimiOku(aktifHesap, Integer.parseInt(secim)); }
            catch (NumberFormatException hata) { throw new IllegalArgumentException("Bildirim numarası geçersiz."); }
        }
    }

    private void envanteriListele() {
        TerminalGorunumu.bolum("ENVANTERİM");
        Map<Urun, Integer> urunler = aktifHesap.getEnvanterUrunleri();
        if (urunler.isEmpty()) System.out.println("  Teslim alınmış ürününüz yok.");
        for (Map.Entry<Urun, Integer> kayit : urunler.entrySet()) {
            System.out.println("  " + kayit.getKey().getId() + "  " + kayit.getKey().getAd()
                + "  ·  " + kayit.getValue() + " adet  ·  " + kayit.getKey().getAgirlikKg() + " kg/adet");
        }
    }

    private void kargoGonder() {
        if (aktifHesap.getEnvanterUrunleri().isEmpty()) {
            TerminalGorunumu.uyari("Gönderebileceğiniz ürün yok. Satın aldığınız ürün teslim edilince envantere geçer.");
            return;
        }
        envanteriListele();
        String id = sor("  Gönderilecek ürün numarası (0: geri)  ›  ");
        if (id.equals("0")) return;
        Urun urun = sistem.getUrunler().stream()
            .filter(kayit -> String.valueOf(kayit.getId()).equals(id)).findFirst().orElse(null);
        if (urun == null || aktifHesap.getEnvanterAdet(urun) == 0) {
            TerminalGorunumu.uyari("Bu ürün envanterinizde yok.");
            return;
        }
        int adet = adetSor("  Adet (0: geri)  ›  ");
        if (adet == 0) return;
        String kullaniciAdi = sor("  Alıcının kullanıcı adı (0: geri)  ›  ");
        if (kullaniciAdi.equals("0")) return;
        Hesap alici = hesapServisi.musteriBul(kullaniciAdi);
        String adres = adresSor();
        if (adres == null) return;
        String secim = sor("  Ücreti kim ödeyecek? [1] Ben  [2] Alıcı  ›  ");
        OdemeTipi tip = secim.equals("1") ? OdemeTipi.GONDERICI
            : secim.equals("2") ? OdemeTipi.ALICI : null;
        if (tip == null) {
            TerminalGorunumu.uyari("Ödeme seçimi geçersiz.");
            return;
        }
        int ucret = new UcretHesaplayici().hesapla(urun.getAgirlikKg() * adet);
        System.out.println("  " + urun.getAd() + " x" + adet + "  →  " + alici.getAd()
            + "  ·  Kargo: " + ucret + " TL  ·  " + tip.getBaslik());
        if (!sor("  Gönderi talebi oluşturulsun mu? [E/H]  ›  ").equalsIgnoreCase("E")) return;
        GonderiTalebi talep = sistem.gonderiTalebiOlustur(aktifHesap, alici, urun, adet, adres, tip);
        TerminalGorunumu.basari(talep.getNumara() + " oluşturuldu. " + talep.getDurum().getBaslik());
    }

    private void gonderilerim() {
        TerminalGorunumu.bolum("GÖNDERİLERİM");
        if (sistem.getGonderiler(aktifHesap).isEmpty()) {
            System.out.println("  Henüz gönderiniz yok.");
            return;
        }
        boolean onayBekleyen = false;
        for (GonderiTalebi talep : sistem.getGonderiler(aktifHesap)) {
            String yon = talep.getGonderici() == aktifHesap ? "Gönderilen" : "Gelen";
            System.out.println("  " + talep.getNumara() + "  " + yon + "  ·  " + talep.getUrun().getAd()
                + " x" + talep.getAdet() + "  ·  " + talep.getDurum().getBaslik());
            if (talep.getTakipNumarasi() != null) {
                System.out.println("      " + sistem.takipBilgisi(aktifHesap, talep.getTakipNumarasi()));
            }
            if (talep.getAlici() == aktifHesap && talep.getDurum() == GonderiDurumu.ALICI_ONAYI) onayBekleyen = true;
        }
        if (!onayBekleyen) return;
        String numara = sor("  Onaylanacak/reddedilecek gelen gönderi no (0: geri)  ›  ");
        if (numara.equals("0")) return;
        String karar = sor("  [E] Onayla ve öde  [H] Reddet  ›  ");
        if (karar.equalsIgnoreCase("E")) sistem.aliciOnayla(aktifHesap, numara);
        else if (karar.equalsIgnoreCase("H")) sistem.aliciReddet(aktifHesap, numara);
        else TerminalGorunumu.uyari("E veya H girin.");
    }

    private void cuzdanGoster() {
        TerminalGorunumu.bolum("CÜZDANIM");
        System.out.println("  Demo bakiye: " + aktifHesap.getBakiye() + " TL");
        for (ParaHareketi hareket : aktifHesap.getParaHareketleri()) {
            System.out.println("  " + hareket.getZaman() + "  " + hareket.getAciklama()
                + "  " + (hareket.getTutar() > 0 ? "+" : "") + hareket.getTutar() + " TL");
        }
    }

    private void gonderiTalepleri() {
        TerminalGorunumu.bolum("GÖNDERİ TALEPLERİ");
        boolean bekleyen = false;
        for (GonderiTalebi talep : sistem.getGonderiler()) {
            if (talep.getDurum() != GonderiDurumu.GOREVLI_ONAYI) continue;
            bekleyen = true;
            System.out.println("  " + talep.getNumara() + "  " + talep.getGonderici().getAd()
                + " → " + talep.getAlici().getAd() + "  ·  " + talep.getDurum().getBaslik());
        }
        if (!bekleyen) {
            System.out.println("  Görevli onayı bekleyen gönderi yok.");
            return;
        }
        String numara = sor("  İşlem yapılacak gönderi no (0: geri)  ›  ");
        if (numara.equals("0")) return;
        String karar = sor("  [E] Kabul et  [H] Reddet  ›  ");
        if (karar.equalsIgnoreCase("E")) {
            Kargo kargo = sistem.gonderiKabulEt(gorevli, numara);
            TerminalGorunumu.basari("Kargo oluşturuldu: " + new TakipBaglantisi().olustur(kargo.getTakipNumarasi()));
        } else if (karar.equalsIgnoreCase("H")) {
            sistem.gonderiReddet(gorevli, numara);
            TerminalGorunumu.basari("Gönderi reddedildi; ürün ve ücret iade edildi.");
        } else TerminalGorunumu.uyari("E veya H girin.");
    }

    private void kargoFisi() {
        TerminalGorunumu.bolum("KARGO FİŞİ");
        List<Kargo> kargolar = musteriMi() ? List.of() : sistem.kargolariGetir(aktifHesap);
        if (kargolar.isEmpty() && !musteriMi()) {
            System.out.println("  Fişi gösterilecek kargo yok.");
            return;
        }
        for (int i = 0; i < kargolar.size(); i++) {
            Kargo kargo = kargolar.get(i);
            System.out.println("  " + (i + 1) + "  " + kargo.getTakipNumarasi() + "  " + kargo.getIcerik());
        }
        String secim = sor(musteriMi() ? "  Takip bağlantısı veya numarası (0: geri)  ›  "
            : "  Kargo seçin veya takip numarası yazın (0: geri)  ›  ");
        if (secim.equals("0")) return;
        String numara = secim;
        try {
            int sira = Integer.parseInt(secim);
            if (sira >= 1 && sira <= kargolar.size()) numara = kargolar.get(sira - 1).getTakipNumarasi();
        } catch (NumberFormatException hata) {
            numara = secim;
        }
        if (musteriMi()) numara = new TakipBaglantisi().numara(numara);
        String kod = musteriMi() ? sor("  6 haneli takip doğrulama kodu  ›  ") : "";
        String fis = sistem.fisMetni(aktifHesap, numara, kod);
        System.out.println("\n" + fis);
        if (sor("  Fiş .txt dosyasına kaydedilsin mi? [E/H]  ›  ").equalsIgnoreCase("E")) {
            try {
                String yol = new KargoFisi().kaydet(numara.trim().toUpperCase(), fis).toString();
                TerminalGorunumu.basari("Fiş kaydedildi: " + yol);
            } catch (IOException hata) {
                TerminalGorunumu.uyari("Fiş kaydedilemedi: " + hata.getMessage());
            }
        }
    }

    private void iadeMenusu() {
        TerminalGorunumu.bolum("İADELERİM");
        for (IadeTalebi talep : sistem.getIadeler(aktifHesap)) {
            System.out.println("  " + talep.getNumara() + "  ·  " + talep.getSiparis().getNumara()
                + "  ·  " + talep.getDurum().getBaslik());
            if (talep.getTakipNumarasi() != null) {
                System.out.println("      " + sistem.takipBilgisi(aktifHesap, talep.getTakipNumarasi()));
            }
        }
        System.out.println("  Teslim edilmiş siparişler:");
        for (Siparis siparis : sistem.getSiparisler(aktifHesap)) {
            if (siparis.getTakipNumarasi() != null
                    && sistem.kargoBul(siparis.getTakipNumarasi()).getDurum() == KargoDurumu.TESLIM_EDILDI) {
                System.out.println("  " + siparis.getNumara() + "  " + siparis.getOzet()
                    + "  ·  İade tutarı: " + siparis.getGenelToplam() + " TL");
            }
        }
        String numara = sor("  İade edilecek sipariş numarası (0: geri)  ›  ");
        if (numara.equals("0")) return;
        System.out.println("  Neden: [1] Hasarlı ürün  [2] Yanlış ürün  [3] Beklentiyi karşılamadı  [4] Diğer");
        String secim = sor("  Seçim  ›  ");
        String neden = switch (secim) {
            case "1" -> "Hasarlı ürün";
            case "2" -> "Yanlış ürün";
            case "3" -> "Beklentiyi karşılamadı";
            case "4" -> sor("  İade nedeni  ›  ");
            default -> "";
        };
        if (neden.isBlank()) {
            TerminalGorunumu.uyari("Geçerli iade nedeni seçin.");
            return;
        }
        if (!sor("  İade talebi oluşturulsun mu? [E/H]  ›  ").equalsIgnoreCase("E")) return;
        IadeTalebi talep = sistem.iadeTalebiOlustur(aktifHesap, numara, neden);
        TerminalGorunumu.basari(talep.getNumara() + " oluşturuldu. Görevli onayı bekleniyor.");
    }

    private void iadeTalepleri() {
        TerminalGorunumu.bolum("İADE TALEPLERİ");
        boolean bekleyen = false;
        for (IadeTalebi talep : sistem.getIadeler()) {
            if (talep.getDurum() != IadeDurumu.BEKLIYOR) continue;
            bekleyen = true;
            System.out.println("  " + talep.getNumara() + "  " + talep.getSiparis().getHesap().getAd()
                + "  ·  " + talep.getSiparis().getOzet() + "  ·  " + talep.getNeden());
        }
        if (!bekleyen) {
            System.out.println("  Onay bekleyen iade yok.");
            return;
        }
        String numara = sor("  İşlem yapılacak iade no (0: geri)  ›  ");
        if (numara.equals("0")) return;
        String karar = sor("  [E] Kabul et  [H] Reddet  ›  ");
        if (karar.equalsIgnoreCase("E")) {
            Kargo kargo = sistem.iadeKabulEt(gorevli, numara);
            TerminalGorunumu.basari("Dönüş kargosu oluşturuldu: " + new TakipBaglantisi().olustur(kargo.getTakipNumarasi()));
        } else if (karar.equalsIgnoreCase("H")) {
            sistem.iadeReddet(gorevli, numara);
            TerminalGorunumu.basari("İade reddedildi; ürünler envantere döndü.");
        } else TerminalGorunumu.uyari("E veya H girin.");
    }

    private void bakiyeYukle() {
        TerminalGorunumu.bolum("BAKİYE YÜKLE");
        String kullaniciAdi = sor("  Müşteri kullanıcı adı  ›  ");
        int tutar = adetSor("  Yüklenecek tutar (TL)  ›  ");
        if (tutar == 0) return;
        hesapServisi.bakiyeYukle(aktifHesap, kullaniciAdi, tutar);
        TerminalGorunumu.basari(tutar + " TL demo bakiye yüklendi.");
    }

    private int adetSor(String etiket) {
        while (true) {
            String cevap = sor(etiket);
            if (cevap.equals("0")) return 0;
            try {
                int sayi = Integer.parseInt(cevap);
                if (sayi > 0 && sayi <= 10000) return sayi;
            } catch (NumberFormatException hata) {
                TerminalGorunumu.uyari("Pozitif bir sayı girin.");
                continue;
            }
            TerminalGorunumu.uyari("1 ile 10000 arasında sayı girin.");
        }
    }

    private void takipSorgula() {
        TerminalGorunumu.bolum("KARGO TAKİP");
        Kargo kargo = kargoNumarasiSor();
        if (kargo != null) kargoGoster(kargo);
    }

    private void girissizTakip(String ilk) {
        TerminalGorunumu.bolum("GİRİŞSİZ KARGO TAKİP");
        String baglanti = ilk.isBlank() ? sor("  Takip bağlantısı veya numarası (0: geri)  ›  ") : ilk;
        if (baglanti.equals("0")) return;
        for (int deneme = 1; deneme <= 3; deneme++) {
            String kod = sor("  6 haneli doğrulama kodu (0: geri)  ›  ");
            if (kod.equals("0")) return;
            try {
                Kargo kargo = sistem.girissizTakip(baglanti, kod);
                new HalkaAcikTakipGorunumu().goster(kargo, sistem.getRota(kargo));
                return;
            } catch (IllegalArgumentException hata) {
                TerminalGorunumu.uyari(hata.getMessage());
                if (deneme < 3) baglanti = sor("  Bağlantıyı tekrar girin (0: geri)  ›  ");
                if (baglanti.equals("0")) return;
            }
        }
        TerminalGorunumu.uyari("Üç başarısız denemeden sonra açılış ekranına dönüldü.");
    }

    private void teslimatTercihiIslemi() {
        TerminalGorunumu.bolum("TESLİMAT TERCİHİ");
        String baglanti = sor("  Takip bağlantısı veya numarası (0: geri)  ›  ");
        if (baglanti.equals("0")) return;
        String kod = sor("  6 haneli doğrulama kodu (0: geri)  ›  ");
        if (kod.equals("0")) return;
        Kargo kargo = sistem.kargoBul(aktifHesap, new TakipBaglantisi().numara(baglanti), kod);
        System.out.println("  Şu an: " + kargo.getTeslimatTercihi().getBaslik());
        teslimatTercihiSor(kargo, kod);
    }

    private void teslimatTercihiSor(Kargo kargo, String kod) {
        if (!kargo.getAlici().getTelefon().equals(aktifHesap.getTelefon())
                || sistem.iadeKargosuMu(kargo) || kargo.getDurum().ordinal() >= KargoDurumu.DAGITIMDA.ordinal()) return;
        String secim = sor("\n  Teslimat tercihi [1: adrese, 2: şubeden, 0: değiştirme]  ›  ");
        if (secim.equals("0")) return;
        TeslimatTercihi tercih = switch (secim) {
            case "1" -> TeslimatTercihi.ADRESE;
            case "2" -> TeslimatTercihi.SUBEDEN;
            default -> throw new IllegalArgumentException("1, 2 veya 0 girin.");
        };
        sistem.teslimatTercihiDegistir(aktifHesap, kargo.getTakipNumarasi(), kod, tercih);
        TerminalGorunumu.basari("Teslimat tercihi: " + tercih.getBaslik());
    }

    private void kargoIlerlet() {
        TerminalGorunumu.bolum("DURUM GÜNCELLE");
        Kargo kargo = kargoNumarasiSor();
        if (kargo == null) return;
        if (kargo.teslimatBasarisizMi()) {
            TerminalGorunumu.uyari("Önce teslimat denemesi menüsünden yeniden dağıtıma çıkarın.");
            return;
        }
        if (kargo.getDurum() == KargoDurumu.DAGITIMDA && !sistem.iadeKargosuMu(kargo)) {
            while (true) {
                String kod = sor("  " + (kargo.getTeslimatTercihi() == TeslimatTercihi.SUBEDEN
                    ? "Şube teslimat kodu" : "Alıcının 4 haneli teslimat kodu") + " (0: geri)  ›  ");
                if (kod.equals("0")) return;
                try {
                    String teslimAlan = adSor("  Teslim alan kişi (0: geri)  ›  ");
                    if (teslimAlan == null) return;
                    sistem.kargoIlerlet(gorevli, kargo.getTakipNumarasi(), kod, teslimAlan);
                    break;
                } catch (IllegalArgumentException hata) {
                    TerminalGorunumu.uyari(hata.getMessage() + " Tekrar girin.");
                }
            }
        } else {
            sistem.kargoIlerlet(gorevli, kargo.getTakipNumarasi());
        }
        TerminalGorunumu.basari("Kargo " + kargo.getDurum().getBaslik().toLowerCase() + " aşamasına geçti.");
        kargoGoster(kargo);
    }

    private void teslimatDenemesi() {
        TerminalGorunumu.bolum("TESLİMAT DENEMESİ");
        Kargo kargo = kargoNumarasiSor();
        if (kargo == null) return;
        if (kargo.teslimatBasarisizMi()) {
            String cevap = sor("  Yeniden dağıtıma çıkarılsın mı? [E/H]  ›  ");
            if (cevap.equalsIgnoreCase("E")) {
                sistem.yenidenDagitimaCikar(gorevli, kargo.getTakipNumarasi());
                TerminalGorunumu.basari("Kargo yeniden dağıtıma çıkarıldı.");
            }
        } else if (kargo.getDurum() == KargoDurumu.DAGITIMDA
                && kargo.getTeslimatTercihi() == TeslimatTercihi.ADRESE) {
            String neden = sor("  Teslim edilememe nedeni (0: geri)  ›  ");
            if (!neden.equals("0")) {
                sistem.teslimEdilemedi(gorevli, kargo.getTakipNumarasi(), neden);
                TerminalGorunumu.basari("Teslimat denemesi kaydedildi. Müşteriye bildirim gönderildi.");
            }
        } else TerminalGorunumu.uyari("Kargo dağıtım aşamasında değil.");
    }

    private Kargo kargoNumarasiSor() {
        while (true) {
            String numara = sor("  Takip numarası (0: geri)  ›  ");
            if (numara.equals("0")) return null;
            try {
                return sistem.kargoBul(aktifHesap, numara);
            } catch (IllegalArgumentException hata) {
                TerminalGorunumu.uyari(hata.getMessage() + " Tekrar girin.");
            }
        }
    }

    private void kargoOlustur() {
        while (true) {
            TerminalGorunumu.bolum("YENİ KARGO");
            System.out.println(TerminalGorunumu.soluk("  İstediğiniz alanda 0 yazarak işlemi iptal edebilirsiniz.\n"));
            String gondericiAdi = adSor("  Gönderici adı       ›  ");
            if (gondericiAdi == null) return;
            String gondericiTelefonu = telefonSor("  Gönderici telefonu  ›  ");
            if (gondericiTelefonu == null) return;
            String aliciAdi = adSor("  Alıcı adı           ›  ");
            if (aliciAdi == null) return;
            String aliciTelefonu = telefonSor("  Alıcı telefonu      ›  ");
            if (aliciTelefonu == null) return;
            String aliciAdresi = adresSor();
            if (aliciAdresi == null) return;
            String icerik = icerikSor();
            if (icerik == null) return;
            Double agirlikKg = agirlikSor();
            if (agirlikKg == null) return;
            int ucret = new UcretHesaplayici().hesapla(agirlikKg);

            TerminalGorunumu.bolum("KAYIT ÖZETİ");
            System.out.println("  Gönderici adı       " + gondericiAdi);
            System.out.println("  Gönderici telefonu  " + gondericiTelefonu);
            System.out.println("  Alıcı adı           " + aliciAdi);
            System.out.println("  Alıcı telefonu      " + aliciTelefonu);
            System.out.println("  Alıcı adresi        " + aliciAdresi);
            System.out.println("  Kargo içeriği       " + icerik);
            System.out.println("  Ağırlık             " + agirlikKg + " kg");
            System.out.println("  Kargo ücreti        " + ucret + " TL");

            while (true) {
                String cevap = sor("\n  Bilgiler doğru mu?  [E] Kaydet  [H] Baştan gir  [0] İptal  ›  ");
                if (cevap.equalsIgnoreCase("E")) {
                    Kargo kargo = sistem.kargoOlustur(gorevli,
                        new Gonderici(gondericiAdi, gondericiTelefonu),
                        new Alici(aliciAdi, aliciTelefonu, aliciAdresi), icerik, agirlikKg);
                    sistem.kargoKaydiBildir(kargo);
                    TerminalGorunumu.basari("Kargo oluşturuldu. Bağlantı: "
                        + new TakipBaglantisi().olustur(kargo.getTakipNumarasi()));
                    System.out.println("  Teslimat kodu: " + TerminalGorunumu.mavi(kargo.getTeslimKodu())
                        + TerminalGorunumu.soluk("  (alıcıya iletin)"));
                    System.out.println("  Takip doğrulama kodu: " + TerminalGorunumu.mavi(kargo.getTakipKodu())
                        + TerminalGorunumu.soluk("  (alıcıya iletin)"));
                    return;
                }
                if (cevap.equalsIgnoreCase("H")) break;
                if (cevap.equals("0")) {
                    TerminalGorunumu.uyari("Kayıt iptal edildi.");
                    return;
                }
                TerminalGorunumu.uyari("E, H veya 0 girin.");
            }
        }
    }

    private String adSor(String etiket) {
        while (true) {
            String ad = sor(etiket);
            if (ad.equals("0")) return null;
            long harfSayisi = ad.codePoints().filter(Character::isLetter).count();
            if (harfSayisi >= 2 && ad.matches("[\\p{L} -]+")) return ad;
            TerminalGorunumu.uyari("Ad en az 2 harf içermeli; rakam kullanmayın.");
        }
    }

    private String telefonSor(String etiket) {
        while (true) {
            String telefon = sor(etiket);
            if (telefon.equals("0")) return null;
            telefon = telefon.replaceAll("[\\s()-]", "");
            if (telefon.matches("\\+905[0-9]{9}")) telefon = "0" + telefon.substring(3);
            if (telefon.matches("05[0-9]{9}")) return telefon;
            TerminalGorunumu.uyari("05 ile başlayan 11 haneli cep telefonu girin.");
        }
    }

    private String adresSor() {
        while (true) {
            String adres = sor("  Alıcı adresi        ›  ");
            if (adres.equals("0")) return null;
            if (adres.codePoints().filter(Character::isLetter).count() >= 20) return adres;
            TerminalGorunumu.uyari("Adres en az 20 harf içermeli. Mahalle, sokak ve kapı numarasını yazın.");
        }
    }

    private String icerikSor() {
        while (true) {
            String icerik = sor("  Kargo içeriği       ›  ");
            if (icerik.equals("0")) return null;
            if (icerik.length() >= 3 && icerik.codePoints().anyMatch(Character::isLetterOrDigit)) return icerik;
            TerminalGorunumu.uyari("Kargo içeriğini en az 3 karakterle yazın.");
        }
    }

    private Double agirlikSor() {
        while (true) {
            String metin = sor("  Ağırlık (kg)        ›  ");
            if (metin.equals("0")) return null;
            try {
                double agirlik = Double.parseDouble(metin.replace(',', '.'));
                new UcretHesaplayici().hesapla(agirlik);
                return agirlik;
            } catch (IllegalArgumentException hata) {
                TerminalGorunumu.uyari("0 ile 30 kg arasında bir ağırlık girin. Örnek: 1,5");
            }
        }
    }

    private void kullaniciOlustur() {
        TerminalGorunumu.bolum("YENİ KULLANICI");
        String kullaniciAdi = sor("  Kullanıcı adı       ›  ");
        String parola = ParolaGirisi.oku("  Parola              ›  ", giris);
        String ad = sor("  Ad soyad            ›  ");
        String telefon = sor("  Telefon             ›  ");
        String rolSecimi = sor("  Rol [M: müşteri, G: görevli]  ›  ");
        HesapRolu rol = rolSecimi.equalsIgnoreCase("M") ? HesapRolu.MUSTERI
            : rolSecimi.equalsIgnoreCase("G") ? HesapRolu.GOREVLI : null;
        Hesap hesap = hesapServisi.kullaniciOlustur(aktifHesap, kullaniciAdi, parola, ad, telefon, rol);
        TerminalGorunumu.basari(hesap.getAd() + " için " + hesap.getRol().getBaslik().toLowerCase() + " hesabı oluşturuldu.");
    }

    private void kargolariListele() {
        TerminalGorunumu.bolum("KAYITLI KARGOLAR");
        System.out.println(TerminalGorunumu.soluk("  ┌─────────────┬──────────────────────┬────────────────────┐"));
        System.out.println(TerminalGorunumu.soluk("  │ TAKİP NO    │ ALICI                │ DURUM              │"));
        System.out.println(TerminalGorunumu.soluk("  ├─────────────┼──────────────────────┼────────────────────┤"));
        List<Kargo> kargolar = sistem.kargolariGetir(aktifHesap);
        for (Kargo kargo : kargolar) {
            System.out.printf("  │ %-11s │ %-20s │ %-18s │%n", kargo.getTakipNumarasi(),
                kisalt(kargo.getAlici().getAd(), 20), kisalt(kargo.getGorunenDurum(), 18));
        }
        System.out.println(TerminalGorunumu.soluk("  └─────────────┴──────────────────────┴────────────────────┘"));
        System.out.println(TerminalGorunumu.soluk("  Toplam " + kargolar.size() + " kargo"));
        if (aktifHesap.getRol() == HesapRolu.MUSTERI) {
            for (Kargo kargo : kargolar) {
                System.out.println("  " + kargo.getTakipNumarasi() + " takip doğrulama kodu: " + kargo.getTakipKodu());
            }
        }
    }

    private void kargoGoster(Kargo kargo) {
        TerminalGorunumu.bolum("GÖNDERİ DETAYI");
        System.out.println("  " + TerminalGorunumu.soluk("Takip numarası  ") + TerminalGorunumu.mavi(kargo.getTakipNumarasi()));
        System.out.println("  " + TerminalGorunumu.soluk("Gönderici       ") + kargo.getGonderici().getAd());
        System.out.println("  " + TerminalGorunumu.soluk("Alıcı           ") + kargo.getAlici().getAd());
        System.out.println("  " + TerminalGorunumu.soluk("İçerik          ") + kargo.getIcerik());
        System.out.println("  " + TerminalGorunumu.soluk("Ağırlık         ") + kargo.getAgirlikKg() + " kg");
        System.out.println("  " + TerminalGorunumu.soluk("Kargo ücreti    ") + kargo.getUcret() + " TL");
        System.out.println("  " + TerminalGorunumu.soluk("Güncel durum    ") + TerminalGorunumu.yesil(kargo.getGorunenDurum()));
        System.out.println("  " + TerminalGorunumu.soluk("Teslimat türü   ") + kargo.getTeslimatTercihi().getBaslik());
        System.out.println("  " + TerminalGorunumu.soluk("Tahmini teslim  ") + kargo.getTahminiTeslimat());
        if (!kargo.getSubeBeklemeBilgisi().isEmpty()) System.out.println("  "
            + TerminalGorunumu.soluk("Şubede bekleme  ") + kargo.getSubeBeklemeBilgisi());
        if (kargo.getTeslimAlan() != null) System.out.println("  " + TerminalGorunumu.soluk("Teslim alan     ") + kargo.getTeslimAlan());
        if (kargo.getTeslimatDenemesi() > 0) System.out.println("  " + TerminalGorunumu.soluk("Teslimat denemesi  ") + kargo.getTeslimatDenemesi());
        int tamamlanan = kargo.getKonumSirasi() * 5;
        int yuzde = kargo.getKonumSirasi() * 25;
        System.out.println("  " + TerminalGorunumu.soluk("İlerleme        [")
            + TerminalGorunumu.yesil("━".repeat(tamamlanan))
            + TerminalGorunumu.soluk("┄".repeat(20 - tamamlanan) + "]  " + yuzde + "%"));
        TerminalGorunumu.bolum("MALATYA İÇİ ROTA");
        List<Konum> rota = sistem.getRota(kargo);
        for (int i = 0; i < rota.size(); i++) {
            String isaret = i < kargo.getKonumSirasi() ? TerminalGorunumu.yesil("●") :
                i == kargo.getKonumSirasi() ? TerminalGorunumu.mavi("◆") : TerminalGorunumu.soluk("○");
            String ek = i == kargo.getKonumSirasi() ? TerminalGorunumu.mavi("  ← ARAÇ BURADA") : "";
            System.out.println("  " + isaret + "  " + rota.get(i).getAd() + ek);
            if (i < rota.size() - 1) {
                System.out.println("  " + (i < kargo.getKonumSirasi()
                    ? TerminalGorunumu.yesil("┃") : TerminalGorunumu.soluk("┊")));
            }
        }
        TerminalGorunumu.bolum("HAREKET GEÇMİŞİ");
        for (KargoHareketi hareket : kargo.getHareketler()) {
            System.out.println("  " + TerminalGorunumu.soluk(hareket.getZaman())
                + "  " + hareket.getKonum() + "  " + hareket.getDurum().getBaslik()
                + "  " + TerminalGorunumu.soluk(hareket.getAciklama()));
        }
        if (kargo.getDurum() == KargoDurumu.TESLIM_EDILDI) {
            TerminalGorunumu.bolum("TESLİMAT ÖZETİ");
            System.out.println("  Teslim zamanı : " + kargo.getTeslimZamani());
            System.out.println("  Teslim alan   : " + kargo.getTeslimAlan());
            System.out.println("  Teslimat türü : " + kargo.getTeslimatTercihi().getBaslik());
            System.out.println("  Deneme sayısı : " + (kargo.getTeslimatDenemesi() + 1));
        }
    }

    private String kisalt(String metin, int uzunluk) {
        return metin.length() <= uzunluk ? metin : metin.substring(0, uzunluk - 1) + "…";
    }

    private void bekle() {
        if (TerminalGorunumu.etkilesimli()) sor("\n  Menüye dönmek için Enter'a basın  ›  ");
    }

    private String sor(String metin) {
        if (System.console() != null) {
            String cevap = System.console().readLine("%s", metin);
            return cevap == null ? "0" : cevap.trim();
        }
        System.out.print(metin);
        return giris.hasNextLine() ? giris.nextLine().trim() : "0";
    }
}
