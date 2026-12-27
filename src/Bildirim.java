import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Bildirim implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private String telefon;

    void telefonTasi(String eski, String yeni) {
        if (telefon.equals(eski)) telefon = yeni;
    }
    private final String mesaj;
    private final LocalDateTime zaman;
    private boolean okundu;

    private final Integer oncekiTeslimat;
    private boolean ekrandaGosterildi;
    private final java.util.UUID telefonKimligi;
    private final java.time.Instant olusma;

    TelefonBildirimi telefonaHazirla(String konu, java.time.Instant baglanti) {
        if (telefonKimligi == null || olusma.isBefore(baglanti)) return null;
        var son = olusma.plusSeconds(300);
        if (!java.time.Instant.now().isBefore(son)) return null;
        return new TelefonBildirimi(telefonKimligi, konu, oncekiTeslimat, son);
    }

    public Bildirim(String telefon, String mesaj) {
        this(telefon, mesaj, null);
    }

    private Bildirim(String telefon, String mesaj, Integer oncekiTeslimat) {
        this.oncekiTeslimat = oncekiTeslimat;
        boolean telefona = oncekiTeslimat != null && !SunumSaati.aktif();
        telefonKimligi = telefona ? java.util.UUID.randomUUID() : null;
        olusma = telefona ? java.time.Instant.now() : null;
        this.telefon = telefon;
        this.mesaj = mesaj;
        this.zaman = SunumSaati.simdi();
    }

    static String yaklasmaMetni(int onceki) {
        return onceki == 0 ? "Sıradaki sizsiniz. Kurye adresinize geliyor."
            : "Kurye yaklaşıyor. Önünüzde 3 teslimat kaldı.";
    }

    static Bildirim yaklasma(Kargo kargo, int onceki) {
        return new Bildirim(kargo.getAlici().getTelefon(), kargo.getTakipNumarasi() + ": " + yaklasmaMetni(onceki), onceki);
    }

    Integer oncekiTeslimat() { return oncekiTeslimat; }
    boolean ekrandaGosterilsin() { return oncekiTeslimat != null && !okundu && !ekrandaGosterildi; }
    void gosterildi() { ekrandaGosterildi = true; }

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
