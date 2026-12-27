public class UygulamaVerisi implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final KargoSistemi kargoSistemi;
    private final HesapServisi hesapServisi;
    private java.util.List<TelefonBildirimi> telefonKuyrugu;

    void kuyruguGuncelle() {
        telefonKuyrugu = kargoSistemi.telefonBildirimleri(hesapServisi);
    }

    java.util.List<TelefonBildirimi> telefonKuyrugu() {
        return telefonKuyrugu == null ? java.util.List.of() : telefonKuyrugu;
    }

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
