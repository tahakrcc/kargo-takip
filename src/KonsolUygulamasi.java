import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.Scanner;
import java.io.IOException;

public class KonsolUygulamasi {
    private KargoSistemi sistem;
    private HesapServisi hesapServisi;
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
        this.ilkBaglanti = java.util.Arrays.stream(args).filter(a -> !a.equals("--sunum")).findFirst().orElse("");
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
            } else if (secim.matches("(?i)(takip/)?TK-[0-9]+")) {
                girissizTakip(secim);
                bekle();
            } else if (secim.equals("1") || secim.equals("01")) {
                aktifHesap = girisYap();
                if (aktifHesap == null) continue;
                gorevli = musteriMi() || aktifHesap.getRol() == HesapRolu.KURYE ? null : new Gorevli(aktifHesap.getAd(), aktifHesap.getTelefon());
                if (musteriMi()) musteriMenusu();
                else if (aktifHesap.getRol() == HesapRolu.KURYE) kuryeMenusu();
                else anaMenu();
                aktifHesap = null;
            } else {
                TerminalGorunumu.uyari("Geçerli bir seçenek girin.");
                bekle();
            }
        }
    }

    private void kaydet() {
        sistem.bildirimleriKontrolEt(SunumSaati.simdi());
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
            TerminalGorunumu.secenek("12", "Hesabım ve destek", "Profil, adresler ve favoriler");
            TerminalGorunumu.secenek("13", "Sipariş işlemleri", "İptal, tekrar al, randevu ve puan");
            TerminalGorunumu.secenek("14", "Operasyon", "Teklif, alım, dolap, mesajlar");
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
                    case "12" -> hesabim();
                    case "13" -> siparisIslemleri();
                    case "14" -> operasyon();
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
                    if (System.console() != null) Thread.sleep(2000);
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

    private void kuryeMenusu() {
        while (true) {
            try {
                TerminalGorunumu.anaBaslik("KURYE PANELİ  ·  " + aktifHesap.getKurye());
                var liste = sistem.gorevler(aktifHesap);
                if (liste.isEmpty()) System.out.println("  Açık göreviniz yok.");
                for (Kargo k : liste) {
                    System.out.println("  " + k.getTakipNumarasi() + "  ·  " + k.varisSubesi() + "  ·  " + k.kuryeDurumu());
                    System.out.println("  " + k.getAlici().getAd() + "  ·  " + k.getAlici().getAdres() + "  ·  " + sistem.dagitim().sira(k));
                    System.out.println("  Tahsilat "+sistem.kasa().tutar(k)+" TL · "+sistem.dagitim().bilgi(k));
                }
                System.out.println("  1 Zimmete al    2 Teslim et    3 Teslim edilemedi    4 Yeniden dağıt    5 Operasyon    0 Çıkış");
                String islem = sor("  Seçim  ›  ");
                if (islem.equals("0")) return;
                if (islem.equals("5")) {operasyon();continue;}
                if (!islem.matches("[1-4]")) continue;
                String no = new TakipBaglantisi().numara(sor("  Takip no veya barkod  ›  "));
                Kargo k = liste.stream().filter(t -> t.getTakipNumarasi().equals(no)).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Bu gönderi görev listenizde yok."));
                switch (islem) {
                    case "1" -> sistem.zimmetAl(aktifHesap,no);
                    case "2" -> {
                        String kod = sistem.iadeKargosuMu(k) ? null : sor("  Teslimat kodu  ›  ");
                        String alan = adSor("  Teslim alan kişi (0: geri)  ›  ");
                        if (alan == null) continue;
                        sistem.kuryeTeslimEt(aktifHesap,no,kod,alan);
                    }
                    case "3" -> sistem.kuryeTeslimEdemedi(aktifHesap,no,sor("  Teslim edilememe nedeni  ›  "));
                    case "4" -> sistem.kuryeYenidenDene(aktifHesap,no);
                }
                TerminalGorunumu.basari(no + "  ·  " + k.getGorunenDurum());
                kaydet();
            } catch (IllegalArgumentException | IllegalStateException hata) {
                TerminalGorunumu.uyari(hata.getMessage());
            }
            bekle();
        }
    }

    private void depoMenusu() {
        Sube sube = sec(List.of(Sube.values()));
        while (true) {
            Depo d = sistem.depo(aktifHesap,sube);
            TerminalGorunumu.bolum(sube + "  ·  " + d.stok().size() + " paket  ·  " + String.format("%.2f kg",d.agirlik()));
            for (Kargo k : sistem.kargolariGetir()) if (k.getDurum() == KargoDurumu.HAZIRLANIYOR)
                System.out.println("  Kabul    " + k.getTakipNumarasi() + "  ·  Varış " + k.varisSubesi());
            for (Kargo k : d.gelen()) System.out.println("  Gelen    " + k.depoOzeti());
            for (Kargo k : d.stok()) System.out.println("  Depoda   " + k.depoOzeti());
            for (Kargo k : d.sahada()) System.out.println("  Sahada   " + k.depoOzeti());
            System.out.println("  1 Kabul et   2 Sevk et   3 Depoya al   4 Geri al   5 Zimmet geçmişi   0 Geri");
            String islem = sor("  Seçim  ›  ");
            if (islem.equals("0")) return;
            if (!islem.matches("[1-5]")) continue;
            String no = new TakipBaglantisi().numara(sor("  Takip no veya barkod  ›  "));
            if (islem.equals("5")) {
                var gecmis = sistem.kargoBul(no).zimmetler();
                if (gecmis.isEmpty()) System.out.println("  Zimmet hareketi yok.");
                gecmis.forEach(System.out::println);
            } else {
                sistem.depoIslemi(aktifHesap,sube,no,DepoIslemi.values()[Integer.parseInt(islem)-1]);
                TerminalGorunumu.basari(no + "  ·  " + sistem.kargoBul(no).getGorunenDurum());
                kaydet();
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
            TerminalGorunumu.secenek("04", "Operasyon", "Filo, depo ve teslimat");
            TerminalGorunumu.secenek("00", "Oturumu kapat", "Giriş ekranına dön");
            String secim = sor("\n  Seçim  ›  ");
            try {
                switch (secim) {
                    case "1", "01" -> { kargolariListele(); bekle(); }
                    case "2", "02" -> { takipSorgula(); bekle(); }
                    case "3", "03" -> gorevliMenusu();
                    case "4", "04" -> {if(operasyon()) return;}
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
            TerminalGorunumu.secenek("11", "Kurye ata", "Araç ve dağıtım görevlisi");
            TerminalGorunumu.secenek("12", "Destek merkezi", "Talepleri yanıtla");
            if (aktifHesap.getRol() == HesapRolu.YONETICI)
                TerminalGorunumu.secenek("13", "İşletme yönetimi", "Stok, kampanya, filo ve raporlar");
            TerminalGorunumu.secenek("14", "Kargo iptali", "Elle oluşturulan kayıtlar");
            if (aktifHesap.getRol() == HesapRolu.YONETICI)
                TerminalGorunumu.secenek("15", "Gün ilerlet", "Sunum  ·  Teslimat ve iade");
            TerminalGorunumu.secenek("16","Şube ve depo","Kabul, sevk, varış, geri alım ve zimmet geçmişi");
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
                    case "11" -> {
                        Kargo k = kargoSec(Kargo::atanabilir);
                        if (k == null) break;
                        Kurye oneri = sistem.dagitim().oner(aktifHesap,k);
                        if (oneri == null) throw new IllegalArgumentException("Uygun kurye yok.");
                        System.out.println("  Önerilen kurye  ·  " + oneri);
                        String karar = sor("  [E] Önerileni ata  [S] Başka kurye seç  [0] Geri  ›  ");
                        if (!karar.equalsIgnoreCase("S") && !karar.equalsIgnoreCase("E")) break;
                        Kurye secilen = karar.equalsIgnoreCase("S") ? sec(sistem.yonetim().ekip(aktifHesap)) : oneri;
                        if (hesapServisi.kuryeHesabi(secilen) == null) throw new IllegalStateException("Önce yönetici kurye hesabı açmalı.");
                        sistem.kuryeAta(aktifHesap, k.getTakipNumarasi(), secilen);
                        TerminalGorunumu.basari("Kurye atandı.");
                    }
                    case "12" -> destek();
                    case "15" -> gunIlerlet();
                    case "16" -> depoMenusu();
                    case "13" -> yonetimMenusu();
                    case "14" -> {
                        Kargo k = kargoSec(kargo -> sistem.elleKayit(kargo) && sistem.iptalOlur(kargo.getTakipNumarasi()));
                        if (k == null) break;
                        String no = k.getTakipNumarasi();
                        if (evet(no + " iptal edilsin mi?")) {
                            sistem.kayitIptal(aktifHesap,no);
                            TerminalGorunumu.basari("Kayıt iptal edildi.");
                        }
                    }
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
                    + " TL  ·  " + urun.getAgirlikKg() + " kg  ·  Stok " + urun.getStok());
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
                if (aktifHesap.getSepetKutusu().siniriAsiyor()) TerminalGorunumu.uyari("30 desi aşıldı. Sepetten ürün çıkarın.");
                else System.out.println("  Sepet toplamı: " + sistem.sepetToplam(aktifHesap) + " TL");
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
            Kutu kutu = aktifHesap.getSepetKutusu();
            if (kutu.siniriAsiyor()) {
                TerminalGorunumu.uyari("30 desi aşıldı. Sepetten ürün çıkarın.");
            } else {
                System.out.println("  Ürünler: " + aktifHesap.getSepetUrunTutari() + " TL  ·  Ağırlık: "
                    + aktifHesap.getSepetAgirligi() + " kg  ·  Tahmini kargo: " + sistem.sepetKargo(aktifHesap) + " TL");
                System.out.println("  Genel toplam: " + sistem.sepetToplam(aktifHesap) + " TL  ·  Bakiye: "
                    + aktifHesap.getBakiye() + " TL");
            }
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
            if (kutu.siniriAsiyor()) continue;
            String adres = adresSec(aktifHesap.sepetAdresi());
            if (adres == null) return;
            Paket paket = paketSor(kutu,aktifHesap.getSepetAgirligi(),aktifHesap.sepetTuru());
            sistem.yonetim().uygunKuponlar(aktifHesap).forEach((kod,oran) ->
                System.out.println("  " + kod + "  ·  %" + oran + " indirim"));
            String kupon = sor("  Kupon kodu (yoksa Enter)  ›  ");
            int indirim = sistem.yonetim().indirim(aktifHesap, kupon, aktifHesap.getSepetUrunTutari());
            int kargo = sistem.tarife().hesapla(aktifHesap.getSepetAgirligi(), paket);
            int toplam = aktifHesap.getSepetUrunTutari() + kargo - indirim;
            System.out.println("  " + paket + "  ·  Kargo " + kargo + " TL  ·  İndirim " + indirim + " TL");
            System.out.println("  " + adres + "\n  " + aktifHesap.bakiyeOzeti(toplam));
            if (toplam > aktifHesap.getBakiye()) continue;
            if (!sor("  " + toplam + " TL ödenecek. Onaylıyor musunuz? [E/H]  ›  ").equalsIgnoreCase("E")) continue;
            try {
                Siparis siparis = sistem.sepettenSiparisOlustur(aktifHesap, adres, paket, kupon);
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
                + siparis.getGenelToplam() + " TL  ·  " + siparis.getDurum().getBaslik() + "  ·  " + siparis.getPaket());
            if (siparis.getTakipNumarasi() != null) {
                System.out.println("      " + sistem.takipBilgisi(aktifHesap, siparis.getTakipNumarasi()));
            }
        }
        System.out.println("  Bildirimlerim menüsünde " + sistem.okunmamisBildirimSayisi(aktifHesap) + " okunmamış bildirim var.");
    }

    private void siparisTalepleri() {
        TerminalGorunumu.bolum("SİPARİŞ TALEPLERİ");
        var bekleyen = sistem.getSiparisler().stream().filter(t -> t.getDurum() == SiparisDurumu.BEKLIYOR).toList();
        var secim = kayitSec(bekleyen,t -> t.getNumara(),
            t -> t.getAlici().getAd() + "  ·  " + t.getOzet() + "  ·  " + t.getGenelToplam() + " TL  ·  " + t.getPaket());
        if (secim == null) return;
        String numara = secim.getNumara();
        String karar = sor("  [E] Kabul et  [H] Reddet  ›  ");
        if (karar.equalsIgnoreCase("E")) {
            Kargo kargo = sistem.siparisKabulEt(gorevli, numara);
            TerminalGorunumu.basari("Kargo oluşturuldu: " + new TakipBaglantisi().olustur(kargo.getTakipNumarasi()));
        } else if (karar.equalsIgnoreCase("H")) {
            sistem.siparisReddet(gorevli, numara);
            TerminalGorunumu.basari("Sipariş reddedildi; ücret müşterinin cüzdanına döndü.");
        } else TerminalGorunumu.uyari("E veya H girin.");
    }

    private void telefonAyari() {
        if (aktifHesap.telefonBagli()) {
            if ("E".equalsIgnoreCase(sor("  Telefon bildirimleri kapatılsın mı? (E/H)  ›  ")))
                aktifHesap.telefonAyir();
            return;
        }
        var esleme = new TelefonBildirimi.Eslestirme(aktifHesap);
        System.out.println("  Telefonunuza ntfy yükleyin ve bildirimlere izin verin.");
        System.out.println("  ntfy.sh üzerinde bu gizli konuya abone olun  " + esleme.konu());
        System.out.println("  ntfy.sh üzerinden doğrulama kodu ve teslimat sırası mesajları gönderilecek.");
        if (!"E".equalsIgnoreCase(sor("  Kodu gönderelim mi? (E/H)  ›  "))) return;
        try {
            esleme.kodGonder(new TelefonBildirimi.Ntfy());
            for (int i = 3; i > 0; i--) {
                String kod = sor("  ntfy kodunu girin (5 dakika geçerli, 0 geri)  ›  ");
                if ("0".equals(kod)) return;
                if (esleme.dogrula(kod)) {
                    TerminalGorunumu.basari("Telefon bildirimleri açıldı.");
                    return;
                }
                TerminalGorunumu.uyari("Kod doğrulanamadı.");
            }
        } catch (IOException hata) {
            TerminalGorunumu.uyari("Kod gönderilemedi. Bağlantınızı kontrol edin.");
        } catch (InterruptedException hata) {
            Thread.currentThread().interrupt();
        }
    }

    private void bildirimlerim() {
        TerminalGorunumu.bolum("BİLDİRİMLERİM");
        List<Bildirim> liste = sistem.bildirimleriGetir(aktifHesap);
        boolean telefon = veriDeposu != null && !SunumSaati.aktif();
        if (telefon) System.out.println(aktifHesap.telefonBagli() ? "  [B] Telefon bağlantısını kes" : "  [B] Telefonu bağla");
        if (liste.isEmpty()) {
            System.out.println("  Henüz bildirim yok.");
            if (!telefon) return;
        }
        for (int i = 0; i < liste.size(); i++) {
            Bildirim bildirim = liste.get(i);
            if (sistem.bildirimTakipNo(aktifHesap,bildirim) != null) System.out.print("  [K" + (i+1) + " Takip]");
            String isaret = bildirim.okunduMu() ? "  " : "● ";
            System.out.println("  " + (i + 1) + " " + isaret + bildirim.getZaman() + "  " + bildirim.getMesaj());
        }
        String secim = sor("\n  Okundu işaretle: numara, T: tümü, 0: geri  ›  ");
        if (telefon && secim.equalsIgnoreCase("B")) {
            telefonAyari();
        } else if (secim.matches("[kK][0-9]{1,8}")) {
            int sira = Integer.parseInt(secim.substring(1));
            if (sira < 1 || sira > liste.size()) throw new IllegalArgumentException("Bildirim numarası geçersiz.");
            String no = sistem.bildirimTakipNo(aktifHesap,liste.get(sira-1));
            if (no == null) throw new IllegalArgumentException("Bu bildirimde takip bağlantısı yok.");
            System.out.println("  " + no);
            girissizTakip(no);
        } else if (secim.equalsIgnoreCase("T")) sistem.tumBildirimleriOku(aktifHesap);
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
        Urun urun = aktifHesap.getEnvanterUrunleri().keySet().stream()
            .filter(kayit -> String.valueOf(kayit.getId()).equals(id)).findFirst().orElse(null);
        if (urun == null || aktifHesap.getEnvanterAdet(urun) == 0) {
            TerminalGorunumu.uyari("Bu ürün envanterinizde yok.");
            return;
        }
        int sinir = aktifHesap.gonderilebilirAdet(urun);
        if (sinir == 0) throw new IllegalArgumentException("Ürün paket sınırını aşıyor.");
        int adet;
        do {
            adet = adetSor("  Adet (en fazla " + sinir + ", 0: geri)  ›  ");
            if (adet == 0) return;
            if (adet > sinir) TerminalGorunumu.uyari("En fazla " + sinir + " adet gönderebilirsiniz.");
        } while (adet > sinir);
        String kullaniciAdi = sor("  Alıcının kullanıcı adı (0: geri)  ›  ");
        if (kullaniciAdi.equals("0")) return;
        Hesap alici = hesapServisi.musteriBul(kullaniciAdi);
        if (alici == aktifHesap) throw new IllegalArgumentException("Kendinize kargo gönderemezsiniz.");
        System.out.println("  " + alici.iletisimOzeti() + "  ·  Teslimat adresini alıcı seçecek.");
        String secim = sor("  Ücreti kim ödeyecek? [1] Ben  [2] Alıcı  ›  ");
        OdemeTipi tip = secim.equals("1") ? OdemeTipi.GONDERICI
            : secim.equals("2") ? OdemeTipi.ALICI : null;
        if (tip == null) {
            TerminalGorunumu.uyari("Ödeme seçimi geçersiz.");
            return;
        }
        Paket paket = paketSor(urun.getKutu().cogalt(adet),urun.getAgirlikKg()*adet,new StandartKargo());
        int ucret = sistem.tarife().hesapla(urun.getAgirlikKg() * adet, paket);
        System.out.println("  " + urun.getAd() + " x" + adet + "  →  " + alici.getAd()
            + "  ·  Kargo: " + ucret + " TL  ·  " + tip.getBaslik());
        if (tip == OdemeTipi.GONDERICI) {
            System.out.println("  " + aktifHesap.bakiyeOzeti(ucret));
            if (ucret > aktifHesap.getBakiye()) return;
        }
        if (!sor("  Gönderi talebi oluşturulsun mu? [E/H]  ›  ").equalsIgnoreCase("E")) return;
        GonderiTalebi talep = sistem.gonderiTalebiOlustur(aktifHesap, alici, urun, adet, "", tip, paket);
        TerminalGorunumu.basari(talep.getNumara() + " oluşturuldu. " + talep.getDurum().getBaslik());
    }

    private void gonderilerim() {
        TerminalGorunumu.bolum("GÖNDERİLERİM");
        if (sistem.getGonderiler(aktifHesap).isEmpty()) {
            System.out.println("  Henüz gönderiniz yok.");
            return;
        }
        var bekleyen = new java.util.ArrayList<GonderiTalebi>();
        for (GonderiTalebi talep : sistem.getGonderiler(aktifHesap)) {
            String yon = talep.getGonderici() == aktifHesap ? "Gönderilen" : "Gelen";
            System.out.println("  " + talep.getNumara() + "  " + yon + "  ·  " + talep.getUrunAdi()
                + " x" + talep.getAdet() + "  ·  " + talep.getDurum().getBaslik() + "  ·  " + talep.getUcret() + " TL  ·  " + talep.getPaket());
            if (talep.getTakipNumarasi() != null) {
                System.out.println("      " + sistem.takipBilgisi(aktifHesap, talep.getTakipNumarasi()));
            }
            if (talep.getAlici() == aktifHesap && talep.getDurum() == GonderiDurumu.ALICI_ONAYI) bekleyen.add(talep);
        }
        if (bekleyen.isEmpty()) return;
        TerminalGorunumu.bolum("ALICI ONAYI");
        var talep = kayitSec(bekleyen, t -> t.getNumara(), t -> t.getGonderici().iletisimOzeti()
            + "  ·  " + t.getUrunAdi() + " × " + t.getAdet() + "  ·  " + t.getOdemeTipi().getBaslik());
        if (talep == null) return;
        String karar = sor("  [E] Adres seç ve incele  [H] Reddet  [0] Geri  ›  ");
        if (karar.equalsIgnoreCase("H")) {
            if (evet("Gönderi reddedilsin mi?")) sistem.aliciReddet(aktifHesap,talep.getNumara());
        } else if (karar.equalsIgnoreCase("E")) {
            String yer = adresSec(aktifHesap.varsayilanAdres());
            if (yer == null) return;
            System.out.println(talep.onayOzeti(yer));
            boolean ode = talep.getOdemeTipi() == OdemeTipi.ALICI;
            if (ode && talep.getUcret() > aktifHesap.getBakiye()) return;
            if (evet(ode ? "Onaylayıp ödemek istiyor musunuz?" : "Gönderi onaylansın mı?")) {
                sistem.aliciOnayla(aktifHesap,talep.getNumara(),yer);
                TerminalGorunumu.basari("Gönderi görevli onayına iletildi.");
            }
        }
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
        var bekleyen = sistem.getGonderiler().stream().filter(t -> t.getDurum() == GonderiDurumu.GOREVLI_ONAYI).toList();
        var secim = kayitSec(bekleyen,t -> t.getNumara(),
            t -> t.getGonderici().getAd() + " → " + t.getAlici().getAd() + "  ·  " + t.getUrunAdi() + " × " + t.getAdet() + "\n       " + t.getAdres());
        if (secim == null) return;
        String numara = secim.getNumara();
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
        Kargo kayit = kargoSec(k -> true);
        if (kayit == null) return;
        String numara = kayit.getTakipNumarasi();
        String kod = musteriMi() ? sor("  6 haneli takip doğrulama kodu  ›  ") : "";
        String fis = sistem.fisMetni(aktifHesap, numara, kod);
        System.out.println("\n" + fis);
        if (sor("  Fiş ve QR kodlu etiket kaydedilsin mi? (TXT + PNG) [E/H]  ›  ").equalsIgnoreCase("E")) {
            try {
                String yol = new KargoFisi().kaydet(numara.trim().toUpperCase(), fis).toString();
                TerminalGorunumu.basari("Fiş ve etiket kaydedildi: " + yol);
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
        var uygun = sistem.getSiparisler(aktifHesap).stream().filter(sistem::iadeUygun).toList();
        var siparis = kayitSec(uygun,Siparis::getNumara,s -> s.getOzet() + "  ·  İade tutarı  " + s.getGenelToplam() + " TL");
        if (siparis == null) return;
        String numara = siparis.getNumara();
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
        var bekleyen = sistem.getIadeler().stream().filter(t -> t.getDurum() == IadeDurumu.BEKLIYOR).toList();
        var secim = kayitSec(bekleyen,t -> t.getNumara(),
            t -> t.getSiparis().getHesap().getAd() + "  ·  " + t.getSiparis().getOzet() + "  ·  " + t.getNeden());
        if (secim == null) return;
        String numara = secim.getNumara();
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
        sistem.yonetim().kaydet(aktifHesap.getAd(), kullaniciAdi + " hesabına " + tutar + " TL yüklendi");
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
        Kargo kargo = kargoSec(k -> true);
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
        Kargo secilen = kargoSec(k -> k.getAlici().getTelefon().equals(aktifHesap.getTelefon())
            && !sistem.iadeKargosuMu(k) && k.getDurum().dagitimOncesi());
        if (secilen == null) return;
        String kod = sor("  6 haneli doğrulama kodu (0: geri)  ›  ");
        if (kod.equals("0")) return;
        Kargo kargo = sistem.kargoBul(aktifHesap,secilen.getTakipNumarasi(),kod);
        System.out.println("  Şu an: " + kargo.getTeslimatTercihi().getBaslik());
        teslimatTercihiSor(kargo, kod);
    }

    private void teslimatTercihiSor(Kargo kargo, String kod) {
        if (!kargo.getAlici().getTelefon().equals(aktifHesap.getTelefon())
                || sistem.iadeKargosuMu(kargo) || !kargo.getDurum().dagitimOncesi()) return;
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
        Kargo kargo = kargoSec(k -> !k.kapandiMi());
        if (kargo == null) return;
        if (kargo.getDurum() == KargoDurumu.VARIS_SUBESINDE) {
            TerminalGorunumu.uyari("11 ile kurye atayın. Kurye kendi hesabından zimmete almalı.");
            return;
        }
        if (kargo.teslimatBasarisizMi()) {
            if (kargo.getTeslimatDenemesi() >= 2) {
                TerminalGorunumu.uyari("16 → Şube ve depo → Geri al işlemini kullanın.");
                return;
            }
            TerminalGorunumu.uyari("Önce teslimat denemesi menüsünden yeniden dağıtıma çıkarın.");
            return;
        }
        if (kargo.getDurum() == KargoDurumu.DAGITIMDA && !kargo.subeSuresiDoldu() && !sistem.iadeKargosuMu(kargo)) {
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
        TerminalGorunumu.basari(kargo.getTakipNumarasi() + "  ·  " + kargo.getGorunenDurum());
        kargoGoster(kargo);
    }

    private void teslimatDenemesi() {
        TerminalGorunumu.bolum("TESLİMAT DENEMESİ");
        Kargo kargo = kargoSec(k -> k.teslimatBasarisizMi() || k.getDurum() == KargoDurumu.DAGITIMDA && k.getTeslimatTercihi() == TeslimatTercihi.ADRESE);
        if (kargo == null) return;
        if (kargo.teslimatBasarisizMi()) {
            if (kargo.getTeslimatDenemesi() >= 2) throw new IllegalStateException("Paketi 16 → Şube ve depo → Geri al ile teslim alın.");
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

    private <T> T kayitSec(List<T> liste, Function<T,String> numara, Function<T,String> bilgi) {
        if (liste.isEmpty()) {
            System.out.println("  Bu işleme uygun kayıt yok.");
            return null;
        }
        for (int i=0; i<liste.size(); i++) {
            T kayit = liste.get(i);
            System.out.println("  [" + (i+1) + "]  " + numara.apply(kayit) + "  ·  " + bilgi.apply(kayit));
        }
        while (true) {
            String cevap = sor("  Sıra veya kayıt numarası (0: geri)  ›  ").replaceFirst("(?i)^takip/(?=TK-)","");
            if (cevap.equals("0")) return null;
            for (int i=0; i<liste.size(); i++) {
                T kayit = liste.get(i);
                if (cevap.equals(String.valueOf(i+1)) || numara.apply(kayit).equalsIgnoreCase(cevap)) return kayit;
            }
            TerminalGorunumu.uyari("Kayıt bulunamadı. Tekrar girin.");
        }
    }

    private Kargo kargoSec(java.util.function.Predicate<Kargo> filtre) {
        return kayitSec(sistem.kargolariGetir(aktifHesap).stream().filter(filtre).toList(),
            Kargo::getTakipNumarasi,k -> musteriMi() ? k.getIcerik() : k.getIcerik() + "  ·  " + k.getGorunenDurum());
    }

    private void kargoOlustur() {
        while (true) {
            TerminalGorunumu.bolum("YENİ KARGO");
            System.out.println(TerminalGorunumu.soluk("  İstediğiniz alanda 0 yazarak işlemi iptal edebilirsiniz.\n"));
            System.out.println("  Kayıtlı müşteriler  ·  @" + String.join(", @", hesapServisi.musteriler(aktifHesap)));
            Iletisim kimden = kisiSor("Gönderici");
            if (kimden == null) return;
            Iletisim kime = kisiSor("Alıcı");
            if (kime == null) return;
            String aliciAdresi = adresSor();
            if (aliciAdresi == null) return;
            String icerik = icerikSor();
            if (icerik == null) return;
            Double agirlikKg = agirlikSor();
            if (agirlikKg == null) return;
            Paket paket = Paket.standart();
            int ucret = sistem.tarife().hesapla(agirlikKg, paket);

            TerminalGorunumu.bolum("KAYIT ÖZETİ");
            System.out.println("  Gönderici adı       " + kimden.ad());
            System.out.println("  Gönderici telefonu  " + kimden.telefon());
            System.out.println("  Alıcı adı           " + kime.ad());
            System.out.println("  Alıcı telefonu      " + kime.telefon());
            System.out.println("  Alıcı adresi        " + aliciAdresi);
            System.out.println("  Kargo içeriği       " + icerik);
            System.out.println("  Ağırlık             " + agirlikKg + " kg");
            System.out.println("  Kargo ücreti        " + ucret + " TL");

            while (true) {
                String cevap = sor("\n  Bilgiler doğru mu?  [E] Kaydet  [S] Kargo seçenekleri  [H] Baştan gir  [0] İptal  ›  ");
                if (cevap.equalsIgnoreCase("S")) {
                    paket = paketSor(null,agirlikKg,new StandartKargo());
                    System.out.println("  " + paket + "  ·  " + sistem.tarife().hesapla(agirlikKg, paket) + " TL");
                    continue;
                }
                if (cevap.equalsIgnoreCase("E")) {
                    Kargo kargo = sistem.kargoOlustur(gorevli,
                        new Gonderici(kimden.ad(), kimden.telefon()),
                        new Alici(kime.ad(), kime.telefon(), aliciAdresi), icerik, agirlikKg, paket);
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

    private Iletisim kisiSor(String rol) {
        while (true) {
            String ad = sor("  " + rol + " adı veya @kullanıcı  ›  ");
            if (ad.equals("0")) return null;
            if (ad.startsWith("@")) {
                Hesap h = hesapServisi.musteriBul(ad.substring(1));
                System.out.println("  " + h.getAd() + "  ·  " + h.getTelefon());
                return new Iletisim(h.getAd(),h.getTelefon());
            }
            if (ad.codePoints().filter(Character::isLetter).count() >= 2 && ad.matches("[\\p{L} -]+")) {
                String tel = telefonSor("  " + rol + " telefonu  ›  ");
                return tel == null ? null : new Iletisim(ad,tel);
            }
            TerminalGorunumu.uyari("Ad en az 2 harf içermeli.");
        }
    }

    private String adresSec(String oneri) {
        if (!oneri.isBlank()) {
            System.out.println("  Önerilen adres  ·  " + oneri);
            String secim = sor("  [Enter] Kullan  [K] Kayıtlı adresler  [Y] Yeni adres  [0] Geri  ›  ");
            if (secim.isEmpty()) return oneri;
            if (secim.equals("0")) return null;
            if (secim.equalsIgnoreCase("K")) return sec(aktifHesap.getAdresler().stream().filter(Adres::gecerli).toList());
            if (!secim.equalsIgnoreCase("Y")) throw new IllegalArgumentException("Geçersiz adres seçimi.");
        }
        return adresSor();
    }

    private String adresSor() {
        while (true) {
            String satir = sor("  Adres, varsa ilçe (Enter: alanları tek tek gir, 0: geri)  ›  ");
            if (satir.equals("0")) return null;
            try {
                if (!satir.isBlank()) {
                    Adres.ayir(satir);
                    return satir;
                }
                String mahalle = sor("  Mahalle  ›  ");
                if (mahalle.equals("0")) return null;
                String sokak = sor("  Sokak veya cadde  ›  ");
                if (sokak.equals("0")) return null;
                String bina = sor("  Bina numarası  ›  ");
                if (bina.equals("0")) return null;
                String daire = sor("  Daire (varsa)  ›  ");
                if (daire.equals("0")) return null;
                return new Adres(mahalle,sokak,bina,daire).toString();
            } catch (IllegalArgumentException hata) { TerminalGorunumu.uyari(hata.getMessage()); }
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
        sistem.yonetim().kaydet(aktifHesap.getAd(), kullaniciAdi + " hesabı oluşturuldu");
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
                kisalt(kargo.getAlici().getAd(), 20), kargo.getDurum() == KargoDurumu.IADE_EDILDI ? "İade edildi" : kisalt(kargo.getGorunenDurum(), 18));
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
        System.out.println("  " + kargo.getPaket() + "  ·  " + sistem.mesafe(kargo) + "  ·  " + kargo.kalanSure());
        if (kargo.getKurye() != null) System.out.println("  " + kargo.getKurye());
        if(kargo.zimmetli()) System.out.println(sistem.dagitim().sira(kargo));
        if(sistem.kasa().tutar(kargo)>0) System.out.println("  Teslimde ödeme · "+sistem.kasa().tutar(kargo)+" TL");
        if (kargo.getPuan() > 0) System.out.println("  " + "★".repeat(kargo.getPuan()) + "  " + kargo.getYorum());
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

    private boolean evet(String soru) { return sor("  " + soru + " [E/H]  ›  ").equalsIgnoreCase("E"); }

    private int sayi(String baslik) {
        try { return Integer.parseInt(sor("  " + baslik + "  ›  ")); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("Tam sayı girin."); }
    }

    private <T> T sec(List<T> liste) {
        if (liste.isEmpty()) throw new IllegalArgumentException("Seçilebilir kayıt yok.");
        for (int i = 0; i < liste.size(); i++) System.out.println("  " + (i+1) + "   " + liste.get(i));
        int sira = sayi("Sıra numarası");
        if (sira < 1 || sira > liste.size()) throw new IllegalArgumentException("Geçersiz seçim.");
        return liste.get(sira-1);
    }

    private Paket paketSor(Kutu kutu, double kg, KargoTuru tercih) {
        Tarife t = sistem.tarife();
        Paket temel;
        if (kutu != null) {
            System.out.println("  Kutu  ·  " + kutu + (kutu.hassas() ? "  ·  Kırılabilir (+" + t.hassas() + " TL)" : ""));
            temel = kutu.paket(tercih);
        } else {
            int en = 0, boy = 0, yukseklik = 0;
            if (evet("Kutu ölçüsü girecek misiniz?")) {
                en = sayi("En (cm)");
                boy = sayi("Boy (cm)");
                yukseklik = sayi("Yükseklik (cm)");
            }
            temel = new Paket(tercih,en,boy,yukseklik,evet("Kırılabilir mi? (+" + t.hassas() + " TL)"));
        }
        var turler = KargoTuru.uygunTurler();
        for (int i=0; i<turler.size(); i++) {
            var tur = turler.get(i);
            System.out.printf("  %d  %-24s %5d TL%n", i+1,tur,t.hesapla(kg,temel.turDegistir(tur)));
        }
        String girilen = sor("  Teslimat (Enter: " + tercih + ")  ›  ");
        if (girilen.isBlank()) return temel;
        if (!girilen.matches("[123]") || Integer.parseInt(girilen) > turler.size())
            throw new IllegalArgumentException("Geçersiz teslimat türü.");
        return temel.turDegistir(turler.get(Integer.parseInt(girilen)-1));
    }

    private void hesabim() {
        TerminalGorunumu.bolum("HESABIM");
        System.out.println("  " + aktifHesap.getAd() + "  ·  " + aktifHesap.getTelefon());
        System.out.println("  1  Profil düzenle     2  Adres ekle     3  Adreslerim");
        System.out.println("  4  Favori değiştir    5  Favorilerim    6  Destek");
        switch (sor("  Seçim  ›  ")) {
            case "1" -> {
                String eski = ParolaGirisi.oku("  Mevcut parola  ›  ", giris);
                String ad = sor("  Ad soyad (boş: koru)  ›  ");
                String no = sor("  Telefon (boş: koru)  ›  ");
                String yeni = ParolaGirisi.oku("  Yeni parola (boş: koru)  ›  ", giris);
                hesapServisi.profilGuncelle(aktifHesap, eski, ad.isEmpty() ? aktifHesap.getAd() : ad,
                    no.isEmpty() ? aktifHesap.getTelefon() : no, yeni, sistem);
            }
            case "2" -> {
                String adres = adresSor();
                if (adres == null) return;
                aktifHesap.adresEkle(adres);
            }
            case "3" -> {
                System.out.println("  Varsayılan  ·  " + aktifHesap.varsayilanAdres());
                String adres = sec(aktifHesap.getAdresler());
                String karar = sor("  [1] Varsayılan yap  [2] Sil  [0] Geri  ›  ");
                if (karar.equals("1")) aktifHesap.varsayilanSec(adres);
                else if (karar.equals("2") && evet("Bu adres silinsin mi?")) aktifHesap.adresSil(adres);
                else return;
            }
            case "4" -> aktifHesap.favoriDegistir(sec(sistem.getUrunler()));
            case "5" -> {
                Urun urun = sec(aktifHesap.getFavoriler());
                if (evet("Sepete eklensin mi?")) aktifHesap.sepeteEkle(urun, 1);
                else if (evet("Favorilerden kaldırılsın mı?")) aktifHesap.favoriDegistir(urun);
                else return;
            }
            case "6" -> { destek(); return; }
            default -> { return; }
        }
        TerminalGorunumu.basari("Değişiklik kaydedildi.");
    }

    private void destek() {
        var liste = sistem.yonetim().talepler(aktifHesap);
        liste.forEach(t -> System.out.println("  " + t));
        if (musteriMi()) {
            String mesaj = sor("  Yeni talep (boş: geri)  ›  ");
            if (mesaj.isBlank()) return;
            var siparisler = sistem.getSiparisler(aktifHesap);
            Siparis siparis = null;
            if (!siparisler.isEmpty() && evet("Talebe sipariş bilgilerini ekleyelim mi?")) {
                siparis = kayitSec(siparisler,Siparis::getNumara,s -> s.getOzet()
                    + (s.getTakipNumarasi()==null ? "" : "  ·  " + s.getTakipNumarasi()));
                if (siparis == null) return;
            }
            sistem.yonetim().talepAc(aktifHesap, siparis, mesaj);
        } else {
            TerminalGorunumu.bolum("AÇIK TALEPLER");
            var talep = sec(liste.stream().filter(DestekTalebi::acikMi).toList());
            sistem.yanitla(aktifHesap, talep, sor("  Yanıt  ›  "));
        }
        TerminalGorunumu.basari("Mesaj kaydedildi.");
    }

    private void siparisIslemleri() {
        TerminalGorunumu.bolum("SİPARİŞ İŞLEMLERİ");
        System.out.println("  1  İptal et    2  Tekrar al    3  Randevu al    4  Puan ver");
        String karar = sor("  Seçim  ›  ");
        switch (karar) {
            case "1" -> {
                var kayitlar = new java.util.LinkedHashMap<String,String>();
                for (Siparis siparis : sistem.getSiparisler(aktifHesap)) {
                    if (sistem.iptalOlur(siparis.getTakipNumarasi()) && (siparis.getDurum() == SiparisDurumu.BEKLIYOR
                            || siparis.getDurum() == SiparisDurumu.KABUL_EDILDI))
                        kayitlar.put(siparis.getNumara(),siparis.getOzet());
                }
                for (GonderiTalebi g : sistem.getGonderiler(aktifHesap)) {
                    if (g.getGonderici() == aktifHesap && g.getDurum() != GonderiDurumu.REDDEDILDI
                            && g.getDurum() != GonderiDurumu.IPTAL && sistem.iptalOlur(g.getTakipNumarasi()))
                        kayitlar.put(g.getNumara(),g.getUrunAdi() + " × " + g.getAdet());
                }
                String no = kayitSec(List.copyOf(kayitlar.keySet()),n -> n,kayitlar::get);
                if (no == null || !evet(no + " iptal edilsin mi?")) return;
                sistem.iptalEt(aktifHesap, no);
            }
            case "2" -> {
                var s = kayitSec(sistem.getSiparisler(aktifHesap),Siparis::getNumara,Siparis::getOzet);
                if (s == null) return;
                sistem.tekrarSepeteEkle(aktifHesap,s.getNumara());
                System.out.println("  Sepete eklendi  ·  " + aktifHesap.sepetAdresi() + "  ·  " + aktifHesap.sepetTuru());
            }
            case "3", "4" -> {
                boolean puan = karar.equals("4");
                Kargo k = kargoSec(t -> t.getAlici().getTelefon().equals(aktifHesap.getTelefon())
                    && (puan ? t.getDurum() == KargoDurumu.TESLIM_EDILDI && t.getPuan() == 0
                    : t.getDurum().dagitimOncesi() && t.getTeslimatTercihi() == TeslimatTercihi.ADRESE));
                if (k == null) return;
                String no = k.getTakipNumarasi();
                sistem.kargoBul(aktifHesap, no, sor("  Takip doğrulama kodu  ›  "));
                if (puan) {
                    sistem.puanla(aktifHesap, no, sayi("Puan (1–5)"), sor("  Yorum  ›  "));
                } else {
                    var simdi = SunumSaati.simdi();
                    var gun = sec(Randevu.gunler(simdi));
                    var saatler = Randevu.saatler(gun,simdi);
                    var araliklar = saatler.stream().map(Randevu::aralik).toList();
                    int saat = saatler.get(araliklar.indexOf(sec(araliklar)));
                    sistem.randevuAl(aktifHesap,no,gun.atTime(saat,0));
                }
            }
            default -> { return; }
        }
        TerminalGorunumu.basari("İşlem tamamlandı.");
    }

    private Kutu kutuSor(Kutu mevcut) {
        System.out.println("  Paket  ·  " + mevcut + (mevcut.hassas() ? "  ·  Kırılabilir" : ""));
        if (!evet("Paket bilgileri değişsin mi?")) return mevcut;
        return new Kutu(sayi("En (cm)"), sayi("Boy (cm)"), sayi("Yükseklik (cm)"), evet("Kırılabilir mi?"));
    }

    private void yonetimMenusu() {
        Hesap h = aktifHesap;
        Yonetim.yetki(h);
        Yonetim y = sistem.yonetim();
        TerminalGorunumu.bolum("İŞLETME YÖNETİMİ");
        System.out.println("  1  Ürün ekle     2  Fiyat ve stok   3  Kuponlar     4  Tarife");
        System.out.println("  5  Filo ekle     6  Filo düzenle    7  Raporlar     8  İşlem günlüğü");
        System.out.println("  9  Kurye hesabı aç");
        switch (sor("  Seçim  ›  ")) {
            case "1" -> sistem.urunEkle(h, sor("  Ürün adı  ›  "), sor("  Açıklama  ›  "),
                Double.parseDouble(sor("  Ağırlık (kg)  ›  ").replace(',','.')), sayi("Fiyat"), sayi("Stok"), kutuSor(Kutu.varsayilan(0)));
            case "2" -> {
                Urun u = sec(sistem.katalog(h));
                String ad = sor("  Ürün adı (boş: koru)  ›  ");
                String aciklama = sor("  Açıklama (boş: koru)  ›  ");
                sistem.urunDuzenle(h,u,ad.isBlank() ? u.getAd() : ad,aciklama.isBlank() ? u.getAciklama() : aciklama,
                    sayi("Fiyat"),sayi("Stok"),evet("Satışa açık mı?"),kutuSor(u.getKutu()));
            }
            case "3" -> {
                y.kuponlar(h).forEach((kod,oran) -> System.out.println("  " + kod + "  %" + oran + "  ·  " + y.kuponHedefi(h,kod)));
                String kod = sor("  Kupon kodu  ›  ");
                int oran = sayi("İndirim yüzdesi (0: kaldır)");
                String hedef = oran == 0 ? "" : sor("  Kullanıcı adı (Enter: herkes)  ›  ");
                y.kuponAyarla(h,kod,oran,hedef.isEmpty() ? null : hesapServisi.musteriBul(hedef));
            }
            case "4" -> {
                System.out.println("  " + sistem.tarife());
                y.tarifeDegistir(h, new Tarife(sayi("Taban"), sayi("Kg / desi"), sayi("Ekspres farkı"),
                    sayi("Aynı gün farkı"), sayi("Kırılabilir farkı")));
            }
            case "9" -> {
                Kurye k = sec(y.ekip(h).stream().filter(t -> hesapServisi.kuryeHesabi(t) == null).toList());
                hesapServisi.kuryeHesabiAc(h,sistem,k,sor("  Kullanıcı adı  ›  "),
                    ParolaGirisi.oku("  Parola  ›  ",giris),sor("  Telefon  ›  "));
            }
            case "5" -> hesapServisi.ekipDuzenle(h, sistem, null, kuryeSor());
            case "6" -> {
                Kurye kurye = sec(y.ekip(h));
                hesapServisi.ekipDuzenle(h, sistem, kurye, evet("Ekipten kaldırılsın mı?") ? null : kuryeSor());
            }
            case "7" -> {
                int donem = sayi("1 Günlük   2 Haftalık   3 Aylık");
                if (donem < 1 || donem > 3) throw new IllegalArgumentException("Geçersiz dönem.");
                SatisRaporu r = new SatisRaporu(sistem, h, donem-1);
                long max = r.gelir().values().stream().mapToLong(v -> v).max().orElse(0);
                TerminalGorunumu.bolum("ONAYLANAN SATIŞLAR");
                r.gelir().forEach((gun, tutar) -> System.out.printf("  %s  %9d TL   %s%n", gun, tutar,
                    TerminalGorunumu.mavi("█".repeat((int) Math.round(32.0*tutar/Math.max(1,max))))));
                TerminalGorunumu.bolum("ÇOK SATANLAR");
                r.urunler().forEach(System.out::println);
                TerminalGorunumu.bolum("KURYE PERFORMANSI");
                r.kuryeler().forEach(System.out::println);
                return;
            }
            case "8" -> { y.gunluk(h).forEach(System.out::println); return; }
            default -> { return; }
        }
        TerminalGorunumu.basari("Değişiklik kaydedildi.");
    }

    private Kurye kuryeSor() {
        return new Kurye(sor("  Kurye adı  ›  "), sor("  Araç  ›  "), sor("  Plaka  ›  "));
    }


    private void gunIlerlet() {
        Yonetim.yetki(aktifHesap);
        TerminalGorunumu.bolum("GÜN İLERLET  ·  " + SunumSaati.tarih());
        System.out.println("  Kod girilmezse ertesi gün şubeye bırakılır.");
        System.out.println("  3 gün alınmazsa iadeye çıkar, ertesi gün geri döner.");
        int gun = sayi("Kaç gün ilerleyelim? (1–30, 0: geri)");
        if (gun == 0) return;
        if (!SunumSaati.aktif() && !evet("Sunuma geçilsin mi? Bundan sonraki işlemler kapanınca silinir.")) return;
        var hareketler = sistem.gunIlerlet(aktifHesap,gun);
        TerminalGorunumu.bolum("GÜN SONU  ·  " + SunumSaati.tarih());
        for (String satir : hareketler) System.out.println("  " + satir);
        System.out.println(TerminalGorunumu.soluk("  Sunum açık. Değişiklikler kalıcı kayda yazılmaz."));
    }

    private boolean operasyon(){
        while(true){
            var menu=new OperasyonMenu(new UygulamaVerisi(sistem,hesapServisi),aktifHesap,veriDeposu);
            TerminalGorunumu.bolum("OPERASYON  ·  "+SunumSaati.tarih()+(SunumSaati.aktif()?"  ·  Geçici oturum":""));
            var gruplar=menu.gruplar();
            for(int i=0;i<gruplar.size();i++) System.out.println("  "+(i+1)+"   "+gruplar.get(i));
            int i=sayi("Grup · 0 geri");
            if(i==0) return false;
            if(i<1 || i>gruplar.size()) continue;
            var islem=sec(menu.islemler(gruplar.get(i-1)));
            if(!SunumSaati.aktif() && islem.gecici() &&
                !evet("Sonraki işlemler kaydedilmeyecek. Geçici oturuma geçilsin mi?")) continue;
            var deger=new java.util.ArrayList<String>();
            for(var alan:islem.alanlar()){
                if(alan.secenek()==null) deger.add(sor("  "+alan.ad()+"  ›  "));
                else {System.out.println("  "+alan.ad());deger.add(sec(alan.secenek()));}
            }
            try{
                System.out.println(islem.uygula(deger.toArray(String[]::new)));
                if(menu.geri()!=null){
                    sistem=menu.geri().getKargoSistemi();
                    hesapServisi=menu.geri().getHesapServisi();
                    return true;
                }
                kaydet();
            }catch(IOException|IllegalStateException|IllegalArgumentException e){TerminalGorunumu.uyari(e.getMessage());}
            bekle();
        }
    }

}
