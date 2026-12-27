import java.util.List;
import java.util.Map;

final class KonsolMagaza {
    private final KonsolOturumu oturum;

    KonsolMagaza(KonsolOturumu oturum) {
        this.oturum = oturum;
    }

    void magaza() {
        while (true) {
            TerminalGorunumu.bolum("TK MAĞAZA");
            String arama = oturum.sor("  Ürün adıyla ara (0: geri, boş: tümü)  ›  ");
            if (arama.equals("0")) return;
            List<Urun> bulunanlar = oturum.sistem().urunAra(arama);
            if (bulunanlar.isEmpty()) {
                TerminalGorunumu.uyari("Ürün bulunamadı.");
                continue;
            }
            for (Urun urun : bulunanlar) {
                System.out.println("  " + urun.getId() + "  " + urun.getAd() + "  ·  " + urun.getFiyat()
                    + " TL  ·  " + urun.getAgirlikKg() + " kg  ·  Stok " + urun.getStok());
            }
            String secim = oturum.sor("  Sepete eklenecek ürün numarası (0: yeniden ara)  ›  ");
            if (secim.equals("0")) continue;
            Urun urun = oturum.sistem().getUrunler().stream()
                .filter(kayit -> String.valueOf(kayit.getId()).equals(secim) && bulunanlar.contains(kayit))
                .findFirst().orElse(null);
            if (urun == null) {
                TerminalGorunumu.uyari("Listeden bir ürün numarası seçin.");
                continue;
            }
            int adet = oturum.adetSor("  Adet (0: iptal)  ›  ");
            if (adet == 0) continue;
            try {
                oturum.hesap().sepeteEkle(urun, adet);
                TerminalGorunumu.basari(urun.getAd() + " x" + adet + " sepete eklendi.");
                if (oturum.hesap().getSepetKutusu().siniriAsiyor()) TerminalGorunumu.uyari("30 desi aşıldı. Sepetten ürün çıkarın.");
                else System.out.println("  Sepet toplamı: " + oturum.sistem().sepetToplam(oturum.hesap()) + " TL");
            } catch (IllegalArgumentException hata) {
                TerminalGorunumu.uyari(hata.getMessage());
            }
        }
    }

    void sepet() {
        while (true) {
            TerminalGorunumu.bolum("SEPETİM");
            if (oturum.hesap().sepetBosMu()) {
                System.out.println("  Sepetiniz boş.");
                return;
            }
            for (SepetKalemi kalem : oturum.hesap().getSepetKalemleri()) {
                System.out.println("  " + kalem.getUrun().getId() + "  " + kalem.getUrun().getAd()
                    + " x" + kalem.getAdet() + "  ·  " + kalem.getTutar() + " TL");
            }
            Kutu kutu = oturum.hesap().getSepetKutusu();
            if (kutu.siniriAsiyor()) {
                TerminalGorunumu.uyari("30 desi aşıldı. Sepetten ürün çıkarın.");
            } else {
                System.out.println("  Ürünler: " + oturum.hesap().getSepetUrunTutari() + " TL  ·  Ağırlık: "
                    + oturum.hesap().getSepetAgirligi() + " kg  ·  Tahmini kargo: " + oturum.sistem().sepetKargo(oturum.hesap()) + " TL");
                System.out.println("  Genel toplam: " + oturum.sistem().sepetToplam(oturum.hesap()) + " TL  ·  Bakiye: "
                    + oturum.hesap().getBakiye() + " TL");
            }
            String secim = oturum.sor("  [1] Siparişi tamamla  [2] Ürün çıkar  [0] Geri  ›  ");
            if (secim.equals("0")) return;
            if (secim.equals("2")) {
                String id = oturum.sor("  Çıkarılacak ürün numarası  ›  ");
                for (SepetKalemi kalem : oturum.hesap().getSepetKalemleri()) {
                    if (String.valueOf(kalem.getUrun().getId()).equals(id)) oturum.hesap().sepettenCikar(kalem.getUrun());
                }
                continue;
            }
            if (!secim.equals("1")) {
                TerminalGorunumu.uyari("Geçerli bir seçenek girin.");
                continue;
            }
            if (kutu.siniriAsiyor()) continue;
            String adres = oturum.adresSec(oturum.hesap().sepetAdresi());
            if (adres == null) return;
            Paket paket = oturum.paketSor(kutu,oturum.hesap().getSepetAgirligi(),oturum.hesap().sepetTuru());
            oturum.sistem().yonetim().uygunKuponlar(oturum.hesap()).forEach((kod,oran) ->
                System.out.println("  " + kod + "  ·  %" + oran + " indirim"));
            String kupon = oturum.sor("  Kupon kodu (yoksa Enter)  ›  ");
            int indirim = oturum.sistem().yonetim().indirim(oturum.hesap(), kupon, oturum.hesap().getSepetUrunTutari());
            int kargo = oturum.sistem().tarife().hesapla(oturum.hesap().getSepetAgirligi(), paket);
            int toplam = oturum.hesap().getSepetUrunTutari() + kargo - indirim;
            System.out.println("  " + paket + "  ·  Kargo " + kargo + " TL  ·  İndirim " + indirim + " TL");
            System.out.println("  " + adres + "\n  " + oturum.hesap().bakiyeOzeti(toplam));
            if (toplam > oturum.hesap().getBakiye()) continue;
            if (!oturum.sor("  " + toplam + " TL ödenecek. Onaylıyor musunuz? [E/H]  ›  ").equalsIgnoreCase("E")) continue;
            try {
                Siparis siparis = oturum.sistem().sepettenSiparisOlustur(oturum.hesap(), adres, paket, kupon);
                TerminalGorunumu.basari("Sipariş alındı: " + siparis.getNumara() + ". Görevli onayı bekleniyor.");
                return;
            } catch (IllegalArgumentException hata) {
                TerminalGorunumu.uyari(hata.getMessage());
            }
        }
    }

    void siparisleriListele() {
        TerminalGorunumu.bolum("SİPARİŞLERİM");
        if (oturum.sistem().getSiparisler(oturum.hesap()).isEmpty()) System.out.println("  Henüz siparişiniz yok.");
        for (Siparis siparis : oturum.sistem().getSiparisler(oturum.hesap())) {
            System.out.println("  " + siparis.getNumara() + "  " + siparis.getOzet() + "  ·  "
                + siparis.getGenelToplam() + " TL  ·  " + siparis.getDurum().getBaslik() + "  ·  " + siparis.getPaket());
            if (siparis.getTakipNumarasi() != null) {
                System.out.println("      " + oturum.sistem().takipBilgisi(oturum.hesap(), siparis.getTakipNumarasi()));
            }
        }
        System.out.println("  Bildirimlerim menüsünde " + oturum.sistem().okunmamisBildirimSayisi(oturum.hesap()) + " okunmamış bildirim var.");
    }

    void envanteriListele() {
        TerminalGorunumu.bolum("ENVANTERİM");
        Map<Urun, Integer> urunler = oturum.hesap().getEnvanterUrunleri();
        if (urunler.isEmpty()) System.out.println("  Teslim alınmış ürününüz yok.");
        for (Map.Entry<Urun, Integer> kayit : urunler.entrySet()) {
            System.out.println("  " + kayit.getKey().getId() + "  " + kayit.getKey().getAd()
                + "  ·  " + kayit.getValue() + " adet  ·  " + kayit.getKey().getAgirlikKg() + " kg/adet");
        }
    }

    void kargoGonder() {
        if (oturum.hesap().getEnvanterUrunleri().isEmpty()) {
            TerminalGorunumu.uyari("Gönderebileceğiniz ürün yok. Satın aldığınız ürün teslim edilince envantere geçer.");
            return;
        }
        envanteriListele();
        String id = oturum.sor("  Gönderilecek ürün numarası (0: geri)  ›  ");
        if (id.equals("0")) return;
        Urun urun = oturum.hesap().getEnvanterUrunleri().keySet().stream()
            .filter(kayit -> String.valueOf(kayit.getId()).equals(id)).findFirst().orElse(null);
        if (urun == null || oturum.hesap().getEnvanterAdet(urun) == 0) {
            TerminalGorunumu.uyari("Bu ürün envanterinizde yok.");
            return;
        }
        int sinir = oturum.hesap().gonderilebilirAdet(urun);
        if (sinir == 0) throw new IllegalArgumentException("Ürün paket sınırını aşıyor.");
        int adet;
        do {
            adet = oturum.adetSor("  Adet (en fazla " + sinir + ", 0: geri)  ›  ");
            if (adet == 0) return;
            if (adet > sinir) TerminalGorunumu.uyari("En fazla " + sinir + " adet gönderebilirsiniz.");
        } while (adet > sinir);
        String kullaniciAdi = oturum.sor("  Alıcının kullanıcı adı (0: geri)  ›  ");
        if (kullaniciAdi.equals("0")) return;
        Hesap alici = oturum.hesaplar().musteriBul(kullaniciAdi);
        if (alici == oturum.hesap()) throw new IllegalArgumentException("Kendinize kargo gönderemezsiniz.");
        System.out.println("  " + alici.iletisimOzeti() + "  ·  Teslimat adresini alıcı seçecek.");
        String secim = oturum.sor("  Ücreti kim ödeyecek? [1] Ben  [2] Alıcı  ›  ");
        OdemeTipi tip = secim.equals("1") ? OdemeTipi.GONDERICI
            : secim.equals("2") ? OdemeTipi.ALICI : null;
        if (tip == null) {
            TerminalGorunumu.uyari("Ödeme seçimi geçersiz.");
            return;
        }
        Paket paket = oturum.paketSor(urun.getKutu().cogalt(adet),urun.getAgirlikKg()*adet,new StandartKargo());
        int ucret = oturum.sistem().tarife().hesapla(urun.getAgirlikKg() * adet, paket);
        System.out.println("  " + urun.getAd() + " x" + adet + "  →  " + alici.getAd()
            + "  ·  Kargo: " + ucret + " TL  ·  " + tip.getBaslik());
        if (tip == OdemeTipi.GONDERICI) {
            System.out.println("  " + oturum.hesap().bakiyeOzeti(ucret));
            if (ucret > oturum.hesap().getBakiye()) return;
        }
        if (!oturum.sor("  Gönderi talebi oluşturulsun mu? [E/H]  ›  ").equalsIgnoreCase("E")) return;
        GonderiTalebi talep = oturum.sistem().gonderiTalebiOlustur(oturum.hesap(), alici, urun, adet, "", tip, paket);
        TerminalGorunumu.basari(talep.getNumara() + " oluşturuldu. " + talep.getDurum().getBaslik());
    }

    void gonderilerim() {
        TerminalGorunumu.bolum("GÖNDERİLERİM");
        if (oturum.sistem().getGonderiler(oturum.hesap()).isEmpty()) {
            System.out.println("  Henüz gönderiniz yok.");
            return;
        }
        var bekleyen = new java.util.ArrayList<GonderiTalebi>();
        for (GonderiTalebi talep : oturum.sistem().getGonderiler(oturum.hesap())) {
            String yon = talep.getGonderici() == oturum.hesap() ? "Gönderilen" : "Gelen";
            System.out.println("  " + talep.getNumara() + "  " + yon + "  ·  " + talep.getUrunAdi()
                + " x" + talep.getAdet() + "  ·  " + talep.getDurum().getBaslik() + "  ·  " + talep.getUcret() + " TL  ·  " + talep.getPaket());
            if (talep.getTakipNumarasi() != null) {
                System.out.println("      " + oturum.sistem().takipBilgisi(oturum.hesap(), talep.getTakipNumarasi()));
            }
            if (talep.getAlici() == oturum.hesap() && talep.getDurum() == GonderiDurumu.ALICI_ONAYI) bekleyen.add(talep);
        }
        if (bekleyen.isEmpty()) return;
        TerminalGorunumu.bolum("ALICI ONAYI");
        var talep = oturum.kayitSec(bekleyen, t -> t.getNumara(), t -> t.getGonderici().iletisimOzeti()
            + "  ·  " + t.getUrunAdi() + " × " + t.getAdet() + "  ·  " + t.getOdemeTipi().getBaslik());
        if (talep == null) return;
        String karar = oturum.sor("  [E] Adres seç ve incele  [H] Reddet  [0] Geri  ›  ");
        if (karar.equalsIgnoreCase("H")) {
            if (oturum.evet("Gönderi reddedilsin mi?")) oturum.sistem().aliciReddet(oturum.hesap(),talep.getNumara());
        } else if (karar.equalsIgnoreCase("E")) {
            String yer = oturum.adresSec(oturum.hesap().varsayilanAdres());
            if (yer == null) return;
            System.out.println(talep.onayOzeti(yer));
            boolean ode = talep.getOdemeTipi() == OdemeTipi.ALICI;
            if (ode && talep.getUcret() > oturum.hesap().getBakiye()) return;
            if (oturum.evet(ode ? "Onaylayıp ödemek istiyor musunuz?" : "Gönderi onaylansın mı?")) {
                oturum.sistem().aliciOnayla(oturum.hesap(),talep.getNumara(),yer);
                TerminalGorunumu.basari("Gönderi görevli onayına iletildi.");
            }
        }
    }

    void cuzdanGoster() {
        TerminalGorunumu.bolum("CÜZDANIM");
        System.out.println("  Demo bakiye: " + oturum.hesap().getBakiye() + " TL");
        for (ParaHareketi hareket : oturum.hesap().getParaHareketleri()) {
            System.out.println("  " + hareket.getZaman() + "  " + hareket.getAciklama()
                + "  " + (hareket.getTutar() > 0 ? "+" : "") + hareket.getTutar() + " TL");
        }
    }

    void iadeMenusu() {
        TerminalGorunumu.bolum("İADELERİM");
        for (IadeTalebi talep : oturum.sistem().getIadeler(oturum.hesap())) {
            System.out.println("  " + talep.getNumara() + "  ·  " + talep.getSiparis().getNumara()
                + "  ·  " + talep.getDurum().getBaslik());
            if (talep.getTakipNumarasi() != null) {
                System.out.println("      " + oturum.sistem().takipBilgisi(oturum.hesap(), talep.getTakipNumarasi()));
            }
        }
        var uygun = oturum.sistem().getSiparisler(oturum.hesap()).stream().filter(oturum.sistem()::iadeUygun).toList();
        var siparis = oturum.kayitSec(uygun,Siparis::getNumara,s -> s.getOzet() + "  ·  İade tutarı  " + s.getGenelToplam() + " TL");
        if (siparis == null) return;
        String numara = siparis.getNumara();
        System.out.println("  Neden: [1] Hasarlı ürün  [2] Yanlış ürün  [3] Beklentiyi karşılamadı  [4] Diğer");
        String secim = oturum.sor("  Seçim  ›  ");
        String neden = switch (secim) {
            case "1" -> "Hasarlı ürün";
            case "2" -> "Yanlış ürün";
            case "3" -> "Beklentiyi karşılamadı";
            case "4" -> oturum.sor("  İade nedeni  ›  ");
            default -> "";
        };
        if (neden.isBlank()) {
            TerminalGorunumu.uyari("Geçerli iade nedeni seçin.");
            return;
        }
        if (!oturum.sor("  İade talebi oluşturulsun mu? [E/H]  ›  ").equalsIgnoreCase("E")) return;
        IadeTalebi talep = oturum.sistem().iadeTalebiOlustur(oturum.hesap(), numara, neden);
        TerminalGorunumu.basari(talep.getNumara() + " oluşturuldu. Görevli onayı bekleniyor.");
    }

    void siparisIslemleri() {
        TerminalGorunumu.bolum("SİPARİŞ İŞLEMLERİ");
        System.out.println("  1  İptal et    2  Tekrar al    3  Randevu al    4  Puan ver");
        String karar = oturum.sor("  Seçim  ›  ");
        switch (karar) {
            case "1" -> {
                var kayitlar = new java.util.LinkedHashMap<String,String>();
                for (Siparis siparis : oturum.sistem().getSiparisler(oturum.hesap())) {
                    if (oturum.sistem().iptalOlur(siparis.getTakipNumarasi()) && (siparis.getDurum() == SiparisDurumu.BEKLIYOR
                            || siparis.getDurum() == SiparisDurumu.KABUL_EDILDI))
                        kayitlar.put(siparis.getNumara(),siparis.getOzet());
                }
                for (GonderiTalebi g : oturum.sistem().getGonderiler(oturum.hesap())) {
                    if (g.getGonderici() == oturum.hesap() && g.getDurum() != GonderiDurumu.REDDEDILDI
                            && g.getDurum() != GonderiDurumu.IPTAL && oturum.sistem().iptalOlur(g.getTakipNumarasi()))
                        kayitlar.put(g.getNumara(),g.getUrunAdi() + " × " + g.getAdet());
                }
                String no = oturum.kayitSec(List.copyOf(kayitlar.keySet()),n -> n,kayitlar::get);
                if (no == null || !oturum.evet(no + " iptal edilsin mi?")) return;
                oturum.sistem().iptalEt(oturum.hesap(), no);
            }
            case "2" -> {
                var s = oturum.kayitSec(oturum.sistem().getSiparisler(oturum.hesap()),Siparis::getNumara,Siparis::getOzet);
                if (s == null) return;
                oturum.sistem().tekrarSepeteEkle(oturum.hesap(),s.getNumara());
                System.out.println("  Sepete eklendi  ·  " + oturum.hesap().sepetAdresi() + "  ·  " + oturum.hesap().sepetTuru());
            }
            case "3", "4" -> {
                boolean puan = karar.equals("4");
                Kargo k = oturum.kargoSec(t -> t.getAlici().getTelefon().equals(oturum.hesap().getTelefon())
                    && (puan ? t.getDurum() == KargoDurumu.TESLIM_EDILDI && t.getPuan() == 0
                    : t.getDurum().dagitimOncesi() && t.getTeslimatTercihi() == TeslimatTercihi.ADRESE));
                if (k == null) return;
                String no = k.getTakipNumarasi();
                oturum.sistem().kargoBul(oturum.hesap(), no, oturum.sor("  Takip doğrulama kodu  ›  "));
                if (puan) {
                    oturum.sistem().puanla(oturum.hesap(), no, oturum.sayi("Puan (1–5)"), oturum.sor("  Yorum  ›  "));
                } else {
                    var simdi = SunumSaati.simdi();
                    var gun = oturum.sec(Randevu.gunler(simdi));
                    var saatler = Randevu.saatler(gun,simdi);
                    var araliklar = saatler.stream().map(Randevu::aralik).toList();
                    int saat = saatler.get(araliklar.indexOf(oturum.sec(araliklar)));
                    oturum.sistem().randevuAl(oturum.hesap(),no,gun.atTime(saat,0));
                }
            }
            default -> { return; }
        }
        TerminalGorunumu.basari("İşlem tamamlandı.");
    }

}
