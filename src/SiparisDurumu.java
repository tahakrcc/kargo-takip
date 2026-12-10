public enum SiparisDurumu {
    BEKLIYOR("Onay bekliyor"),
    KABUL_EDILDI("Kabul edildi"),
    REDDEDILDI("Reddedildi");

    private final String baslik;

    SiparisDurumu(String baslik) {
        this.baslik = baslik;
    }

    public String getBaslik() {
        return baslik;
    }
}
