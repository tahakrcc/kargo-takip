public class IadeTalebi implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final String numara;
    private final Siparis siparis;
    private final String neden;
    private IadeDurumu durum = IadeDurumu.BEKLIYOR;
    private String takipNumarasi;

    public IadeTalebi(String numara, Siparis siparis, String neden) {
        this.numara = numara;
        this.siparis = siparis;
        this.neden = neden;
    }

    public String getNumara() { return numara; }
    public Siparis getSiparis() { return siparis; }
    public String getNeden() { return neden; }
    public IadeDurumu getDurum() { return durum; }
    public String getTakipNumarasi() { return takipNumarasi; }
    public int getIadeTutari() { return siparis.getGenelToplam(); }

    void kabulEt(String takipNumarasi) {
        if (durum != IadeDurumu.BEKLIYOR) throw new IllegalStateException("İade onay beklemiyor.");
        this.takipNumarasi = takipNumarasi;
        durum = IadeDurumu.KARGODA;
    }

    void reddet() {
        if (durum != IadeDurumu.BEKLIYOR) throw new IllegalStateException("İade onay beklemiyor.");
        durum = IadeDurumu.REDDEDILDI;
    }

    void tamamla() {
        if (durum != IadeDurumu.KARGODA) throw new IllegalStateException("İade kargoda değil.");
        durum = IadeDurumu.TAMAMLANDI;
    }
}
