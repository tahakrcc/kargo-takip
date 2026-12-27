import static org.junit.jupiter.api.Assertions.*;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

class TelefonServisiTest {
    @TempDir Path dizin;
    private HttpServer sunucu;
    private URI adres;
    private TelefonBildirimi.Ntfy ntfy;
    private final CopyOnWriteArrayList<String> istekler = new CopyOnWriteArrayList<>();
    private volatile int durum = 200;
    private final HesapServisi hesaplar = new HesapServisi();
    private final Hesap musteri = hesaplar.musteriBul("taha");
    private final Hesap admin = hesaplar.girisYap("admin","admin123");
    private final Hesap ece = hesaplar.girisYap("ece","kurye123");
    private final KargoSistemi sistem = new KargoSistemi();
    private final UygulamaVerisi veri = new UygulamaVerisi(sistem, hesaplar);

    @BeforeEach void baslat() throws Exception {
        sunucu = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        sunucu.createContext("/", istek -> {
            try (istek) {
                String mesaj = new String(istek.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                istekler.add(istek.getRequestMethod() + " " + istek.getRequestURI() + " "
                    + istek.getRequestHeaders().getFirst("Priority") + " " + mesaj);
                istek.sendResponseHeaders(durum, -1);
            }
        });
        sunucu.start();
        adres = URI.create("http://127.0.0.1:" + sunucu.getAddress().getPort() + "/");
        ntfy = new TelefonBildirimi.Ntfy(adres);
    }

    @AfterEach void kapat() {
        sunucu.stop(0);
        SunumSaati.sifirla();
    }

    private String bagla() throws Exception {
        var es = new TelefonBildirimi.Eslestirme(musteri);
        assertFalse(es.dogrula("123456"));
        es.kodGonder(ntfy);
        assertFalse(es.dogrula("000000"));
        String kod = istekler.getLast().split("kodunuz ")[1].substring(0, 6);
        assertTrue(es.dogrula(kod));
        assertFalse(es.dogrula(kod));
        assertTrue(musteri.telefonBagli());
        istekler.clear();
        return es.konu();
    }

    private void paket(String telefon) {
        var g = new Gorevli("Personel","05550000001");
        var adres = new Adres("Yenişehir","Lale","11","").subeIle(Sube.MERKEZ);
        var k = sistem.kargoOlustur(g, new Gonderici("Mağaza","05008889999"),
            new Alici("Ayşe Kaya",telefon,adres),"Kutu",1.1);
        String no = k.getTakipNumarasi();
        for (int i=0; i<3; i++) sistem.kargoIlerlet(g,no);
        sistem.kuryeAta(admin,no,ece.getKurye());
        sistem.zimmetAl(ece,no);
    }

    private void teslim() {
        var k = sistem.sim().duraklar(ece.getKurye()).getFirst();
        sistem.kuryeTeslimEt(ece,k.getTakipNumarasi(),k.getTeslimKodu(),k.getAlici().getAd());
    }

    private Path kaydet() throws Exception {
        sistem.bildirimleriKontrolEt(SunumSaati.simdi());
        Path yol = dizin.resolve("ortak.dat");
        new VeriDeposu(yol).kaydet(veri);
        return yol;
    }

    public static void main(String[] args) throws Exception {
        TelefonServisi.gonder(Path.of(args[0]), new TelefonBildirimi.Ntfy(URI.create(args[1])));
    }

    @Test void ayriSurecKuyruguOkurVeIkiAsamayiBirerKezGonderir() throws Exception {
        String konu = bagla();
        for (int i=0; i<4; i++) paket("0500700100" + i);
        paket(musteri.getTelefon());
        var yol = kaydet();
        assertTrue(veri.telefonKuyrugu().isEmpty());
        teslim();
        kaydet();
        var surec = new ProcessBuilder(Path.of(System.getProperty("java.home"),"bin","java").toString(),
            "-cp", System.getProperty("java.class.path"), TelefonServisiTest.class.getName(),
            yol.toString(), adres.toString()).inheritIO().start();
        assertTrue(surec.waitFor(18, TimeUnit.SECONDS));
        assertEquals(0, surec.exitValue());
        assertEquals("POST /"+konu+" default Kurye yaklaşıyor. Önünüzde 3 teslimat kaldı.", istekler.getFirst());
        assertFalse(TelefonServisi.gonder(kaydet(), ntfy));
        teslim();
        kaydet();
        assertTrue(veri.telefonKuyrugu().isEmpty());
        teslim();
        teslim();
        assertFalse(TelefonServisi.gonder(kaydet(), ntfy));
        assertFalse(TelefonServisi.gonder(yol, ntfy));
        assertEquals(2, istekler.size());
        assertEquals("POST /"+konu+" high Sıradaki sizsiniz. Kurye adresinize geliyor.", istekler.getLast());
        teslim();
        kaydet();
        assertTrue(veri.telefonKuyrugu().isEmpty());
    }

    @Test void kesintiSonrasiYenidenDener() throws Exception {
        bagla();
        paket(musteri.getTelefon());
        var yol = kaydet();
        durum = 503;
        assertTrue(TelefonServisi.gonder(yol,ntfy));
        durum = 200;
        assertFalse(TelefonServisi.gonder(yol,ntfy));
        assertFalse(TelefonServisi.gonder(yol,ntfy));
        assertEquals(2, istekler.size());
    }

    @Test void baglantiKesilinceVeNumaraDegisinceEskiUyariGitmez() throws Exception {
        bagla();
        paket(musteri.getTelefon());
        kaydet();
        assertEquals(1, veri.telefonKuyrugu().size());
        musteri.telefonAyir();
        assertFalse(TelefonServisi.gonder(kaydet(),ntfy));
        assertTrue(istekler.isEmpty());
        bagla();
        kaydet();
        assertTrue(veri.telefonKuyrugu().isEmpty());
        hesaplar.profilGuncelle(musteri, "fenerbahçe1907", musteri.getAd(), "05001234567","",sistem);
        assertFalse(musteri.telefonBagli());
    }

    @Test void sunumdaVeYetkisizHesaptaKapali() throws Exception {
        assertThrows(IllegalStateException.class, () -> new TelefonBildirimi.Eslestirme(admin));
        assertThrows(IllegalArgumentException.class, () -> new TelefonBildirimi.Ntfy(URI.create("http://example.org/")));
        var es = new TelefonBildirimi.Eslestirme(musteri);
        SunumSaati.dakika(0);
        assertThrows(IllegalStateException.class, () -> es.kodGonder(ntfy));
        assertThrows(IllegalStateException.class, () -> new TelefonBildirimi.Eslestirme(musteri));
        assertTrue(istekler.isEmpty());
    }
}
