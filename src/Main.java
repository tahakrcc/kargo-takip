import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            ArayuzStili.varsayilanlar();
            new GirisPenceresi(new KargoSistemi(), new HesapServisi()).setVisible(true);
        });
    }
}
