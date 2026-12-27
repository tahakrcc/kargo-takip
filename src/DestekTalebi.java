public final class DestekTalebi implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final Hesap sahibi;
    private final String mesaj;
    private final int no;
    private String yanit;

    DestekTalebi(Hesap sahibi, String mesaj, int no, Siparis siparis) {
        if (mesaj == null || mesaj.strip().length() < 5) throw new IllegalArgumentException("Mesaj en az 5 karakter olmalı.");
        this.sahibi = sahibi;
        this.mesaj = (siparis == null ? "" : siparis + "  ·  ") + mesaj.strip();
        this.no = no;
    }

    boolean aitMi(Hesap hesap) { return sahibi == hesap; }
    boolean acikMi() { return yanit == null; }

    Bildirim cevapla(String metin) {
        if (!acikMi()) throw new IllegalStateException("Talep daha önce yanıtlandı.");
        if (metin == null || metin.isBlank()) throw new IllegalArgumentException("Yanıt girin.");
        yanit = metin.strip();
        return new Bildirim(sahibi.getTelefon(), "Destek #" + no + " · " + yanit);
    }

    public String toString() {
        return "#" + no + " · " + sahibi.getKullaniciAdi() + " · " + mesaj + (acikMi() ? "  [Açık]" : "  →  " + yanit);
    }
}
