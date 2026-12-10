public enum TeslimatTercihi {
    ADRESE("Adrese teslim"),
    SUBEDEN("Şubeden alacağım");

    private final String baslik;

    TeslimatTercihi(String baslik) {
        this.baslik = baslik;
    }

    public String getBaslik() {
        return baslik;
    }
}
