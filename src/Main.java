import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;

public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            ArayuzStili.varsayilanlar();
            try {
                var secenekler = Arrays.asList(args);
                if (secenekler.contains("--telefon")) {
                    new BulutBaglantisi(Path.of("veri","bulut")).telefon(null);
                    return;
                }
                boolean sunum = secenekler.contains("--sunum");
                VeriDeposu depo = sunum ? null : VeriDeposu.sec(args);
                UygulamaVerisi veri = sunum ? SunumSaati.ornekler() : depo.yukle();
                if (!sunum) depo.kaydet(veri);
                var giris = new GirisPenceresi(veri, depo);
                giris.setVisible(true);
                if (secenekler.contains("--yonetici")) giris.yoneticiGirisi();
            } catch (IOException hata) {
                Pencere.bilgi(null,hata.getMessage(),"Kayıt dosyası açılamadı",JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
