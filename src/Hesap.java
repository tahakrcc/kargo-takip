import java.util.List;
import java.util.Map;

public class Hesap implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final String kullaniciAdi;
    private final String parola;
    private final String ad;
    private final String telefon;
    private final HesapRolu rol;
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
    public void sepettenCikar(Urun urun) { sepet.cikar(urun); }
    void sepetiTemizle() { sepet.temizle(); }
    public boolean sepetBosMu() { return sepet.bosMu(); }
    public List<SepetKalemi> getSepetKalemleri() { return sepet.getKalemler(); }
    public int getSepetUrunTutari() { return sepet.getUrunTutari(); }
    public double getSepetAgirligi() { return sepet.getAgirlikKg(); }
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
        return parola.equals(girilenParola);
    }
}
