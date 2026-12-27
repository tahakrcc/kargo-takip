public final class AyniGunKargo extends KargoTuru {
    private static final long serialVersionUID = 1L;

    public int ekUcret(Tarife tarife) { return tarife.ayniGun(); }
    public java.time.LocalDateTime varis(java.time.LocalDateTime baslangic) { return baslangic.toLocalDate().atTime(22, 0); }
    public String toString() { return "Aynı gün · 22.00"; }

    public boolean uygun() { return SunumSaati.simdi().getHour() < 20; }

}
