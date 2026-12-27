public class Urun implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final int id;
    private String ad;
    private String aciklama;
    private int fiyat;
    private Integer stok;
    private boolean arsiv;
    private Kutu kutu;

    public Kutu getKutu() {
        return kutu == null ? Kutu.varsayilan(id) : kutu;
    }

    void kutuAyarla(Kutu kutu) {
        if (kutu == null || kutu.siniriAsiyor()) throw new IllegalArgumentException("Ürün kutusu en fazla 30 desi olabilir.");
        this.kutu = kutu;
    }

    public int getStok() { return stok == null ? 50 : stok; }
    public boolean aktifMi() { return !arsiv; }

    void duzenle(int fiyat, int stok, boolean aktif) {
        if (fiyat < 1 || fiyat > 100000 || stok < 0 || stok > 1000000)
            throw new IllegalArgumentException("Fiyat 1–100000 TL, stok 0–1000000 adet olmalı.");
        this.fiyat = fiyat;
        this.stok = stok;
        this.arsiv = !aktif;
    }

    void bilgileriGuncelle(String yeniAd, String yeniAciklama) {
        ad = yeniAd.strip();
        aciklama = yeniAciklama.strip();
    }

    void stokKontrol(int adet) {
        if (arsiv || getStok() < adet) throw new IllegalStateException(ad + " için yeterli stok yok.");
    }

    void stokDegistir(int fark) { stok = getStok() + fark; }
    public String toString() { return ad + " · " + fiyat + " TL · " + getStok() + " adet" + (arsiv ? " · Arşiv" : ""); }
    private final double agirlikKg;

    public Urun(int id, String ad, String aciklama, int fiyat, double agirlikKg) {
        this.id = id;
        this.ad = ad;
        this.aciklama = aciklama;
        this.fiyat = fiyat;
        this.agirlikKg = agirlikKg;
    }

    public int getId() {
        return id;
    }

    public String getAd() {
        return ad;
    }

    public String getAciklama() {
        return aciklama;
    }

    public int getFiyat() {
        return fiyat;
    }

    public double getAgirlikKg() {
        return agirlikKg;
    }
}
