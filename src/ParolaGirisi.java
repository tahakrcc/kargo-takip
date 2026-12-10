import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class ParolaGirisi {
    public static String oku(String istem, Scanner giris) {
        if (System.console() == null) {
            System.out.print(istem);
            return giris.hasNextLine() ? giris.nextLine().trim() : "";
        }

        File terminal = new File("/dev/tty");
        String ayar = ayarGetir(terminal);
        if (ayar == null || !ayarDegistir(terminal, "-echo", "-icanon", "min", "1", "time", "0")) {
            System.out.print(istem);
            char[] parola = System.console().readPassword();
            return parola == null ? "" : new String(parola);
        }

        StringBuilder parola = new StringBuilder();
        System.out.print(istem);
        System.out.flush();
        try (InputStreamReader okuyucu = new InputStreamReader(
                new FileInputStream(terminal), StandardCharsets.UTF_8)) {
            while (true) {
                int karakter = okuyucu.read();
                if (karakter == -1 || karakter == 3 || karakter == 4 || karakter == '\n' || karakter == '\r') break;
                if (karakter == 8 || karakter == 127) {
                    if (!parola.isEmpty()) {
                        parola.deleteCharAt(parola.length() - 1);
                        System.out.print("\b \b");
                        System.out.flush();
                    }
                } else if (!Character.isISOControl(karakter)) {
                    parola.append((char) karakter);
                    System.out.print('*');
                    System.out.flush();
                }
            }
        } catch (IOException hata) {
            parola.setLength(0);
        } finally {
            ayarDegistir(terminal, ayar);
            System.out.println();
        }
        return parola.toString();
    }

    private static String ayarGetir(File terminal) {
        try {
            Process islem = new ProcessBuilder("stty", "-g").redirectInput(terminal).start();
            String ayar = new String(islem.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            return islem.waitFor() == 0 ? ayar : null;
        } catch (IOException | InterruptedException hata) {
            return null;
        }
    }

    private static boolean ayarDegistir(File terminal, String... secenekler) {
        try {
            String[] komut = new String[secenekler.length + 1];
            komut[0] = "stty";
            System.arraycopy(secenekler, 0, komut, 1, secenekler.length);
            return new ProcessBuilder(komut).redirectInput(terminal).start().waitFor() == 0;
        } catch (IOException | InterruptedException hata) {
            return false;
        }
    }
}
