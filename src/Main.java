import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.io.IOException;
public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            ArayuzStili.varsayilanlar();
            try {
                boolean sunum = java.util.Arrays.asList(args).contains("--sunum");
                VeriDeposu depo = sunum ? null : VeriDeposu.ortak();
                UygulamaVerisi veri = sunum ? SunumSaati.ornekler() : depo.yukle();
                if (!sunum) depo.kaydet(veri);
                new GirisPenceresi(veri, depo).setVisible(true);
            } catch (IOException hata) {
                JOptionPane.showMessageDialog(null, hata.getMessage(), "Kayıt dosyası açılamadı", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
