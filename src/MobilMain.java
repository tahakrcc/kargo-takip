import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;

// Masaüstü kapalıyken aynı mobil servisi kendi sunucunuzda çalıştırır.
public class MobilMain {
    public static void main(String[] args) throws Exception {
        String ip = args.length == 0 ? "127.0.0.1" : args[0];
        InetAddress adres = InetAddress.getByName(ip);
        if (!adres.isLoopbackAddress() && !TelefonBaglantisi.ozelAg(adres))
            throw new IllegalArgumentException("Yerel veya özel ağ adresi seçin.");

        var depo = VeriDeposu.ortak();
        var veri = depo.yukle();
        depo.kaydet(veri);
        Path kod = Files.createTempFile(Path.of("veri"), "eslesme-", ".txt");
        kod.toFile().deleteOnExit();
        var sunucu = new MobilSunucu(veri, depo, new InetSocketAddress(adres, 8787));
        Runtime.getRuntime().addShutdownHook(new Thread(sunucu::close));
        Files.writeString(kod, sunucu.kod());
        System.out.println("Mobil servis " + adres.getHostAddress() + " port 8787");
        System.out.println("Elle eşleştirme kodu " + kod.toAbsolutePath());
    }
}
