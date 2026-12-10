import java.util.ArrayList;
import java.util.List;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.Duration;

public class Kargo implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final String takipNumarasi;
    private final Gonderici gonderici;
    private final Alici alici;
    private final String icerik;
    private final String teslimKodu;
    private final String takipKodu;
    private final double agirlikKg;
    private final int ucret;
    private final List<KargoHareketi> hareketler = new ArrayList<>();
    private KargoDurumu durum = KargoDurumu.HAZIRLANIYOR;
    private int konumSirasi;
    private boolean teslimatBasarisiz;
    private int teslimatDenemesi;
    private String teslimAlan;
    private TeslimatTercihi teslimatTercihi = TeslimatTercihi.ADRESE;
    private LocalDateTime subeyeVaris;

    public Kargo(String takipNumarasi, Gonderici gonderici, Alici alici, String icerik,
                 String teslimKodu, String takipKodu, double agirlikKg) {
        if (teslimKodu == null || !teslimKodu.matches("[0-9]{4}")) {
            throw new IllegalArgumentException("Teslimat kodu 4 haneli olmalı.");
        }
        if (takipKodu == null || !takipKodu.matches("[0-9]{6}")) {
            throw new IllegalArgumentException("Takip doğrulama kodu 6 haneli olmalı.");
        }
        this.takipNumarasi = takipNumarasi;
        this.gonderici = gonderici;
        this.alici = alici;
        this.icerik = icerik;
        this.teslimKodu = teslimKodu;
        this.takipKodu = takipKodu;
        this.agirlikKg = agirlikKg;
        this.ucret = new UcretHesaplayici().hesapla(agirlikKg);
        hareketler.add(new KargoHareketi(durum, "Kayıt noktası", "Kargo kaydı oluşturuldu."));
    }

    public String getTakipNumarasi() {
        return takipNumarasi;
    }

    public Gonderici getGonderici() {
        return gonderici;
    }

    public Alici getAlici() {
        return alici;
    }

    public String getIcerik() {
        return icerik;
    }

    String getTeslimKodu() {
        return teslimKodu;
    }

    String getTakipKodu() {
        return takipKodu;
    }

    public double getAgirlikKg() {
        return agirlikKg;
    }

    public int getUcret() {
        return ucret;
    }

    public KargoDurumu getDurum() {
        return durum;
    }

    public String getGorunenDurum() {
        if (durum == KargoDurumu.DAGITIMDA && teslimatTercihi == TeslimatTercihi.SUBEDEN) return "Şubede bekliyor";
        return teslimatBasarisiz ? "Teslim edilemedi" : durum.getBaslik();
    }

    public TeslimatTercihi getTeslimatTercihi() {
        return teslimatTercihi;
    }

    void teslimatTercihiDegistir(TeslimatTercihi tercih, String konum) {
        if (tercih == null) throw new IllegalArgumentException("Teslimat tercihi seçin.");
        if (durum.ordinal() >= KargoDurumu.DAGITIMDA.ordinal()) {
            throw new IllegalStateException("Kargo dağıtım aşamasına geçtiği için tercih değiştirilemez.");
        }
        if (teslimatTercihi == tercih) return;
        teslimatTercihi = tercih;
        hareketler.add(new KargoHareketi(durum, konum, "Teslimat tercihi: " + tercih.getBaslik()));
    }

    public String getSubeBeklemeBilgisi() {
        if (teslimatTercihi != TeslimatTercihi.SUBEDEN || subeyeVaris == null
                || durum == KargoDurumu.TESLIM_EDILDI) return "";
        LocalDateTime son = subeyeVaris.plusDays(3);
        if (!LocalDateTime.now().isBefore(son)) return "Bekleme süresi doldu";
        long saat = Duration.between(LocalDateTime.now(), son).toHours();
        long gun = (saat + 23) / 24;
        return gun + " gün kaldı · Son alım: " + son.format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"));
    }

    public String getTeslimZamani() {
        if (durum != KargoDurumu.TESLIM_EDILDI) return "";
        return hareketler.get(hareketler.size() - 1).getZaman();
    }

    public int getKonumSirasi() {
        return konumSirasi;
    }

    public List<KargoHareketi> getHareketler() {
        return List.copyOf(hareketler);
    }

    public boolean teslimatBasarisizMi() {
        return teslimatBasarisiz;
    }

    public int getTeslimatDenemesi() {
        return teslimatDenemesi;
    }

    public String getTeslimAlan() {
        return teslimAlan;
    }

    public String getTahminiTeslimat() {
        if (durum == KargoDurumu.TESLIM_EDILDI) return "Teslim edildi";
        if (subeyeVaris != null) return "Şubeden alınmayı bekliyor";
        if (teslimatBasarisiz) return "Yeniden dağıtım bekleniyor";
        int saat = (4 - konumSirasi) * 2;
        DateTimeFormatter bicim = DateTimeFormatter.ofPattern("dd.MM HH:mm");
        LocalDateTime baslangic = LocalDateTime.now().plusHours(saat);
        return baslangic.format(bicim) + " - " + baslangic.plusHours(2).format(bicim);
    }

    void teslimEdilemedi(String neden, String konum) {
        if (teslimatTercihi == TeslimatTercihi.SUBEDEN) {
            throw new IllegalStateException("Şubeden alınacak kargo için adres teslimat denemesi yapılamaz.");
        }
        if (durum != KargoDurumu.DAGITIMDA || teslimatBasarisiz) {
            throw new IllegalStateException("Teslimat denemesi için kargo dağıtımda olmalı.");
        }
        if (neden == null || neden.codePoints().filter(Character::isLetter).count() < 5) {
            throw new IllegalArgumentException("Teslim edilememe nedenini en az 5 harfle yazın.");
        }
        teslimatDenemesi++;
        teslimatBasarisiz = true;
        hareketler.add(new KargoHareketi(durum, konum, "Teslim edilemedi: " + neden.trim()));
    }

    void yenidenDagitimaCikar(String konum) {
        if (!teslimatBasarisiz) throw new IllegalStateException("Yeniden dağıtıma çıkarılacak kargo yok.");
        teslimatBasarisiz = false;
        hareketler.add(new KargoHareketi(durum, konum, "Yeniden dağıtıma çıkarıldı."));
    }

    void ilerlet(List<Konum> rota) {
        ilerlet(rota, null);
    }

    void ilerlet(List<Konum> rota, String girilenKod) {
        ilerlet(rota, girilenKod, alici.getAd());
    }

    void ilerlet(List<Konum> rota, String girilenKod, String teslimAlan) {
        if (durum == KargoDurumu.TESLIM_EDILDI) {
            throw new IllegalStateException("Teslim edilen kargo ilerletilemez.");
        }
        if (teslimatBasarisiz) throw new IllegalStateException("Önce kargoyu yeniden dağıtıma çıkarın.");
        if (durum == KargoDurumu.DAGITIMDA && !teslimKodu.equals(girilenKod)) {
            throw new IllegalArgumentException("Teslimat kodu hatalı. Kargo teslim edildi olarak işaretlenmedi.");
        }
        if (durum == KargoDurumu.DAGITIMDA && (teslimAlan == null
                || teslimAlan.codePoints().filter(Character::isLetter).count() < 2)) {
            throw new IllegalArgumentException("Teslim alan kişinin adını girin.");
        }
        konumSirasi++;
        durum = KargoDurumu.values()[konumSirasi];
        String konum = rota.get(konumSirasi).getAd();
        if (durum == KargoDurumu.DAGITIMDA && teslimatTercihi == TeslimatTercihi.SUBEDEN) {
            subeyeVaris = LocalDateTime.now();
        }
        if (durum == KargoDurumu.TESLIM_EDILDI) {
            this.teslimAlan = teslimAlan.trim();
            hareketler.add(new KargoHareketi(durum, konum, "Teslim alan: " + this.teslimAlan));
        } else {
            hareketler.add(new KargoHareketi(durum, konum,
                subeyeVaris != null && durum == KargoDurumu.DAGITIMDA
                    ? "Şubeye ulaştı. Üç gün içinde teslim alınabilir." : "Konuma ulaştı."));
        }
    }
}
