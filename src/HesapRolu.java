public enum HesapRolu {
    MUSTERI("Müşteri"),
    GOREVLI("Görevli"),
    YONETICI("Yönetici");

    private final String baslik;

    HesapRolu(String baslik) {
        this.baslik = baslik;
    }

    public String getBaslik() {
        return baslik;
    }
}
