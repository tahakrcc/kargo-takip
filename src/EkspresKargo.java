public final class EkspresKargo extends KargoTuru {
    private static final long serialVersionUID = 1L;

    public int ekUcret(Tarife tarife) { return tarife.ekspres(); }
    public java.time.LocalDateTime varis(java.time.LocalDateTime baslangic) { return baslangic.plusHours(24); }
    public String toString() { return "Ekspres · 24 saat"; }
}
