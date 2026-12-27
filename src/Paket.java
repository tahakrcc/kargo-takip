public record Paket(KargoTuru tur, int en, int boy, int yukseklik, boolean hassas) implements java.io.Serializable {
    public Paket {
        if (tur == null) throw new IllegalArgumentException("Teslimat türü seçin.");
        if (en != 0 || boy != 0 || yukseklik != 0) {
            if (en < 1 || boy < 1 || yukseklik < 1 || en * (double) boy * yukseklik > 90000)
                throw new IllegalArgumentException("Üç ölçü de pozitif olmalı. En fazla 30 desi kabul edilir.");
        }
    }

    public static Paket standart() { return new Paket(new StandartKargo(), 0, 0, 0, false); }

    public void zamanKontrol() {
        if (!tur.uygun())
            throw new IllegalArgumentException("Aynı gün teslimat için son kabul saati 20.00.");
    }

    public double desi() { return en * boy * yukseklik / 3000.0; }

    public String toString() {
        return tur + (en == 0 ? "" : String.format(" · %.2f desi", desi())) + (hassas ? " · Kırılabilir" : "");
    }

    public Paket turDegistir(KargoTuru yeni) { return new Paket(yeni, en, boy, yukseklik, hassas); }

}
