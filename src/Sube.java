import java.util.Locale;

public enum Sube {
    MERKEZ("Merkez", 38.361, 38.279),
    YESILYURT("Yeşilyurt", 38.336, 38.299),
    BATTALGAZI("Battalgazi", 38.352, 38.349),
    ELAZIG("Elazığ",38.675,39.222),
    ANKARA("Ankara",39.933,32.860),
    ISTANBUL("İstanbul",41.015,28.979);

    private final String ad;
    private final Konum konum;

    Sube(String ad, double enlem, double boylam) {
        this.ad = ad;
        konum = new Konum(ad + " şubesi", enlem, boylam);
    }

    public Konum konum() { return konum; }
    public String toString() { return ad; }

    static Sube adresten(String adres) {
        String yer = adres.strip().replace('I','İ').toLowerCase(Locale.forLanguageTag("tr")).replace('ş','s').replace('ı','i').replace('ç','c').replace('ğ','g');
        for (Sube sube : values()) {
            String ad = sube.ad.toLowerCase(Locale.forLanguageTag("tr")).replace('ş','s').replace('ı','i').replace('ç','c').replace('ğ','g');
            if (yer.matches(".*[ ,/]" + ad + "(?:[ ,/]+malatya)?$")) return sube;
        }
        if (yer.contains("battalgazi")) return BATTALGAZI;
        if (yer.contains("yesilyurt")) return YESILYURT;
        if (yer.contains("firat") || yer.contains("cavusoglu")) return BATTALGAZI;
        if (yer.contains("bostanbasi") || yer.contains("yakinca")) return YESILYURT;
        return MERKEZ;
    }

    Konum teslimNoktasi(String adres) {
        String bina = adres.toLowerCase(Locale.forLanguageTag("tr")).replaceAll("\\s+", " ");
        if (Adres.gecerli(adres)) {
            Adres a = Adres.ayir(adres);
            bina = (a.mahalle() + " " + a.sokak() + " " + a.bina()).toLowerCase(Locale.forLanguageTag("tr"));
        }
        int kod = bina.hashCode();
        double enlem = (Math.floorMod(kod, 1801) - 900) / 100000.0;
        double boylam = (500 + Math.floorMod(kod / 1801, 1000)) / 100000.0;
        if(this==ISTANBUL){
            // Yarımadada örnek adresleri şubenin batısındaki sokaklara dağıt.
            enlem=-Math.abs(enlem);
            boylam=-boylam;
        }
        return new Konum("Teslimat noktası", konum.getEnlem()+enlem, konum.getBoylam()+boylam);
    }
    String il(){return this==MERKEZ || this==YESILYURT || this==BATTALGAZI ? "Malatya" : ad;}
    int saat(Sube diger){
        return il().equals(diger.il()) ? 0 : (int)Math.ceil(Dagitim.km(konum,diger.konum)/60);
    }
    Konum aktarma(Sube diger,Konum yerel){
        if(saat(diger)==0) return switch(this){
            case ANKARA -> new Konum("Ankara aktarma",39.952,32.837);
            case ELAZIG -> new Konum("Elazığ aktarma",38.660,39.204);
            case ISTANBUL -> new Konum("İstanbul aktarma",41.026,28.942);
            default -> yerel;
        };
        return new Konum("Şehirler arası hat",(konum.getEnlem()+diger.konum.getEnlem())/2,
            (konum.getBoylam()+diger.konum.getBoylam())/2);
    }

}
