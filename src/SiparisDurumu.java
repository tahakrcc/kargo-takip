public enum SiparisDurumu {
    BEKLIYOR("Onay bekliyor"),
    KABUL_EDILDI("Kabul edildi"),
    REDDEDILDI("Reddedildi"),
    IPTAL("İptal edildi"),
    IADE_YOLUNDA("İade yolunda"),
    IADE_EDILDI("Göndericiye iade edildi");

    private final String baslik;

    SiparisDurumu(String baslik) {
        this.baslik = baslik;
    }

    public String getBaslik() {
        return baslik;
    }
}
