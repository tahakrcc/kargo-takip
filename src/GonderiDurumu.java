public enum GonderiDurumu {
    ALICI_ONAYI("Alıcı onayı bekliyor"),
    GOREVLI_ONAYI("Görevli onayı bekliyor"),
    KABUL_EDILDI("Kabul edildi"),
    REDDEDILDI("Reddedildi"),
    TESLIM_EDILDI("Teslim edildi"),
    IPTAL("İptal edildi"),
    IADE_YOLUNDA("İade yolunda"),
    IADE_EDILDI("Göndericiye iade edildi");

    private final String baslik;
    GonderiDurumu(String baslik) { this.baslik = baslik; }
    public String getBaslik() { return baslik; }
}
