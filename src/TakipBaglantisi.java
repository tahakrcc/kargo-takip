import java.util.Locale;

public class TakipBaglantisi {
    public String olustur(String takipNumarasi) {
        return "takip/" + takipNumarasi;
    }

    public String numara(String baglanti) {
        String girilen = baglanti == null ? "" : baglanti.trim();
        if (girilen.regionMatches(true, 0, "takip/", 0, 6)) girilen = girilen.substring(6);
        if (!girilen.matches("(?i)TK-[0-9]+")) throw new IllegalArgumentException("Geçersiz takip bağlantısı.");
        return girilen.toUpperCase(Locale.ROOT);
    }
}
