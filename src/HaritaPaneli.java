import javax.imageio.ImageIO;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HaritaPaneli extends JPanel {
    private static final int YAKINLIK = 13;
    private static final int PARCA = 256;
    private static final Color LACIVERT = new Color(23, 45, 63);
    private final List<Konum> rota;
    private final Map<String, BufferedImage> parcalar = new HashMap<>();
    private final HttpClient istemci = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final Timer animasyon;
    private double arabaKonumu;
    private int hedefKonum;
    private boolean yukleniyor;
    private boolean haritaVar;
    private boolean denendi;

    public HaritaPaneli(List<Konum> rota) {
        this.rota = rota;
        setBackground(new Color(229, 237, 235));
        animasyon = new Timer(35, olay -> {
            if (arabaKonumu < hedefKonum) {
                arabaKonumu = Math.min(hedefKonum, arabaKonumu + 0.012);
                repaint();
            } else {
                animasyonDurdur();
            }
        });
    }

    public void kargoGoster(Kargo kargo) {
        hedefKonum = kargo.getKonumSirasi();
        arabaKonumu = 0;
        animasyon.restart();
        haritayiYukle();
        repaint();
    }

    public void tekrarOynat() {
        arabaKonumu = 0;
        animasyon.restart();
    }

    private void animasyonDurdur() {
        if (animasyon.isRunning()) {
            animasyon.stop();
        }
    }

    private void haritayiYukle() {
        if (denendi || yukleniyor || getWidth() == 0 || getHeight() == 0) {
            return;
        }
        denendi = true;
        yukleniyor = true;
        int genislik = getWidth();
        int yukseklik = getHeight();
        new Thread(() -> {
            double merkezX = dunyaX(38.311);
            double merkezY = dunyaY(38.353);
            int ilkX = (int) Math.floor((merkezX - genislik / 2.0) / PARCA);
            int sonX = (int) Math.floor((merkezX + genislik / 2.0) / PARCA);
            int ilkY = (int) Math.floor((merkezY - yukseklik / 2.0) / PARCA);
            int sonY = (int) Math.floor((merkezY + yukseklik / 2.0) / PARCA);
            for (int x = ilkX; x <= sonX; x++) {
                for (int y = ilkY; y <= sonY; y++) {
                    try {
                        BufferedImage resim = parcaGetir(x, y);
                        if (resim != null) {
                            synchronized (parcalar) {
                                parcalar.put(x + "/" + y, resim);
                            }
                            haritaVar = true;
                            repaint();
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
            yukleniyor = false;
            repaint();
        }, "harita-yukleme").start();
    }

    private BufferedImage parcaGetir(int x, int y) throws IOException, InterruptedException {
        Path dizin = Path.of(System.getProperty("java.io.tmpdir"), "tk-kargo-harita", String.valueOf(YAKINLIK));
        Files.createDirectories(dizin);
        Path dosya = dizin.resolve(x + "-" + y + ".png");
        if (Files.exists(dosya) && Files.getLastModifiedTime(dosya).toInstant().isAfter(Instant.now().minus(Duration.ofDays(7)))) {
            return ImageIO.read(dosya.toFile());
        }
        String adres = "https://tile.openstreetmap.org/" + YAKINLIK + "/" + x + "/" + y + ".png";
        HttpRequest istek = HttpRequest.newBuilder(URI.create(adres))
            .header("User-Agent", "TKKargoOdev/1.0 (Malatya student project)")
            .timeout(Duration.ofSeconds(7)).GET().build();
        HttpResponse<byte[]> cevap = istemci.send(istek, HttpResponse.BodyHandlers.ofByteArray());
        if (cevap.statusCode() != 200) {
            return null;
        }
        Files.write(dosya, cevap.body());
        return ImageIO.read(dosya.toFile());
    }

    private double dunyaX(double boylam) {
        return (boylam + 180) / 360 * PARCA * (1 << YAKINLIK);
    }

    private double dunyaY(double enlem) {
        double radyan = Math.toRadians(enlem);
        return (1 - Math.log(Math.tan(radyan) + 1 / Math.cos(radyan)) / Math.PI) / 2
            * PARCA * (1 << YAKINLIK);
    }

    private int ekranX(double boylam) {
        return (int) Math.round(dunyaX(boylam) - dunyaX(38.311) + getWidth() / 2.0);
    }

    private int ekranY(double enlem) {
        return (int) Math.round(dunyaY(enlem) - dunyaY(38.353) + getHeight() / 2.0);
    }

    @Override
    protected void paintComponent(Graphics grafik) {
        super.paintComponent(grafik);
        if (!denendi) {
            haritayiYukle();
        }
        Graphics2D g = (Graphics2D) grafik.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double merkezX = dunyaX(38.311);
        double merkezY = dunyaY(38.353);
        synchronized (parcalar) {
            for (Map.Entry<String, BufferedImage> giris : parcalar.entrySet()) {
                String[] parca = giris.getKey().split("/");
                int x = Integer.parseInt(parca[0]);
                int y = Integer.parseInt(parca[1]);
                int ekranX = (int) Math.round(x * PARCA - merkezX + getWidth() / 2.0);
                int ekranY = (int) Math.round(y * PARCA - merkezY + getHeight() / 2.0);
                g.drawImage(giris.getValue(), ekranX, ekranY, null);
            }
        }
        if (!haritaVar) {
            g.setColor(new Color(204, 224, 217));
            for (int x = 0; x < getWidth(); x += 48) {
                g.drawLine(x, 0, x, getHeight());
            }
            for (int y = 0; y < getHeight(); y += 48) {
                g.drawLine(0, y, getWidth(), y);
            }
            g.setColor(LACIVERT);
            g.setFont(new Font("SansSerif", Font.BOLD, 15));
            g.drawString(yukleniyor ? "Malatya haritası yükleniyor..." : "Harita çevrimdışı", 22, 32);
        }
        g.setStroke(new BasicStroke(7, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(255, 255, 255, 210));
        rotaCiz(g);
        g.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(50, 105, 226));
        rotaCiz(g);
        for (int i = 0; i < rota.size(); i++) {
            Konum nokta = rota.get(i);
            int x = ekranX(nokta.getBoylam());
            int y = ekranY(nokta.getEnlem());
            g.setColor(Color.WHITE);
            g.fillOval(x - 10, y - 10, 20, 20);
            g.setColor(i <= hedefKonum ? new Color(50, 105, 226) : LACIVERT);
            g.fillOval(x - 6, y - 6, 12, 12);
            etiketCiz(g, nokta.getAd(), x, y + (i % 2 == 0 ? -24 : 33));
        }
        int onceki = Math.min((int) arabaKonumu, rota.size() - 1);
        int sonraki = Math.min(onceki + 1, rota.size() - 1);
        double oran = arabaKonumu - onceki;
        Konum baslangic = rota.get(onceki);
        Konum bitis = rota.get(sonraki);
        int arabaX = (int) Math.round(ekranX(baslangic.getBoylam()) * (1 - oran) + ekranX(bitis.getBoylam()) * oran);
        int arabaY = (int) Math.round(ekranY(baslangic.getEnlem()) * (1 - oran) + ekranY(bitis.getEnlem()) * oran);
        arabaCiz(g, arabaX, arabaY);
        g.setColor(new Color(255, 255, 255, 235));
        g.fillRoundRect(12, getHeight() - 33, 190, 24, 10, 10);
        g.setColor(LACIVERT);
        g.setFont(new Font("SansSerif", Font.PLAIN, 11));
        g.drawString("© OpenStreetMap contributors", 20, getHeight() - 17);
        g.dispose();
    }

    private void rotaCiz(Graphics2D g) {
        for (int i = 0; i < rota.size() - 1; i++) {
            Konum bir = rota.get(i);
            Konum iki = rota.get(i + 1);
            g.drawLine(ekranX(bir.getBoylam()), ekranY(bir.getEnlem()),
                ekranX(iki.getBoylam()), ekranY(iki.getEnlem()));
        }
    }

    private void etiketCiz(Graphics2D g, String metin, int x, int y) {
        g.setFont(new Font("SansSerif", Font.BOLD, 11));
        FontMetrics olcu = g.getFontMetrics();
        int genislik = olcu.stringWidth(metin) + 16;
        g.setColor(new Color(255, 255, 255, 235));
        g.fillRoundRect(x - genislik / 2, y - 15, genislik, 23, 10, 10);
        g.setColor(LACIVERT);
        g.drawString(metin, x - genislik / 2 + 8, y + 1);
    }

    private void arabaCiz(Graphics2D g, int x, int y) {
        g.setColor(new Color(23, 45, 63, 60));
        g.fillOval(x - 24, y + 14, 48, 11);
        g.setColor(Color.WHITE);
        g.fillRoundRect(x - 24, y - 19, 48, 37, 12, 12);
        g.setColor(new Color(50, 105, 226));
        g.fillRoundRect(x - 20, y - 15, 40, 25, 8, 8);
        g.setColor(new Color(217, 237, 253));
        g.fillRoundRect(x + 2, y - 12, 15, 13, 4, 4);
        g.setColor(LACIVERT);
        g.fillOval(x - 15, y + 11, 9, 9);
        g.fillOval(x + 9, y + 11, 9, 9);
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 8));
        g.drawString("TK", x - 16, y + 2);
    }
}
