import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsServer;
import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.net.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.concurrent.*;
import javax.net.ssl.*;
import javax.swing.*;
import static java.nio.charset.StandardCharsets.UTF_8;

final class MobilSunucu implements AutoCloseable {
    private static MobilSunucu acik;
    private final UygulamaVerisi veri;
    private final MobilIslemler islemler;
    private final HttpsServer sunucu;
    private final ExecutorService havuz = Executors.newVirtualThreadPerTaskExecutor();
    private final String kod;
    private final javax.swing.Timer bekleme;
    private volatile boolean kapali;
    private UzakBaglanti uzak;

    MobilSunucu(UygulamaVerisi veri, VeriDeposu depo, InetSocketAddress adres) throws Exception {
        this.veri = veri;
        islemler = new MobilIslemler(veri, depo);
        var parola = UUID.randomUUID().toString();
        var kimlik = sertifika(parola);
        byte[] ozet = MessageDigest.getInstance("SHA-256").digest(kimlik.getCertificate("tk").getEncoded());
        kod = HexFormat.of().formatHex(ozet, 0, 8) + islemler.eslesme;
        var anahtarlar = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        anahtarlar.init(kimlik, parola.toCharArray());
        var tls = SSLContext.getInstance("TLS");
        tls.init(anahtarlar.getKeyManagers(), null, null);
        sunucu = HttpsServer.create(adres, 16);
        sunucu.setHttpsConfigurator(new HttpsConfigurator(tls));
        sunucu.createContext("/mobil", this::istek);
        sunucu.setExecutor(havuz);
        bekleme = new javax.swing.Timer(15000, e -> veri.getKargoSistemi().akis().mobilBaglanti(false));
        bekleme.setRepeats(false);
        sunucu.start();
    }

    private static KeyStore sertifika(String parola) throws Exception {
        Path dizin = Files.createTempDirectory("tk-mobil-");
        Path dosya = dizin.resolve("mobil.p12");
        try {
            String komut = System.getProperty("os.name").startsWith("Windows") ? "keytool.exe" : "keytool";
            String arac = Path.of(System.getProperty("java.home"), "bin", komut).toString();
            var islem = new ProcessBuilder(arac, "-genkeypair", "-alias", "tk", "-keyalg", "EC",
                "-groupname", "secp256r1", "-storetype", "PKCS12", "-keystore", dosya.toString(),
                "-storepass:env", "TK_PAROLA", "-validity", "30", "-dname", "CN=TK Kargo");
            islem.environment().put("TK_PAROLA", parola);
            var p = islem.redirectErrorStream(true).start();
            if (!p.waitFor(12, TimeUnit.SECONDS) || p.exitValue() != 0) {
                p.destroyForcibly();
                throw new IOException("Mobil bağlantı için Java 21 JDK gerekli.");
            }
            return KeyStore.getInstance(dosya.toFile(), parola.toCharArray());
        } finally {
            Files.deleteIfExists(dosya);
            Files.deleteIfExists(dizin);
        }
    }

    private void istek(HttpExchange http) throws IOException {
        try (http) {
            String ip = http.getRemoteAddress().getAddress().getHostAddress();
            InetAddress kaynak = http.getRemoteAddress().getAddress();
            if (!(TelefonBaglantisi.ozelAg(kaynak) || kaynak.isLoopbackAddress())
                    || !"POST".equals(http.getRequestMethod()) || !"/mobil".equals(http.getRequestURI().getPath())
                    || http.getRequestHeaders().containsKey("Origin")) {
                http.sendResponseHeaders(403, -1);
                return;
            }
            byte[] ham = http.getRequestBody().readNBytes(8193);
            if (ham.length > 8192) {
                http.sendResponseHeaders(413, -1);
                return;
            }
            String sonuc;
            try {
                var form = new HashMap<String, String>();
                for (String parca : new String(ham, UTF_8).split("&")) {
                    String[] cift = parca.split("=", 2);
                    if (cift.length == 2) form.put(cift[0], URLDecoder.decode(cift[1], UTF_8));
                }
                var gorev = new FutureTask<>(() -> {
                    if (kapali) throw new IllegalStateException("Mobil bağlantı kapalı.");
                    var yanit = islemler.yanit(form, ip);
                    if (yanit.containsKey("kurye")) bekleme.restart();
                    return yanit;
                });
                SwingUtilities.invokeLater(gorev);
                sonuc = MobilJson.yaz(gorev.get());
            } catch (Exception e) {
                Throwable hata = e instanceof ExecutionException ? e.getCause() : e;
                String mesaj = "İşlem tamamlanamadı. Paneli yenileyin.";
                if (hata instanceof IllegalArgumentException || hata instanceof IllegalStateException)
                    mesaj = hata.getMessage();
                sonuc = MobilJson.yaz(Map.of("hata", Objects.toString(mesaj, "Geçersiz işlem.")));
            }
            byte[] cevap = sonuc.getBytes(UTF_8);
            http.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
            http.getResponseHeaders().set("Cache-Control", "no-store");
            http.sendResponseHeaders(200, cevap.length);
            http.getResponseBody().write(cevap);
        }
    }

    String kod() { return kod; }
    int port() { return sunucu.getAddress().getPort(); }

    static void veriKontrol(UygulamaVerisi veri) {
        if (acik != null && acik.veri != veri) acik.close();
    }

    static void goster(JFrame pencere, UygulamaVerisi veri, VeriDeposu depo) {
        try {
            if (depo != null && depo.bulut != null) {
                depo.bulut.telefon(pencere);
                return;
            }
            if (acik == null) acik = new MobilSunucu(veri, depo, new InetSocketAddress(8787));
            String hedef = System.getProperty("tk.ssh", "");
            if (!hedef.isBlank() && acik.uzak == null) {
                String ip = System.getProperty("tk.uzak", "");
                boolean sec = Pencere.onay(pencere,"Mobil erişim " + ip + " üzerinden de açılsın mı?\n"
                    + "Yalnızca erişimini sınırladığınız kendi sunucunuzu kullanın.","Uzak bağlantı","Uzak erişimi aç");
                if (sec) {
                    try {
                        acik.uzakBaglan(ip, hedef);
                    } catch (IOException | IllegalArgumentException hata) {
                        Pencere.uyari(pencere,"Yerel bağlantı açık. " + hata.getMessage());
                    }
                }
            }
            String adres = acik.uzak == null ? null : acik.uzak.adres;
            int secim = TelefonBaglantisi.goster(pencere, acik.kod(), adres);
            if (secim == 1) acik.close();
        } catch (Exception e) {
            Pencere.uyari(pencere,"Mobil bağlantı açılamadı. " + e.getMessage());
        }
    }

    private void uzakBaglan(String adres, String hedef) throws IOException {
        uzak = new UzakBaglanti(adres, hedef);
        uzak.kapaninca(() -> SwingUtilities.invokeLater(() -> {
            uzak = null;
            if (!kapali) Pencere.uyari(null,"SSH bağlantısı kesildi. Yerel erişim devam ediyor.\n"
                + "Tekrar denemek için Telefon bağla ekranını açın.");
        }));
    }

    public void close() {
        kapali = true;
        if (uzak != null) uzak.close();
        bekleme.stop();
        veri.getKargoSistemi().akis().mobilBaglanti(false);
        sunucu.stop(0);
        havuz.shutdownNow();
        if (acik == this) acik = null;
    }
}
