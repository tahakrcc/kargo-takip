public enum DepoIslemi {
    KABUL("Kabul et"), SEVK("Sevk et"), VARIS("Depoya al"), GERI_AL("Geri al");

    private final String ad;
    DepoIslemi(String ad) { this.ad = ad; }
    public String toString() { return ad; }

    static DepoIslemi beklenen(Kargo k) {
        if (k.teslimatBasarisizMi()) return GERI_AL;
        return switch(k.getDurum()) {
            case HAZIRLANIYOR -> KABUL;
            case KABUL_EDILDI -> SEVK;
            case TRANSFERDE -> VARIS;
            default -> null;
        };
    }
}
