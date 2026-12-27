import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public record Zimmet(LocalDateTime zaman, Sube sube, Kurye kurye, String islem, String yapan)
        implements java.io.Serializable {
    public String toString() {
        return zaman.format(DateTimeFormatter.ofPattern("dd.MM.yy HH:mm")) + "  ·  " + sube + "  ·  "
            + islem + "  ·  " + (kurye == null ? "" : kurye.ad() + " / " + kurye.plaka() + "  ·  ") + yapan;
    }
}
