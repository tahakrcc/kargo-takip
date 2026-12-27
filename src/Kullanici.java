public abstract class Kullanici implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final String ad;
    private String telefon;

    void telefonTasi(String eski, String yeni) {
        if (telefon.equals(eski)) telefon = yeni;
    }

    protected Kullanici(String ad, String telefon) {
        this.ad = ad;
        this.telefon = telefon;
    }

    public String getAd() {
        return ad;
    }

    public String getTelefon() {
        return telefon;
    }

    public abstract String getRol();

    @Override
    public String toString() {
        return getRol() + ": " + ad + " (" + telefon + ")";
    }
}
