import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class HesapServisi implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final Map<String, Hesap> hesaplar = new LinkedHashMap<>();

    private boolean kuryeHesaplari;

    List<Hesap> tumHesaplar() { return List.copyOf(hesaplar.values()); }

    Hesap guncelHesap(Hesap eski) {
        var simdi = hesaplar.get(eski.getKullaniciAdi());
        return eski.ayniKimlik(simdi) ? simdi : null;
    }

    private Object readResolve() {
        if (!kuryeHesaplari) ornekKuryeler();
        return this;
    }

    private void ornekKuryeler() {
        ornekKurye("ece","05004400101",Kurye.ECE);
        ornekKurye("ali","05004400102",Kurye.ALI);
        kuryeHesaplari = true;
    }

    private void ornekKurye(String ad, String tel, Kurye kurye) {
        if (hesaplar.containsKey(ad) || hesaplar.values().stream().anyMatch(h -> h.getTelefon().equals(tel))) return;
        Hesap hesap = new Hesap(ad,"kurye123",kurye.ad(),tel,HesapRolu.KURYE);
        hesap.ekipBagla(kurye);
        ekle(hesap);
    }

    public HesapServisi() {
        ekle(new Hesap("admin", "admin123", "TK Yönetici", "05000000000", HesapRolu.YONETICI));
        ekle(new Hesap("faruk", "weghkraldır", "Muhammed Faruk Çalışkan", "05000000003", HesapRolu.GOREVLI));
        ekle(new Hesap("taha", "fenerbahçe1907", "Taha Göktuğ Karaca", "05000000001", HesapRolu.MUSTERI));
        ornekKuryeler();
        hesaplar.get("taha").paraYukle(2500, "Başlangıç demo bakiyesi");
    }

    public Hesap girisYap(String kullaniciAdi, String parola) {
        Hesap hesap = hesaplar.get(kullaniciAdi == null ? "" : kullaniciAdi.trim().toLowerCase());
        if (hesap == null || hesap.getRol() == HesapRolu.KURYE && hesap.getKurye() == null || !hesap.parolaDogruMu(parola == null ? "" : parola)) {
            throw new IllegalArgumentException("Kullanıcı adı veya parola hatalı.");
        }
        return hesap;
    }

    public Hesap kullaniciOlustur(Hesap yonetici, String kullaniciAdi, String parola,
                                  String ad, String telefon, HesapRolu rol) {
        return hesapAc(yonetici,kullaniciAdi,parola,ad,telefon,rol,null);
    }

    public Hesap kuryeHesabiAc(Hesap yonetici, KargoSistemi sistem, Kurye kurye,
                               String kullaniciAdi, String parola, String telefon) {
        yoneticiKontrol(yonetici);
        if (kurye == null || !sistem.yonetim().ekipte(kurye) || kuryeHesabi(kurye) != null)
            throw new IllegalArgumentException("Hesabı olmayan kayıtlı bir kurye seçin.");
        return hesapAc(yonetici,kullaniciAdi,parola,kurye.ad(),telefon,HesapRolu.KURYE,kurye);
    }

    Hesap kuryeHesabi(Kurye kurye) {
        return hesaplar.values().stream().filter(h -> kurye.equals(h.getKurye())).findFirst().orElse(null);
    }

    public void ekipDuzenle(Hesap admin, KargoSistemi sistem, Kurye eski, Kurye yeni) {
        yoneticiKontrol(admin);
        if (eski != null && sistem.getIadeler().stream().anyMatch(i -> i.gorevi(eski)))
            throw new IllegalStateException("Önce evden iade alımını tamamlayın.");
        if(eski!=null && (sistem.kasa().borc(eski)>0 || sistem.alim().liste(admin).stream()
                .anyMatch(t->eski.equals(t.kurye()) && t.takip().isEmpty())))
            throw new IllegalStateException("Önce tahsilat ve alım görevlerini kapatın.");
        if (eski != null && !sistem.filo().yuk(eski).isEmpty()) throw new IllegalStateException("Önce yükü devredin.");
        if (eski != null && sistem.kargolariGetir().stream().anyMatch(k -> !k.kapandiMi() && eski.equals(k.getKurye())))
            throw new IllegalStateException("Önce açık görevleri devredin veya tamamlayın.");
        sistem.yonetim().ekipDuzenle(admin,eski,yeni);
        Hesap hesap = eski == null ? null : kuryeHesabi(eski);
        if (hesap != null) hesap.ekipBagla(yeni);
    }

    private Hesap hesapAc(Hesap yonetici, String kullaniciAdi, String parola, String ad, String telefon,
                          HesapRolu rol, Kurye kurye) {
        yoneticiKontrol(yonetici);
        String yeniAd = kullaniciAdi == null ? "" : kullaniciAdi.trim().toLowerCase();
        String yeniTelefon = telefon == null ? "" : telefon.trim();
        if (!yeniAd.matches("[a-z0-9_]{3,20}")) {
            throw new IllegalArgumentException("Kullanıcı adı 3-20 karakter olmalı; küçük harf, rakam ve _ kullanılabilir.");
        }
        if (hesaplar.containsKey(yeniAd)) {
            throw new IllegalArgumentException("Bu kullanıcı adı zaten kullanılıyor.");
        }
        if (parola == null || parola.length() < 4) {
            throw new IllegalArgumentException("Parola en az 4 karakter olmalı.");
        }
        if (ad == null || ad.codePoints().filter(Character::isLetter).count() < 2) {
            throw new IllegalArgumentException("Ad soyad en az 2 harf içermeli.");
        }
        if (!yeniTelefon.matches("05[0-9]{9}")) {
            throw new IllegalArgumentException("Telefon 05 ile başlayan 11 haneli cep numarası olmalı.");
        }
        if (rol != HesapRolu.MUSTERI && rol != HesapRolu.GOREVLI && kurye == null) {
            throw new IllegalArgumentException("Müşteri veya görevli rolü seçin.");
        }
        for (Hesap hesap : hesaplar.values()) {
            if (hesap.getTelefon().equals(yeniTelefon)) {
                throw new IllegalArgumentException("Bu telefon başka bir hesapta kayıtlı.");
            }
        }
        Hesap hesap = new Hesap(yeniAd, parola, ad.trim(), yeniTelefon, rol);
        if (kurye != null) hesap.ekipBagla(kurye);
        ekle(hesap);
        if (rol == HesapRolu.MUSTERI) hesap.paraYukle(2000, "Başlangıç demo bakiyesi");
        return hesap;
    }

    Hesap musteriBul(String kullaniciAdi) {
        Hesap hesap = hesaplar.get(kullaniciAdi == null ? "" : kullaniciAdi.trim().toLowerCase());
        if (hesap == null || hesap.getRol() != HesapRolu.MUSTERI) {
            throw new IllegalArgumentException("Alıcı müşteri hesabı bulunamadı.");
        }
        return hesap;
    }

    public void bakiyeYukle(Hesap yonetici, String kullaniciAdi, int tutar) {
        yoneticiKontrol(yonetici);
        musteriBul(kullaniciAdi).paraYukle(tutar, "Yönetici demo bakiye yükledi");
    }

    Map<String, Hesap> bagliTelefonlar() {
        Map<String, Hesap> sonuc = new LinkedHashMap<>();
        for (Hesap hesap : hesaplar.values())
            if (hesap.telefonBagli()) sonuc.put(hesap.getTelefon(), hesap);
        return sonuc;
    }

    public List<Hesap> hesaplariGetir(Hesap yonetici) {
        yoneticiKontrol(yonetici);
        return List.copyOf(hesaplar.values());
    }

    private void yoneticiKontrol(Hesap yonetici) {
        if (yonetici == null || yonetici.getRol() != HesapRolu.YONETICI
                || hesaplar.get(yonetici.getKullaniciAdi()) != yonetici) {
            throw new IllegalArgumentException("Bu işlem için yönetici girişi gerekli.");
        }
    }

    private void ekle(Hesap hesap) {
        hesaplar.put(hesap.getKullaniciAdi(), hesap);
    }

    public void profilGuncelle(Hesap hesap, String parola, String ad, String telefon, String yeni, KargoSistemi sistem) {
        if (hesap == null || hesaplar.get(hesap.getKullaniciAdi()) != hesap || !hesap.parolaDogruMu(parola))
            throw new IllegalArgumentException("Mevcut parola hatalı.");
        if (ad == null || ad.codePoints().filter(Character::isLetter).count() < 2 || telefon == null || !telefon.matches("05[0-9]{9}"))
            throw new IllegalArgumentException("Ad ve 05 ile başlayan 11 haneli telefon girin.");
        if (yeni == null || !yeni.isEmpty() && (yeni.isBlank() || yeni.length() < 4))
            throw new IllegalArgumentException("Yeni parola en az 4 karakter olmalı.");
        if (hesaplar.values().stream().anyMatch(h -> h != hesap && h.getTelefon().equals(telefon)))
            throw new IllegalArgumentException("Telefon başka bir hesapta kayıtlı.");
        if (!hesap.getTelefon().equals(telefon)) sistem.telefonTasi(hesap.getTelefon(), telefon);
        hesap.profilDegistir(ad.strip(), telefon, yeni);
    }


    List<String> musteriler(Hesap personel) {
        Yonetim.personel(personel);
        if (hesaplar.get(personel.getKullaniciAdi()) != personel) throw new IllegalArgumentException("Hesap bulunamadı.");
        return hesaplar.values().stream().filter(h -> h.getRol() == HesapRolu.MUSTERI)
            .map(Hesap::getKullaniciAdi).sorted().toList();
    }

}
