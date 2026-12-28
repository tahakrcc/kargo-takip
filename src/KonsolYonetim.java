
final class KonsolYonetim {
    private final KonsolOturumu oturum;

    KonsolYonetim(KonsolOturumu oturum) {
        this.oturum = oturum;
    }

    void siparisTalepleri() {
        TerminalGorunumu.bolum("SİPARİŞ TALEPLERİ");
        var bekleyen = oturum.sistem().getSiparisler().stream().filter(t -> t.getDurum() == SiparisDurumu.BEKLIYOR).toList();
        var secim = oturum.kayitSec(bekleyen,t -> t.getNumara(),
            t -> t.getAlici().getAd() + "  ·  " + t.getOzet() + "  ·  " + t.getGenelToplam() + " TL  ·  " + t.getPaket());
        if (secim == null) return;
        String numara = secim.getNumara();
        String karar = oturum.sor("  [E] Kabul et  [H] Reddet  ›  ");
        if (karar.equalsIgnoreCase("E")) {
            Kargo kargo = oturum.sistem().siparisKabulEt(oturum.gorevli(), numara);
            TerminalGorunumu.basari("Kargo oluşturuldu: " + new TakipBaglantisi().olustur(kargo.getTakipNumarasi()));
        } else if (karar.equalsIgnoreCase("H")) {
            oturum.sistem().siparisReddet(oturum.gorevli(), numara);
            TerminalGorunumu.basari("Sipariş reddedildi; ücret müşterinin cüzdanına döndü.");
        } else TerminalGorunumu.uyari("E veya H girin.");
    }

    void gonderiTalepleri() {
        TerminalGorunumu.bolum("GÖNDERİ TALEPLERİ");
        var bekleyen = oturum.sistem().getGonderiler().stream().filter(t -> t.getDurum() == GonderiDurumu.GOREVLI_ONAYI).toList();
        var secim = oturum.kayitSec(bekleyen,t -> t.getNumara(),
            t -> t.getGonderici().getAd() + " → " + t.getAlici().getAd() + "  ·  " + t.getUrunAdi() + " × " + t.getAdet() + "\n       " + t.getAdres());
        if (secim == null) return;
        String numara = secim.getNumara();
        String karar = oturum.sor("  [E] Kabul et  [H] Reddet  ›  ");
        if (karar.equalsIgnoreCase("E")) {
            Kargo kargo = oturum.sistem().gonderiKabulEt(oturum.gorevli(), numara);
            TerminalGorunumu.basari("Kargo oluşturuldu: " + new TakipBaglantisi().olustur(kargo.getTakipNumarasi()));
        } else if (karar.equalsIgnoreCase("H")) {
            oturum.sistem().gonderiReddet(oturum.gorevli(), numara);
            TerminalGorunumu.basari("Gönderi reddedildi; ürün ve ücret iade edildi.");
        } else TerminalGorunumu.uyari("E veya H girin.");
    }

    void iadeTalepleri() {
        TerminalGorunumu.bolum("İADE TALEPLERİ");
        var bekleyen = oturum.sistem().getIadeler().stream().filter(t -> t.getDurum() == IadeDurumu.BEKLIYOR).toList();
        var secim = oturum.kayitSec(bekleyen,t -> t.getNumara(),
            t -> t.getSiparis().getHesap().getAd() + "  ·  " + t.ozet() + "  ·  " + t.getNeden());
        if (secim == null) return;
        String numara = secim.getNumara();
        String karar = oturum.sor("  [E] Evden alımı onayla  [Ş] Şubede teslim al  [H] Reddet  ›  ");
        if (karar.equalsIgnoreCase("Ş") || karar.equalsIgnoreCase("S")) {
            var kargo = oturum.sistem().iadeKabulEt(oturum.gorevli(), numara);
            TerminalGorunumu.basari("İade şubede teslim alındı · " + kargo.getTakipNumarasi());
        } else if (karar.equalsIgnoreCase("E")) {
            oturum.sistem().evdenIadeOnayla(oturum.hesap(), numara);
            TerminalGorunumu.basari("Evden iade alımı Ece Kaya’ya atandı.");
        } else if (karar.equalsIgnoreCase("H")) {
            oturum.sistem().iadeReddet(oturum.gorevli(), numara);
            TerminalGorunumu.basari("İade reddedildi; ürünler envantere döndü.");
        } else TerminalGorunumu.uyari("E, Ş veya H girin.");
    }

    void bakiyeYukle() {
        TerminalGorunumu.bolum("BAKİYE YÜKLE");
        String kullaniciAdi = oturum.sor("  Müşteri kullanıcı adı  ›  ");
        int tutar = oturum.adetSor("  Yüklenecek tutar (TL)  ›  ");
        if (tutar == 0) return;
        oturum.hesaplar().bakiyeYukle(oturum.hesap(), kullaniciAdi, tutar);
        oturum.sistem().yonetim().kaydet(oturum.hesap().getAd(), kullaniciAdi + " hesabına " + tutar + " TL yüklendi");
        TerminalGorunumu.basari(tutar + " TL demo bakiye yüklendi.");
    }

    void kullaniciOlustur() {
        TerminalGorunumu.bolum("YENİ KULLANICI");
        String kullaniciAdi = oturum.sor("  Kullanıcı adı       ›  ");
        String parola = oturum.parolaSor("  Parola              ›  ");
        String ad = oturum.sor("  Ad soyad            ›  ");
        String telefon = oturum.sor("  Telefon             ›  ");
        String rolSecimi = oturum.sor("  Rol [M: müşteri, G: görevli]  ›  ");
        HesapRolu rol = rolSecimi.equalsIgnoreCase("M") ? HesapRolu.MUSTERI
            : rolSecimi.equalsIgnoreCase("G") ? HesapRolu.GOREVLI : null;
        Hesap hesap = oturum.hesaplar().kullaniciOlustur(oturum.hesap(), kullaniciAdi, parola, ad, telefon, rol);
        oturum.sistem().yonetim().kaydet(oturum.hesap().getAd(), kullaniciAdi + " hesabı oluşturuldu");
        TerminalGorunumu.basari(hesap.getAd() + " için " + hesap.getRol().getBaslik().toLowerCase() + " hesabı oluşturuldu.");
    }

    void yonetimMenusu() {
        Hesap h = oturum.hesap();
        Yonetim.yetki(h);
        Yonetim y = oturum.sistem().yonetim();
        TerminalGorunumu.bolum("İŞLETME YÖNETİMİ");
        System.out.println("  1  Ürün ekle     2  Fiyat ve stok   3  Kuponlar     4  Tarife");
        System.out.println("  5  Filo ekle     6  Filo düzenle    7  Raporlar     8  İşlem günlüğü");
        System.out.println("  9  Kurye hesabı aç");
        switch (oturum.sor("  Seçim  ›  ")) {
            case "1" -> oturum.sistem().urunEkle(h, oturum.sor("  Ürün adı  ›  "), oturum.sor("  Açıklama  ›  "),
                Double.parseDouble(oturum.sor("  Ağırlık (kg)  ›  ").replace(',','.')), oturum.sayi("Fiyat"), oturum.sayi("Stok"), oturum.kutuSor(Kutu.varsayilan(0)));
            case "2" -> {
                Urun u = oturum.sec(oturum.sistem().katalog(h));
                String ad = oturum.sor("  Ürün adı (boş: koru)  ›  ");
                String aciklama = oturum.sor("  Açıklama (boş: koru)  ›  ");
                oturum.sistem().urunDuzenle(h,u,ad.isBlank() ? u.getAd() : ad,aciklama.isBlank() ? u.getAciklama() : aciklama,
                    oturum.sayi("Fiyat"),oturum.sayi("Stok"),oturum.evet("Satışa açık mı?"),oturum.kutuSor(u.getKutu()));
            }
            case "3" -> {
                y.kuponlar(h).forEach((kod,oran) -> System.out.println("  " + kod + "  %" + oran + "  ·  " + y.kuponHedefi(h,kod)));
                String kod = oturum.sor("  Kupon kodu  ›  ");
                int oran = oturum.sayi("İndirim yüzdesi (0: kaldır)");
                String hedef = oran == 0 ? "" : oturum.sor("  Kullanıcı adı (Enter: herkes)  ›  ");
                y.kuponAyarla(h,kod,oran,hedef.isEmpty() ? null : oturum.hesaplar().musteriBul(hedef));
            }
            case "4" -> {
                System.out.println("  " + oturum.sistem().tarife());
                y.tarifeDegistir(h, new Tarife(oturum.sayi("Taban"), oturum.sayi("Kg / desi"), oturum.sayi("Ekspres farkı"),
                    oturum.sayi("Aynı gün farkı"), oturum.sayi("Kırılabilir farkı")));
            }
            case "9" -> {
                Kurye k = oturum.sec(y.ekip(h).stream().filter(t -> oturum.hesaplar().kuryeHesabi(t) == null).toList());
                oturum.hesaplar().kuryeHesabiAc(h,oturum.sistem(),k,oturum.sor("  Kullanıcı adı  ›  "),
                    oturum.parolaSor("  Parola  ›  "),oturum.sor("  Telefon  ›  "));
            }
            case "5" -> oturum.hesaplar().ekipDuzenle(h, oturum.sistem(), null, kuryeSor());
            case "6" -> {
                Kurye kurye = oturum.sec(y.ekip(h));
                oturum.hesaplar().ekipDuzenle(h, oturum.sistem(), kurye, oturum.evet("Ekipten kaldırılsın mı?") ? null : kuryeSor());
            }
            case "7" -> {
                int donem = oturum.sayi("1 Günlük   2 Haftalık   3 Aylık");
                if (donem < 1 || donem > 3) throw new IllegalArgumentException("Geçersiz dönem.");
                SatisRaporu r = new SatisRaporu(oturum.sistem(), h, donem-1);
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
        return new Kurye(oturum.sor("  Kurye adı  ›  "), oturum.sor("  Araç  ›  "), oturum.sor("  Plaka  ›  "));
    }

    void gunIlerlet() {
        Yonetim.yetki(oturum.hesap());
        TerminalGorunumu.bolum("GÜN İLERLET  ·  " + SunumSaati.tarih());
        System.out.println("  Kod girilmezse ertesi gün şubeye bırakılır.");
        System.out.println("  3 gün alınmazsa iadeye çıkar, ertesi gün geri döner.");
        int gun = oturum.sayi("Kaç gün ilerleyelim? (1–30, 0: geri)");
        if (gun == 0) return;
        if (!SunumSaati.aktif() && !oturum.evet("Sunuma geçilsin mi? Bundan sonraki işlemler kapanınca silinir.")) return;
        var hareketler = oturum.sistem().gunIlerlet(oturum.hesap(),gun);
        TerminalGorunumu.bolum("GÜN SONU  ·  " + SunumSaati.tarih());
        for (String satir : hareketler) System.out.println("  " + satir);
        System.out.println(TerminalGorunumu.soluk("  Sunum açık. Değişiklikler kalıcı kayda yazılmaz."));
    }

}
