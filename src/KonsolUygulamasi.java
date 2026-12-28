import java.io.IOException;
import java.util.List;

public class KonsolUygulamasi {
    private final String ilkBaglanti;
    private final KonsolOturumu oturum;
    private final KonsolMagaza alisveris;
    private final KonsolKargo kargolar;
    private final KonsolHesap hesapMenusu;
    private final KonsolYonetim yonetim;

    public KonsolUygulamasi(KargoSistemi sistem, HesapServisi hesapServisi) {
        this(sistem, hesapServisi, null, new String[0]);
    }

    public KonsolUygulamasi(KargoSistemi sistem, HesapServisi hesapServisi,
                            VeriDeposu veriDeposu, String[] args) {
        oturum = new KonsolOturumu(sistem, hesapServisi, veriDeposu);
        alisveris = new KonsolMagaza(oturum);
        kargolar = new KonsolKargo(oturum);
        hesapMenusu = new KonsolHesap(oturum, kargolar);
        yonetim = new KonsolYonetim(oturum);
        ilkBaglanti = ilkBaglantiBul(args);
    }

    private String ilkBaglantiBul(String[] args) {
        for (String arg : args) {
            if (!java.util.Set.of("--sunum","--bulut","--yerel").contains(arg)) return arg;
        }
        return "";
    }

    public void baslat() {
        if (!ilkBaglanti.isBlank()) kargolar.girissizTakip(ilkBaglanti);
        while (true) {
            if (!oturum.yenile()) return;
            TerminalGorunumu.temizle();
            TerminalGorunumu.anaBaslik("TK KARGO");
            TerminalGorunumu.secenek("01", "Hesap girişi", "Alışveriş ve gönderi işlemleri");
            TerminalGorunumu.secenek("02", "Kargo takip bağlantısı aç", "Hesap gerekmez");
            TerminalGorunumu.secenek("00", "Çıkış", "");
            String secim = oturum.sor("\n  Seçim  ›  ");
            if (secim.equals("0") || secim.equals("00")) {
                System.out.println("\n  Görüşmek üzere.\n");
                return;
            }
            if (secim.equals("2") || secim.equals("02")) {
                kargolar.girissizTakip("");
                oturum.bekle();
            } else if (secim.matches("(?i)(takip/)?TK-[0-9]+")) {
                kargolar.girissizTakip(secim);
                oturum.bekle();
            } else if (secim.equals("1") || secim.equals("01")) {
                Hesap hesap = girisYap();
                if (hesap == null) continue;
                oturum.girisYap(hesap);
                switch (hesap.getRol()) {
                    case MUSTERI -> musteriMenusu();
                    case KURYE -> kuryeMenusu();
                    case GOREVLI, YONETICI -> anaMenu();
                }
                oturum.cikisYap();
            } else {
                TerminalGorunumu.uyari("Geçerli bir seçenek girin.");
                oturum.bekle();
            }
        }
    }

    private void musteriMenusu() {
        while (true) {
            if (!oturum.yenile()) return;
            TerminalGorunumu.temizle();
            TerminalGorunumu.anaBaslik(oturum.hesap().getAd() + " · Müşteri");
            TerminalGorunumu.secenek("01", "Mağaza", "Ürün ara ve seç");
            TerminalGorunumu.secenek("02", "Sepetim", "Sipariş ver");
            TerminalGorunumu.secenek("03", "Siparişlerim", "Takip bağlantısı ve kod");
            TerminalGorunumu.secenek("04", "Envanterim", "Teslim alınan ürünler");
            TerminalGorunumu.secenek("05", "Kargo gönder", "Envanterden ürün seç");
            TerminalGorunumu.secenek("06", "Gönderilerim", "Onay ve takip bilgileri");
            TerminalGorunumu.secenek(
                    "07",
                    "Bildirimlerim",
                    oturum.sistem().okunmamisBildirimSayisi(oturum.hesap()) + " okunmamış");
            TerminalGorunumu.secenek("08", "Cüzdanım", "Bakiye ve hareketler");
            TerminalGorunumu.secenek("09", "İadelerim", "İade talebi ve dönüş bağlantısı");
            TerminalGorunumu.secenek("10", "Kargo fişi", "Kendi gönderilerinin fişi");
            TerminalGorunumu.secenek("11", "Teslimat tercihi", "Adrese veya şubeye teslim");
            TerminalGorunumu.secenek("12", "Hesabım ve destek", "Profil, adresler ve favoriler");
            TerminalGorunumu.secenek(
                    "13", "Sipariş işlemleri", "İptal, tekrar al, randevu ve puan");
            TerminalGorunumu.secenek("14", "Operasyon", "Teklif, alım, dolap, mesajlar");
            TerminalGorunumu.secenek("00", "Oturumu kapat", "");
            String secim = oturum.sor("\n  Seçim  ›  ");
            try {
                switch (secim) {
                    case "1", "01" -> alisveris.magaza();
                    case "2", "02" -> alisveris.sepet();
                    case "3", "03" -> alisveris.siparisleriListele();
                    case "4", "04" -> alisveris.envanteriListele();
                    case "5", "05" -> alisveris.kargoGonder();
                    case "6", "06" -> alisveris.gonderilerim();
                    case "7", "07" -> hesapMenusu.bildirimlerim();
                    case "8", "08" -> alisveris.cuzdanGoster();
                    case "9", "09" -> alisveris.iadeMenusu();
                    case "10" -> kargolar.kargoFisi();
                    case "11" -> kargolar.teslimatTercihiIslemi();
                    case "12" -> hesapMenusu.hesabim();
                    case "13" -> alisveris.siparisIslemleri();
                    case "14" -> operasyon();
                    case "0", "00" -> { return; }
                    default -> TerminalGorunumu.uyari("Geçerli bir menü numarası girin.");
                }
            } catch (IllegalArgumentException | IllegalStateException hata) {
                TerminalGorunumu.uyari(hata.getMessage());
            } finally {
                oturum.kaydet();
            }
            oturum.bekle();
        }
    }

    private Hesap girisYap() {
        while (true) {
            TerminalGorunumu.temizle();
            TerminalGorunumu.anaBaslik("HESAP GİRİŞİ");
            String kullaniciAdi = oturum.sor("\n  Kullanıcı adı (0: çıkış)  ›  ");
            if (kullaniciAdi.equals("0")) return null;
            String parola = oturum.parolaSor("  Parola                    ›  ");
            try {
                Hesap hesap = oturum.hesaplar().girisYap(kullaniciAdi, parola);
                TerminalGorunumu.basari("Şifre doğru. Sisteme yönlendiriliyorsunuz...");
                try {
                    if (System.console() != null) Thread.sleep(2000);
                } catch (InterruptedException hata) {
                    Thread.currentThread().interrupt();
                }
                return hesap;
            } catch (IllegalArgumentException hata) {
                TerminalGorunumu.uyari(hata.getMessage() + " Tekrar deneyin.");
                oturum.bekle();
            }
        }
    }

    private void kuryeMenusu() {
        while (true) {
            if (!oturum.yenile()) return;
            Hesap hesap = oturum.hesap();
            KargoSistemi sistem = oturum.sistem();
            try {
                TerminalGorunumu.anaBaslik("KURYE PANELİ  ·  " + hesap.getKurye());
                gorevleriYazdir(sistem, hesap);
                System.out.println("  1 Zimmete al    2 Teslim et    3 Teslim edilemedi"
                    + "    4 Yeniden dağıt    5 Operasyon    0 Çıkış");
                String islem = oturum.sor("  Seçim  ›  ");
                if (islem.equals("0")) return;
                if (islem.equals("5")) {
                    if (operasyon()) return;
                    continue;
                }
                if (!islem.matches("[1-4]")) continue;
                String barkod = oturum.sor("  Takip no veya barkod  ›  ");
                Kargo k = sistem.gorevBul(hesap, barkod);
                String no = k.getTakipNumarasi();
                switch (islem) {
                    case "1" -> sistem.zimmetAl(hesap, no);
                    case "2" -> {
                        String kod =
                                sistem.iadeKargosuMu(k) ? null : oturum.sor("  Teslimat kodu  ›  ");
                        String alan = oturum.adSor("  Teslim alan kişi (0: geri)  ›  ");
                        if (alan == null) continue;
                        sistem.kuryeTeslimEt(hesap, no, kod, alan);
                    }
                    case "3" ->
                            sistem.kuryeTeslimEdemedi(
                                    hesap, no, oturum.sor("  Teslim edilememe nedeni  ›  "));
                    case "4" -> sistem.kuryeYenidenDene(hesap, no);
                }
                TerminalGorunumu.basari(no + "  ·  " + k.getGorunenDurum());
                oturum.kaydet();
            } catch (IllegalArgumentException | IllegalStateException hata) {
                TerminalGorunumu.uyari(hata.getMessage());
            }
            oturum.bekle();
        }
    }

    private void gorevleriYazdir(KargoSistemi sistem, Hesap hesap) {
        List<Kargo> gorevler = sistem.gorevler(hesap);
        if (gorevler.isEmpty()) System.out.println("  Açık göreviniz yok.");
        for (Kargo kargo : gorevler) {
            Alici alici = kargo.getAlici();
            System.out.printf("  %s  ·  %s  ·  %s%n",
                kargo.getTakipNumarasi(), kargo.varisSubesi(), kargo.kuryeDurumu());
            System.out.printf("  %s  ·  %s  ·  %s%n",
                alici.getAd(), alici.getAdres(), sistem.dagitim().sira(kargo));
            System.out.printf("  Tahsilat %s TL · %s%n",
                sistem.kasa().tutar(kargo), sistem.dagitim().bilgi(kargo));
        }
    }

    private void depoMenusu() {
        Sube sube = oturum.sec(List.of(Sube.values()));
        while (true) {
            if (!oturum.yenile()) return;
            Depo d = oturum.sistem().depo(oturum.hesap(),sube);
            TerminalGorunumu.bolum(
                    sube
                            + "  ·  "
                            + d.stok().size()
                            + " paket  ·  "
                            + String.format("%.2f kg", d.agirlik()));
            for (Kargo k : oturum.sistem().kargolariGetir())
                if (k.getDurum() == KargoDurumu.HAZIRLANIYOR)
                    System.out.println(
                            "  Kabul    " + k.getTakipNumarasi() + "  ·  Varış " + k.varisSubesi());
            for (Kargo k : d.gelen()) System.out.println("  Gelen    " + k.depoOzeti());
            for (Kargo k : d.stok()) System.out.println("  Depoda   " + k.depoOzeti());
            for (Kargo k : d.sahada()) System.out.println("  Sahada   " + k.depoOzeti());
            System.out.println(
                    "  1 Kabul et   2 Sevk et   3 Depoya al   4 Geri al   5 Zimmet geçmişi   0"
                        + " Geri");
            String islem = oturum.sor("  Seçim  ›  ");
            if (islem.equals("0")) return;
            if (!islem.matches("[1-5]")) continue;
            String no = new TakipBaglantisi().numara(oturum.sor("  Takip no veya barkod  ›  "));
            if (islem.equals("5")) {
                var gecmis = oturum.sistem().kargoBul(no).zimmetler();
                if (gecmis.isEmpty()) System.out.println("  Zimmet hareketi yok.");
                gecmis.forEach(System.out::println);
            } else {
                oturum.sistem().depoIslemi(oturum.hesap(),sube,no,DepoIslemi.values()[Integer.parseInt(islem)-1]);
                TerminalGorunumu.basari(
                        no + "  ·  " + oturum.sistem().kargoBul(no).getGorunenDurum());
                oturum.kaydet();
            }
        }
    }

    private void anaMenu() {
        while (true) {
            if (!oturum.yenile()) return;
            TerminalGorunumu.temizle();
            TerminalGorunumu.anaBaslik(
                    oturum.hesap().getAd() + " · " + oturum.hesap().getRol().getBaslik());
            TerminalGorunumu.secenek("01", "Kargolar", "Tüm kayıtlar");
            TerminalGorunumu.secenek("02", "Kargo sorgula", "Takip numarasıyla aç");
            TerminalGorunumu.secenek("03", "Görevli işlemleri", "Yeni kayıt ve durum güncelleme");
            TerminalGorunumu.secenek("04", "Operasyon", "Filo, depo ve teslimat");
            TerminalGorunumu.secenek("00", "Oturumu kapat", "Giriş ekranına dön");
            String secim = oturum.sor("\n  Seçim  ›  ");
            try {
                switch (secim) {
                    case "1", "01" -> { kargolar.kargolariListele(); oturum.bekle(); }
                    case "2", "02" -> { kargolar.takipSorgula(); oturum.bekle(); }
                    case "3", "03" -> gorevliMenusu();
                    case "4", "04" -> {if(operasyon()) return;}
                    case "0", "00" -> { return; }
                    default -> {
                        TerminalGorunumu.uyari("Geçerli bir menü numarası girin.");
                        oturum.bekle(); }
                }
            } catch (IllegalArgumentException | IllegalStateException hata) {
                TerminalGorunumu.uyari(hata.getMessage());
                oturum.bekle();
            } finally {
                oturum.kaydet();
            }
        }
    }

    private void gorevliSecenekleri() {
        TerminalGorunumu.temizle();
        TerminalGorunumu.anaBaslik("GÖREVLİ PANELİ");
        TerminalGorunumu.secenek("01", "Yeni kargo oluştur", "Gönderici ve alıcı bilgileri");
        TerminalGorunumu.secenek("02", "Durum güncelle", "Kargoyu bir sonraki aşamaya taşı");
        TerminalGorunumu.secenek("03", "Kargoları listele", "Tüm kayıtlar");
        TerminalGorunumu.secenek("05", "Gönderi talepleri", "Müşterilerin kargo istekleri");
        TerminalGorunumu.secenek("07", "İade talepleri", "Onay bekleyen iadeler");
        TerminalGorunumu.secenek("08", "Kargo fişi", "Fişi görüntüle ve kaydet");
        TerminalGorunumu.secenek(
                "09", "Teslimat denemesi", "Teslim edilemedi veya yeniden dağıtım");
        TerminalGorunumu.secenek("10", "Sipariş talepleri", "Mağaza siparişlerini onayla");
        if (oturum.hesap().getRol() == HesapRolu.YONETICI) {
            TerminalGorunumu.secenek("04", "Kullanıcı oluştur", "Müşteri veya görevli hesabı");
            TerminalGorunumu.secenek("06", "Bakiye yükle", "Demo cüzdan işlemi");
        }
        TerminalGorunumu.secenek("11", "Kurye ata", "Araç ve dağıtım görevlisi");
        TerminalGorunumu.secenek("12", "Destek merkezi", "Talepleri yanıtla");
        if (oturum.hesap().getRol() == HesapRolu.YONETICI)
            TerminalGorunumu.secenek("13", "İşletme yönetimi", "Stok, kampanya, filo ve raporlar");
        TerminalGorunumu.secenek("14", "Kargo iptali", "Elle oluşturulan kayıtlar");
        if (oturum.hesap().getRol() == HesapRolu.YONETICI)
            TerminalGorunumu.secenek("15", "Gün ilerlet", "Sunum  ·  Teslimat ve iade");
        TerminalGorunumu.secenek(
                "16", "Şube ve depo", "Kabul, sevk, varış, geri alım ve zimmet geçmişi");
        TerminalGorunumu.secenek("00", "Ana menü", "");
    }

    private void gorevliMenusu() {
        while (true) {
            if (!oturum.yenile()) return;
            gorevliSecenekleri();
            String secim = oturum.sor("\n  Seçim  ›  ");
            try {
                switch (secim) {
                    case "1", "01" -> kargolar.kargoOlustur();
                    case "2", "02" -> kargolar.kargoIlerlet();
                    case "3", "03" -> kargolar.kargolariListele();
                    case "5", "05" -> yonetim.gonderiTalepleri();
                    case "7", "07" -> yonetim.iadeTalepleri();
                    case "8", "08" -> kargolar.kargoFisi();
                    case "9", "09" -> kargolar.teslimatDenemesi();
                    case "10" -> yonetim.siparisTalepleri();
                    case "11" -> kargolar.kuryeAta();
                    case "12" -> hesapMenusu.destek();
                    case "15" -> yonetim.gunIlerlet();
                    case "16" -> depoMenusu();
                    case "13" -> yonetim.yonetimMenusu();
                    case "14" -> kargolar.kaydiIptalEt();
                    case "6", "06" -> {
                        if (oturum.hesap().getRol() == HesapRolu.YONETICI) yonetim.bakiyeYukle();
                        else TerminalGorunumu.uyari("Bu işlem için yönetici girişi gerekli.");
                    }
                    case "4", "04" -> {
                        if (oturum.hesap().getRol() == HesapRolu.YONETICI) yonetim.kullaniciOlustur();
                        else TerminalGorunumu.uyari("Bu işlem için yönetici girişi gerekli.");
                    }
                    case "0", "00" -> { return; }
                    default -> TerminalGorunumu.uyari("Geçerli bir menü numarası girin.");
                }
            } catch (IllegalArgumentException | IllegalStateException hata) {
                TerminalGorunumu.uyari(hata.getMessage());
            } finally {
                oturum.kaydet();
            }
            oturum.bekle();
        }
    }

    private boolean operasyon() {
        while (true) {
            if (!oturum.yenile()) return false;
            var menu =
                    new OperasyonMenu(
                            new UygulamaVerisi(oturum.sistem(), oturum.hesaplar()),
                            oturum.hesap(),
                            oturum.depo());
            TerminalGorunumu.bolum(
                    "OPERASYON  ·  "
                            + SunumSaati.tarih()
                            + (SunumSaati.aktif() ? "  ·  Geçici oturum" : ""));
            var gruplar = menu.gruplar();
            for (int i = 0; i < gruplar.size(); i++)
                System.out.println("  " + (i + 1) + "   " + gruplar.get(i));
            int i = oturum.sayi("Grup · 0 geri");
            if (i == 0) return false;
            if (i < 1 || i > gruplar.size()) continue;
            var islem = oturum.sec(menu.islemler(gruplar.get(i - 1)));
            if (!SunumSaati.aktif()
                    && islem.gecici()
                    && !oturum.evet(
                            "Sonraki işlemler kaydedilmeyecek. Geçici oturuma geçilsin mi?"))
                continue;
            var deger = new java.util.ArrayList<String>();
            for (var alan : islem.alanlar()) {
                if (alan.secenek() == null) deger.add(oturum.sor("  " + alan.ad() + "  ›  "));
                else {
                    System.out.println("  " + alan.ad());
                    deger.add(oturum.sec(alan.secenek()));
                }
            }
            try {
                System.out.println(islem.uygula(deger.toArray(String[]::new)));
                if (menu.geri() != null) {
                    oturum.yedegiAc(menu.geri());
                    return true;
                }
                oturum.kaydet();
            } catch (IOException | IllegalStateException | IllegalArgumentException e) {
                TerminalGorunumu.uyari(e.getMessage());
            }
            oturum.bekle();
        }
    }
}
