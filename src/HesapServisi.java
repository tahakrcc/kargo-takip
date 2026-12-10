import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class HesapServisi implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final Map<String, Hesap> hesaplar = new LinkedHashMap<>();

    public HesapServisi() {
        ekle(new Hesap("admin", "admin123", "TK Yönetici", "05000000000", HesapRolu.YONETICI));
        ekle(new Hesap("faruk", "weghkraldır", "Muhammed Faruk Çalışkan", "05000000003", HesapRolu.GOREVLI));
        ekle(new Hesap("taha", "fenerbahçe1907", "Taha Göktuğ Karaca", "05000000001", HesapRolu.MUSTERI));
        hesaplar.get("taha").paraYukle(2500, "Başlangıç demo bakiyesi");
    }

    public Hesap girisYap(String kullaniciAdi, String parola) {
        Hesap hesap = hesaplar.get(kullaniciAdi == null ? "" : kullaniciAdi.trim().toLowerCase());
        if (hesap == null || !hesap.parolaDogruMu(parola == null ? "" : parola)) {
            throw new IllegalArgumentException("Kullanıcı adı veya parola hatalı.");
        }
        return hesap;
    }

    public Hesap kullaniciOlustur(Hesap yonetici, String kullaniciAdi, String parola,
                                  String ad, String telefon, HesapRolu rol) {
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
        if (rol != HesapRolu.MUSTERI && rol != HesapRolu.GOREVLI) {
            throw new IllegalArgumentException("Müşteri veya görevli rolü seçin.");
        }
        for (Hesap hesap : hesaplar.values()) {
            if (hesap.getTelefon().equals(yeniTelefon)) {
                throw new IllegalArgumentException("Bu telefon başka bir hesapta kayıtlı.");
            }
        }
        Hesap hesap = new Hesap(yeniAd, parola, ad.trim(), yeniTelefon, rol);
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
}
