public final class StandartKargo extends KargoTuru {
    private static final long serialVersionUID = 1L;

    public int ekUcret(Tarife tarife) { return 0; }
    public java.time.LocalDateTime varis(java.time.LocalDateTime baslangic) { return baslangic.plusDays(2); }
    public String toString() { return "Standart · 2 gün"; }
}
