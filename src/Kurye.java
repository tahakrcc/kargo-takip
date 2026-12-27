public record Kurye(String ad, String arac, String plaka) implements java.io.Serializable {
    static final Kurye ECE = new Kurye("Ece Kaya","Ford Courier","44 TK 101");
    static final Kurye ALI = new Kurye("Ali Demir","Renault Kangoo","44 TK 102");

    public Kurye {
        ad = ad.strip();
        arac = arac.strip();
        plaka = plaka.replace(" ", "").toUpperCase(java.util.Locale.ROOT);
        if (ad.length() < 2 || arac.length() < 2 || !plaka.matches("[0-9]{2}[A-Z]{1,3}[0-9]{2,4}"))
            throw new IllegalArgumentException("Ad, araç ve geçerli bir plaka girin (44 TK 101).");
    }

    public String toString() { return ad + " · " + arac + " · " + plaka; }
}
