import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class KargoArayuzTest {
    private final KargoSistemi sistem = new KargoSistemi();
    private final Gorevli gorevli = new Gorevli("Görevli", "05551000000");
    private final Gonderici gonderen = new Gonderici("Gönderen", "05551000001");
    private final Alici alici = new Alici("Alıcı", "05551000002", "Malatya Merkez");

    @Test
    void kayitUcretiVeIkiTarafaGidenBildirimler() {
        KargoKaydi kayit = sistem;
        Paket paket = Paket.standart();
        int beklenen = kayit.fiyatlandirma().tarife().hesapla(1.2, paket);
        int once = sistem.bildirimSayisi();
        Kargo kargo = kayit.kayitAc(gorevli, gonderen, alici, "Kitap", 1.2, paket);

        assertEquals(beklenen, kargo.getUcret());
        assertEquals(once + 2, sistem.bildirimSayisi());
        assertSame(kargo, sistem.girissizTakip(kargo.getTakipNumarasi(), kargo.getTakipKodu()));
        assertThrows(IllegalArgumentException.class, () -> sistem.girissizTakip(kargo.getTakipNumarasi(), ""));
    }

    @Test
    void hataliKayitBildirimOlusturmaz() {
        KargoKaydi kayit = sistem;
        int once = sistem.bildirimSayisi();
        int adet = sistem.kargolariGetir().size();
        assertThrows(IllegalArgumentException.class,
            () -> kayit.kayitAc(gorevli, gonderen, alici, "Kitap", -1, Paket.standart()));
        assertEquals(once, sistem.bildirimSayisi());
        assertEquals(adet, sistem.kargolariGetir().size());
    }

    @Test
    void yedekAcildigindaKonsolYeniSistemiKullanir() {
        var oturum = new KonsolOturumu(sistem, new HesapServisi(), null);
        var yeni = new KargoSistemi();
        oturum.yedegiAc(new UygulamaVerisi(yeni, new HesapServisi()));
        KargoIslemleri islemler = oturum.kargolar();
        Kargo kargo = islemler.kayitAc(gorevli, gonderen, alici, "Kitap", 1, Paket.standart());
        islemler.kargoIlerlet(gorevli, kargo.getTakipNumarasi());
        assertEquals(KargoDurumu.KABUL_EDILDI, kargo.getDurum());
        assertSame(kargo, yeni.kargoBul(kargo.getTakipNumarasi()));
        assertThrows(IllegalArgumentException.class, () -> sistem.kargoBul(kargo.getTakipNumarasi()));
    }
}
