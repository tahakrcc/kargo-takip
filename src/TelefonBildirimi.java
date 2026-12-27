import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

record TelefonBildirimi(UUID kimlik, String konu, int onceki, Instant son) implements java.io.Serializable {
    String mesaj() {
        return Bildirim.yaklasmaMetni(onceki);
    }

    static final class Ntfy {
        private final URI sunucu;
        private final HttpClient istemci = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

        Ntfy() { this(URI.create("https://ntfy.sh/")); }

        Ntfy(URI sunucu) {
            if (!"https://ntfy.sh/".equals(sunucu.toString()) &&
                    !("http".equals(sunucu.getScheme()) && "127.0.0.1".equals(sunucu.getHost())))
                throw new IllegalArgumentException("Bildirim sunucusu geçersiz.");
            this.sunucu = sunucu;
        }

        int gonder(String konu, String mesaj, boolean oncelikli) throws IOException, InterruptedException {
            if (SunumSaati.aktif()) throw new IllegalStateException("Sunumda telefon bildirimi kapalı.");
            if (!konu.matches("tk-[a-z2-9]{24}")) throw new IllegalArgumentException("Bildirim konusu geçersiz.");
            var istek = HttpRequest.newBuilder(sunucu.resolve(konu))
                .timeout(Duration.ofSeconds(8))
                .header("Title", "TK Kargo")
                .header("Priority", oncelikli ? "high" : "default")
                .header("Content-Type", "text/plain; charset=utf-8")
                .POST(HttpRequest.BodyPublishers.ofString(mesaj)).build();
            return istemci.send(istek, HttpResponse.BodyHandlers.discarding()).statusCode();
        }
    }

    static final class Eslestirme {
        private static final SecureRandom RASTGELE = new SecureRandom();
        private static final String HARFLER = "abcdefghijkmnpqrstuvwxyz23456789";
        private final Hesap hesap;
        private final String konu;
        private final String kod = Integer.toString(100000 + RASTGELE.nextInt(900000));
        private Instant son;
        private int hak = 3;

        Eslestirme(Hesap hesap) {
            if (hesap.getRol() != HesapRolu.MUSTERI || SunumSaati.aktif())
                throw new IllegalStateException("Normal oturumda müşteri girişi gerekli.");
            this.hesap = hesap;
            var ad = new StringBuilder("tk-");
            for (int i = 0; i < 24; i++) ad.append(HARFLER.charAt(RASTGELE.nextInt(HARFLER.length())));
            konu = ad.toString();
        }

        String konu() { return konu; }

        void kodGonder(Ntfy servis) throws IOException, InterruptedException {
            if (son != null) throw new IllegalStateException("Yeni eşleştirme başlatın.");
            int durum = servis.gonder(konu, "Telefon eşleştirme kodunuz " + kod + ". 5 dakika geçerli.", true);
            if (durum != 200) throw new IOException("Kod gönderilemedi.");
            son = Instant.now().plusSeconds(300);
        }

        boolean dogrula(String giris) {
            if (son == null || hak == 0 || !Instant.now().isBefore(son) || SunumSaati.aktif()) return false;
            hak--;
            if (!kod.equals(giris.trim())) return false;
            hak = 0;
            hesap.telefonBagla(konu);
            return true;
        }
    }
}
