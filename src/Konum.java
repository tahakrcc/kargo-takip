public class Konum implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final String ad;
    private final double enlem;
    private final double boylam;

    public Konum(String ad, double enlem, double boylam) {
        this.ad = ad;
        this.enlem = enlem;
        this.boylam = boylam;
    }

    public String getAd() {
        return ad;
    }

    public double getEnlem() {
        return enlem;
    }

    public double getBoylam() {
        return boylam;
    }
}
