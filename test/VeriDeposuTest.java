import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VeriDeposuTest {
    @TempDir
    Path klasor;

    @Test
    void kayitYenidenAcildigindaMisafirTakibiKodGerektirir() throws Exception {
        VeriDeposu depo = new VeriDeposu(klasor.resolve("masaustu.dat"));
        UygulamaVerisi veri = depo.yukle();
        KargoSistemi sistem = veri.getKargoSistemi();
        Kargo kargo = sistem.kargoOlustur(new Gorevli("Görevli", "05000000003"),
            new Gonderici("Gönderici", "05000000004"),
            new Alici("Alıcı", "05000000001", "Malatya Battalgazi Orduzu Mahallesi No 5"), "Kitap", 1.5);
        sistem.kargoKaydiBildir(kargo);
        String baglanti = new TakipBaglantisi().olustur(kargo.getTakipNumarasi());
        depo.kaydet(veri);
        KargoSistemi acilan = depo.yukle().getKargoSistemi();
        assertThrows(IllegalArgumentException.class, () -> acilan.girissizTakip(baglanti, "000000"));
        assertThrows(IllegalArgumentException.class, () -> acilan.girissizTakip(baglanti, kargo.getTeslimKodu()));
        assertEquals(80, acilan.girissizTakip(baglanti, kargo.getTakipKodu()).getUcret());
    }

    @Test
    void siparisKapatipAcincaHesaplaBirlikteKorunur() throws Exception {
        VeriDeposu depo = new VeriDeposu(klasor.resolve("kayit.dat"));
        UygulamaVerisi veri = depo.yukle();
        Hesap musteri = veri.getHesapServisi().girisYap("taha", "fenerbahçe1907");
        musteri.sepeteEkle(veri.getKargoSistemi().getUrunler().get(0), 1);
        Siparis siparis = veri.getKargoSistemi().sepettenSiparisOlustur(musteri,
            "Malatya Battalgazi Fırat Mahallesi Atatürk Sokak No 15");
        depo.kaydet(veri);

        UygulamaVerisi acilan = depo.yukle();
        Hesap giris = acilan.getHesapServisi().girisYap("taha", "fenerbahçe1907");
        assertEquals(1, acilan.getKargoSistemi().getSiparisler(giris).size());
        assertEquals(siparis.getNumara(), acilan.getKargoSistemi().getSiparisler(giris).get(0).getNumara());
        assertEquals(musteri.getBakiye(), giris.getBakiye());
    }
}
