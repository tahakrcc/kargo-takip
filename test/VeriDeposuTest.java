import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VeriDeposuTest {
    @TempDir
    Path klasor;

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
