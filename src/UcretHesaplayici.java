public class UcretHesaplayici {
    public int hesapla(double agirlikKg) {
        if (!Double.isFinite(agirlikKg) || agirlikKg <= 0 || agirlikKg > 30) {
            throw new IllegalArgumentException("Ağırlık 0 ile 30 kg arasında olmalı.");
        }
        return 50 + (int) Math.ceil(agirlikKg) * 15;
    }
}
