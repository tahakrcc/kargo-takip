import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class KonsolUygulamasiTest {
    @Test
    void yanlisTakipKoduDetayGostermez() {
        String cikti = calistir(new KargoSistemi(), "2\nTK-1001\n000000\n0\n0\n");
        assertTrue(cikti.contains("hatalı"));
        assertFalse(cikti.contains("KARGO NEREDE?"));
    }

    @Test
    void dogruKodlaGirisYapmadanTakipAcilirVeKisiselBilgiMaskelenir() {
        KargoSistemi sistem = new KargoSistemi();
        String kod = sistem.kargoBul("TK-1001").getTakipKodu();
        String cikti = calistir(sistem, "2\nTK-1001\n" + kod + "\n0\n");
        assertTrue(cikti.contains("KARGO NEREDE?"));
        assertTrue(cikti.contains("MALATYA") || cikti.contains("Malatya"));
        assertFalse(cikti.contains("Taha Göktuğ Karaca"));
        assertFalse(cikti.contains("05000000001"));
    }

    @Test
    void gorevliFormuGecersizTelefonVeAdresiYenidenIster() {
        KargoSistemi sistem = new KargoSistemi();
        String giris = "1\nfaruk\nweghkraldır\n3\n1\nAli Veli\n123\n05555555555\n"
            + "Ayşe Yılmaz\n05555555556\nKısa adres\n"
            + "Malatya Battalgazi Fırat Mahallesi Atatürk Sokak No 15\nKitap\n1,5\nE\n0\n0\n0\n";
        String cikti = calistir(sistem, giris);
        assertTrue(cikti.contains("05 ile başlayan 11 haneli"));
        assertTrue(cikti.contains("Adres en az 20 harf içermeli"));
        assertTrue(cikti.contains("Bilgiler doğru mu?"));
        assertTrue(cikti.contains("Kargo oluşturuldu"));
        assertEquals(3, sistem.kargolariGetir().size());
    }

    private String calistir(KargoSistemi sistem, String giris) {
        InputStream eskiGiris = System.in;
        PrintStream eskiCikis = System.out;
        ByteArrayOutputStream cikti = new ByteArrayOutputStream();
        try {
            System.setIn(new ByteArrayInputStream(giris.getBytes(StandardCharsets.UTF_8)));
            System.setOut(new PrintStream(cikti, true, StandardCharsets.UTF_8));
            new KonsolUygulamasi(sistem, new HesapServisi()).baslat();
            return cikti.toString(StandardCharsets.UTF_8);
        } finally {
            System.setIn(eskiGiris);
            System.setOut(eskiCikis);
        }
    }
}
