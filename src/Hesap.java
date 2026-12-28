import java.util.List;
import java.util.Map;

public class Hesap implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final String kullaniciAdi;
    private String parola;
    private byte[] tuz, parolaOzeti;

    // Eski yerel kayıtlar da ilk bulut aktarımında dönüştürülür.
    void parolayiKoru() {
        if (parola == null) return;
        tuz = new java.security.SecureRandom().generateSeed(16);
        parolaOzeti = BulutKaydi.parola(parola, tuz);
        parola = null;
    }

    boolean ayniKimlik(Hesap diger) {
        return diger != null && rol == diger.rol && telefon.equals(diger.telefon)
            && java.util.Arrays.equals(parolaOzeti, diger.parolaOzeti);
    }
    private String ad;
    private String telefon;
    private final HesapRolu rol;
    private Kurye kurye;
    private String telefonKonusu;
    private java.time.Instant baglantiZamani;

    boolean telefonBagli() { return telefonKonusu != null; }
    void telefonBagla(String konu) {
        if (rol != HesapRolu.MUSTERI) throw new IllegalStateException("Müşteri hesabı gerekli.");
        telefonKonusu = konu;
        baglantiZamani = java.time.Instant.now();
    }
    void telefonAyir() {
        telefonKonusu = null;
        baglantiZamani = null;
    }
    TelefonBildirimi telefonaHazirla(Bildirim b) {
        if (!telefonBagli() || !telefon.equals(b.getTelefon())) return null;
        return b.telefonaHazirla(telefonKonusu, baglantiZamani);
    }
    public Kurye getKurye() { return kurye; }
    void ekipBagla(Kurye yeni) {
        if (rol != HesapRolu.KURYE) throw new IllegalArgumentException("Kurye hesabı gerekli.");
        kurye = yeni;
        if (yeni != null) ad = yeni.ad();
    }
    private final Sepet sepet = new Sepet();
    private final Cuzdan cuzdan = new Cuzdan();
    private final Envanter envanter = new Envanter();

    Hesap(String kullaniciAdi, String parola, String ad, String telefon, HesapRolu rol) {
        this.kullaniciAdi = kullaniciAdi;
        this.parola = parola;
        this.ad = ad;
        this.telefon = telefon;
        this.rol = rol;
    }

    public String getKullaniciAdi() {
        return kullaniciAdi;
    }

    public String getAd() {
        return ad;
    }

    public String getTelefon() {
        return telefon;
    }

    public HesapRolu getRol() {
        return rol;
    }

    public void sepeteEkle(Urun urun, int adet) { sepet.ekle(urun, adet); }
    public void sepetAdediAyarla(Urun urun, int adet) { sepet.adetAyarla(urun, adet); if (sepet.bosMu()) tekrar = null; }
    public void sepettenCikar(Urun urun) { sepet.cikar(urun); if (sepet.bosMu()) tekrar = null; }
    void sepetiTemizle() { sepet.temizle(); if (sepet.bosMu()) tekrar = null; }
    public boolean sepetBosMu() { return sepet.bosMu(); }
    public List<SepetKalemi> getSepetKalemleri() { return sepet.getKalemler(); }
    public int getSepetUrunTutari() { return sepet.getUrunTutari(); }
    public double getSepetAgirligi() { return sepet.getAgirlikKg(); }
    public Kutu getSepetKutusu() { return Kutu.sepet(getSepetKalemleri()); }
    public int getSepetKargoUcreti() { return sepet.getKargoUcreti(); }
    public int getSepetGenelToplam() { return sepet.getGenelToplam(); }

    public int getBakiye() { return cuzdan.getBakiye(); }
    public List<ParaHareketi> getParaHareketleri() { return cuzdan.getHareketler(); }
    void paraYukle(int tutar, String aciklama) { cuzdan.paraYukle(tutar, aciklama); }
    void odemeYap(int tutar, String aciklama) { cuzdan.odemeYap(tutar, aciklama); }

    public Map<Urun, Integer> getEnvanterUrunleri() { return envanter.getUrunler(); }
    public int getEnvanterAdet(Urun urun) { return envanter.getAdet(urun); }
    void envantereEkle(Urun urun, int adet) { envanter.ekle(urun, adet); }
    void envanterdenCikar(Urun urun, int adet) { envanter.cikar(urun, adet); }

    boolean parolaDogruMu(String girilenParola) {
        if (parola != null) return parola.equals(girilenParola);
        return girilenParola != null && java.security.MessageDigest.isEqual(parolaOzeti, BulutKaydi.parola(girilenParola, tuz));
    }

    private List<Urun> favoriler;
    private List<String> adresler;
    private String varsayilanAdres;
    private Siparis tekrar;

    public String varsayilanAdres() {
        if (varsayilanAdres != null && getAdresler().contains(varsayilanAdres)) return varsayilanAdres;
        return getAdresler().stream().filter(Adres::gecerli).findFirst().orElse("");
    }

    public void varsayilanSec(String adres) {
        if (!getAdresler().contains(adres)) throw new IllegalArgumentException("Kayıtlı bir adres seçin.");
        Adres.ayir(adres);
        varsayilanAdres = adres;
    }

    void tekrarSec(Siparis siparis) { tekrar = siparis; }

    public String sepetAdresi() {
        if (tekrar != null && Adres.gecerli(tekrar.getAlici().getAdres())) return tekrar.getAlici().getAdres();
        return varsayilanAdres();
    }

    public KargoTuru sepetTuru() {
        if (tekrar == null || !tekrar.getPaket().tur().uygun()) return new StandartKargo();
        return tekrar.getPaket().tur();
    }

    public String bakiyeOzeti(int tutar) {
        int kalan = getBakiye() - tutar;
        return kalan < 0 ? "Eksik bakiye  " + (-kalan) + " TL" : "Ödeme sonrası  " + kalan + " TL";
    }

    public String iletisimOzeti() {
        return ad + "  ·  " + new KisiselBilgiMaskeleyici().telefon(telefon);
    }

    public int gonderilebilirAdet(Urun u) {
        Kutu kutu = u.getKutu();
        int hacim = kutu.en() * kutu.boy() * kutu.yukseklik();
        return Math.min(getEnvanterAdet(u), Math.min(90000 / hacim,(int) Math.floor(30 / u.getAgirlikKg())));
    }

    public List<Urun> getFavoriler() { return favoriler == null ? List.of() : List.copyOf(favoriler); }
    public List<String> getAdresler() { return adresler == null ? List.of() : List.copyOf(adresler); }

    public void favoriDegistir(Urun urun) {
        if (urun == null) throw new IllegalArgumentException("Ürün seçin.");
        if (favoriler == null) favoriler = new java.util.ArrayList<>();
        if (!favoriler.remove(urun)) favoriler.add(urun);
    }

    public void adresEkle(String adres) {
        Adres.ayir(adres);
        if (adresler == null) adresler = new java.util.ArrayList<>();
        if (!adresler.contains(adres.strip())) adresler.add(adres.strip());
    }

    public void adresSil(String adres) {
        if (adresler != null) adresler.remove(adres);
        if (adres != null && adres.equals(varsayilanAdres)) varsayilanAdres = null;
        if (tekrar != null && tekrar.getAlici().getAdres().equals(adres)) tekrar = null;
    }

    void profilDegistir(String ad, String telefon, String yeniParola) {
        if (!this.telefon.equals(telefon)) telefonAyir();
        this.ad = ad;
        this.telefon = telefon;
        if (!yeniParola.isEmpty()) {
            parola = yeniParola;
            if (tuz != null) parolayiKoru();
        }
    }

}
