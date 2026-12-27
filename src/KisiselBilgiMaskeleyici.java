public class KisiselBilgiMaskeleyici {
    public String ad(String ad) {
        if (ad == null || ad.isBlank()) return "**";
        StringBuilder sonuc = new StringBuilder();
        String[] kelimeler = ad.trim().split("\\s+");
        for (int i = 0; i < kelimeler.length; i++) {
            if (i > 0) sonuc.append(' ');
            int gorunen = 0;
            for (int harf : kelimeler[i].codePoints().toArray()) {
                if (Character.isLetter(harf) && gorunen < 2) {
                    sonuc.appendCodePoint(harf);
                    gorunen++;
                } else sonuc.append('*');
            }
        }
        return sonuc.toString();
    }

    public String telefon(String telefon) {
        if (telefon == null || telefon.isEmpty()) return "**";
        int uzunluk = telefon.codePointCount(0, telefon.length());
        return telefon.substring(0, telefon.offsetByCodePoints(0, Math.min(2, uzunluk)))
            + "*".repeat(Math.max(0, uzunluk - 2));
    }

    public String adres(String adres) {
        if (adres == null || adres.isBlank()) return "** / Malatya";
        StringBuilder sonuc = new StringBuilder();
        int gorunen = 0;
        for (int harf : adres.trim().codePoints().toArray()) {
            if (Character.isLetter(harf) && gorunen < 2) {
                sonuc.appendCodePoint(harf);
                gorunen++;
            } else if (Character.isWhitespace(harf)) sonuc.append(' ');
            else sonuc.append('*');
        }
        return sonuc + " / "+Sube.adresten(adres).il();
    }
}
