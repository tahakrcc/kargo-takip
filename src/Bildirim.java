import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Bildirim implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final String telefon;
    private final String mesaj;
    private final LocalDateTime zaman;
    private boolean okundu;

    public Bildirim(String telefon, String mesaj) {
        this.telefon = telefon;
        this.mesaj = mesaj;
        this.zaman = LocalDateTime.now();
    }

    public String getTelefon() {
        return telefon;
    }

    public String getMesaj() {
        return mesaj;
    }

    public String getZaman() {
        return zaman.format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"));
    }

    public boolean okunduMu() {
        return okundu;
    }

    void okunduIsaretle() {
        okundu = true;
    }
}
