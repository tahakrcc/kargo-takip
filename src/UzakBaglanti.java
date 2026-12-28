import java.io.IOException;
import java.util.List;

// Kullanıcının yapılandırdığı SSH sunucusu HTTPS trafiğini değiştirmeden taşır.
final class UzakBaglanti implements AutoCloseable {
    private final Process tunel;
    final String adres;

    UzakBaglanti(String adres, String sshHedefi) throws IOException {
        this.adres = adres;
        tunel = new ProcessBuilder(komut(adres, sshHedefi)).redirectError(ProcessBuilder.Redirect.INHERIT).start();
        Thread kapat = new Thread(this::close);
        Runtime.getRuntime().addShutdownHook(kapat);
        tunel.onExit().thenRun(() -> Runtime.getRuntime().removeShutdownHook(kapat));
    }

    static List<String> komut(String adres, String hedef) {
        if (adres == null || !adres.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}"))
            throw new IllegalArgumentException("Uzak sunucunun IPv4 adresini girin.");
        for (String parca : adres.split("\\.")) {
            if (Integer.parseInt(parca) > 255 || (parca.length() > 1 && parca.startsWith("0")))
                throw new IllegalArgumentException("IPv4 adresi geçersiz.");
        }
        if (adres.startsWith("0.") || adres.startsWith("127.") || Integer.parseInt(adres.split("\\.")[0]) >= 224)
            throw new IllegalArgumentException("Uzak sunucunun ağ adresini girin.");
        if (hedef == null || !hedef.matches("[a-zA-Z0-9_][a-zA-Z0-9_.@-]{0,180}"))
            throw new IllegalArgumentException("Kayıtlı SSH hedefi gerekli.");
        return List.of("ssh", "-N", "-T", "-o", "BatchMode=yes", "-o", "StrictHostKeyChecking=yes",
            "-o", "ExitOnForwardFailure=yes", "-o", "ConnectTimeout=8",
            "-o", "ServerAliveInterval=15", "-o", "ServerAliveCountMax=3",
            "-R", adres + ":8787:127.0.0.1:8787", hedef);
    }

    void kapaninca(Runnable bilgi) {
        tunel.onExit().thenRun(bilgi);
    }

    @Override public void close() {
        if (tunel.isAlive()) tunel.destroy();
    }
}
