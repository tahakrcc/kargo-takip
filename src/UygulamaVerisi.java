public class UygulamaVerisi implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final KargoSistemi kargoSistemi;
    private final HesapServisi hesapServisi;

    public UygulamaVerisi(KargoSistemi kargoSistemi, HesapServisi hesapServisi) {
        this.kargoSistemi = kargoSistemi;
        this.hesapServisi = hesapServisi;
    }

    public KargoSistemi getKargoSistemi() {
        return kargoSistemi;
    }

    public HesapServisi getHesapServisi() {
        return hesapServisi;
    }
}
