public class IadeTalebi implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final String numara;
    private final Siparis siparis;
    private final String neden;
    private IadeDurumu durum = IadeDurumu.BEKLIYOR;
    private String takipNumarasi;
    private java.util.List<SepetKalemi> secilen;
    private int tutar;
    private Kurye kurye;
    private String qr;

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
    IadeTalebi(String numara, IadeSecimi secim, String neden) {
        this(numara, secim.siparis(), neden);
        if (!secim.hepsi()) {
            secilen = secim.kalemler();
            tutar = secim.tutar();
        }
    }

    public int getIadeTutari() { return secilen == null ? siparis.getGenelToplam() : tutar; }
    java.util.List<SepetKalemi> kalemler() { return secilen == null ? siparis.getKalemler() : secilen; }
    String ozet() { return secilen == null ? siparis.getOzet() : secilen.getFirst().getUrunAdi()+" × "+secilen.getFirst().getAdet(); }
    Kurye kurye() { return kurye; }
    double agirlik() { return kalemler().stream().mapToDouble(SepetKalemi::getAgirlikKg).sum(); }
    Paket paket() {
        return secilen == null ? siparis.getPaket().turDegistir(new StandartKargo())
            : Kutu.sepet(secilen).paket(new StandartKargo());
    }

    void evdenAlim(Kurye atanan) {
        if (durum != IadeDurumu.BEKLIYOR) throw new IllegalStateException("İade onay beklemiyor.");
        kurye = atanan;
        qr = "iade/" + numara + "/" + java.util.UUID.randomUUID().toString().replace("-", "");
        durum = IadeDurumu.ALIM_BEKLIYOR;
    }

    String alimQr(Hesap h) { return h == siparis.getHesap() ? qr : null; }
    boolean gorevi(Kurye k) { return durum == IadeDurumu.ALIM_BEKLIYOR && kurye.equals(k); }
    void dogrula(Hesap h, String kod) {
        if (h.getRol() != HesapRolu.KURYE || !gorevi(h.getKurye()) || qr == null || !qr.equals(kod))
            throw new IllegalArgumentException("Bu görev için müşterinin güncel iade QR kodunu okutun.");
    }

    void kabulEt(String takipNumarasi) {
        if (durum != IadeDurumu.BEKLIYOR && durum != IadeDurumu.ALIM_BEKLIYOR)
            throw new IllegalStateException("İade işleme uygun değil.");
        qr = null;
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
