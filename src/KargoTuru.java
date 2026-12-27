public abstract class KargoTuru implements java.io.Serializable {
    private static final long serialVersionUID = 1L;

    public abstract int ekUcret(Tarife tarife);
    public abstract java.time.LocalDateTime varis(java.time.LocalDateTime baslangic);
    public abstract String toString();

    public static KargoTuru[] turler() {
        return new KargoTuru[]{new StandartKargo(), new EkspresKargo(), new AyniGunKargo()};
    }

    public boolean uygun() { return true; }

    public static java.util.List<KargoTuru> uygunTurler() {
        return java.util.Arrays.stream(turler()).filter(KargoTuru::uygun).toList();
    }

}
