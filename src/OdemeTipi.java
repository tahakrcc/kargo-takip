public enum OdemeTipi {
    GONDERICI("Gönderici öder"),
    ALICI("Alıcı öder");

    private final String baslik;
    OdemeTipi(String baslik) { this.baslik = baslik; }
    public String getBaslik() { return baslik; }
}
