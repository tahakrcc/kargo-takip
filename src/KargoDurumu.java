public enum KargoDurumu {
    HAZIRLANIYOR("Hazırlanıyor"),
    KABUL_EDILDI("Kabul edildi"),
    TRANSFERDE("Transferde"),
    DAGITIMDA("Dağıtımda"),
    TESLIM_EDILDI("Teslim edildi");

    private final String baslik;

    KargoDurumu(String baslik) {
        this.baslik = baslik;
    }

    public String getBaslik() {
        return baslik;
    }
}
