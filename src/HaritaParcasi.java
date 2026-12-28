import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;

final class HaritaParcasi {
    private static final int PARCA=256;
    private static final HttpClient istemci=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    private HaritaParcasi() {}

    static BufferedImage getir(int yakinlik, int x, int y) throws IOException, InterruptedException {
        Path dizin = Path.of(System.getProperty("java.io.tmpdir"), "tk-kargo-harita", String.valueOf(yakinlik));
        Files.createDirectories(dizin);
        Path dosya = dizin.resolve(x + "-" + y + ".png");
        BufferedImage eski = Files.isRegularFile(dosya) ? ImageIO.read(dosya.toFile()) : null;
        if (eski != null && Files.getLastModifiedTime(dosya).toInstant().isAfter(Instant.now().minus(Duration.ofDays(7)))) {
            return eski;
        }
        String adres = System.getProperty("tk.harita", "https://tile.openstreetmap.org/") + yakinlik + "/" + x + "/" + y + ".png";
        HttpRequest istek = HttpRequest.newBuilder(URI.create(adres))
            .header("User-Agent", "TKKargoOdev/1.0 (Malatya student project)")
            .timeout(Duration.ofSeconds(7)).GET().build();
        try {
            var cevap = istemci.send(istek, HttpResponse.BodyHandlers.ofByteArray());
            if (cevap.statusCode() != 200) return eski;
            var resim = ImageIO.read(new java.io.ByteArrayInputStream(cevap.body()));
            if (resim == null || resim.getWidth()!=PARCA || resim.getHeight()!=PARCA) return eski;
            Path gecici = Files.createTempFile(dizin, "parca-", ".tmp");
            try {
                Files.write(gecici, cevap.body());
                Files.move(gecici, dosya, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } finally { Files.deleteIfExists(gecici); }
            return resim;
        } catch (IOException hata) {
            if (eski != null) return eski;
            throw hata;
        }
    }

}
