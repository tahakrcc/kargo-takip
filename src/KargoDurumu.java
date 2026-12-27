public enum KargoDurumu {
    HAZIRLANIYOR("Hazırlanıyor"),
    KABUL_EDILDI("Kabul edildi"),
    TRANSFERDE("Transferde"),
    VARIS_SUBESINDE("Varış deposunda"),
    DAGITIMDA("Dağıtımda"),
    TESLIM_EDILDI("Teslim edildi"),
    TAZMIN("Tazmin edildi"),
    IPTAL("İptal edildi"),
    IADE_YOLUNDA("İade yolunda"),
    IADE_EDILDI("Göndericiye iade edildi");

    public boolean transferOncesi() {
        return this == HAZIRLANIYOR || this == KABUL_EDILDI;
    }

    public boolean dagitimOncesi() {
        return transferOncesi() || this == TRANSFERDE || this == VARIS_SUBESINDE;
    }

    KargoDurumu sonraki() {
        return switch (this) {
            case HAZIRLANIYOR -> KABUL_EDILDI;
            case KABUL_EDILDI -> TRANSFERDE;
            case TRANSFERDE -> VARIS_SUBESINDE;
            case DAGITIMDA -> TESLIM_EDILDI;
            default -> throw new IllegalStateException("Bu kargo ilerletilemez.");
        };
    }

    private final String baslik;

    KargoDurumu(String baslik) {
        this.baslik = baslik;
    }

    public String getBaslik() {
        return baslik;
    }
}
