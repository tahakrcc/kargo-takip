import java.io.IOException;
import java.util.List;

final class KonsolKargo {
    private final KonsolOturumu oturum;

    KonsolKargo(KonsolOturumu oturum) {
        this.oturum = oturum;
    }

    void kargoFisi() {
        TerminalGorunumu.bolum("KARGO FİŞİ");
        Kargo kayit = oturum.kargoSec(k -> true);
        if (kayit == null) return;
        String numara = kayit.getTakipNumarasi();
        String kod = oturum.musteriMi() ? oturum.sor("  6 haneli takip doğrulama kodu  ›  ") : "";
        String fis = oturum.sistem().fisMetni(oturum.hesap(), numara, kod);
        System.out.println("\n" + fis);
        if (oturum.sor("  Fiş ve QR kodlu etiket kaydedilsin mi? (TXT + PNG) [E/H]  ›  ").equalsIgnoreCase("E")) {
            try {
                String yol = new KargoFisi().kaydet(numara.trim().toUpperCase(), fis).toString();
                TerminalGorunumu.basari("Fiş ve etiket kaydedildi: " + yol);
            } catch (IOException hata) {
                TerminalGorunumu.uyari("Fiş kaydedilemedi: " + hata.getMessage());
            }
        }
    }

    void takipSorgula() {
        TerminalGorunumu.bolum("KARGO TAKİP");
        Kargo kargo = oturum.kargoSec(k -> true);
        if (kargo != null) kargoGoster(kargo);
    }

    void girissizTakip(String ilk) {
        TerminalGorunumu.bolum("GİRİŞSİZ KARGO TAKİP");
        String baglanti = ilk.isBlank() ? oturum.sor("  Takip bağlantısı veya numarası (0: geri)  ›  ") : ilk;
        if (baglanti.equals("0")) return;
        for (int deneme = 1; deneme <= 3; deneme++) {
            String kod = oturum.sor("  6 haneli doğrulama kodu (0: geri)  ›  ");
            if (kod.equals("0")) return;
            try {
                Kargo kargo = oturum.sistem().girissizTakip(baglanti, kod);
                new HalkaAcikTakipGorunumu().goster(kargo, oturum.sistem().getRota(kargo));
                return;
            } catch (IllegalArgumentException hata) {
                TerminalGorunumu.uyari(hata.getMessage());
                if (deneme < 3) baglanti = oturum.sor("  Bağlantıyı tekrar girin (0: geri)  ›  ");
                if (baglanti.equals("0")) return;
            }
        }
        TerminalGorunumu.uyari("Üç başarısız denemeden sonra açılış ekranına dönüldü.");
    }

    void teslimatTercihiIslemi() {
        TerminalGorunumu.bolum("TESLİMAT TERCİHİ");
        Kargo secilen = oturum.kargoSec(k -> k.getAlici().getTelefon().equals(oturum.hesap().getTelefon())
            && !oturum.sistem().iadeKargosuMu(k) && k.getDurum().dagitimOncesi());
        if (secilen == null) return;
        String kod = oturum.sor("  6 haneli doğrulama kodu (0: geri)  ›  ");
        if (kod.equals("0")) return;
        Kargo kargo = oturum.sistem().kargoBul(oturum.hesap(),secilen.getTakipNumarasi(),kod);
        System.out.println("  Şu an: " + kargo.getTeslimatTercihi().getBaslik());
        teslimatTercihiSor(kargo, kod);
    }

    private void teslimatTercihiSor(Kargo kargo, String kod) {
        if (!kargo.getAlici().getTelefon().equals(oturum.hesap().getTelefon())
                || oturum.sistem().iadeKargosuMu(kargo) || !kargo.getDurum().dagitimOncesi()) return;
        String secim = oturum.sor("\n  Teslimat tercihi [1: adrese, 2: şubeden, 0: değiştirme]  ›  ");
        if (secim.equals("0")) return;
        TeslimatTercihi tercih = switch (secim) {
            case "1" -> TeslimatTercihi.ADRESE;
            case "2" -> TeslimatTercihi.SUBEDEN;
            default -> throw new IllegalArgumentException("1, 2 veya 0 girin.");
        };
        oturum.sistem().teslimatTercihiDegistir(oturum.hesap(), kargo.getTakipNumarasi(), kod, tercih);
        TerminalGorunumu.basari("Teslimat tercihi: " + tercih.getBaslik());
    }

    void kargoIlerlet() {
        TerminalGorunumu.bolum("DURUM GÜNCELLE");
        Kargo kargo = oturum.kargoSec(k -> !k.kapandiMi());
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
        if (kargo.getDurum() == KargoDurumu.DAGITIMDA && !kargo.subeSuresiDoldu() && !oturum.sistem().iadeKargosuMu(kargo)) {
            while (true) {
                String kod = oturum.sor("  " + (kargo.getTeslimatTercihi() == TeslimatTercihi.SUBEDEN
                    ? "Şube teslimat kodu" : "Alıcının 4 haneli teslimat kodu") + " (0: geri)  ›  ");
                if (kod.equals("0")) return;
                try {
                    String teslimAlan = oturum.adSor("  Teslim alan kişi (0: geri)  ›  ");
                    if (teslimAlan == null) return;
                    oturum.sistem().kargoIlerlet(oturum.gorevli(), kargo.getTakipNumarasi(), kod, teslimAlan);
                    break;
                } catch (IllegalArgumentException hata) {
                    TerminalGorunumu.uyari(hata.getMessage() + " Tekrar girin.");
                }
            }
        } else {
            oturum.sistem().kargoIlerlet(oturum.gorevli(), kargo.getTakipNumarasi());
        }
        TerminalGorunumu.basari(kargo.getTakipNumarasi() + "  ·  " + kargo.getGorunenDurum());
        kargoGoster(kargo);
    }

    void teslimatDenemesi() {
        TerminalGorunumu.bolum("TESLİMAT DENEMESİ");
        Kargo kargo = oturum.kargoSec(k -> k.teslimatBasarisizMi() || k.getDurum() == KargoDurumu.DAGITIMDA && k.getTeslimatTercihi() == TeslimatTercihi.ADRESE);
        if (kargo == null) return;
        if (kargo.teslimatBasarisizMi()) {
            if (kargo.getTeslimatDenemesi() >= 2) throw new IllegalStateException("Paketi 16 → Şube ve depo → Geri al ile teslim alın.");
            String cevap = oturum.sor("  Yeniden dağıtıma çıkarılsın mı? [E/H]  ›  ");
            if (cevap.equalsIgnoreCase("E")) {
                oturum.sistem().yenidenDagitimaCikar(oturum.gorevli(), kargo.getTakipNumarasi());
                TerminalGorunumu.basari("Kargo yeniden dağıtıma çıkarıldı.");
            }
        } else if (kargo.getDurum() == KargoDurumu.DAGITIMDA
                && kargo.getTeslimatTercihi() == TeslimatTercihi.ADRESE) {
            String neden = oturum.sor("  Teslim edilememe nedeni (0: geri)  ›  ");
            if (!neden.equals("0")) {
                oturum.sistem().teslimEdilemedi(oturum.gorevli(), kargo.getTakipNumarasi(), neden);
                TerminalGorunumu.basari("Teslimat denemesi kaydedildi. Müşteriye bildirim gönderildi.");
            }
        } else TerminalGorunumu.uyari("Kargo dağıtım aşamasında değil.");
    }

    void kargoOlustur() {
        while (true) {
            TerminalGorunumu.bolum("YENİ KARGO");
            System.out.println(TerminalGorunumu.soluk("  İstediğiniz alanda 0 yazarak işlemi iptal edebilirsiniz.\n"));
            System.out.println("  Kayıtlı müşteriler  ·  @" + String.join(", @", oturum.hesaplar().musteriler(oturum.hesap())));
            Iletisim kimden = oturum.kisiSor("Gönderici");
            if (kimden == null) return;
            Iletisim kime = oturum.kisiSor("Alıcı");
            if (kime == null) return;
            String aliciAdresi = oturum.adresSor();
            if (aliciAdresi == null) return;
            String icerik = oturum.icerikSor();
            if (icerik == null) return;
            Double agirlikKg = oturum.agirlikSor();
            if (agirlikKg == null) return;
            Paket paket = Paket.standart();
            int ucret = oturum.sistem().tarife().hesapla(agirlikKg, paket);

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
                String cevap = oturum.sor("\n  Bilgiler doğru mu?  [E] Kaydet  [S] Kargo seçenekleri  [H] Baştan gir  [0] İptal  ›  ");
                if (cevap.equalsIgnoreCase("S")) {
                    paket = oturum.paketSor(null,agirlikKg,new StandartKargo());
                    System.out.println("  " + paket + "  ·  " + oturum.sistem().tarife().hesapla(agirlikKg, paket) + " TL");
                    continue;
                }
                if (cevap.equalsIgnoreCase("E")) {
                    Kargo kargo = oturum.sistem().kargoOlustur(oturum.gorevli(),
                        new Gonderici(kimden.ad(), kimden.telefon()),
                        new Alici(kime.ad(), kime.telefon(), aliciAdresi), icerik, agirlikKg, paket);
                    oturum.sistem().kargoKaydiBildir(kargo);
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

    void kargolariListele() {
        TerminalGorunumu.bolum("KAYITLI KARGOLAR");
        System.out.println(TerminalGorunumu.soluk("  ┌─────────────┬──────────────────────┬────────────────────┐"));
        System.out.println(TerminalGorunumu.soluk("  │ TAKİP NO    │ ALICI                │ DURUM              │"));
        System.out.println(TerminalGorunumu.soluk("  ├─────────────┼──────────────────────┼────────────────────┤"));
        List<Kargo> kargolar = oturum.sistem().kargolariGetir(oturum.hesap());
        for (Kargo kargo : kargolar) {
            System.out.printf("  │ %-11s │ %-20s │ %-18s │%n", kargo.getTakipNumarasi(),
                kisalt(kargo.getAlici().getAd(), 20), kargo.getDurum() == KargoDurumu.IADE_EDILDI ? "İade edildi" : kisalt(kargo.getGorunenDurum(), 18));
        }
        System.out.println(TerminalGorunumu.soluk("  └─────────────┴──────────────────────┴────────────────────┘"));
        System.out.println(TerminalGorunumu.soluk("  Toplam " + kargolar.size() + " kargo"));
        if (oturum.hesap().getRol() == HesapRolu.MUSTERI) {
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
        System.out.println("  " + kargo.getPaket() + "  ·  " + oturum.sistem().mesafe(kargo) + "  ·  " + kargo.kalanSure());
        if (kargo.getKurye() != null) System.out.println("  " + kargo.getKurye());
        if(kargo.zimmetli()) System.out.println(oturum.sistem().dagitim().sira(kargo));
        if(oturum.sistem().kasa().tutar(kargo)>0) System.out.println("  Teslimde ödeme · "+oturum.sistem().kasa().tutar(kargo)+" TL");
        if (kargo.getPuan() > 0) System.out.println("  " + "★".repeat(kargo.getPuan()) + "  " + kargo.getYorum());
        int tamamlanan = kargo.getKonumSirasi() * 5;
        int yuzde = kargo.getKonumSirasi() * 25;
        System.out.println("  " + TerminalGorunumu.soluk("İlerleme        [")
            + TerminalGorunumu.yesil("━".repeat(tamamlanan))
            + TerminalGorunumu.soluk("┄".repeat(20 - tamamlanan) + "]  " + yuzde + "%"));
        TerminalGorunumu.bolum("MALATYA İÇİ ROTA");
        List<Konum> rota = oturum.sistem().getRota(kargo);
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

    void kuryeAta() {
        Kargo k = oturum.kargoSec(Kargo::atanabilir);
        if (k == null) return;
        Kurye oneri = oturum.sistem().dagitim().oner(oturum.hesap(),k);
        if (oneri == null) throw new IllegalArgumentException("Uygun kurye yok.");
        System.out.println("  Önerilen kurye  ·  " + oneri);
        String karar = oturum.sor("  [E] Önerileni ata  [S] Başka kurye seç  [0] Geri  ›  ");
        if (!karar.equalsIgnoreCase("S") && !karar.equalsIgnoreCase("E")) return;
        Kurye secilen = karar.equalsIgnoreCase("S") ? oturum.sec(oturum.sistem().yonetim().ekip(oturum.hesap())) : oneri;
        if (oturum.hesaplar().kuryeHesabi(secilen) == null) throw new IllegalStateException("Önce yönetici kurye hesabı açmalı.");
        oturum.sistem().kuryeAta(oturum.hesap(), k.getTakipNumarasi(), secilen);
        TerminalGorunumu.basari("Kurye atandı.");
    }

    void kaydiIptalEt() {
        Kargo k = oturum.kargoSec(kargo -> oturum.sistem().elleKayit(kargo) && oturum.sistem().iptalOlur(kargo.getTakipNumarasi()));
        if (k == null) return;
        String no = k.getTakipNumarasi();
        if (oturum.evet(no + " iptal edilsin mi?")) {
            oturum.sistem().kayitIptal(oturum.hesap(),no);
            TerminalGorunumu.basari("Kayıt iptal edildi.");
        }
    }
}
