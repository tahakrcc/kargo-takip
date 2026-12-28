import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public final class Yonetim implements Fiyatlandirma, java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private Tarife tarife = Tarife.standart();
    private Map<String, String> hedefler;
    private final Map<String, Integer> kuponlar = new LinkedHashMap<>();
    private final List<String> gunluk = new ArrayList<>();
    private final List<Kurye> ekip = new ArrayList<>();
    private final List<DestekTalebi> destek = new ArrayList<>();

    Yonetim() {
        ekip.add(Kurye.ECE);
        ekip.add(Kurye.ALI);
    }

    static void yetki(Hesap h) {
        if (h == null || h.getRol() != HesapRolu.YONETICI) throw new IllegalArgumentException("Yönetici girişi gerekli.");
    }

    static void personel(Hesap h) {
        if (h == null || h.getRol() != HesapRolu.GOREVLI && h.getRol() != HesapRolu.YONETICI) throw new IllegalArgumentException("Görevli girişi gerekli.");
    }

    void kaydet(String ad, String islem) {
        gunluk.add(SunumSaati.simdi().format(DateTimeFormatter.ofPattern("dd.MM.yy HH:mm")) + "  ·  " + ad + "  ·  " + islem);
    }

    public List<String> gunluk(Hesap h) {
        yetki(h);
        return List.copyOf(gunluk.reversed());
    }

    @Override
    public Tarife tarife() { return tarife; }

    public void tarifeDegistir(Hesap h, Tarife yeni) {
        yetki(h);
        tarife = Objects.requireNonNull(yeni);
        kaydet(h.getAd(), "Kargo tarifesi güncellendi");
    }

    public Map<String, Integer> kuponlar(Hesap h) {
        yetki(h);
        return Map.copyOf(kuponlar);
    }

    public void kuponAyarla(Hesap h, String kod, int yuzde) {
        kuponAyarla(h, kod, yuzde, null);
    }

    public void kuponAyarla(Hesap h, String kod, int yuzde, Hesap hedef) {
        yetki(h);
        kod = kod.strip().toUpperCase(Locale.ROOT);
        if (!kod.matches("[A-Z0-9]{3,18}") || yuzde < 0 || yuzde > 100)
            throw new IllegalArgumentException("Kod 3–18 karakter (A-Z, 0-9), indirim %0–100 olmalı.");
        if (hedef != null && hedef.getRol() != HesapRolu.MUSTERI) throw new IllegalArgumentException("Müşteri seçin.");
        if (hedefler == null) hedefler = new HashMap<>();
        if (hedef == null || yuzde == 0) hedefler.remove(kod);
        else hedefler.put(kod, hedef.getKullaniciAdi());
        if (yuzde == 0) kuponlar.remove(kod);
        else kuponlar.put(kod, yuzde);
        kaydet(h.getAd(), kod + " kuponu · %" + yuzde);
    }

    public int indirim(String kod, int tutar) {
        return indirim(null, kod, tutar);
    }

    public String kuponHedefi(Hesap yonetici, String kod) {
        yetki(yonetici);
        return hedefler == null ? "Herkes" : hedefler.getOrDefault(kod, "Herkes");
    }

    @Override
    public Map<String, Integer> uygunKuponlar(Hesap h) {
        Map<String, Integer> uygun = new LinkedHashMap<>();
        kuponlar.forEach((kod, yuzde) -> {
            String hedef = hedefler == null ? null : hedefler.get(kod);
            if (hedef == null || h != null && hedef.equals(h.getKullaniciAdi())) uygun.put(kod, yuzde);
        });
        return Collections.unmodifiableMap(uygun);
    }

    @Override
    public int indirim(Hesap h, String kod, int tutar) {
        if (kod == null || kod.isBlank()) return 0;
        Integer yuzde = uygunKuponlar(h).get(kod.strip().toUpperCase(Locale.ROOT));
        if (yuzde == null) throw new IllegalArgumentException("Kupon geçersiz.");
        return (int) ((long) tutar * yuzde / 100);
    }

    public List<Kurye> ekip(Hesap h) {
        personel(h);
        return List.copyOf(ekip);
    }

    boolean ekipte(Kurye k) { return ekip.contains(k); }
    List<Kurye> kayitliEkip() { return List.copyOf(ekip); }

    void ekipDuzenle(Hesap h, Kurye eski, Kurye yeni) {
        yetki(h);
        if (eski != null && !ekip.contains(eski)) throw new IllegalArgumentException("Kurye bulunamadı.");
        if (yeni != null && ekip.stream().anyMatch(k -> !k.equals(eski) && k.plaka().equals(yeni.plaka())))
            throw new IllegalArgumentException("Araç zaten kayıtlı.");
        if (eski != null) ekip.remove(eski);
        if (yeni != null) ekip.add(yeni);
        kaydet(h.getAd(), yeni == null ? "Ekipten çıkarıldı · " + eski : "Ekip güncellendi · " + yeni);
    }

    public void talepAc(Hesap h, String mesaj) {
        talepAc(h, null, mesaj);
    }

    public void talepAc(Hesap h, Siparis siparis, String mesaj) {
        if (h == null || h.getRol() != HesapRolu.MUSTERI) throw new IllegalArgumentException("Müşteri girişi gerekli.");
        if (siparis != null && siparis.getHesap() != h) throw new IllegalArgumentException("Sipariş size ait değil.");
        destek.add(new DestekTalebi(h, mesaj, destek.size() + 1, siparis));
    }

    public List<DestekTalebi> talepler(Hesap h) {
        if (h == null) throw new IllegalArgumentException("Önce giriş yapın.");
        if (h.getRol() == HesapRolu.KURYE) throw new IllegalArgumentException("Destek paneli yetkiniz yok.");
        return destek.reversed().stream().filter(t -> h.getRol() != HesapRolu.MUSTERI || t.aitMi(h)).toList();
    }

    Bildirim yanitla(Hesap h, DestekTalebi talep, String yanit) {
        personel(h);
        if (!destek.contains(talep)) throw new IllegalArgumentException("Talep bulunamadı.");
        Bildirim bildirim = talep.cevapla(yanit);
        kaydet(h.getAd(), "Destek talebi yanıtlandı");
        return bildirim;
    }
}
