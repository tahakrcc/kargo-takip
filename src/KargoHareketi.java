import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class KargoHareketi implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter TARIH = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private final KargoDurumu durum;
    private final String aciklama;
    private final String konum;
    private final LocalDateTime zaman;

    public KargoHareketi(KargoDurumu durum, String aciklama) {
        this(durum, "", aciklama);
    }

    public KargoHareketi(KargoDurumu durum, String konum, String aciklama) {
        this.durum = durum;
        this.konum = konum;
        this.aciklama = aciklama;
        this.zaman = LocalDateTime.now();
    }

    public KargoDurumu getDurum() {
        return durum;
    }

    public String getAciklama() {
        return aciklama;
    }

    public String getKonum() {
        return konum;
    }

    public String getZaman() {
        return zaman.format(TARIH);
    }

    public LocalDateTime getZamanDegeri() {
        return zaman;
    }
}
