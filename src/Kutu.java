import java.util.List;

public record Kutu(int en, int boy, int yukseklik, boolean hassas) implements java.io.Serializable {
    public Kutu {
        if (en <= 0 || boy <= 0 || yukseklik <= 0)
            throw new IllegalArgumentException("Kutu ölçüleri pozitif olmalı.");
    }

    static Kutu varsayilan(int id) {
        return switch (id) {
            case 1 -> new Kutu(12, 15, 8, false);
            case 2 -> new Kutu(30, 40, 6, false);
            case 3 -> new Kutu(10, 10, 30, true);
            default -> new Kutu(15, 20, 10, false);
        };
    }

    public Kutu cogalt(int adet) {
        if (adet < 1) throw new IllegalArgumentException("Adet pozitif olmalı.");
        if (adet == 1) return this;
        if (en <= boy && en <= yukseklik) return new Kutu(en * adet, boy, yukseklik, hassas);
        if (boy <= yukseklik) return new Kutu(en, boy * adet, yukseklik, hassas);
        return new Kutu(en, boy, yukseklik * adet, hassas);
    }

    public static Kutu sepet(List<SepetKalemi> kalemler) {
        if (kalemler.isEmpty()) throw new IllegalArgumentException("Sepetiniz boş.");
        int en = 0, boy = 0, yukseklik = 0;
        boolean hassas = false;
        for (SepetKalemi kalem : kalemler) {
            Kutu kutu = kalem.getUrun().getKutu();
            if (kalemler.size() == 1) return kutu.cogalt(kalem.getAdet());
            int[] kenarlar = {kutu.en, kutu.boy, kutu.yukseklik};
            java.util.Arrays.sort(kenarlar);
            en = Math.max(en, kenarlar[1]);
            boy = Math.max(boy, kenarlar[2]);
            yukseklik += kenarlar[0] * kalem.getAdet();
            hassas |= kutu.hassas;
        }
        return new Kutu(en, boy, yukseklik, hassas);
    }

    public boolean siniriAsiyor() { return (double) en * boy * yukseklik > 90000; }

    public Paket paket(KargoTuru tur) {
        if (siniriAsiyor()) throw new IllegalArgumentException("Paket 30 desiyi aşıyor. Lütfen ürün adedini azaltın.");
        return new Paket(tur, en, boy, yukseklik, hassas);
    }

    public String toString() { return en + " × " + boy + " × " + yukseklik + " cm"; }
}
