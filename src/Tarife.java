public record Tarife(int taban, int birim, int ekspres, int ayniGun, int hassas) implements java.io.Serializable {
    public Tarife {
        for (int ucret : new int[]{taban, birim, ekspres, ayniGun, hassas}) {
            if (ucret < 1 || ucret > 10000) throw new IllegalArgumentException("Tarife ücreti 1–10000 TL olmalı.");
        }
        if (ayniGun <= ekspres) throw new IllegalArgumentException("Aynı gün farkı ekspres farkından yüksek olmalı.");
    }

    public static Tarife standart() { return new Tarife(50, 15, 35, 75, 20); }

    public int hesapla(double kg, Paket paket) {
        if (!Double.isFinite(kg) || kg <= 0 || kg > 30) throw new IllegalArgumentException("Ağırlık 0 ile 30 kg arasında olmalı.");
        return taban + (int) Math.ceil(Math.max(kg, paket.desi())) * birim
            + paket.tur().ekUcret(this) + (paket.hassas() ? hassas : 0);
    }
}
