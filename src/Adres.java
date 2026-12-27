import java.util.regex.Pattern;

public record Adres(String mahalle, String sokak, String bina, String daire) {
    private static final Pattern BICIM = Pattern.compile(
        "(?iu)^(.+?)\\s+(?:mah(?:allesi)?\\.?)[, ]+(.+?)\\s+(sokak|sok\\.?|sk\\.?|cadde(?:si)?|cad\\.?|cd\\.?|bulvarı)[, ]+"
        + "(?:no|bina)\\s*:?\\s*(\\d{1,5}[a-z]?)(?:\\s*(?:/|[, ]+daire\\s*:?\\s*)(\\d{1,5}[a-z]?))?(?:\\s*[,/]?\\s*(?:Merkez|Yeşilyurt|Battalgazi))?(?:\\s*[/,]?\\s*(?:Malatya|Ankara|İstanbul|Elazığ))?$");

    public Adres {
        mahalle = mahalle.strip().replaceFirst("(?iu)\\s+mah(?:allesi)?\\.?$", "");
        sokak = sokak.strip();
        bina = bina.strip();
        daire = daire.strip();
        if (!mahalle.matches("[\\p{L}0-9 .'-]{2,60}") || mahalle.codePoints().noneMatch(Character::isLetter))
            throw new IllegalArgumentException("Mahalle adını girin.");
        if (!sokak.matches("[\\p{L}0-9 .'-]{1,70}") || sokak.codePoints().noneMatch(Character::isLetterOrDigit))
            throw new IllegalArgumentException("Sokak veya caddeyi girin.");
        if (!sokak.matches("(?iu).+\\s+(sokak|sok\\.?|sk\\.?|cadde(?:si)?|cad\\.?|cd\\.?|bulvarı)")) sokak += " Sokak";
        if (!bina.matches("[1-9][0-9]{0,4}[A-Za-z]?") || !daire.isEmpty() && !daire.matches("[1-9][0-9]{0,4}[A-Za-z]?"))
            throw new IllegalArgumentException("Bina ve varsa daire numarasını kontrol edin.");
    }

    public static Adres ayir(String metin) {
        String satir = metin == null ? "" : metin.strip().replaceAll("\\s+", " ");
        if (satir.length() > 220) throw new IllegalArgumentException("Adres en fazla 220 karakter olabilir.");
        if (satir.codePoints().filter(Character::isLetter).count() < 20)
            throw new IllegalArgumentException("Adres en az 20 harf içermeli.");
        var sonuc = BICIM.matcher(satir);
        if (!sonuc.matches()) throw new IllegalArgumentException("Mahalle, sokak ve bina numarasını kontrol edin.");
        return new Adres(sonuc.group(1), sonuc.group(2) + " " + sonuc.group(3), sonuc.group(4),
            sonuc.group(5) == null ? "" : sonuc.group(5));
    }

    public static boolean gecerli(String metin) {
        try { ayir(metin); return true; }
        catch (IllegalArgumentException hata) { return false; }
    }

    public String subeIle(Sube sube) {
        return sube == null ? toString() : toString().replace(" / Malatya"," / " + sube + (sube.il().equals("Malatya") ? " / Malatya" : ""));
    }

    public String toString() {
        return mahalle + " Mahallesi, " + sokak + " No " + bina + (daire.isEmpty() ? "" : " Daire " + daire) + " / Malatya";
    }
}
