import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.Pattern;
import javax.swing.SwingUtilities;

final class YolServisi {
    private static final HttpClient HTTP=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private static final Pattern GEOMETRI=Pattern.compile("\"geometry\"\\s*:\\s*\"([^\"]+)\"");
    private static final Path DIZIN=Path.of(System.getProperty("java.io.tmpdir"),"tk-kargo-yollar");
    private static long sonIstek;
    private final Map<String,YolRotasi> hazir=new HashMap<>();
    private final Map<YolRotasi.Hat,Long> hata=new HashMap<>();
    private final Map<YolRotasi.Hat,YolRotasi> yuklenen=new LinkedHashMap<>();
    private final Runnable guncelle;
    private final ExecutorService calisan=Executors.newSingleThreadExecutor(Thread.ofVirtual().factory());
    private Set<YolRotasi.Hat> istenen=Set.of();
    private boolean mesgul,kapandi;

    YolServisi(Runnable guncelle){
        this.guncelle=guncelle;
        try(var kaynak=YolServisi.class.getResourceAsStream("/harita/rotalar.txt");
            var r=kaynak==null?Files.newBufferedReader(Path.of("harita/rotalar.txt")):
                new BufferedReader(new InputStreamReader(kaynak,java.nio.charset.StandardCharsets.UTF_8))){
            for(String satir;(satir=r.readLine())!=null;){
                int ayir=satir.indexOf(' ');
                if(ayir>0) hazir.put(satir.substring(0,ayir),new YolRotasi(satir.substring(ayir+1)));
            }
        }catch(IOException|IllegalArgumentException e){System.err.println("Örnek rotalar yüklenemedi. "+e.getMessage());}
    }
    YolRotasi bul(YolRotasi.Hat hat){
        var r=yuklenen.get(hat);
        if(r==null){
            r=hazir.get(hat.toString());
            if(r!=null) yuklenen.put(hat,r);
        }
        return r;
    }
    void iste(Set<YolRotasi.Hat> hatlar){
        istenen=hatlar;
        siradaki();
    }
    private void siradaki(){
        if(mesgul || kapandi) return;
        for(var hat:istenen){
            if(bul(hat)!=null || bekliyor(hat)) continue;
            mesgul=true;
            calisan.submit(()->{
                YolRotasi r=null;
                try{r=getir(hat);}
                catch(InterruptedException e){Thread.currentThread().interrupt();return;}
                catch(IOException|IllegalArgumentException e){ /* Bağlantı geri geldiğinde yeniden dene. */ }
                var sonuc=r;
                SwingUtilities.invokeLater(()->{
                    if(kapandi) return;
                    mesgul=false;
                    if(sonuc==null) hata.put(hat,System.currentTimeMillis()+60000);
                    else {
                        hata.remove(hat);
                        if(yuklenen.size()>=256) yuklenen.remove(yuklenen.keySet().iterator().next());
                        yuklenen.put(hat,sonuc);
                    }
                    guncelle.run();
                    siradaki();
                });
            });
            return;
        }
    }
    boolean bekliyor(YolRotasi.Hat h){return hata.getOrDefault(h,0L)>System.currentTimeMillis();}
    void kapat(){kapandi=true;calisan.shutdownNow();}

    static String koduBul(String json){
        var m=GEOMETRI.matcher(json);
        if(!m.find()) throw new IllegalArgumentException("Yol bulunamadı.");
        return m.group(1).replace("\\\\","\\");
    }
    private static synchronized void sinirla()throws InterruptedException{
        long bekle=1100-TimeUnit.NANOSECONDS.toMillis(System.nanoTime()-sonIstek);
        if(bekle>0) Thread.sleep(bekle);
        sonIstek=System.nanoTime();
    }
    private static YolRotasi getir(YolRotasi.Hat hat)throws InterruptedException,IOException{
        String adres=System.getProperty("tk.rota","https://router.project-osrm.org/route/v1/driving/")+hat+"?overview=full&geometries=polyline";
        Path dosya=DIZIN.resolve(UUID.nameUUIDFromBytes(adres.getBytes(java.nio.charset.StandardCharsets.UTF_8))+".txt");
        if(Files.isRegularFile(dosya)){
            try{return new YolRotasi(Files.readString(dosya));}
            catch(IllegalArgumentException|IOException e){ /* Eksik kaydı yenile. */ }
        }
        var istek=HttpRequest.newBuilder(URI.create(adres)).timeout(Duration.ofSeconds(12))
            .header("User-Agent","TKKargoOdev/1.0 (Malatya student project)").GET().build();
        sinirla();
        var yanit=HTTP.send(istek,HttpResponse.BodyHandlers.ofString());
        if(yanit.statusCode()!=200) throw new IOException("Yol hizmeti kullanılamıyor.");
        String kod=koduBul(yanit.body());
        var rota=new YolRotasi(kod);
        try{
            Files.createDirectories(DIZIN);
            Files.writeString(dosya,kod);
        }catch(IOException e){System.err.println("Yol önbelleği yazılamadı. "+e.getMessage());}
        return rota;
    }
}
