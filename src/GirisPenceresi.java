import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;

public class GirisPenceresi extends JFrame {
    private final KargoSistemi sistem;
    private final HesapServisi hesapServisi;
    private final JTextField kullaniciAdi = new JTextField();
    private final JPasswordField parola = new JPasswordField();
    private final JButton giris = new ModernDugme("Giriş yap  →", ArayuzStili.MAVI, Color.WHITE);
    private final JLabel durum = new JLabel(" ");
    private boolean yonlendiriliyor;

    public GirisPenceresi(KargoSistemi sistem, HesapServisi hesapServisi) {
        super("TK Kargo | Giriş");
        this.sistem = sistem;
        this.hesapServisi = hesapServisi;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 620));
        setSize(1100, 700);
        setLocationRelativeTo(null);
        getContentPane().setLayout(new BorderLayout());
        getContentPane().setBackground(ArayuzStili.ZEMIN);

        GirisTanitimPaneli tanitim = new GirisTanitimPaneli();
        tanitim.setPreferredSize(new Dimension(455, 0));
        getContentPane().add(tanitim, BorderLayout.WEST);

        JPanel sag = new JPanel(new GridBagLayout());
        sag.setBackground(ArayuzStili.ZEMIN);
        sag.setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));
        YuvarlakKart kart = new YuvarlakKart();
        kart.setPreferredSize(new Dimension(430, 490));
        kart.setBorder(BorderFactory.createEmptyBorder(40, 39, 42, 39));
        kart.setLayout(new BoxLayout(kart, BoxLayout.Y_AXIS));

        kart.add(etiket("HESAP GİRİŞİ", 11, Font.BOLD, ArayuzStili.MAVI));
        kart.add(Box.createVerticalStrut(15));
        kart.add(etiket("Tekrar hoş geldiniz", 27, Font.BOLD, ArayuzStili.KOYU));
        kart.add(Box.createVerticalStrut(9));
        kart.add(etiket("Devam etmek için hesap bilgilerinizi girin.", 13, Font.PLAIN, ArayuzStili.SOLUK));
        kart.add(Box.createVerticalStrut(34));
        kart.add(etiket("Kullanıcı adı", 13, Font.BOLD, ArayuzStili.METIN));
        kart.add(Box.createVerticalStrut(9));
        alanEkle(kart, kullaniciAdi);
        kart.add(Box.createVerticalStrut(21));
        kart.add(etiket("Parola", 13, Font.BOLD, ArayuzStili.METIN));
        kart.add(Box.createVerticalStrut(9));
        parola.setEchoChar('*');
        alanEkle(kart, parola);
        kart.add(Box.createVerticalStrut(28));

        giris.setMaximumSize(new Dimension(400, 49));
        giris.setAlignmentX(LEFT_ALIGNMENT);
        giris.addActionListener(olay -> girisYap());
        parola.addActionListener(olay -> girisYap());
        kart.add(giris);
        kart.add(Box.createVerticalStrut(18));
        durum.setFont(ArayuzStili.yazi(12, Font.BOLD));
        durum.setForeground(ArayuzStili.YESIL);
        durum.setAlignmentX(LEFT_ALIGNMENT);
        kart.add(durum);
        sag.add(kart);
        getContentPane().add(sag, BorderLayout.CENTER);
        SwingUtilities.invokeLater(kullaniciAdi::requestFocusInWindow);
    }

    private void alanEkle(JPanel kart, JTextField alan) {
        ArayuzStili.alan(alan);
        alan.setMaximumSize(new Dimension(400, 48));
        alan.setPreferredSize(new Dimension(340, 48));
        alan.setAlignmentX(LEFT_ALIGNMENT);
        kart.add(alan);
    }

    private JLabel etiket(String metin, int boyut, int stil, Color renk) {
        JLabel yazi = new JLabel(metin);
        yazi.setForeground(renk);
        yazi.setFont(ArayuzStili.yazi(boyut, stil));
        yazi.setAlignmentX(LEFT_ALIGNMENT);
        return yazi;
    }

    private void girisYap() {
        if (yonlendiriliyor) return;
        try {
            Hesap hesap = hesapServisi.girisYap(kullaniciAdi.getText(), new String(parola.getPassword()));
            yonlendiriliyor = true;
            giris.setEnabled(false);
            kullaniciAdi.setEnabled(false);
            parola.setEnabled(false);
            durum.setForeground(ArayuzStili.YESIL);
            durum.setText("✓ Şifre doğru. Sisteme yönlendiriliyorsunuz...");
            Timer zamanlayici = new Timer(2000, olay -> {
                new UygulamaPenceresi(sistem, hesapServisi, hesap).setVisible(true);
                dispose();
            });
            zamanlayici.setRepeats(false);
            zamanlayici.start();
        } catch (IllegalArgumentException hata) {
            durum.setForeground(new Color(181, 63, 72));
            durum.setText("Kullanıcı adı veya parola hatalı. Tekrar deneyin.");
            parola.setText("");
            parola.requestFocusInWindow();
        }
    }
}
