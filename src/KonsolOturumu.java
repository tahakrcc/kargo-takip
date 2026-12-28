import java.io.IOException;
import java.util.List;
import java.util.Scanner;
import java.util.function.Function;

final class KonsolOturumu {
    private final Scanner giris = new Scanner(System.in);
    private final VeriDeposu veriDeposu;
    private KargoSistemi sistem;
    private HesapServisi hesapServisi;
    private Hesap aktifHesap;
    private Gorevli gorevli;

    KonsolOturumu(KargoSistemi sistem, HesapServisi hesapServisi, VeriDeposu depo) {
        this.sistem = sistem;
        this.hesapServisi = hesapServisi;
        this.veriDeposu = depo;
    }

    KargoIslemleri kargolar() { return sistem; }
    KargoSistemi sistem() { return sistem; }
    HesapServisi hesaplar() { return hesapServisi; }
    Hesap hesap() { return aktifHesap; }
    Gorevli gorevli() { return gorevli; }
    VeriDeposu depo() { return veriDeposu; }

    String parolaSor(String mesaj) {
        return ParolaGirisi.oku(mesaj, giris);
    }

    void girisYap(Hesap hesap) {
        aktifHesap = hesap;
        if (hesap.getRol() == HesapRolu.YONETICI || hesap.getRol() == HesapRolu.GOREVLI) {
            gorevli = new Gorevli(hesap.getAd(), hesap.getTelefon());
        }
    }

    void cikisYap() {
        aktifHesap = null;
        gorevli = null;
    }

    void yedegiAc(UygulamaVerisi veri) {
        sistem = veri.getKargoSistemi();
        hesapServisi = veri.getHesapServisi();
    }

    boolean yenile() {
        if (veriDeposu == null || veriDeposu.bulut == null) return true;
        try {
            var veri = veriDeposu.bulut.guncelle();
            if (veri == null) return true;
            yedegiAc(veri);
            if (aktifHesap == null) return true;
            Hesap simdi = hesapServisi.guncelHesap(aktifHesap);
            if (simdi == null) {
                cikisYap();
                TerminalGorunumu.uyari("Hesap bilgileri değişti. Tekrar giriş yapın.");
                return false;
            }
            girisYap(simdi);
            return true;
        } catch (IOException e) {
            TerminalGorunumu.uyari("Bulut yenilenemedi. " + e.getMessage());
            return false;
        }
    }

    void kaydet() {
        sistem.bildirimleriKontrolEt(SunumSaati.simdi());
        if (veriDeposu == null) return;
        try {
            veriDeposu.kaydet(new UygulamaVerisi(sistem, hesapServisi));
        } catch (IOException hata) {
            TerminalGorunumu.uyari("Veriler kaydedilemedi: " + hata.getMessage());
        }
    }

    boolean musteriMi() { return aktifHesap.getRol() == HesapRolu.MUSTERI; }

    int adetSor(String etiket) {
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

    <T> T kayitSec(List<T> liste, Function<T,String> numara, Function<T,String> bilgi) {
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

    Kargo kargoSec(java.util.function.Predicate<Kargo> filtre) {
        return kayitSec(kargolar().kargolariGetir(aktifHesap).stream().filter(filtre).toList(),
            Kargo::getTakipNumarasi,k -> musteriMi() ? k.getIcerik() : k.getIcerik() + "  ·  " + k.getGorunenDurum());
    }

    String adSor(String etiket) {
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

    Iletisim kisiSor(String rol) {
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

    String adresSec(String oneri) {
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

    String adresSor() {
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
                String bina = sor("  Bina adı veya no  ›  ");
                if (bina.equals("0")) return null;
                String daire = sor("  Daire (varsa)  ›  ");
                if (daire.equals("0")) return null;
                return new Adres(mahalle,sokak,bina,daire).toString();
            } catch (IllegalArgumentException hata) { TerminalGorunumu.uyari(hata.getMessage()); }
        }
    }

    String icerikSor() {
        while (true) {
            String icerik = sor("  Kargo içeriği       ›  ");
            if (icerik.equals("0")) return null;
            if (icerik.length() >= 3 && icerik.codePoints().anyMatch(Character::isLetterOrDigit)) return icerik;
            TerminalGorunumu.uyari("Kargo içeriğini en az 3 karakterle yazın.");
        }
    }

    Double agirlikSor() {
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

    void bekle() {
        if (TerminalGorunumu.etkilesimli()) sor("\n  Menüye dönmek için Enter'a basın  ›  ");
    }

    String sor(String metin) {
        if (System.console() != null) {
            String cevap = System.console().readLine("%s", metin);
            return cevap == null ? "0" : cevap.trim();
        }
        System.out.print(metin);
        return giris.hasNextLine() ? giris.nextLine().trim() : "0";
    }

    boolean evet(String soru) { return sor("  " + soru + " [E/H]  ›  ").equalsIgnoreCase("E"); }

    int sayi(String baslik) {
        try { return Integer.parseInt(sor("  " + baslik + "  ›  ")); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("Tam sayı girin."); }
    }

    <T> T sec(List<T> liste) {
        if (liste.isEmpty()) throw new IllegalArgumentException("Seçilebilir kayıt yok.");
        for (int i = 0; i < liste.size(); i++) System.out.println("  " + (i+1) + "   " + liste.get(i));
        int sira = sayi("Sıra numarası");
        if (sira < 1 || sira > liste.size()) throw new IllegalArgumentException("Geçersiz seçim.");
        return liste.get(sira-1);
    }

    Paket paketSor(Kutu kutu, double kg, KargoTuru tercih) {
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

    Kutu kutuSor(Kutu mevcut) {
        System.out.println("  Paket  ·  " + mevcut + (mevcut.hassas() ? "  ·  Kırılabilir" : ""));
        if (!evet("Paket bilgileri değişsin mi?")) return mevcut;
        return new Kutu(sayi("En (cm)"), sayi("Boy (cm)"), sayi("Yükseklik (cm)"), evet("Kırılabilir mi?"));
    }

}
