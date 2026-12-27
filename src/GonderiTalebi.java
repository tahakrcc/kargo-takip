public class GonderiTalebi implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private Paket paket;
    public Paket getPaket() { return paket == null ? Paket.standart() : paket; }
    private final String numara;
    private final Hesap gonderici;
    private final Hesap alici;
    private String adres;
    private final Urun urun;
    private final String urunAdi;
    private final int adet;
    private final OdemeTipi odemeTipi;
    private final int ucret;
    private GonderiDurumu durum;
    private String takipNumarasi;

    void paketSec(Paket paket) { this.paket = paket; }
    void iptalEt() { durum = GonderiDurumu.IPTAL; }

    public GonderiTalebi(String numara, Hesap gonderici, Hesap alici, String adres,
                         Urun urun, int adet, OdemeTipi odemeTipi, int ucret) {
        this.numara = numara;
        this.gonderici = gonderici;
        this.alici = alici;
        this.adres = adres;
        this.urun = urun;
        this.urunAdi = urun.getAd();
        this.adet = adet;
        this.odemeTipi = odemeTipi;
        this.ucret = ucret;
        this.durum = GonderiDurumu.ALICI_ONAYI;
    }

    public String getNumara() { return numara; }
    public Hesap getGonderici() { return gonderici; }
    public Hesap getAlici() { return alici; }
    public String getAdres() { return adres; }
    public String getUrunAdi() { return urunAdi == null ? urun.getAd() : urunAdi; }
    public Urun getUrun() { return urun; }
    public int getAdet() { return adet; }
    public OdemeTipi getOdemeTipi() { return odemeTipi; }
    public int getUcret() { return ucret; }
    public GonderiDurumu getDurum() { return durum; }
    public String getTakipNumarasi() { return takipNumarasi; }

    void aliciOnayla(String adres) {
        if (durum != GonderiDurumu.ALICI_ONAYI) throw new IllegalStateException("Alıcı onayı bekleyen gönderi yok.");
        this.adres = adres;
        durum = GonderiDurumu.GOREVLI_ONAYI;
    }

    void kabulEt(String takipNumarasi) {
        if (durum != GonderiDurumu.GOREVLI_ONAYI) throw new IllegalStateException("Gönderi görevli onayında değil.");
        this.takipNumarasi = takipNumarasi;
        durum = GonderiDurumu.KABUL_EDILDI;
    }

    void reddet() {
        if (durum != GonderiDurumu.GOREVLI_ONAYI && durum != GonderiDurumu.ALICI_ONAYI) {
            throw new IllegalStateException("Bu gönderi artık reddedilemez.");
        }
        durum = GonderiDurumu.REDDEDILDI;
    }

    void teslimEt() {
        if (durum != GonderiDurumu.KABUL_EDILDI) throw new IllegalStateException("Gönderi kabul edilmedi.");
        durum = GonderiDurumu.TESLIM_EDILDI;
    }

    private final java.time.LocalDateTime tarih = SunumSaati.simdi();
    public java.time.LocalDateTime getTarih() { return tarih; }


    public String onayOzeti(String yer) {
        int borc = odemeTipi == OdemeTipi.ALICI ? ucret : 0;
        return numara + "  ·  " + getUrunAdi() + " × " + adet
            + "\nGönderici   " + gonderici.iletisimOzeti() + "\nAlıcı   " + alici.getAd()
            + "\nAdres   " + yer + "\n" + getPaket() + "  ·  " + ucret + " TL"
            + "\n" + odemeTipi.getBaslik() + "  ·  Ödeyeceğiniz tutar  " + borc + " TL"
            + (borc > 0 ? "\n" + alici.bakiyeOzeti(borc) : "");
    }


    void iadeBaslat() { durum = GonderiDurumu.IADE_YOLUNDA; }
    void iadeTamamla() { durum = GonderiDurumu.IADE_EDILDI; }

}
