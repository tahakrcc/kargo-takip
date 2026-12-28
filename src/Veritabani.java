import java.io.*;
import java.sql.*;
import java.util.Properties;

// Tek kayıt bütün nesne ilişkilerini korur. Yazma kilidi bağlantı kapanınca bırakılır.
final class Veritabani implements AutoCloseable {
    private final Connection baglanti;

    static boolean etkin() {
        return System.getenv("TK_DB_HOST") != null || System.getenv("TK_DB_NAME") != null
            || System.getenv("TK_DB_USER") != null || System.getenv("TK_DB_PASSWORD") != null;
    }

    private static String ayar(String ad) throws IOException {
        String deger = System.getenv(ad);
        if (deger == null || deger.isBlank()) throw new IOException(ad + " ayarı eksik.");
        return deger;
    }

    private static Connection baglan() throws IOException, SQLException {
        String adres = ayar("TK_DB_HOST");
        String ad = ayar("TK_DB_NAME");
        String port = System.getenv().getOrDefault("TK_DB_PORT", "5432");
        if (!adres.matches("[a-zA-Z0-9.-]+") || !ad.matches("[a-zA-Z0-9_-]+")
                || !port.matches("[0-9]{1,5}") || Integer.parseInt(port) > 65535 || Integer.parseInt(port) == 0)
            throw new IOException("Veritabanı adresi, portu veya adı geçersiz.");
        boolean yerel = adres.equals("127.0.0.1") || adres.equals("localhost");
        var ayarlar = new Properties();
        ayarlar.setProperty("user", ayar("TK_DB_USER"));
        ayarlar.setProperty("password", ayar("TK_DB_PASSWORD"));
        ayarlar.setProperty("sslmode", yerel ? "disable" : "verify-full");
        ayarlar.setProperty("connectTimeout", "5");
        ayarlar.setProperty("socketTimeout", "10");
        return DriverManager.getConnection("jdbc:postgresql://" + adres + ":" + port + "/" + ad, ayarlar);
    }

    Veritabani() throws IOException {
        try {
            baglanti = baglan();
            try (var komut = baglanti.createStatement();
                 var sonuc = komut.executeQuery("SELECT pg_try_advisory_lock(8787, 1)")) {
                sonuc.next();
                if (!sonuc.getBoolean(1)) throw new IOException("Veritabanı başka bir TK Kargo oturumunda açık.");
            } catch (IOException | SQLException hata) {
                baglanti.close();
                throw hata;
            }
        } catch (SQLException hata) {
            throw new IOException("PostgreSQL açılamadı. JDBC sürücüsünü, sunucuyu ve bağlantı ayarlarını kontrol edin.", hata);
        }
    }

    private static UygulamaVerisi oku(Connection baglanti) throws SQLException, IOException {
        try (var komut = baglanti.createStatement();
             var sonuc = komut.executeQuery("SELECT veri FROM tk_kargo WHERE id = 1")) {
            if (!sonuc.next()) throw new IOException("Veritabanında TK Kargo kaydı yok.");
            return VeriDeposu.oku(sonuc.getBinaryStream(1));
        }
    }

    UygulamaVerisi yukle() throws IOException {
        try {
            return oku(baglanti);
        } catch (SQLException hata) {
            throw new IOException("PostgreSQL kaydı okunamadı. İlk kullanımda veritabanını hazırlayın.", hata);
        }
    }

    // Bildirim gönderen ayrı süreç güncel sırayı okur, yazma kilidi almaz.
    static java.util.List<TelefonBildirimi> bildirimler() throws IOException {
        try (Connection okuma = baglan()) {
            return oku(okuma).telefonKuyrugu();
        } catch (SQLException hata) {
            throw new IOException("Bildirimler okunamadı.", hata);
        }
    }

    void kaydet(UygulamaVerisi veri) throws IOException {
        yaz(veri, false);
    }

    private void yaz(UygulamaVerisi veri, boolean ilkKayit) throws IOException {
        var baytlar = new ByteArrayOutputStream();
        try (var cikis = new ObjectOutputStream(baytlar)) {
            cikis.writeObject(veri);
        }
        String sql = ilkKayit
            ? "INSERT INTO tk_kargo (id, veri) VALUES (1, ?) ON CONFLICT DO NOTHING"
            : "UPDATE tk_kargo SET veri = ?, zaman = now() WHERE id = 1";
        try (var komut = baglanti.prepareStatement(sql)) {
            komut.setBytes(1, baytlar.toByteArray());
            if (komut.executeUpdate() != 1)
                throw new IOException(ilkKayit ? "Mevcut veritabanı kaydının üzerine yazılmadı." : "Kayıt bulunamadı.");
        } catch (SQLException hata) {
            throw new IOException("PostgreSQL kaydı başarısız. Bağlantıyı kontrol edin.", hata);
        }
    }

    void hazirla(UygulamaVerisi veri) throws IOException {
        try (var komut = baglanti.createStatement()) {
            komut.executeUpdate("""
                CREATE TABLE IF NOT EXISTS tk_kargo (
                    id INTEGER PRIMARY KEY CHECK (id = 1),
                    veri BYTEA NOT NULL,
                    zaman TIMESTAMPTZ NOT NULL DEFAULT now()
                )
                """);
        } catch (SQLException hata) {
            throw new IOException("TK Kargo tablosu oluşturulamadı.", hata);
        }
        yaz(veri, true);
    }

    public void close() throws IOException {
        try {
            baglanti.close();
        } catch (SQLException hata) {
            throw new IOException("PostgreSQL bağlantısı kapatılamadı.", hata);
        }
    }

    public static void main(String[] args) throws IOException {
        UygulamaVerisi veri;
        if (args.length == 1 && args[0].equals("yeni")) {
            veri = new UygulamaVerisi(new KargoSistemi(), new HesapServisi());
        } else if (args.length == 1 && args[0].equals("aktar")) {
            var dosya = VeriDeposu.kilitle().resolve("ortak.dat");
            if (!java.nio.file.Files.isRegularFile(dosya)) throw new IOException("veri/ortak.dat bulunamadı.");
            veri = new VeriDeposu(dosya).yukle();
        } else {
            throw new IOException("Yeni kayıt için 'yeni', yerel kayıt için 'aktar' seçin.");
        }
        try (var db = new Veritabani()) {
            db.hazirla(veri);
            System.out.println("PostgreSQL kaydı hazır. Kargo sayısı " + db.yukle().getKargoSistemi().kargolariGetir().size());
        }
    }
}
