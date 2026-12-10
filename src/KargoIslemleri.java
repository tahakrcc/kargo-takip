import java.util.List;

public interface KargoIslemleri {
    Kargo kargoOlustur(Gorevli gorevli, Gonderici gonderici, Alici alici, String icerik);
    Kargo kargoOlustur(Gorevli gorevli, Gonderici gonderici, Alici alici, String icerik, double agirlikKg);
    Kargo kargoBul(Hesap hesap, String takipNumarasi, String takipKodu);
    void kargoIlerlet(Gorevli gorevli, String takipNumarasi);
    void kargoIlerlet(Gorevli gorevli, String takipNumarasi, String teslimKodu);
    List<Kargo> kargolariGetir(Hesap hesap);
    List<Konum> getRota();
    List<Konum> getRota(Kargo kargo);
}
