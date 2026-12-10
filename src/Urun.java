public class Urun implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final int id;
    private final String ad;
    private final String aciklama;
    private final int fiyat;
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
