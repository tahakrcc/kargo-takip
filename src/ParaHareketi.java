import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ParaHareketi implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final String aciklama;
    private final int tutar;
    private final LocalDateTime zaman = LocalDateTime.now();

    public ParaHareketi(String aciklama, int tutar) {
        this.aciklama = aciklama;
        this.tutar = tutar;
    }

    public String getAciklama() { return aciklama; }
    public int getTutar() { return tutar; }
    public String getZaman() { return zaman.format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")); }
}
