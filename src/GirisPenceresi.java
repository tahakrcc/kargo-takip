import javax.swing.*;
import java.awt.*;

public class GirisPenceresi extends JFrame {
    private UygulamaVerisi veri;
    private final VeriDeposu depo;
    private KargoSistemi sistem;
    private HesapServisi hesapServisi;
    private final JTextField kullaniciAdi = new JTextField();
    private final JPasswordField parola = new JPasswordField();
    private final ModernDugme giris = new ModernDugme("Giriş yap", ArayuzStili.ANA, Color.WHITE);
    private final JLabel durum = etiket(" ", 13, Font.BOLD, ArayuzStili.YESIL);
    private final JPanel sag = new JPanel(new GridBagLayout());
    private boolean yonlendiriliyor;

    public GirisPenceresi(UygulamaVerisi veri, VeriDeposu depo) {
        super(SunumSaati.aktif() ? "TK Kargo  ·  Sunum  ·  " + SunumSaati.tarih() : "TK Kargo");
        MobilSunucu.veriKontrol(veri);
        this.veri = veri;
        this.depo = depo;
        this.sistem = veri.getKargoSistemi();
        this.hesapServisi = veri.getHesapServisi();
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 620));
        setSize(1120, 730);
        setLocationRelativeTo(null);
        setLayout(new GridLayout(1,2));
        Manzara sol = new Manzara(true,sistem.sim());
        JPanel tanitim = sutun();
        tanitim.setBorder(BorderFactory.createEmptyBorder(40,44,0,0));
        JLabel logo = etiket("TK Kargo", 23, Font.BOLD, Color.WHITE);
        logo.setIcon(new Simge("logo",36));
        logo.setIconTextGap(11);
        tanitim.add(Tema.marka(logo));
        tanitim.add(Box.createVerticalStrut(53));
        tanitim.add(etiket("Gönderileriniz", 39, Font.BOLD, Color.WHITE));
        tanitim.add(etiket("tek ekranda.", 39, Font.BOLD, new Color(0x80e1cb)));
        tanitim.add(Box.createVerticalStrut(15));
        tanitim.add(etiket("Siparişten teslimata her adımı takip edin.", 16, Font.PLAIN, Color.WHITE));
        sol.add(tanitim,BorderLayout.NORTH);
        add(sol);
        sag.setBackground(Color.WHITE);
        add(sag);
        parola.setEchoChar('●');
        giris.setIcon(new Simge("ok",18));
        giris.setHorizontalTextPosition(SwingConstants.LEFT);
        giris.addActionListener(e -> girisYap());
        kullaniciAdi.addActionListener(e -> parola.requestFocusInWindow());
        parola.addActionListener(e -> girisYap());
        formAc(false);
    }

    void yoneticiGirisi() {
        kullaniciAdi.setText("admin");
        parola.requestFocusInWindow();
    }

    private JPanel sutun() {
        JPanel alan = new JPanel();
        alan.setOpaque(false);
        alan.setLayout(new BoxLayout(alan, BoxLayout.Y_AXIS));
        return alan;
    }

    private void formAc(boolean takip) {
        if (yonlendiriliyor) return;
        sag.removeAll();
        JPanel form = sutun();
        form.setPreferredSize(new Dimension(362, 482));
        form.add(etiket(takip ? "Kargo takibi" : "Hoş geldiniz",32,Font.BOLD,ArayuzStili.KOYU));
        form.add(Box.createVerticalStrut(9));
        form.add(etiket(takip ? "Giriş yapmadan gönderinizin durumunu öğrenin." : "Hesabınıza girin veya kargonuzu takip edin.",
            15,Font.PLAIN,ArayuzStili.SOLUK));
        form.add(Box.createVerticalStrut(25));
        var sekmeler = new JPanel(new GridLayout(1,2,6,0));
        sekmeler.setOpaque(false);
        sekmeler.setAlignmentX(LEFT_ALIGNMENT);
        sekmeler.setMaximumSize(new Dimension(362,46));
        sekmeler.setPreferredSize(new Dimension(362,46));
        sekmeler.add(sekme("Hesaba giriş","kullanici",false,!takip));
        sekmeler.add(sekme("Kargo takibi","takip",true,takip));
        form.add(sekmeler);
        form.add(Box.createVerticalStrut(26));
        JTextField ad = takip ? new JTextField() : kullaniciAdi;
        JTextField kod = takip ? new JTextField() : parola;
        parola.setText("");
        alanEkle(form, takip ? "Takip numarası veya bağlantı" : "Kullanıcı adı", ad, takip ? "envanter" : "kullanici");
        form.add(Box.createVerticalStrut(18));
        alanEkle(form, takip ? "6 haneli doğrulama kodu" : "Parola", kod, "parola");
        form.add(Box.createVerticalStrut(25));
        ModernDugme islem = giris;
        if (takip) {
            islem = new ModernDugme("Kargoyu göster",ArayuzStili.ANA,Color.WHITE);
            int[] hataSayisi = {0};
            islem.addActionListener(e -> {
                try {
                    Kargo kargo = sistem.girissizTakip(ad.getText(), kod.getText());
                    kod.setText("");
                    durum.setText(" ");
                    hataSayisi[0] = 0;
                    TakipOzeti.misafir(this, sistem, kargo);
                } catch (IllegalArgumentException hata) {
                    kod.setText("");
                    if (++hataSayisi[0] >= 3) formAc(false);
                    else kod.requestFocusInWindow();
                    hataYaz(hataSayisi[0] >= 3 ? "Üç hatalı deneme. Takibi yeniden açın." : hata.getMessage());
                }
            });
            ad.addActionListener(e -> kod.requestFocusInWindow());
            JButton sorgula = islem;
            kod.addActionListener(e -> sorgula.doClick());
        }
        islem.setMaximumSize(new Dimension(362,48));
        islem.setPreferredSize(new Dimension(362,48));
        form.add(islem);
        form.add(Box.createVerticalStrut(10));
        durum.setText(" ");
        form.add(durum);
        JButton mobil = new ModernDugme("Telefon bağla", Color.WHITE, ArayuzStili.KOYU);
        mobil.setMaximumSize(new Dimension(362, 38));
        mobil.setPreferredSize(new Dimension(362, 38));
        mobil.setAlignmentX(LEFT_ALIGNMENT);
        mobil.addActionListener(e -> MobilSunucu.goster(this, veri, depo));
        form.add(mobil);
        sag.add(form);
        Tema.uygula(sag);
        sag.revalidate();
        sag.repaint();
        SwingUtilities.invokeLater(ad::requestFocusInWindow);
    }

    private JButton sekme(String metin, String simge, boolean takip, boolean secili) {
        var tus = new ModernDugme(metin,secili ? ArayuzStili.KOYU : Color.WHITE,
            secili ? Color.WHITE : ArayuzStili.SOLUK);
        tus.setIcon(new Simge(simge,18));
        tus.setSelected(secili);
        tus.setToolTipText(takip ? "Giriş yapmadan kargo takibi" : "Hesaba giriş yap");
        tus.addActionListener(e -> { if (!secili) formAc(takip); });
        return tus;
    }

    private void alanEkle(JPanel kart, String baslik, JTextField alan, String simge) {
        kart.add(etiket(baslik,14,Font.BOLD,ArayuzStili.METIN));
        kart.add(Box.createVerticalStrut(8));
        ArayuzStili.alan(alan);
        alan.setBorder(new AlanKenari(simge));
        alan.getAccessibleContext().setAccessibleName(baslik);
        alan.setMaximumSize(new Dimension(362,48));
        alan.setPreferredSize(new Dimension(362,48));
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

    private void hataYaz(String hata) {
        durum.setForeground(Tema.koyu ? new Color(0xffabb0) : ArayuzStili.UYARI);
        durum.setText(hata);
    }

    private void girisYap() {
        if (yonlendiriliyor) return;
        try {
            if (depo!=null && depo.bulut!=null) {
                veri = depo.yukle();
                hesapServisi = veri.getHesapServisi();
                sistem = veri.getKargoSistemi();
            }
            Hesap hesap = hesapServisi.girisYap(kullaniciAdi.getText(), new String(parola.getPassword()));
            yonlendiriliyor = true;
            giris.setEnabled(false);
            kullaniciAdi.setEnabled(false);
            parola.setEnabled(false);
            durum.setForeground(ArayuzStili.YESIL);
            durum.setText("Şifre doğru. Sisteme yönlendiriliyorsunuz…");
            Timer zamanlayici = new Timer(2000, olay -> {
                new UygulamaPenceresi(veri, depo, hesap).setVisible(true);
                dispose();
            });
            zamanlayici.setRepeats(false);
            zamanlayici.start();
        } catch (java.io.IOException hata) {
            hataYaz("Bulut bağlantısını kontrol edin.");
        } catch (IllegalArgumentException hata) {
            hataYaz("Kullanıcı adı veya parola hatalı. Tekrar deneyin.");
            parola.setText("");
            parola.requestFocusInWindow();
        }
    }
}
