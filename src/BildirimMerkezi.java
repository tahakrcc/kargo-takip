import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class BildirimMerkezi {
    private final KargoSistemi sistem;
    private final Map<String, Kargo> kargolar;
    private final List<Bildirim> bildirimler;

    BildirimMerkezi(KargoSistemi sistem, Map<String, Kargo> kargolar, List<Bildirim> bildirimler) {
        this.sistem = sistem;
        this.kargolar = kargolar;
        this.bildirimler = bildirimler;
    }

    private void kuryeleriKontrolEt(Hesap alici) {
        Set<Kurye> kuryeler = new LinkedHashSet<>();
        for (Kargo kargo : kargolar.values()) {
            if (!kargo.zimmetli()) continue;
            if (alici != null && !alici.getTelefon().equals(kargo.getAlici().getTelefon())) continue;
            kuryeler.add(kargo.getKurye());
        }
        for (Kurye kurye : kuryeler) {
            yaklasmalariKontrolEt(kurye);
        }
    }

    List<Bildirim> bildirimleriGetir(Hesap hesap) {
        if (hesap == null) throw new IllegalArgumentException("Önce giriş yapın.");
        gecikmeleriKontrolEt(SunumSaati.simdi());
        kuryeleriKontrolEt(hesap);
        List<Bildirim> sonuc = new ArrayList<>();
        for (Bildirim bildirim : bildirimler) {
            if (bildirim.getTelefon().equals(hesap.getTelefon())) {
                sonuc.add(bildirim);
            }
        }
        return List.copyOf(sonuc);
    }

    int okunmamisBildirimSayisi(Hesap hesap) {
        int sayi = 0;
        for (Bildirim bildirim : bildirimleriGetir(hesap)) {
            if (!bildirim.okunduMu()) sayi++;
        }
        return sayi;
    }

    void bildirimiOku(Hesap hesap, int sira) {
        List<Bildirim> liste = bildirimleriGetir(hesap);
        if (sira < 1 || sira > liste.size()) throw new IllegalArgumentException("Bildirim numarası geçersiz.");
        liste.get(sira - 1).okunduIsaretle();
    }

    void tumBildirimleriOku(Hesap hesap) {
        for (Bildirim bildirim : bildirimleriGetir(hesap)) bildirim.okunduIsaretle();
    }

    void kargoKaydiBildir(Kargo kargo) {
        String mesaj = kargo.getTakipNumarasi() + " oluşturuldu. Takip bağlantısı: "
            + new TakipBaglantisi().olustur(kargo.getTakipNumarasi())
            + ". Doğrulama kodu: " + kargo.getTakipKodu();
        bildirimler.add(new Bildirim(kargo.getAlici().getTelefon(), mesaj + ". Teslimat kodu: " + kargo.getTeslimKodu()));
        if (!kargo.getGonderici().getTelefon().equals(kargo.getAlici().getTelefon())) {
            bildirimler.add(new Bildirim(kargo.getGonderici().getTelefon(), mesaj));
        }
    }

    void kargoBildir(Kargo kargo, String mesaj) {
        String tamMesaj = kargo.getTakipNumarasi() + ": " + mesaj;
        bildirimler.add(new Bildirim(kargo.getAlici().getTelefon(), tamMesaj));
        if (!kargo.getGonderici().getTelefon().equals(kargo.getAlici().getTelefon())) {
            bildirimler.add(new Bildirim(kargo.getGonderici().getTelefon(), tamMesaj));
        }
    }

    boolean bildirimleriKontrolEt(LocalDateTime simdi) {
        int once = bildirimler.size();
        gecikmeleriKontrolEt(simdi);
        kuryeleriKontrolEt(null);
        return bildirimler.size() != once;
    }

    void yaklasmalariKontrolEt(Kurye kurye) {
        if (kurye == null) return;
        var duraklar = sistem.sim().duraklar(kurye);
        for (int i = 0; i < duraklar.size() && i <= 3; i++) {
            Kargo k = duraklar.get(i);
            if (sistem.sim().beklemede(k)) break;
            Bildirim yeni = k.yaklasmaBildirimi(i);
            if (yeni != null) bildirimler.add(yeni);
        }
    }

    List<TelefonBildirimi> telefonBildirimleri(HesapServisi hesaplar) {
        if (SunumSaati.aktif()) return List.of();
        var bagli = hesaplar.bagliTelefonlar();
        if (bagli.isEmpty()) return List.of();
        var sonuc = new ArrayList<TelefonBildirimi>();
        for (Bildirim b : bildirimler) {
            if (b.oncekiTeslimat() == null) continue;
            Hesap h = bagli.get(b.getTelefon());
            if (h == null) continue;
            var ileti = h.telefonaHazirla(b);
            if (ileti != null && yaklasmaGuncel(h, b)) sonuc.add(ileti);
        }
        return List.copyOf(sonuc);
    }

    Bildirim yeniYaklasma(Hesap hesap, int baslangic) {
        for (int i = bildirimler.size() - 1; i >= baslangic; i--) {
            Bildirim b = bildirimler.get(i);
            if (b.ekrandaGosterilsin() && yaklasmaGuncel(hesap, b)) return b;
        }
        return null;
    }

    boolean yaklasmaGuncel(Hesap hesap, Bildirim b) {
        Kargo k = kargolar.get(bildirimTakipNo(hesap, b));
        if (k == null || !k.guncelYaklasma(b)) return false;
        var rota = sistem.sim().duraklar(k.getKurye());
        int onceki = b.oncekiTeslimat();
        if (rota.indexOf(k) != onceki) return false;
        for (int i = 0; i <= onceki; i++) {
            if (sistem.sim().beklemede(rota.get(i))) return false;
        }
        return true;
    }

    boolean gecikmeleriKontrolEt(LocalDateTime simdi) {
        boolean degisti = false;
        for (Kargo k : kargolar.values()) {
            if (k.gecikmeVar(simdi)) {
                kargoBildir(k, "Tahmini teslimat saati geçti. Yeni hareketler takip ekranına yansıyacak.");
                degisti = true;
            }
        }
        return degisti;
    }

    String bildirimTakipNo(Hesap h, Bildirim b) {
        if (b == null || !b.getTelefon().equals(h.getTelefon())) return null;
        var arama = java.util.regex.Pattern.compile("TK-[0-9]+").matcher(b.getMesaj());
        while (arama.find()) {
            Kargo k = kargolar.get(arama.group());
            if (k != null && (h.getTelefon().equals(k.getAlici().getTelefon())
                    || h.getTelefon().equals(k.getGonderici().getTelefon()))) return k.getTakipNumarasi();
        }
        return null;
    }

}
