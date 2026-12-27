import java.io.IOException;
import java.util.List;

final class KonsolHesap {
    private final KonsolOturumu oturum;
    private final KonsolKargo kargolar;

    KonsolHesap(KonsolOturumu oturum, KonsolKargo kargolar) {
        this.oturum = oturum;
        this.kargolar = kargolar;
    }

    private void telefonAyari() {
        if (oturum.hesap().telefonBagli()) {
            if ("E".equalsIgnoreCase(oturum.sor("  Telefon bildirimleri kapatılsın mı? (E/H)  ›  ")))
                oturum.hesap().telefonAyir();
            return;
        }
        var esleme = new TelefonBildirimi.Eslestirme(oturum.hesap());
        System.out.println("  Telefonunuza ntfy yükleyin ve bildirimlere izin verin.");
        System.out.println("  ntfy.sh üzerinde bu gizli konuya abone olun  " + esleme.konu());
        System.out.println("  ntfy.sh üzerinden doğrulama kodu ve teslimat sırası mesajları gönderilecek.");
        if (!"E".equalsIgnoreCase(oturum.sor("  Kodu gönderelim mi? (E/H)  ›  "))) return;
        try {
            esleme.kodGonder(new TelefonBildirimi.Ntfy());
            for (int i = 3; i > 0; i--) {
                String kod = oturum.sor("  ntfy kodunu girin (5 dakika geçerli, 0 geri)  ›  ");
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

    void bildirimlerim() {
        TerminalGorunumu.bolum("BİLDİRİMLERİM");
        List<Bildirim> liste = oturum.sistem().bildirimleriGetir(oturum.hesap());
        boolean telefon = oturum.depo() != null && !SunumSaati.aktif();
        if (telefon) System.out.println(oturum.hesap().telefonBagli() ? "  [B] Telefon bağlantısını kes" : "  [B] Telefonu bağla");
        if (liste.isEmpty()) {
            System.out.println("  Henüz bildirim yok.");
            if (!telefon) return;
        }
        for (int i = 0; i < liste.size(); i++) {
            Bildirim bildirim = liste.get(i);
            if (oturum.sistem().bildirimTakipNo(oturum.hesap(),bildirim) != null) System.out.print("  [K" + (i+1) + " Takip]");
            String isaret = bildirim.okunduMu() ? "  " : "● ";
            System.out.println("  " + (i + 1) + " " + isaret + bildirim.getZaman() + "  " + bildirim.getMesaj());
        }
        String secim = oturum.sor("\n  Okundu işaretle: numara, T: tümü, 0: geri  ›  ");
        if (telefon && secim.equalsIgnoreCase("B")) {
            telefonAyari();
        } else if (secim.matches("[kK][0-9]{1,8}")) {
            int sira = Integer.parseInt(secim.substring(1));
            if (sira < 1 || sira > liste.size()) throw new IllegalArgumentException("Bildirim numarası geçersiz.");
            String no = oturum.sistem().bildirimTakipNo(oturum.hesap(),liste.get(sira-1));
            if (no == null) throw new IllegalArgumentException("Bu bildirimde takip bağlantısı yok.");
            System.out.println("  " + no);
            kargolar.girissizTakip(no);
        } else if (secim.equalsIgnoreCase("T")) oturum.sistem().tumBildirimleriOku(oturum.hesap());
        else if (!secim.equals("0")) {
            try { oturum.sistem().bildirimiOku(oturum.hesap(), Integer.parseInt(secim)); }
            catch (NumberFormatException hata) { throw new IllegalArgumentException("Bildirim numarası geçersiz."); }
        }
    }

    void hesabim() {
        TerminalGorunumu.bolum("HESABIM");
        System.out.println("  " + oturum.hesap().getAd() + "  ·  " + oturum.hesap().getTelefon());
        System.out.println("  1  Profil düzenle     2  Adres ekle     3  Adreslerim");
        System.out.println("  4  Favori değiştir    5  Favorilerim    6  Destek");
        switch (oturum.sor("  Seçim  ›  ")) {
            case "1" -> {
                String eski = oturum.parolaSor("  Mevcut parola  ›  ");
                String ad = oturum.sor("  Ad soyad (boş: koru)  ›  ");
                String no = oturum.sor("  Telefon (boş: koru)  ›  ");
                String yeni = oturum.parolaSor("  Yeni parola (boş: koru)  ›  ");
                oturum.hesaplar().profilGuncelle(oturum.hesap(), eski, ad.isEmpty() ? oturum.hesap().getAd() : ad,
                    no.isEmpty() ? oturum.hesap().getTelefon() : no, yeni, oturum.sistem());
            }
            case "2" -> {
                String adres = oturum.adresSor();
                if (adres == null) return;
                oturum.hesap().adresEkle(adres);
            }
            case "3" -> {
                System.out.println("  Varsayılan  ·  " + oturum.hesap().varsayilanAdres());
                String adres = oturum.sec(oturum.hesap().getAdresler());
                String karar = oturum.sor("  [1] Varsayılan yap  [2] Sil  [0] Geri  ›  ");
                if (karar.equals("1")) oturum.hesap().varsayilanSec(adres);
                else if (karar.equals("2") && oturum.evet("Bu adres silinsin mi?")) oturum.hesap().adresSil(adres);
                else return;
            }
            case "4" -> oturum.hesap().favoriDegistir(oturum.sec(oturum.sistem().getUrunler()));
            case "5" -> {
                Urun urun = oturum.sec(oturum.hesap().getFavoriler());
                if (oturum.evet("Sepete eklensin mi?")) oturum.hesap().sepeteEkle(urun, 1);
                else if (oturum.evet("Favorilerden kaldırılsın mı?")) oturum.hesap().favoriDegistir(urun);
                else return;
            }
            case "6" -> { destek(); return; }
            default -> { return; }
        }
        TerminalGorunumu.basari("Değişiklik kaydedildi.");
    }

    void destek() {
        var liste = oturum.sistem().yonetim().talepler(oturum.hesap());
        liste.forEach(t -> System.out.println("  " + t));
        if (oturum.musteriMi()) {
            String mesaj = oturum.sor("  Yeni talep (boş: geri)  ›  ");
            if (mesaj.isBlank()) return;
            var siparisler = oturum.sistem().getSiparisler(oturum.hesap());
            Siparis siparis = null;
            if (!siparisler.isEmpty() && oturum.evet("Talebe sipariş bilgilerini ekleyelim mi?")) {
                siparis = oturum.kayitSec(siparisler,Siparis::getNumara,s -> s.getOzet()
                    + (s.getTakipNumarasi()==null ? "" : "  ·  " + s.getTakipNumarasi()));
                if (siparis == null) return;
            }
            oturum.sistem().yonetim().talepAc(oturum.hesap(), siparis, mesaj);
        } else {
            TerminalGorunumu.bolum("AÇIK TALEPLER");
            var talep = oturum.sec(liste.stream().filter(DestekTalebi::acikMi).toList());
            oturum.sistem().yanitla(oturum.hesap(), talep, oturum.sor("  Yanıt  ›  "));
        }
        TerminalGorunumu.basari("Mesaj kaydedildi.");
    }

}
