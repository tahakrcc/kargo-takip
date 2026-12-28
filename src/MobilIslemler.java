import java.io.IOException;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Map;
import java.util.HexFormat;

// Masaüstüyle aynı nesneler kullanılır. Bütün işlemler Swing olay sırasına girer.
final class MobilIslemler {
    private UygulamaVerisi veri;
    private final VeriDeposu depo;
    private KargoSistemi sistem;
    private MobilPanel panel;
    private final Map<String, Oturum> oturumlar = new HashMap<>();
    private final Map<String, Integer> hatalar = new HashMap<>();
    private long dakika;
    private final SecureRandom rastgele = new SecureRandom();
    final String eslesme = HexFormat.of().formatHex(rastgele.generateSeed(4));

    private static final class Oturum {
        Hesap hesap;
        long son;
        String takip = "";

        Oturum(Hesap hesap, long zaman) {
            this.hesap = hesap;
            son = zaman;
        }
    }

    MobilIslemler(UygulamaVerisi veri, VeriDeposu depo) {
        this.veri = veri;
        this.depo = depo;
        sistem = veri.getKargoSistemi();
        panel = new MobilPanel(sistem);
    }

    void yenile(UygulamaVerisi yeni) {
        var gps = sistem.akis().gps;
        oturumlar.values().removeIf(o -> {
            o.hesap = yeni.getHesapServisi().guncelHesap(o.hesap);
            if (o.hesap == null) gps.durdur(o);
            return o.hesap == null;
        });
        veri = yeni;
        var sonraki = yeni.getKargoSistemi();
        sonraki.akis().devir(sistem.akis());
        sistem.akis().mobilBaglanti(false);
        sistem = sonraki;
        panel = new MobilPanel(sistem);
    }

    boolean degisti;

    Map<String, Object> yanit(Map<String, String> form, String adres) {
        degisti = false;
        long simdi = System.currentTimeMillis();
        if (simdi / 60000 != dakika) {
            dakika = simdi / 60000;
            hatalar.clear();
        }
        oturumlar.values().removeIf(o -> simdi - o.son > 30 * 60_000);
        String islem = form.getOrDefault("islem", "");
        String anahtar = form.getOrDefault("oturum", "");
        Oturum oturum = oturumlar.get(anahtar);
        if (islem.equals("cikis")) {
            sistem.akis().gps.durdur(oturum);
            oturumlar.remove(anahtar);
            return Map.of("kapandi", true);
        }
        if (!islem.equals("giris") && oturum == null) return Map.of("kapandi", true);
        if (!islem.equals("panel") && hatalar.getOrDefault(adres, 0) >= 8) {
            throw new IllegalStateException("Çok sayıda hatalı deneme. Bir dakika bekleyin.");
        }

        try {
            if (islem.equals("giris")) {
                if (!eslesme.equals(form.get("eslesme"))) throw new IllegalArgumentException("Eşleştirme kodunu kontrol edin.");
                Hesap hesap = veri.getHesapServisi().girisYap(form.get("ad"), form.get("parola"));
                if (hesap.getRol() != HesapRolu.MUSTERI && hesap.getRol() != HesapRolu.KURYE)
                    throw new IllegalArgumentException("Müşteri veya kurye hesabıyla giriş yapın.");
                if (oturumlar.size() >= 100) throw new IllegalStateException("Mobil oturum sınırına ulaşıldı.");
                anahtar = HexFormat.of().formatHex(rastgele.generateSeed(32));
                oturum = new Oturum(hesap, simdi);
                oturumlar.put(anahtar, oturum);
            }
            oturum.son = simdi;
            Hesap hesap = oturum.hesap;
            if (hesap.getRol() == HesapRolu.KURYE && hesap.getKurye() == null) {
                oturumlar.remove(anahtar);
                return Map.of("kapandi", true);
            }
            String no = form.getOrDefault("no", "");
            if (islem.equals("panel")) konumKontrol(oturum, form, simdi);
            boolean yaz = false;
            if (islem.equals("takip")) {
                String numara = new TakipBaglantisi().numara(no);
                sistem.kargoBul(hesap, numara, form.get("kod"));
                oturum.takip = numara;
                no = numara;
            } else if (!islem.equals("giris") && !islem.equals("panel")) {
                uygula(oturum, islem, no, form);
                yaz = true;
                no = "";
            }

            if (yaz && hesap.getRol() == HesapRolu.KURYE && sistem.sim().duraklar(hesap.getKurye()).isEmpty())
                sistem.akis().gps.durdur(oturum);
            sistem.akis().mobilBaglanti(true);
            int once = sistem.bildirimSayisi();
            sistem.bildirimleriKontrolEt(SunumSaati.simdi());
            if (hesap.getRol() == HesapRolu.KURYE && !no.isEmpty()) {
                // Görev başka bir cihaza devredilmiş veya tamamlanmış olabilir.
                boolean atandi = false;
                for (Kargo gorev : sistem.gorevler(hesap)) {
                    if (gorev.getTakipNumarasi().equals(no)) atandi = true;
                }
                if (!atandi) no = "";
            }
            var sonuc = panel.getir(hesap, no, oturum.takip);
            var sunum=sistem.akis().sunum;
            if(islem.equals("panel") && form.containsKey("ornekQr")){
                if(hesap.getRol()!=HesapRolu.KURYE || !sunum.tara(form.get("ornekQr")))
                    throw new IllegalArgumentException("Sunum QR kodu geçersiz veya süresi dolmuş.");
                sonuc.put("uyari","Sunum · Örnek QR doğrulandı.");
            }
            if(!sunum.kod().isEmpty()) sonuc.put("ornekTur",true);
            if (islem.equals("giris")) sonuc.put("oturum", anahtar);
            if (yaz || sistem.bildirimSayisi() != once) {
                degisti = true;
                if (depo != null && !SunumSaati.aktif()) {
                    try {
                        depo.kaydet(veri);
                    } catch (IOException hata) {
                        sonuc.put("uyari", "Değişiklik bellekte kaldı. Kayıt bağlantısını kontrol edin.");
                    }
                }
                if (yaz) UygulamaPenceresi.mobildenYenile(veri);
            }
            return sonuc;
        } catch (IllegalArgumentException hata) {
            hatalar.merge(adres, 1, Integer::sum);
            throw hata;
        }
    }

    private void konumKontrol(Oturum oturum, Map<String, String> form, long simdi) {
        String istek = form.get("gps");
        if (istek == null) return;
        if (istek.equals("kapat")) {
            sistem.akis().gps.durdur(oturum);
            return;
        }
        Hesap hesap = oturum.hesap;
        if (hesap.getRol() != HesapRolu.KURYE || hesap.getKurye() == null)
            throw new IllegalArgumentException("Konumu yalnızca kurye gönderebilir.");
        if (sistem.sim().duraklar(hesap.getKurye()).isEmpty()) {
            sistem.akis().gps.durdur(oturum);
            return;
        }
        sistem.akis().gps.guncelle(hesap.getKurye(), oturum, form, simdi);
    }

    private void uygula(Oturum oturum, String islem, String no, Map<String, String> form) {
        Hesap hesap = oturum.hesap;
        if (hesap.getRol() == HesapRolu.KURYE) {
            if(form.containsKey("surum") && !MobilPanel.surum(sistem.gorevBul(hesap,no)).equals(form.get("surum")))
                throw new IllegalStateException("Görev değişti. İşlemi kontrol edin.");
            switch (islem) {
                case "iadeAl" -> sistem.evdenIadeAl(hesap,no,form.get("qr"));
                case "birak" -> sistem.dagitim().birak(hesap,no,form.getOrDefault("etiket",""));
                case "zimmet" -> sistem.zimmetAl(hesap, no);
                case "teslim" -> sistem.kuryeTeslimEt(hesap, no, form.get("kod"), form.get("alan"));
                case "sorun" -> sistem.kuryeTeslimEdemedi(hesap, no, form.getOrDefault("neden", ""));
                case "tekrar" -> sistem.kuryeYenidenDene(hesap, no);
                default -> throw new IllegalArgumentException("Kurye işlemi geçersiz.");
            }
            return;
        }
        if (islem.equals("iadeIste")) {
            sistem.iadeTalebiOlustur(hesap, no, form.getOrDefault("secim","hepsi"), form.get("neden"));
            return;
        }
        if (islem.equals("oku")) {
            sistem.tumBildirimleriOku(hesap);
            return;
        }
        if (no.isBlank() || !no.equals(oturum.takip)) throw new IllegalArgumentException("Önce kargoyu doğrulayın.");
        Kargo kargo = sistem.kargoBul(hesap, no);
        switch (islem) {
            case "dolap" -> sistem.dagitim().dolap(hesap,no);
            case "dolaptanAl" -> sistem.dagitim().dolaptanAl(hesap,no,form.get("kod"));
            case "sube", "adres" -> sistem.teslimatTercihiDegistir(hesap, no, kargo.getTakipKodu(),
                islem.equals("sube") ? TeslimatTercihi.SUBEDEN : TeslimatTercihi.ADRESE);
            case "puan" -> sistem.puanla(hesap, no, Integer.parseInt(form.get("puan")), form.getOrDefault("yorum", ""));
            default -> throw new IllegalArgumentException("Müşteri işlemi geçersiz.");
        }
    }
}
