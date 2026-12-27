public class SepetKalemi implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final Urun urun;
    private final int adet;
    private final int birimFiyat;
    private final String urunAdi;

    public SepetKalemi(Urun urun, int adet) {
        if (urun == null || adet < 1 || adet > 20) {
            throw new IllegalArgumentException("Ürün adedi 1 ile 20 arasında olmalı.");
        }
        this.urun = urun;
        this.adet = adet;
        birimFiyat = urun.getFiyat();
        urunAdi = urun.getAd();
    }

    private Object readResolve() {
        return birimFiyat == 0 ? new SepetKalemi(urun, adet) : this;
    }

    public String getUrunAdi() { return urunAdi == null ? urun.getAd() : urunAdi; }
    public Urun getUrun() { return urun; }
    public int getAdet() { return adet; }
    public int getTutar() { return (birimFiyat == 0 ? urun.getFiyat() : birimFiyat) * adet; }
    public double getAgirlikKg() { return urun.getAgirlikKg() * adet; }
}
