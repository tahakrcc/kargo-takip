import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

// Sadece mobil panele açıkça eklenen alanlar gönderilir.
final class MobilJson {
    static String yaz(Object deger) {
        if (deger == null) return "null";
        if (deger instanceof String metin) return metin(metin);
        if (deger instanceof Boolean || deger instanceof Number) return deger.toString();
        if (deger instanceof double[] nokta) return "[" + nokta[0] + "," + nokta[1] + "]";
        if (deger instanceof Map<?, ?> nesne) {
            var alanlar = new StringJoiner(",", "{", "}");
            nesne.forEach((anahtar, veri) -> alanlar.add(metin(anahtar.toString()) + ":" + yaz(veri)));
            return alanlar.toString();
        }
        if (deger instanceof List<?> liste) {
            var elemanlar = new StringJoiner(",", "[", "]");
            for (Object eleman : liste) elemanlar.add(yaz(eleman));
            return elemanlar.toString();
        }
        throw new IllegalArgumentException("Desteklenmeyen alan.");
    }

    private static String metin(String s) {
        var sonuc = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            if (c == '"' || c == '\\') sonuc.append('\\').append(c);
            else if (c < 32 || c == '\u2028' || c == '\u2029') sonuc.append(String.format("\\u%04x", (int)c));
            else sonuc.append(c);
        }
        return sonuc.append('"').toString();
    }
}
