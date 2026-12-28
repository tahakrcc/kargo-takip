import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

// Ortak kaydı yalnızca okur. Ağ isteği sürerken masaüstü ve konsol kapanabilir.
final class TelefonServisi {
    private Set<UUID> onceki = Set.of();

    void uyandir(Path kayit, List<TelefonBildirimi> kuyruk) throws IOException {
        var simdi = new HashSet<UUID>();
        for (var b : kuyruk) simdi.add(b.kimlik());
        if (!onceki.containsAll(simdi)) {
            String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
            new ProcessBuilder(java, "-Djava.awt.headless=true", "-cp", System.getProperty("java.class.path"),
                TelefonServisi.class.getName(), kayit.toAbsolutePath().toString())
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.DISCARD).start();
        }
        onceki = simdi;
    }

    private static List<TelefonBildirimi> oku(Path kayit) throws IOException {
        if (Veritabani.etkin() && kayit.getFileName().toString().equals("postgres.dat"))
            return Veritabani.bildirimler();
        return new VeriDeposu(kayit).yukle().telefonKuyrugu();
    }

    static boolean gonder(Path kayit, TelefonBildirimi.Ntfy servis) throws IOException, InterruptedException {
        var dizin = Files.createDirectories(kayit.resolveSibling("telefon"));
        boolean tekrar = false;
        try (var kanal = FileChannel.open(dizin.resolve("gonder.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
             var kilit = kanal.lock()) {
            Instant simdi = Instant.now();
            try (var dosyalar = Files.newDirectoryStream(dizin, "*.ok")) {
                for (var dosya : dosyalar)
                    if (Files.getLastModifiedTime(dosya).toInstant().plusSeconds(600).isBefore(simdi))
                        Files.deleteIfExists(dosya);
            }
            for (var b : oku(kayit)) {
                var isaret = dizin.resolve(b.kimlik() + ".ok");
                if (Files.exists(isaret) || !Instant.now().isBefore(b.son())) continue;
                // Daha önceki istek sürerken müşteri bağlantıyı kesmiş veya sıra değişmiş olabilir.
                if (!oku(kayit).contains(b)) continue;
                try {
                    int durum = servis.gonder(b.konu(), b.mesaj(), b.onceki() == 0);
                    if (durum == 200) Files.createFile(isaret);
                    else if (durum == 408 || durum == 429 || durum >= 500) tekrar = true;
                } catch (IOException hata) {
                    tekrar = true;
                }
            }
        }
        return tekrar;
    }

    public static void main(String[] args) throws InterruptedException {
        var servis = new TelefonBildirimi.Ntfy();
        for (int bekle : new int[]{0, 5, 15, 45, 90, 120}) {
            Thread.sleep(bekle * 1000L);
            try {
                if (!gonder(Path.of(args[0]), servis)) return;
            } catch (IOException hata) {
                // Geçici dosya erişim hatasında bir sonraki denemede güncel kaydı oku.
            }
        }
    }
}
