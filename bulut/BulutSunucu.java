import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import javax.swing.SwingUtilities;
import static java.nio.charset.StandardCharsets.UTF_8;

// İki port da sadece bu bilgisayarda dinler. Telefon HTTPS üzerinden bağlanır.
public final class BulutSunucu {
    private final AtlasDeposu depo;
    private final String yonetim, eslesme;
    private final ScheduledExecutorService posta = Executors.newSingleThreadScheduledExecutor();
    private final TelefonBildirimi.Ntfy ntfy = new TelefonBildirimi.Ntfy();
    private final Semaphore kapasite = new Semaphore(16);
    private UygulamaVerisi veri;
    private MobilIslemler mobil;
    private long surum;
    private byte[] kayit;
    private volatile List<TelefonBildirimi> kuyruk = List.of();
    private long sonMobil;

    public static void main(String[] args) throws Exception {
        String uri = System.getenv("MONGODB_URI");
        if (uri == null) uri = java.nio.file.Files.readString(
            java.nio.file.Path.of(System.getProperty("user.home"),".config/tk-kargo/atlas.uri")).strip();
        boolean yerel = uri.startsWith("mongodb://127.0.0.1:");
        if (!yerel && !uri.startsWith("mongodb+srv://")) throw new IllegalArgumentException("Atlas adresi gerekli.");
        var api = new BulutSunucu(new AtlasDeposu(uri));
        api.dinle(Integer.parseInt(ayar("PORT")),false);
        api.dinle(Integer.parseInt(ayar("TK_DESKTOP_PORT")),true);
        System.out.println("TK Kargo hazır.");
    }

    // İnternet tüneli yalnızca mobil porta bağlanır. Tam kayıt Mac dışına sunulmaz.
    private void dinle(int port, boolean masaustu) throws IOException {
        var http = HttpServer.create(new InetSocketAddress("127.0.0.1",port),32);
        http.createContext("/",h -> istek(h,masaustu));
        http.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        http.start();
    }

    private static String ayar(String ad) {
        String deger = System.getenv(ad);
        if (deger == null || deger.isBlank()) throw new IllegalStateException(ad+" eksik.");
        return deger;
    }

    private BulutSunucu(AtlasDeposu depo) throws IOException {
        this.depo = depo;
        yonetim = ayar("TK_OWNER_HASH");
        eslesme = ayar("TK_MOBILE_HASH");
        if (!yonetim.matches("[a-f0-9]{64}") || !eslesme.matches("[a-f0-9]{64}") || yonetim.equals(eslesme))
            throw new IllegalStateException("Anahtar ayarları geçersiz.");
        yukle();
        posta.scheduleWithFixedDelay(this::bildir,1,15,TimeUnit.SECONDS);
        new javax.swing.Timer(15000,e -> {
            if (veri != null && System.currentTimeMillis()-sonMobil > 15000)
                veri.getKargoSistemi().akis().mobilBaglanti(false);
        }).start();
    }

    private void yukle() throws IOException {
        var kaydedilen = depo.oku();
        surum = kaydedilen.surum();
        kayit = kaydedilen.icerik();
        if (kayit != null) yenile(VeriDeposu.oku(new ByteArrayInputStream(kayit)));
    }

    private void yenile(UygulamaVerisi yeni) {
        veri = yeni;
        if (mobil == null) mobil = new MobilIslemler(yeni,null);
        else mobil.yenile(yeni);
        kuyruk = veri.telefonKuyrugu();
    }

    private void bildir() {
        for (var b : kuyruk) {
            String id = b.kimlik().toString();
            try {
                if (Instant.now().isBefore(b.son()) && !depo.gonderildi(id) && kuyruk.contains(b)
                        && ntfy.gonder(b.konu(),b.mesaj(),b.onceki()==0)==200) depo.isaretle(id);
            } catch (Exception e) { System.err.println("Bildirim tekrar denenecek."); }
        }
    }

    private void kaydet(UygulamaVerisi yeni) throws IOException {
        byte[] ham = BulutKaydi.yaz(yeni);
        surum = depo.kaydet(surum,ham,yeni);
        kayit = ham;
        if (veri != yeni) yenile(yeni);
        kuyruk = yeni.telefonKuyrugu();
        if (!kuyruk.isEmpty()) posta.execute(this::bildir);
    }

    private static boolean dogru(String giris, String ozet) {
        return giris != null && MessageDigest.isEqual(BulutKaydi.ozet(giris).getBytes(UTF_8),ozet.getBytes(UTF_8));
    }

    private record Yanit(int kod, byte[] veri) {
        Yanit(int kod) { this(kod,new byte[0]); }
        Yanit(Map<String,?> json) { this(200,MobilJson.yaz(json).getBytes(UTF_8)); }
    }

    private Yanit telefon(byte[] ham) throws IOException {
        if (mobil == null) return new Yanit(Map.of("hata","İlk aktarım henüz tamamlanmadı."));
        var form = new HashMap<String,String>();
        for (String parca : new String(ham,UTF_8).split("&")) {
            int i = parca.indexOf('=');
            if (i>0) form.put(parca.substring(0,i),URLDecoder.decode(parca.substring(i+1),UTF_8));
        }
        if ("giris".equals(form.get("islem"))) {
            if (!dogru(form.get("eslesme"),eslesme)) return new Yanit(Map.of("hata","Eşleştirme kodu geçersiz."));
            form.put("eslesme",mobil.eslesme);
        }
        try {
            var cevap = mobil.yanit(form,"bulut");
            sonMobil = System.currentTimeMillis();
            if (mobil.degisti) kaydet(veri);
            return new Yanit(cevap);
        } catch (IllegalArgumentException | IllegalStateException hata) {
            if (mobil.degisti) throw hata;
            return new Yanit(Map.of("hata",Objects.toString(hata.getMessage(),"Geçersiz istek.")));
        }
    }

    // Ekrandaki simülasyonla aynı olay sırası. Ağdan gelen iki işlem üst üste binemez.
    private Yanit islem(HttpExchange h, boolean sahip, byte[] ham) throws IOException {
        try {
            if (!sahip) return telefon(ham);
            if ("PUT".equals(h.getRequestMethod())) {
                if (!Long.toString(surum).equals(h.getRequestHeaders().getFirst("If-Match"))) return new Yanit(409);
                var yeni = VeriDeposu.oku(new ByteArrayInputStream(ham));
                kaydet(yeni);
            }
            h.getResponseHeaders().set("X-TK-Version",Long.toString(surum));
            if (veri == null) return new Yanit(404);
            var sunum=veri.getKargoSistemi().akis().sunum;
            String kod=h.getRequestHeaders().getFirst("X-TK-Tur");
            if(kod!=null) sunum.yayinla(kod);
            if(!sunum.onay().isEmpty()) h.getResponseHeaders().set("X-TK-Onay",sunum.onay());
            var gps = veri.getKargoSistemi().akis().gps;
            h.getResponseHeaders().set("X-TK-GPS",gps.aktar());
            h.getResponseHeaders().set("X-TK-Yuk",String.join(",",veri.getKargoSistemi().akis().secilenPaket.values()));
            if (System.currentTimeMillis()-sonMobil < 15000)
                h.getResponseHeaders().set("X-TK-Rota",veri.getKargoSistemi().akis().aracKonumlari());
            if ("PUT".equals(h.getRequestMethod()) || Long.toString(surum).equals(h.getRequestHeaders().getFirst("If-None-Match")))
                return new Yanit(204);
            return new Yanit(200,kayit);
        } catch (Exception e) {
            System.err.println("Kayıt işlemi başarısız: "+e.getClass().getSimpleName());
            if (kayit != null) yenile(VeriDeposu.oku(new ByteArrayInputStream(kayit)));
            try { yukle(); } catch (Exception gecici) { System.err.println("Atlas bağlantısı bekleniyor."); }
            return new Yanit(503);
        }
    }

    private void istek(HttpExchange h, boolean masaustu) throws IOException {
        try (h) {
            var baslik = h.getResponseHeaders();
            baslik.set("Cache-Control","no-store");
            baslik.set("X-Content-Type-Options","nosniff");
            baslik.set("Referrer-Policy","no-referrer");
            baslik.set("X-Frame-Options","DENY");
            String yol = h.getRequestURI().getPath(), tur = h.getRequestMethod();
            if ((tur.equals("GET") || tur.equals("HEAD")) && yol.equals("/saglik")) {
                gonder(h,new Yanit(Map.of("durum","hazır")),"application/json");
                return;
            }
            if (tur.equals("GET") && Set.of("/","/app.js","/harita.js","/stil.css","/jsQR.js","/jsQR-LICENSE.txt").contains(yol)) {
                String ad = yol.equals("/") ? "/index.html" : yol;
                try (var dosya = getClass().getResourceAsStream("/web"+ad)) {
                    gonder(h,new Yanit(200,dosya.readAllBytes()),ad.endsWith("js") ? "text/javascript" :
                        ad.endsWith("css") ? "text/css" : ad.endsWith("txt") ? "text/plain" : "text/html; charset=utf-8");
                }
                return;
            }
            boolean sahip = yol.equals("/kayit") && (tur.equals("PUT") || tur.equals("GET"));
            if (sahip != masaustu) { h.sendResponseHeaders(404,-1); return; }
            if (sahip) {
                String kimlik = h.getRequestHeaders().getFirst("Authorization");
                if (kimlik==null || !kimlik.startsWith("Bearer ") || !dogru(kimlik.substring(7),yonetim)) {
                    h.sendResponseHeaders(403,-1);
                    return;
                }
            } else if (!yol.equals("/mobil") || !tur.equals("POST")) {
                h.sendResponseHeaders(404,-1);
                return;
            }
            if (!kapasite.tryAcquire()) { h.sendResponseHeaders(429,-1); return; }
            try {
                int limit = sahip && tur.equals("PUT") ? BulutKaydi.SINIR : 8192;
                byte[] ham = h.getRequestBody().readNBytes(limit+1);
                if (ham.length>limit) { h.sendResponseHeaders(413,-1); return; }
                var is = new FutureTask<>(() -> islem(h,sahip,ham));
                SwingUtilities.invokeLater(is);
                try { gonder(h,is.get(),sahip ? "application/octet-stream" : "application/json"); }
                catch (InterruptedException | ExecutionException e) { h.sendResponseHeaders(503,-1); }
            } finally { kapasite.release(); }
        }
    }

    private static void gonder(HttpExchange h, Yanit y, String tur) throws IOException {
        h.getResponseHeaders().set("Content-Type",tur);
        if ("HEAD".equals(h.getRequestMethod())) { h.sendResponseHeaders(y.kod(),-1); return; }
        h.sendResponseHeaders(y.kod(),y.veri().length==0 ? -1 : y.veri().length);
        if (y.veri().length>0) h.getResponseBody().write(y.veri());
    }
}
