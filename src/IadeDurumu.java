public enum IadeDurumu {
    BEKLIYOR("Görevli onayı bekliyor"),
    ALIM_BEKLIYOR("Evden alım bekliyor"),
    KARGODA("İade kargoda"),
    REDDEDILDI("Reddedildi"),
    TAMAMLANDI("İade tamamlandı");

    private final String baslik;
    IadeDurumu(String baslik) { this.baslik = baslik; }
    public String getBaslik() { return baslik; }
}
