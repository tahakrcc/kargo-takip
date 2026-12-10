import java.util.List;

public class Siparis implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final String numara;
    private final Hesap hesap;
    private final List<SepetKalemi> kalemler;
    private final Alici alici;
    private final int urunTutari;
    private final int kargoUcreti;
    private final double agirlikKg;
    private SiparisDurumu durum;
    private String takipNumarasi;

    public Siparis(String numara, Hesap hesap, List<SepetKalemi> kalemler, Alici alici, int kargoUcreti) {
        if (kalemler == null || kalemler.isEmpty()) throw new IllegalArgumentException("Sipariş boş olamaz.");
        this.numara = numara;
        this.hesap = hesap;
        this.kalemler = List.copyOf(kalemler);
        this.alici = alici;
        this.urunTutari = kalemler.stream().mapToInt(SepetKalemi::getTutar).sum();
        this.agirlikKg = kalemler.stream().mapToDouble(SepetKalemi::getAgirlikKg).sum();
        this.kargoUcreti = kargoUcreti;
        this.durum = SiparisDurumu.BEKLIYOR;
    }

    public String getNumara() {
        return numara;
    }

    public Hesap getHesap() { return hesap; }
    public List<SepetKalemi> getKalemler() { return kalemler; }
    public int getUrunTutari() { return urunTutari; }
    public int getKargoUcreti() { return kargoUcreti; }
    public int getGenelToplam() { return urunTutari + kargoUcreti; }
    public double getAgirlikKg() { return agirlikKg; }

    public String getOzet() {
        return kalemler.stream().map(kalem -> kalem.getUrun().getAd() + " x" + kalem.getAdet())
            .reduce((ilk, ikinci) -> ilk + ", " + ikinci).orElse("");
    }

    public Alici getAlici() {
        return alici;
    }

    public SiparisDurumu getDurum() {
        return durum;
    }

    public String getTakipNumarasi() {
        return takipNumarasi;
    }

    void kabulEt(String takipNumarasi) {
        if (durum != SiparisDurumu.BEKLIYOR) {
            throw new IllegalStateException("Bu sipariş zaten işlem görmüş.");
        }
        this.takipNumarasi = takipNumarasi;
        this.durum = SiparisDurumu.KABUL_EDILDI;
    }

    void reddet() {
        if (durum != SiparisDurumu.BEKLIYOR) {
            throw new IllegalStateException("Bu sipariş zaten işlem görmüş.");
        }
        this.durum = SiparisDurumu.REDDEDILDI;
    }
}
