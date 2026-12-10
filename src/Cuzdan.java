import java.util.ArrayList;
import java.util.List;

final class Cuzdan implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private int bakiye;
    private final List<ParaHareketi> hareketler = new ArrayList<>();

    int getBakiye() { return bakiye; }
    List<ParaHareketi> getHareketler() { return List.copyOf(hareketler); }

    void paraYukle(int tutar, String aciklama) {
        if (tutar <= 0) throw new IllegalArgumentException("Tutar sıfırdan büyük olmalı.");
        if (bakiye > Integer.MAX_VALUE - tutar) throw new IllegalArgumentException("Bakiye üst sınırı aşıldı.");
        bakiye += tutar;
        hareketler.add(new ParaHareketi(aciklama, tutar));
    }

    void odemeYap(int tutar, String aciklama) {
        if (tutar <= 0) throw new IllegalArgumentException("Tutar sıfırdan büyük olmalı.");
        if (bakiye < tutar) throw new IllegalArgumentException("Yetersiz bakiye. Gereken: " + tutar + " TL, mevcut: " + bakiye + " TL.");
        bakiye -= tutar;
        hareketler.add(new ParaHareketi(aciklama, -tutar));
    }
}
