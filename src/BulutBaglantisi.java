import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.Arrays;
import javax.swing.*;

final class BulutBaglantisi {
    private final HttpClient istemci = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final URI adres;
    private final Path telefonAdresi;
    private final String anahtar, kod;
    private volatile String tur="";
    private long surum;
    private byte[] sonKayit;
    private boolean bekliyor, cakisma;

    BulutBaglantisi(Path klasor) throws IOException {
        telefonAdresi = klasor.resolve("telefon-adresi");
        adres = URI.create(Files.readString(klasor.resolve("adres")).strip());
        if (!"127.0.0.1".equals(adres.getHost()) || !"http".equals(adres.getScheme()) || adres.getUserInfo()!=null)
            throw new IOException("Güvenli sunucu adresi gerekli.");
        anahtar = Files.readString(klasor.resolve("yonetim.key")).strip();
        kod = Files.readString(klasor.resolve("mobil.key")).strip();
        if (!anahtar.matches("[0-9a-f]{64}") || !kod.matches("[0-9a-f]{24}"))
            throw new IOException("Bulut anahtarı geçersiz.");
    }

    void telefon(JFrame pencere) throws IOException {
        if (!Files.exists(telefonAdresi)) throw new IOException("Mobil bağlantı henüz açılmadı.");
        String url = Files.readString(telefonAdresi).strip();
        if (!url.matches("https://[a-z0-9-]{1,56}\\.trycloudflare\\.com"))
            throw new IOException("Telefon adresi henüz hazır değil. Kargo.command ile sunucuyu başlatın.");
        var sekmeler = new JTabbedPane();
        var web = new TakipKaresi(url+"/#"+kod,true);
        sekmeler.add("Telefon kamerası",new JLabel(new ImageIcon(web.resim())));
        var mobil = TelefonBaglantisi.kare(URI.create(url).getHost(),kod);
        sekmeler.add("TK Kargo uygulaması",new JLabel(new ImageIcon(mobil)));
        var adresAlani = new JTextField(url);
        var sifre = new JTextField(kod);
        adresAlani.setEditable(false);
        sifre.setEditable(false);
        Pencere.bilgi(pencere,new Object[]{"Müşteri ve kurye girişi",sekmeler,
            "Tarayıcı adresi",adresAlani,"Eşleştirme kodu",sifre,
            "Telefonun kamerasıyla ilk sekmeyi, TK Kargo içinde QR kodu tara ile ikinci sekmeyi kullanın."},"TK Kargo · Telefon bağla",JOptionPane.PLAIN_MESSAGE);
    }

    private HttpResponse<byte[]> istek(long beklenen,byte[] yaz) throws IOException {
        var istek = HttpRequest.newBuilder(adres.resolve("/kayit")).timeout(Duration.ofSeconds(90))
            .header("Authorization","Bearer "+anahtar);
        if (yaz==null) istek.header("If-None-Match",Long.toString(beklenen)).header("X-TK-Tur",tur);
        else istek.header("If-Match",Long.toString(beklenen)).PUT(HttpRequest.BodyPublishers.ofByteArray(yaz));
        try {
            var cevap = istemci.send(istek.build(),HttpResponse.BodyHandlers.ofByteArray());
            if (cevap.statusCode()==409) throw new java.util.ConcurrentModificationException();
            if (cevap.statusCode()!=200 && cevap.statusCode()!=204)
                throw new IOException("Bulut bağlantısı kurulamadı (HTTP "+cevap.statusCode()+").");
            return cevap;
        } catch (java.net.ConnectException hata) {
            throw new IOException("Sunucuya erişilemiyor. Kargo.command ile başlatın.",hata);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Bağlantı kesildi.",e);
        }
    }

    UygulamaVerisi yukle() throws IOException { return kabul(istek(0,null)); }

    UygulamaVerisi guncelle() throws IOException {
        var cevap = istek(surum,null);
        return cevap.statusCode()==204 ? null : kabul(cevap);
    }

    private UygulamaVerisi kabul(HttpResponse<byte[]> cevap) throws IOException {
        var yeni = VeriDeposu.oku(new ByteArrayInputStream(cevap.body()));
        sonKayit = BulutKaydi.yaz(yeni);
        surum = cevap.headers().firstValueAsLong("X-TK-Version").orElseThrow();
        cakisma = false;
        return yeni;
    }

    void kaydet(UygulamaVerisi veri) throws IOException {
        byte[] ham = BulutKaydi.yaz(veri);
        if (Arrays.equals(ham,sonKayit)) return;
        try {
            var cevap = istek(surum,ham);
            surum = cevap.headers().firstValueAsLong("X-TK-Version").orElseThrow();
            sonKayit = ham;
        } catch (java.util.ConcurrentModificationException e) {
            cakisma = true;
            throw new IOException("Başka bir cihaz kayıt yaptı. Bulut yenilendikten sonra işlemi tekrarlayın.");
        }
    }

    // Uzak sürümü ancak bu sırada yerel bir kayıt yapılmadıysa ekrana uygula.
    void izle(UygulamaPenceresi ekran,UygulamaVerisi veri) {
        var saat = new Timer(3500,e -> {
            if (!ekran.isDisplayable()) { ((Timer)e.getSource()).stop(); return; }
            if (bekliyor || !ekran.isShowing()) return;
            bekliyor = true;
            tur=veri.getKargoSistemi().akis().sunum.kod();
            long once = surum;
            Thread.startVirtualThread(() -> {
                try {
                    var cevap = istek(once,null);
                    SwingUtilities.invokeLater(() -> {
                        try {
                            if (once!=surum || !ekran.isShowing()) return;
                            var s = veri.getKargoSistemi();
                            s.akis().sunum.tara(cevap.headers().firstValue("X-TK-Onay").orElse(""));
                            s.akis().paketleriAl(cevap.headers().firstValue("X-TK-Yuk").orElse(""));
                            s.akis().gps.al(s.yonetim().kayitliEkip(),cevap.headers().firstValue("X-TK-GPS").orElse(""));
                            ekran.bulutDurumu("Bulut");
                            if (cevap.statusCode()==204) {
                                s.akis().aracKonumlariniAl(cevap.headers().firstValue("X-TK-Rota").orElse(""));
                                return;
                            }
                            if (!cakisma && !Arrays.equals(sonKayit,BulutKaydi.yaz(veri))) return;
                            for (var p : ekran.getOwnedWindows()) if (p.isShowing() && p instanceof JDialog j && j.isModal()) return;
                            if (ekran.getFocusOwner() instanceof javax.swing.text.JTextComponent t && t.isEditable() && !cakisma) return;
                            var yeni = kabul(cevap);
                            yeni.getKargoSistemi().akis().devir(s.akis());
                            ekran.buluttanYenile(yeni);
                        } catch (IOException hata) { ekran.bulutDurumu("Eşitleme bekleniyor"); }
                        finally { bekliyor = false; }
                    });
                } catch (IOException hata) {
                    SwingUtilities.invokeLater(() -> {
                        bekliyor = false;
                        ekran.bulutDurumu("Buluta bağlanılamadı");
                    });
                }
            });
        });
        saat.start();
    }
}
