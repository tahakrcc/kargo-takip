import java.util.regex.Pattern;

public record Adres(String mahalle, String sokak, String bina, String daire) {
    private static final String NUMARA = "[1-9][0-9]{0,4}[A-Za-z]?";
    private static final Pattern BICIM = Pattern.compile(
        "(?iu)^(.+?)\\s+(?:mah(?:allesi)?\\.?)[, ]+(.+?)\\s+(sokak|sok\\.?|sk\\.?|cadde(?:si)?|cad\\.?|cd\\.?|bulvarı)[, ]+"
        + "(?:(?:no|bina)\\s*:?\\s*(\\d{1,5}[a-z]?)|bina:\\s*([^,/]{2,60}))"
        + "(?:\\s*(?:/|[, ]+daire\\s*:?\\s*)(\\d{1,5}[a-z]?))?"
        + "(?:\\s*[,/]?\\s*(?:Merkez|Yeşilyurt|Battalgazi))?(?:\\s*[/,]?\\s*(?:Malatya|Ankara|İstanbul|Elazığ))?$");

    public Adres {
        mahalle = mahalle.strip().replaceFirst("(?iu)\\s+mah(?:allesi)?\\.?$", "");
        sokak = sokak.strip().replaceFirst("(?iu)^(\\d+)(sokak|sok\\.?|sk\\.?|cadde(?:si)?|cad\\.?|cd\\.?)$", "$1 $2");
        bina = bina.strip().replaceAll(" +", " ");
        daire = daire.strip();
        if (!mahalle.matches("[\\p{L}0-9 .'-]{2,60}") || mahalle.codePoints().noneMatch(Character::isLetter))
            throw new IllegalArgumentException("Mahalle adını girin.");
        if (!sokak.matches("[\\p{L}0-9 .'-]{1,70}") || sokak.codePoints().noneMatch(Character::isLetterOrDigit))
            throw new IllegalArgumentException("Sokak veya caddeyi girin.");
        if (!sokak.matches("(?iu).+\\s+(sokak|sok\\.?|sk\\.?|cadde(?:si)?|cad\\.?|cd\\.?|bulvarı)")) sokak += " Sokak";
        if (!bina.matches(NUMARA) && (!bina.matches("[\\p{L}0-9 .'-]{2,60}") ||
                bina.codePoints().filter(Character::isLetter).count() < 2 || bina.matches("(?iu).*\\bdaire\\b.*")))
            throw new IllegalArgumentException("Bina adını veya numarasını girin. Örneğin Çınar Apartmanı ya da 12A.");
        if (!daire.isEmpty() && !daire.matches(NUMARA))
            throw new IllegalArgumentException("Daire numarasını 15 veya 15A gibi girin ya da boş bırakın.");
    }

    public static Adres ayir(String metin) {
        String satir = metin == null ? "" : metin.strip().replaceAll("\\s+", " ");
        if (satir.length() > 220) throw new IllegalArgumentException("Adres en fazla 220 karakter olabilir.");
        if (satir.codePoints().filter(Character::isLetter).count() < 20)
            throw new IllegalArgumentException("Adres en az 20 harf içermeli.");
        var sonuc = BICIM.matcher(satir);
        if (!sonuc.matches()) throw new IllegalArgumentException("Mahalle, sokak ve bina bilgisini kontrol edin.");
        String bina = sonuc.group(4) == null ? sonuc.group(5) : sonuc.group(4);
        return new Adres(sonuc.group(1), sonuc.group(2) + " " + sonuc.group(3), bina,
            sonuc.group(6) == null ? "" : sonuc.group(6));
    }

    public static boolean gecerli(String metin) {
        try { ayir(metin); return true; }
        catch (IllegalArgumentException hata) { return false; }
    }

    public String subeIle(Sube sube) {
        String adres = sube == null ? toString() : toString().replace(" / Malatya"," / " + sube + (sube.il().equals("Malatya") ? " / Malatya" : ""));
        if (adres.length() > 220) throw new IllegalArgumentException("Adres en fazla 220 karakter olabilir.");
        return adres;
    }

    public String toString() {
        boolean numara = bina.matches(NUMARA);
        String kapi = (numara ? " No " : ", Bina: ") + bina;
        if (!daire.isEmpty()) kapi += (numara ? " Daire " : ", Daire ") + daire;
        return mahalle + " Mahallesi, " + sokak + kapi + " / Malatya";
    }
}
