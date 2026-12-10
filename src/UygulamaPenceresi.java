import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.io.IOException;

public class UygulamaPenceresi extends JFrame {
    private static final Color ZEMIN = ArayuzStili.ZEMIN;
    private static final Color LACIVERT = ArayuzStili.KOYU;
    private static final Color MAVI = ArayuzStili.MAVI;
    private static final Color SOLUK = ArayuzStili.SOLUK;
    private final KargoSistemi sistem;
    private final HesapServisi hesapServisi;
    private final Hesap aktifHesap;
    private final Gorevli gorevli;
    private final JPanel icerik = new JPanel(new BorderLayout());
    private String seciliTakip = "";
    private String seciliTakipKodu = "";
    private String magazaAramasi = "";
    private JButton bildirimButonu;
    private final Map<String, ModernDugme> menuDugmeleri = new LinkedHashMap<>();

    public UygulamaPenceresi(KargoSistemi sistem, HesapServisi hesapServisi, Hesap aktifHesap) {
        super("TK Mağaza | Kargo Takip");
        this.sistem = sistem;
        this.hesapServisi = hesapServisi;
        this.aktifHesap = aktifHesap;
        this.gorevli = new Gorevli(aktifHesap.getAd(), aktifHesap.getTelefon());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 700));
        setSize(1380, 860);
        setLocationRelativeTo(null);
        getContentPane().setBackground(ZEMIN);
        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(yanMenu(), BorderLayout.WEST);
        icerik.setBackground(ZEMIN);
        getContentPane().add(icerik, BorderLayout.CENTER);
        sayfaAc(aktifHesap.getRol() == HesapRolu.MUSTERI ? "magaza" : "gorevli");
    }

    private JPanel yanMenu() {
        JPanel menu = new JPanel();
        menu.setPreferredSize(new Dimension(248, 0));
        menu.setBackground(new Color(18, 38, 60));
        menu.setBorder(BorderFactory.createEmptyBorder(32, 20, 22, 20));
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        JLabel marka = new JLabel("TK  /  KARGO");
        marka.setForeground(Color.WHITE);
        marka.setFont(ArayuzStili.yazi(22, Font.BOLD));
        marka.setAlignmentX(Component.LEFT_ALIGNMENT);
        menu.add(marka);
        menu.add(Box.createVerticalStrut(7));
        JLabel alt = new JLabel("MAĞAZA  ·  GÖNDERİ  ·  TAKİP");
        alt.setForeground(new Color(158, 183, 207));
        alt.setFont(ArayuzStili.yazi(10, Font.BOLD));
        alt.setAlignmentX(Component.LEFT_ALIGNMENT);
        menu.add(alt);
        menu.add(Box.createVerticalStrut(46));
        if (aktifHesap.getRol() == HesapRolu.MUSTERI) {
            menu.add(menuBolumu("ALIŞVERİŞ"));
            menu.add(Box.createVerticalStrut(10));
            menu.add(menuButonu("Mağaza", "magaza"));
            menu.add(Box.createVerticalStrut(6));
            menu.add(menuButonu("Sepetim", "sepet"));
            menu.add(Box.createVerticalStrut(6));
            menu.add(menuButonu("Siparişlerim", "siparisler"));
            menu.add(Box.createVerticalStrut(6));
            bildirimButonu = menuButonu("Bildirimler (" + sistem.okunmamisBildirimSayisi(aktifHesap) + ")", "bildirimler");
            menu.add(bildirimButonu);
            menu.add(Box.createVerticalStrut(22));
            menu.add(menuBolumu("HESABIM"));
            menu.add(Box.createVerticalStrut(10));
            menu.add(menuButonu("İadelerim", "iadeler"));
            menu.add(Box.createVerticalStrut(6));
            menu.add(menuButonu("Envanterim", "envanter"));
            menu.add(Box.createVerticalStrut(6));
            menu.add(menuButonu("Gönderilerim", "gonderiler"));
            menu.add(Box.createVerticalStrut(6));
            menu.add(menuButonu("Cüzdanım", "cuzdan"));
            menu.add(Box.createVerticalStrut(6));
        } else {
            menu.add(menuBolumu("YÖNETİM"));
            menu.add(Box.createVerticalStrut(10));
        }
        menu.add(menuButonu("Kargo Takip", "takip"));
        menu.add(Box.createVerticalStrut(6));
        if (aktifHesap.getRol() != HesapRolu.MUSTERI) {
            menu.add(menuButonu("Görevli Paneli", "gorevli"));
            menu.add(Box.createVerticalStrut(6));
        }
        if (aktifHesap.getRol() == HesapRolu.YONETICI) {
            menu.add(menuButonu("Kullanıcılar", "kullanicilar"));
        }
        menu.add(Box.createVerticalGlue());
        JLabel dip = new JLabel(aktifHesap.getAd() + " · " + aktifHesap.getRol().getBaslik());
        dip.setForeground(new Color(169, 192, 211));
        dip.setFont(ArayuzStili.yazi(12, Font.PLAIN));
        dip.setAlignmentX(Component.LEFT_ALIGNMENT);
        menu.add(dip);
        menu.add(Box.createVerticalStrut(14));
        JButton cikis = menuButonu("Çıkış yap", "cikis");
        menu.add(cikis);
        return menu;
    }

    private JLabel menuBolumu(String baslik) {
        JLabel etiket = new JLabel(baslik);
        etiket.setForeground(new Color(124, 153, 180));
        etiket.setFont(ArayuzStili.yazi(10, Font.BOLD));
        etiket.setAlignmentX(Component.LEFT_ALIGNMENT);
        return etiket;
    }

    private JButton menuButonu(String yazi, String sayfa) {
        ModernDugme dugme = new ModernDugme(yazi, new Color(27, 52, 78), new Color(219, 231, 244));
        dugme.setMaximumSize(new Dimension(208, 41));
        dugme.setPreferredSize(new Dimension(208, 41));
        dugme.setAlignmentX(Component.LEFT_ALIGNMENT);
        dugme.setHorizontalAlignment(SwingConstants.LEFT);
        menuDugmeleri.put(sayfa, dugme);
        dugme.addActionListener(olay -> sayfaAc(sayfa));
        return dugme;
    }

    private void sayfaAc(String sayfa) {
        if (bildirimButonu != null) bildirimButonu.setText("Bildirimler (" + sistem.okunmamisBildirimSayisi(aktifHesap) + ")");
        if (sayfa.equals("cikis")) {
            new GirisPenceresi(sistem, hesapServisi).setVisible(true);
            dispose();
            return;
        }
        if (aktifHesap.getRol() == HesapRolu.MUSTERI
                && (sayfa.equals("gorevli") || sayfa.equals("kullanicilar"))) return;
        if (aktifHesap.getRol() != HesapRolu.MUSTERI
                && (sayfa.equals("magaza") || sayfa.equals("siparisler") || sayfa.equals("bildirimler") || sayfa.equals("iadeler") || sayfa.equals("sepet")
                    || sayfa.equals("envanter") || sayfa.equals("gonderiler") || sayfa.equals("cuzdan"))) return;
        if (sayfa.equals("kullanicilar") && aktifHesap.getRol() != HesapRolu.YONETICI) return;
        for (Map.Entry<String, ModernDugme> kayit : menuDugmeleri.entrySet()) {
            boolean secili = kayit.getKey().equals(sayfa);
            kayit.getValue().renkleriAyarla(secili ? MAVI : new Color(27, 52, 78),
                secili ? Color.WHITE : new Color(219, 231, 244));
        }
        icerik.removeAll();
        JPanel panel = switch (sayfa) {
            case "siparisler" -> siparislerSayfasi();
            case "bildirimler" -> bildirimlerSayfasi();
            case "iadeler" -> iadelerSayfasi();
            case "sepet" -> sepetSayfasi();
            case "envanter" -> envanterSayfasi();
            case "gonderiler" -> gonderilerSayfasi();
            case "cuzdan" -> cuzdanSayfasi();
            case "takip" -> takipSayfasi();
            case "gorevli" -> gorevliSayfasi();
            case "kullanicilar" -> kullanicilarSayfasi();
            default -> magazaSayfasi();
        };
        icerik.add(panel, BorderLayout.CENTER);
        icerik.revalidate();
        icerik.repaint();
    }

    private JPanel sayfaIskeleti(String baslik, String aciklama) {
        JPanel sayfa = new JPanel(new BorderLayout(0, 25));
        sayfa.setBackground(ZEMIN);
        sayfa.setBorder(BorderFactory.createEmptyBorder(34, 38, 30, 38));
        JPanel ust = new JPanel(new BorderLayout());
        ust.setOpaque(false);
        JPanel basliklar = dikeyAlan();
        JLabel yol = yazi("TK KARGO  /  " + aktifHesap.getRol().getBaslik().toUpperCase(),
            11, Font.BOLD, MAVI);
        basliklar.add(yol);
        basliklar.add(Box.createVerticalStrut(9));
        basliklar.add(yazi(baslik, 30, Font.BOLD, LACIVERT));
        basliklar.add(Box.createVerticalStrut(7));
        basliklar.add(yazi(aciklama, 13, Font.PLAIN, SOLUK));
        ust.add(basliklar, BorderLayout.WEST);
        JLabel rol = yazi(aktifHesap.getAd(), 12, Font.BOLD, LACIVERT);
        rol.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(ArayuzStili.CIZGI),
            BorderFactory.createEmptyBorder(10, 15, 10, 15)));
        ust.add(rol, BorderLayout.EAST);
        sayfa.add(ust, BorderLayout.NORTH);
        return sayfa;
    }

    private JPanel magazaSayfasi() {
        JPanel sayfa = sayfaIskeleti("Mağaza", "Beğendiğiniz ürünleri seçin, siparişinizi kolayca takip edin.");
        JPanel alan = new JPanel(new BorderLayout(0, 24));
        alan.setOpaque(false);
        JPanel ust = dikeyAlan();
        JPanel ozetler = new JPanel(new GridLayout(1, 2, 15, 0));
        ozetler.setOpaque(false);
        JPanel bakiye = kart();
        bakiye.setBackground(new Color(24, 56, 91));
        bakiye.setLayout(new BorderLayout(0, 8));
        bakiye.add(yazi("KULLANILABİLİR BAKİYE", 11, Font.BOLD, new Color(178, 208, 234)), BorderLayout.NORTH);
        bakiye.add(yazi(aktifHesap.getBakiye() + " TL", 26, Font.BOLD, Color.WHITE), BorderLayout.CENTER);
        JPanel sepetOzeti = kart();
        sepetOzeti.setBackground(new Color(231, 239, 255));
        sepetOzeti.setLayout(new BorderLayout(0, 8));
        sepetOzeti.add(yazi("SEPET TUTARI", 11, Font.BOLD, MAVI), BorderLayout.NORTH);
        sepetOzeti.add(yazi(aktifHesap.getSepetGenelToplam() + " TL", 26, Font.BOLD, LACIVERT), BorderLayout.CENTER);
        ozetler.add(bakiye);
        ozetler.add(sepetOzeti);
        ust.add(ozetler);
        ust.add(Box.createVerticalStrut(23));
        ust.add(yazi("Ürünleri keşfet", 20, Font.BOLD, LACIVERT));
        ust.add(Box.createVerticalStrut(13));
        JPanel arama = new JPanel(new FlowLayout(FlowLayout.LEFT, 11, 0));
        arama.setOpaque(false);
        JTextField aramaMetni = new JTextField(magazaAramasi, 24);
        ArayuzStili.alan(aramaMetni);
        aramaMetni.setPreferredSize(new Dimension(300, 43));
        arama.add(aramaMetni);
        JButton ara = dugme("Ürün ara", true);
        ara.setPreferredSize(new Dimension(112, 43));
        ara.addActionListener(olay -> {
            magazaAramasi = aramaMetni.getText().trim();
            sayfaAc("magaza");
        });
        aramaMetni.addActionListener(olay -> ara.doClick());
        arama.add(ara);
        ust.add(arama);
        alan.add(ust, BorderLayout.NORTH);
        List<Urun> bulunanlar = sistem.urunAra(magazaAramasi);
        JPanel urunler = new JPanel(new GridLayout(1, 3, 17, 0));
        urunler.setOpaque(false);
        if (bulunanlar.isEmpty()) {
            JPanel bos = kart();
            bos.add(yazi("Aradığınız ürün bulunamadı. Başka bir ad deneyin.", 14, Font.PLAIN, SOLUK));
            urunler.add(bos);
        }
        for (Urun urun : bulunanlar) {
            JPanel kart = kart();
            kart.setLayout(new BoxLayout(kart, BoxLayout.Y_AXIS));
            UrunGorseli resim = new UrunGorseli(urun.getId());
            resim.setPreferredSize(new Dimension(230, 208));
            resim.setMaximumSize(new Dimension(1000, 208));
            resim.setAlignmentX(Component.LEFT_ALIGNMENT);
            kart.add(resim);
            kart.add(Box.createVerticalStrut(17));
            kart.add(yazi("TK MAĞAZA", 10, Font.BOLD, MAVI));
            kart.add(Box.createVerticalStrut(7));
            kart.add(yazi(urun.getAd(), 19, Font.BOLD, LACIVERT));
            kart.add(Box.createVerticalStrut(7));
            kart.add(yazi(urun.getAciklama(), 12, Font.PLAIN, SOLUK));
            kart.add(Box.createVerticalStrut(19));
            kart.add(yazi(urun.getFiyat() + " TL", 20, Font.BOLD, LACIVERT));
            kart.add(Box.createVerticalStrut(6));
            kart.add(yazi("Kargo: " + new UcretHesaplayici().hesapla(urun.getAgirlikKg())
                + " TL · " + urun.getAgirlikKg() + " kg", 12, Font.PLAIN, SOLUK));
            kart.add(Box.createVerticalStrut(17));
            JButton al = dugme("Sepete ekle", true);
            al.setAlignmentX(Component.LEFT_ALIGNMENT);
            al.setMaximumSize(new Dimension(1000, 42));
            al.addActionListener(olay -> sepeteEkle(urun));
            kart.add(al);
            urunler.add(kart);
        }
        for (int i = Math.max(1, bulunanlar.size()); i < 3; i++) {
            JPanel bos = new JPanel();
            bos.setOpaque(false);
            urunler.add(bos);
        }
        alan.add(urunler, BorderLayout.CENTER);
        sayfa.add(kaydir(alan), BorderLayout.CENTER);
        return sayfa;
    }

    private void sepeteEkle(Urun urun) {
        String cevap = JOptionPane.showInputDialog(this, urun.getAd() + " için adet girin:", "1");
        if (cevap == null) return;
        try {
            aktifHesap.sepeteEkle(urun, Integer.parseInt(cevap.trim()));
            sayfaAc("sepet");
        } catch (IllegalArgumentException hata) {
            hataGoster(hata);
        }
    }

    private JPanel sepetSayfasi() {
        JPanel sayfa = sayfaIskeleti("Sepetim", "Ürünler ve ağırlığa göre hesaplanan kargo ücreti.");
        JPanel liste = dikeyAlan();
        if (aktifHesap.sepetBosMu()) liste.add(yazi("Sepetiniz boş.", 14, Font.PLAIN, SOLUK));
        for (SepetKalemi kalem : aktifHesap.getSepetKalemleri()) {
            JPanel satir = kart();
            satir.setLayout(new BorderLayout());
            satir.add(yazi(kalem.getUrun().getAd() + " x" + kalem.getAdet()
                + "  ·  " + kalem.getTutar() + " TL", 15, Font.BOLD, LACIVERT), BorderLayout.CENTER);
            JButton cikar = dugme("Çıkar", false);
            cikar.addActionListener(olay -> {
                aktifHesap.sepettenCikar(kalem.getUrun());
                sayfaAc("sepet");
            });
            satir.add(cikar, BorderLayout.EAST);
            satir.setMaximumSize(new Dimension(1500, 70));
            liste.add(satir);
            liste.add(Box.createVerticalStrut(9));
        }
        if (!aktifHesap.sepetBosMu()) {
            liste.add(Box.createVerticalStrut(15));
            liste.add(yazi("Ürünler: " + aktifHesap.getSepetUrunTutari() + " TL  ·  Ağırlık: "
                + aktifHesap.getSepetAgirligi() + " kg  ·  Kargo: " + aktifHesap.getSepetKargoUcreti() + " TL",
                14, Font.PLAIN, SOLUK));
            liste.add(Box.createVerticalStrut(12));
            liste.add(yazi("Genel toplam: " + aktifHesap.getSepetGenelToplam() + " TL", 21, Font.BOLD, LACIVERT));
            liste.add(Box.createVerticalStrut(7));
            liste.add(yazi("Cüzdan bakiyesi: " + aktifHesap.getBakiye() + " TL", 13, Font.PLAIN, SOLUK));
            liste.add(Box.createVerticalStrut(18));
            JButton tamamla = dugme("Siparişi tamamla", true);
            tamamla.setMaximumSize(new Dimension(240, 44));
            tamamla.addActionListener(olay -> sepettenSiparisVer());
            liste.add(tamamla);
        }
        sayfa.add(kaydir(liste), BorderLayout.CENTER);
        return sayfa;
    }

    private void sepettenSiparisVer() {
        JTextField adres = new JTextField(25);
        JPanel form = new JPanel(new GridLayout(4, 1, 0, 5));
        form.add(new JLabel("Alıcı: " + aktifHesap.getAd() + " · " + aktifHesap.getTelefon()));
        form.add(new JLabel("Malatya teslimat adresi"));
        form.add(adres);
        form.add(new JLabel("Cüzdandan çekilecek: " + aktifHesap.getSepetGenelToplam() + " TL"));
        if (JOptionPane.showConfirmDialog(this, form, "Siparişi onayla",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        try {
            Siparis siparis = sistem.sepettenSiparisOlustur(aktifHesap, adres.getText());
            JOptionPane.showMessageDialog(this, "Sipariş alındı: " + siparis.getNumara()
                + "\nÖdenen: " + siparis.getGenelToplam() + " TL\nGörevli onayı bekleniyor.");
            sayfaAc("siparisler");
        } catch (IllegalArgumentException hata) {
            hataGoster(hata);
        }
    }

    private JPanel siparislerSayfasi() {
        JPanel sayfa = sayfaIskeleti("Siparişlerim", "Sipariş durumu ve uygulama içi bildirimler.");
        JPanel liste = dikeyAlan();
        liste.add(yazi("" + aktifHesap.getAd() + " hesabına ait siparişler", 14, Font.PLAIN, SOLUK));
        liste.add(Box.createVerticalStrut(19));
        boolean var = false;
        for (Siparis siparis : sistem.getSiparisler(aktifHesap)) {
            var = true;
            JPanel kart = kart();
            kart.setLayout(new BorderLayout(15, 0));
            JPanel bilgi = dikeyAlan();
            bilgi.add(yazi(siparis.getOzet() + "  ·  " + siparis.getNumara(), 17, Font.BOLD, LACIVERT));
            bilgi.add(Box.createVerticalStrut(7));
            bilgi.add(yazi(siparis.getDurum().getBaslik() + "  ·  " + siparis.getGenelToplam()
                + " TL", 13, Font.PLAIN, SOLUK));
            if (siparis.getTakipNumarasi() != null) {
                bilgi.add(Box.createVerticalStrut(5));
                bilgi.add(yazi("Takip no: " + siparis.getTakipNumarasi(), 13, Font.BOLD, MAVI));
                JButton takip = dugme("Kargoyu takip et", true);
                takip.addActionListener(olay -> {
                    seciliTakip = siparis.getTakipNumarasi();
                    seciliTakipKodu = "";
                    sayfaAc("takip");
                });
                kart.add(takip, BorderLayout.EAST);
            }
            kart.add(bilgi, BorderLayout.CENTER);
            kart.setMaximumSize(new Dimension(1500, 125));
            liste.add(kart);
            liste.add(Box.createVerticalStrut(12));
        }
        if (!var) {
            liste.add(yazi("Henüz siparişiniz yok.", 14, Font.PLAIN, SOLUK));
        }
        liste.add(Box.createVerticalStrut(24));
        liste.add(yazi("Bildirimlerim bölümünde " + sistem.okunmamisBildirimSayisi(aktifHesap)
            + " okunmamış bildirim var.", 14, Font.PLAIN, SOLUK));
        sayfa.add(kaydir(liste), BorderLayout.CENTER);
        return sayfa;
    }

    private JPanel bildirimlerSayfasi() {
        JPanel sayfa = sayfaIskeleti("Bildirimlerim", sistem.okunmamisBildirimSayisi(aktifHesap) + " okunmamış bildirim");
        JPanel liste = dikeyAlan();
        JButton tumu = dugme("Tümünü okundu işaretle", false);
        tumu.addActionListener(olay -> { sistem.tumBildirimleriOku(aktifHesap); sayfaAc("bildirimler"); });
        liste.add(tumu);
        liste.add(Box.createVerticalStrut(15));
        List<Bildirim> bildirimler = sistem.bildirimleriGetir(aktifHesap);
        if (bildirimler.isEmpty()) {
            liste.add(yazi("Henüz bildirim yok.", 13, Font.PLAIN, SOLUK));
        }
        for (int i = bildirimler.size() - 1; i >= 0; i--) {
            Bildirim bildirim = bildirimler.get(i);
            JPanel kart = kart();
            kart.setLayout(new BorderLayout());
            kart.add(yazi((bildirim.okunduMu() ? "" : "●  ") + bildirim.getMesaj(),
                13, bildirim.okunduMu() ? Font.PLAIN : Font.BOLD, LACIVERT), BorderLayout.CENTER);
            JPanel sag = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
            sag.setOpaque(false);
            sag.add(yazi(bildirim.getZaman(), 11, Font.PLAIN, SOLUK));
            if (!bildirim.okunduMu()) {
                JButton oku = dugme("Okundu", false);
                int sira = i + 1;
                oku.addActionListener(olay -> { sistem.bildirimiOku(aktifHesap, sira); sayfaAc("bildirimler"); });
                sag.add(oku);
            }
            kart.add(sag, BorderLayout.EAST);
            kart.setMaximumSize(new Dimension(1500, 72));
            liste.add(kart);
            liste.add(Box.createVerticalStrut(8));
        }
        sayfa.add(kaydir(liste), BorderLayout.CENTER);
        return sayfa;
    }

    private JPanel cuzdanSayfasi() {
        JPanel sayfa = sayfaIskeleti("Cüzdanım", "Demo bakiye ve para hareketleri.");
        JPanel liste = dikeyAlan();
        liste.add(yazi("Bakiye: " + aktifHesap.getBakiye() + " TL", 26, Font.BOLD, LACIVERT));
        liste.add(Box.createVerticalStrut(20));
        liste.add(yazi("Hareketler", 18, Font.BOLD, LACIVERT));
        liste.add(Box.createVerticalStrut(12));
        for (ParaHareketi hareket : aktifHesap.getParaHareketleri()) {
            JPanel satir = kart();
            satir.setLayout(new BorderLayout());
            satir.add(yazi(hareket.getAciklama() + "  ·  " + hareket.getZaman(), 13, Font.PLAIN, LACIVERT), BorderLayout.CENTER);
            satir.add(yazi((hareket.getTutar() > 0 ? "+" : "") + hareket.getTutar() + " TL",
                14, Font.BOLD, hareket.getTutar() > 0 ? new Color(26, 138, 91) : LACIVERT), BorderLayout.EAST);
            satir.setMaximumSize(new Dimension(1500, 70));
            liste.add(satir);
            liste.add(Box.createVerticalStrut(8));
        }
        sayfa.add(kaydir(liste), BorderLayout.CENTER);
        return sayfa;
    }

    private JPanel envanterSayfasi() {
        JPanel sayfa = sayfaIskeleti("Envanterim", "Teslim edilen ürünleri başka bir müşteriye gönderin.");
        JPanel liste = dikeyAlan();
        Map<Urun, Integer> urunler = aktifHesap.getEnvanterUrunleri();
        if (urunler.isEmpty()) liste.add(yazi("Teslim alınmış ürününüz yok.", 14, Font.PLAIN, SOLUK));
        for (Map.Entry<Urun, Integer> kayit : urunler.entrySet()) {
            JPanel satir = kart();
            satir.setLayout(new BorderLayout());
            Urun urun = kayit.getKey();
            satir.add(yazi(urun.getAd() + "  ·  " + kayit.getValue() + " adet  ·  "
                + urun.getAgirlikKg() + " kg/adet", 15, Font.BOLD, LACIVERT), BorderLayout.CENTER);
            JButton gonder = dugme("Kargo gönder", true);
            gonder.addActionListener(olay -> gonderiFormu(urun));
            satir.add(gonder, BorderLayout.EAST);
            satir.setMaximumSize(new Dimension(1500, 76));
            liste.add(satir);
            liste.add(Box.createVerticalStrut(10));
        }
        sayfa.add(kaydir(liste), BorderLayout.CENTER);
        return sayfa;
    }

    private void gonderiFormu(Urun urun) {
        JTextField adet = new JTextField("1");
        JTextField aliciAdi = new JTextField();
        JTextField adres = new JTextField();
        JComboBox<String> odeme = new JComboBox<>(new String[]{"Ben ödeyeceğim", "Alıcı ödeyecek"});
        JPanel form = new JPanel(new GridLayout(8, 1, 0, 5));
        form.add(new JLabel("Adet (envanterde " + aktifHesap.getEnvanterAdet(urun) + ")"));
        form.add(adet);
        form.add(new JLabel("Alıcının kullanıcı adı"));
        form.add(aliciAdi);
        form.add(new JLabel("Malatya teslimat adresi"));
        form.add(adres);
        form.add(new JLabel("Kargo ücretini ödeyecek kişi"));
        form.add(odeme);
        if (JOptionPane.showConfirmDialog(this, form, "Envanterden kargo gönder",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        try {
            int miktar = Integer.parseInt(adet.getText().trim());
            Hesap alici = hesapServisi.musteriBul(aliciAdi.getText());
            OdemeTipi tip = odeme.getSelectedIndex() == 0 ? OdemeTipi.GONDERICI : OdemeTipi.ALICI;
            int ucret = new UcretHesaplayici().hesapla(urun.getAgirlikKg() * miktar);
            String ozet = urun.getAd() + " x" + miktar + " → " + alici.getAd()
                + "\nKargo ücreti: " + ucret + " TL\n" + tip.getBaslik();
            if (JOptionPane.showConfirmDialog(this, ozet, "Gönderiyi onayla",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE) != JOptionPane.OK_OPTION) return;
            GonderiTalebi talep = sistem.gonderiTalebiOlustur(aktifHesap, alici, urun, miktar,
                adres.getText(), tip);
            JOptionPane.showMessageDialog(this, talep.getNumara() + " oluşturuldu. " + talep.getDurum().getBaslik());
            sayfaAc("gonderiler");
        } catch (IllegalArgumentException hata) {
            hataGoster(hata);
        }
    }

    private JPanel gonderilerSayfasi() {
        JPanel sayfa = sayfaIskeleti("Gönderilerim", "Gönderilen ve gelen kargolar, alıcı onayı.");
        JPanel liste = dikeyAlan();
        List<GonderiTalebi> gonderiler = sistem.getGonderiler(aktifHesap);
        if (gonderiler.isEmpty()) liste.add(yazi("Henüz gönderi talebi yok.", 14, Font.PLAIN, SOLUK));
        for (GonderiTalebi talep : gonderiler) {
            JPanel satir = kart();
            satir.setLayout(new BorderLayout(12, 0));
            JPanel bilgi = dikeyAlan();
            String yon = talep.getGonderici() == aktifHesap ? "Gönderilen" : "Gelen";
            bilgi.add(yazi(talep.getNumara() + "  ·  " + yon + "  ·  " + talep.getUrun().getAd()
                + " x" + talep.getAdet(), 15, Font.BOLD, LACIVERT));
            bilgi.add(Box.createVerticalStrut(5));
            bilgi.add(yazi(talep.getDurum().getBaslik() + "  ·  " + talep.getOdemeTipi().getBaslik()
                + "  ·  " + talep.getUcret() + " TL", 12, Font.PLAIN, SOLUK));
            if (talep.getTakipNumarasi() != null) {
                bilgi.add(yazi("Takip no: " + talep.getTakipNumarasi(), 12, Font.PLAIN, MAVI));
            }
            satir.add(bilgi, BorderLayout.CENTER);
            if (talep.getAlici() == aktifHesap && talep.getDurum() == GonderiDurumu.ALICI_ONAYI) {
                JPanel islemler = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
                islemler.setOpaque(false);
                JButton reddet = dugme("Reddet", false);
                reddet.addActionListener(olay -> {
                    try {
                        sistem.aliciReddet(aktifHesap, talep.getNumara());
                        sayfaAc("gonderiler");
                    } catch (IllegalArgumentException | IllegalStateException hata) { hataGoster(hata); }
                });
                JButton onayla = dugme("Onayla ve öde", true);
                onayla.addActionListener(olay -> {
                    try {
                        sistem.aliciOnayla(aktifHesap, talep.getNumara());
                        sayfaAc("gonderiler");
                    } catch (IllegalArgumentException | IllegalStateException hata) { hataGoster(hata); }
                });
                islemler.add(reddet);
                islemler.add(onayla);
                satir.add(islemler, BorderLayout.EAST);
            }
            satir.setMaximumSize(new Dimension(1500, 100));
            liste.add(satir);
            liste.add(Box.createVerticalStrut(10));
        }
        sayfa.add(kaydir(liste), BorderLayout.CENTER);
        return sayfa;
    }

    private JPanel iadelerSayfasi() {
        JPanel sayfa = sayfaIskeleti("İadelerim", "Teslim edilen mağaza siparişleri için iade talebi.");
        JPanel liste = dikeyAlan();
        liste.add(yazi("İade talepleri", 19, Font.BOLD, LACIVERT));
        liste.add(Box.createVerticalStrut(12));
        List<IadeTalebi> iadeler = sistem.getIadeler(aktifHesap);
        if (iadeler.isEmpty()) liste.add(yazi("Henüz iade talebiniz yok.", 13, Font.PLAIN, SOLUK));
        for (IadeTalebi talep : iadeler) {
            JPanel satir = kart();
            satir.setLayout(new BorderLayout());
            satir.add(yazi(talep.getNumara() + "  ·  " + talep.getSiparis().getOzet()
                + "  ·  " + talep.getDurum().getBaslik(), 14, Font.BOLD, LACIVERT), BorderLayout.CENTER);
            satir.add(yazi(talep.getIadeTutari() + " TL", 13, Font.PLAIN, SOLUK), BorderLayout.EAST);
            satir.setMaximumSize(new Dimension(1500, 70));
            liste.add(satir);
            liste.add(Box.createVerticalStrut(9));
        }
        liste.add(Box.createVerticalStrut(22));
        liste.add(yazi("Teslim edilmiş siparişler", 19, Font.BOLD, LACIVERT));
        liste.add(Box.createVerticalStrut(12));
        for (Siparis siparis : sistem.getSiparisler(aktifHesap)) {
            if (siparis.getTakipNumarasi() == null
                    || sistem.kargoBul(siparis.getTakipNumarasi()).getDurum() != KargoDurumu.TESLIM_EDILDI) continue;
            JPanel satir = kart();
            satir.setLayout(new BorderLayout());
            satir.add(yazi(siparis.getNumara() + "  ·  " + siparis.getOzet()
                + "  ·  " + siparis.getGenelToplam() + " TL", 14, Font.BOLD, LACIVERT), BorderLayout.CENTER);
            if (iadeler.stream().noneMatch(talep -> talep.getSiparis() == siparis)) {
                JButton iste = dugme("İade iste", true);
                iste.addActionListener(olay -> iadeFormu(siparis));
                satir.add(iste, BorderLayout.EAST);
            }
            satir.setMaximumSize(new Dimension(1500, 75));
            liste.add(satir);
            liste.add(Box.createVerticalStrut(9));
        }
        sayfa.add(kaydir(liste), BorderLayout.CENTER);
        return sayfa;
    }

    private void iadeFormu(Siparis siparis) {
        JComboBox<String> neden = new JComboBox<>(new String[]{
            "Hasarlı ürün", "Yanlış ürün", "Beklentiyi karşılamadı", "Diğer"
        });
        JPanel form = new JPanel(new GridLayout(4, 1, 0, 5));
        form.add(new JLabel(siparis.getOzet()));
        form.add(new JLabel("İade nedeni"));
        form.add(neden);
        form.add(new JLabel("İade tamamlanınca cüzdana yatacak: " + siparis.getGenelToplam() + " TL"));
        if (JOptionPane.showConfirmDialog(this, form, "İade talebi",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        String secilenNeden = (String) neden.getSelectedItem();
        if (neden.getSelectedIndex() == 3) {
            secilenNeden = JOptionPane.showInputDialog(this, "İade nedenini yazın:");
            if (secilenNeden == null) return;
        }
        try {
            IadeTalebi talep = sistem.iadeTalebiOlustur(aktifHesap, siparis.getNumara(), secilenNeden);
            JOptionPane.showMessageDialog(this, talep.getNumara() + " oluşturuldu. Görevli onayı bekleniyor.");
            sayfaAc("iadeler");
        } catch (IllegalArgumentException | IllegalStateException hata) { hataGoster(hata); }
    }

    private void fisGoster(Kargo kargo) {
        String metin = sistem.fisMetni(aktifHesap, kargo.getTakipNumarasi(), seciliTakipKodu);
        JTextArea alan = new JTextArea(metin, 22, 58);
        alan.setEditable(false);
        alan.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JOptionPane.showMessageDialog(this, new JScrollPane(alan), "Kargo fişi", JOptionPane.PLAIN_MESSAGE);
    }

    private void fisKaydet(Kargo kargo) {
        try {
            String metin = sistem.fisMetni(aktifHesap, kargo.getTakipNumarasi(), seciliTakipKodu);
            String yol = new KargoFisi().kaydet(kargo.getTakipNumarasi(), metin).toString();
            JOptionPane.showMessageDialog(this, "Fiş kaydedildi:\n" + yol);
        } catch (IOException | IllegalArgumentException hata) { hataGoster(hata); }
    }

    private JPanel takipSayfasi() {
        JPanel sayfa = sayfaIskeleti("Kargo Takip", "Gönderinizin konumunu ve teslimat adımlarını görüntüleyin.");
        JPanel alan = dikeyAlan();
        JPanel arama = kart();
        arama.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 0));
        arama.add(yazi("Takip numarası", 13, Font.BOLD, LACIVERT));
        JTextField numara = new JTextField(seciliTakip, 18);
        ArayuzStili.alan(numara);
        arama.add(numara);
        JTextField kod = new JTextField(seciliTakipKodu, 8);
        ArayuzStili.alan(kod);
        if (aktifHesap.getRol() == HesapRolu.MUSTERI) {
            arama.add(yazi("Doğrulama kodu", 13, Font.BOLD, LACIVERT));
            arama.add(kod);
        }
        JButton ara = dugme("Kargoyu göster", true);
        ara.addActionListener(olay -> {
            seciliTakip = numara.getText().trim();
            seciliTakipKodu = kod.getText().trim();
            sayfaAc("takip");
        });
        arama.add(ara);
        arama.setMaximumSize(new Dimension(1500, 86));
        alan.add(arama);
        alan.add(Box.createVerticalStrut(18));
        if (aktifHesap.getRol() == HesapRolu.MUSTERI) {
            alan.add(yazi("Kargolarımdan seçin veya takip numarasını yazın.", 14, Font.PLAIN, SOLUK));
            alan.add(Box.createVerticalStrut(9));
            for (Kargo secilebilir : sistem.kargolariGetir(aktifHesap)) {
                JPanel satir = kart();
                satir.setLayout(new BorderLayout(12, 0));
                satir.add(yazi(secilebilir.getTakipNumarasi() + "  ·  " + secilebilir.getIcerik()
                    + "  ·  Doğrulama kodu: " + secilebilir.getTakipKodu(), 13, Font.PLAIN, LACIVERT), BorderLayout.CENTER);
                JButton sec = dugme("Seç", false);
                sec.addActionListener(olay -> {
                    seciliTakip = secilebilir.getTakipNumarasi();
                    seciliTakipKodu = "";
                    sayfaAc("takip");
                });
                satir.add(sec, BorderLayout.EAST);
                satir.setMaximumSize(new Dimension(1500, 62));
                alan.add(satir);
                alan.add(Box.createVerticalStrut(8));
            }
            alan.add(Box.createVerticalStrut(10));
        }
        if (!seciliTakip.isBlank()) {
            try {
                if (aktifHesap.getRol() == HesapRolu.MUSTERI && seciliTakipKodu.isBlank()) {
                    throw new IllegalArgumentException("Takibi görmek için doğrulama kodunu girin.");
                }
                Kargo kargo = sistem.kargoBul(aktifHesap, seciliTakip, seciliTakipKodu);
                JPanel bilgi = kart();
                bilgi.setLayout(new BorderLayout(14, 5));
                JPanel kimlik = dikeyAlan();
                kimlik.add(yazi("GÖNDERİ DETAYI", 10, Font.BOLD, MAVI));
                kimlik.add(Box.createVerticalStrut(5));
                kimlik.add(yazi(kargo.getIcerik() + "  ·  " + kargo.getTakipNumarasi(), 18, Font.BOLD, LACIVERT));
                bilgi.add(kimlik, BorderLayout.WEST);
                bilgi.add(yazi(kargo.getGorunenDurum(), 14, Font.BOLD, MAVI), BorderLayout.EAST);
                bilgi.setMaximumSize(new Dimension(1500, 100));
                alan.add(bilgi);
                alan.add(Box.createVerticalStrut(14));
                alan.add(yazi("Ağırlık: " + kargo.getAgirlikKg() + " kg  ·  Kargo ücreti: "
                    + kargo.getUcret() + " TL", 13, Font.PLAIN, LACIVERT));
                alan.add(Box.createVerticalStrut(6));
                alan.add(yazi("Tahmini teslim: " + kargo.getTahminiTeslimat(), 13, Font.BOLD, MAVI));
                alan.add(Box.createVerticalStrut(6));
                alan.add(yazi("Teslimat tercihi: " + kargo.getTeslimatTercihi().getBaslik(), 13, Font.PLAIN, LACIVERT));
                if (!kargo.getSubeBeklemeBilgisi().isEmpty()) {
                    alan.add(Box.createVerticalStrut(6));
                    alan.add(yazi("Şubede bekleme: " + kargo.getSubeBeklemeBilgisi(), 13, Font.BOLD, MAVI));
                }
                if (aktifHesap.getRol() == HesapRolu.MUSTERI
                        && kargo.getAlici().getTelefon().equals(aktifHesap.getTelefon())
                        && !sistem.iadeKargosuMu(kargo)
                        && kargo.getDurum().ordinal() < KargoDurumu.DAGITIMDA.ordinal()) {
                    JPanel tercihler = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
                    tercihler.setOpaque(false);
                    for (TeslimatTercihi tercih : TeslimatTercihi.values()) {
                        JButton sec = dugme(tercih.getBaslik(), kargo.getTeslimatTercihi() == tercih);
                        sec.addActionListener(olay -> {
                            try {
                                sistem.teslimatTercihiDegistir(aktifHesap, kargo.getTakipNumarasi(), seciliTakipKodu, tercih);
                                sayfaAc("takip");
                            } catch (IllegalArgumentException | IllegalStateException hata) { hataGoster(hata); }
                        });
                        tercihler.add(sec);
                    }
                    alan.add(Box.createVerticalStrut(9));
                    alan.add(tercihler);
                }
                if (kargo.getTeslimAlan() != null) {
                    alan.add(Box.createVerticalStrut(6));
                    alan.add(yazi("Teslim alan: " + kargo.getTeslimAlan(), 13, Font.PLAIN, LACIVERT));
                }
                alan.add(Box.createVerticalStrut(14));
                JPanel fisIslemleri = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 0));
                fisIslemleri.setOpaque(false);
                JButton fisGoster = dugme("Kargo fişini göster", false);
                fisGoster.addActionListener(olay -> fisGoster(kargo));
                JButton fisKaydet = dugme("Fişi .txt kaydet", false);
                fisKaydet.addActionListener(olay -> fisKaydet(kargo));
                fisIslemleri.add(fisGoster);
                fisIslemleri.add(fisKaydet);
                alan.add(fisIslemleri);
                alan.add(Box.createVerticalStrut(14));
                HaritaPaneli harita = new HaritaPaneli(sistem.getRota(kargo));
                harita.setPreferredSize(new Dimension(800, 425));
                harita.setMaximumSize(new Dimension(1500, 425));
                alan.add(harita);
                SwingUtilities.invokeLater(() -> harita.kargoGoster(kargo));
                alan.add(Box.createVerticalStrut(12));
                JButton tekrar = dugme("Arabanın yolculuğunu tekrar oynat", false);
                tekrar.addActionListener(olay -> harita.tekrarOynat());
                alan.add(tekrar);
                alan.add(Box.createVerticalStrut(22));
                alan.add(yazi("Hareket geçmişi", 21, Font.BOLD, LACIVERT));
                alan.add(Box.createVerticalStrut(9));
                for (KargoHareketi hareket : kargo.getHareketler()) {
                    JPanel hareketSatiri = kart();
                    hareketSatiri.setLayout(new BorderLayout(12, 0));
                    hareketSatiri.add(yazi("●  " + hareket.getKonum() + "  ·  " + hareket.getDurum().getBaslik(),
                        13, Font.BOLD, LACIVERT), BorderLayout.WEST);
                    hareketSatiri.add(yazi(hareket.getZaman() + "  ·  " + hareket.getAciklama(),
                        12, Font.PLAIN, SOLUK), BorderLayout.EAST);
                    hareketSatiri.setMaximumSize(new Dimension(1500, 66));
                    alan.add(hareketSatiri);
                    alan.add(Box.createVerticalStrut(8));
                }
                if (kargo.getDurum() == KargoDurumu.TESLIM_EDILDI) {
                    alan.add(Box.createVerticalStrut(15));
                    alan.add(yazi("Teslimat özeti", 19, Font.BOLD, LACIVERT));
                    alan.add(Box.createVerticalStrut(8));
                    alan.add(yazi("Zaman: " + kargo.getTeslimZamani() + "  ·  Teslim alan: "
                        + kargo.getTeslimAlan(), 13, Font.PLAIN, LACIVERT));
                    alan.add(yazi("Tür: " + kargo.getTeslimatTercihi().getBaslik() + "  ·  Deneme sayısı: "
                        + (kargo.getTeslimatDenemesi() + 1), 13, Font.PLAIN, LACIVERT));
                }
            } catch (IllegalArgumentException hata) {
                alan.add(yazi(hata.getMessage(), 14, Font.PLAIN, SOLUK));
            }
        } else {
            alan.add(yazi("Kendi takip numaranızı Siparişlerim bölümünden alabilirsiniz.", 14, Font.PLAIN, SOLUK));
        }
        sayfa.add(kaydir(alan), BorderLayout.CENTER);
        return sayfa;
    }

    private JPanel gorevliSayfasi() {
        JPanel sayfa = sayfaIskeleti("Görevli Paneli", "Siparişleri kabul et ve kargoların durumunu güncelle.");
        JPanel liste = dikeyAlan();
        liste.add(yazi("Onay bekleyen siparişler", 20, Font.BOLD, LACIVERT));
        liste.add(Box.createVerticalStrut(14));
        boolean bekleyen = false;
        for (Siparis siparis : sistem.getSiparisler()) {
            if (siparis.getDurum() != SiparisDurumu.BEKLIYOR) {
                continue;
            }
            bekleyen = true;
            JPanel kart = kart();
            kart.setLayout(new BorderLayout(15, 0));
            JPanel bilgi = dikeyAlan();
            bilgi.add(yazi(siparis.getNumara() + "  ·  " + siparis.getOzet(), 16, Font.BOLD, LACIVERT));
            bilgi.add(Box.createVerticalStrut(5));
            bilgi.add(yazi(siparis.getAlici().getAd() + "  ·  " + siparis.getAlici().getAdres(), 12, Font.PLAIN, SOLUK));
            kart.add(bilgi, BorderLayout.CENTER);
            JPanel islemler = new JPanel(new FlowLayout(FlowLayout.RIGHT, 7, 0));
            islemler.setOpaque(false);
            JButton kabul = dugme("Kabul et", true);
            kabul.addActionListener(olay -> {
                try {
                    sistem.siparisKabulEt(gorevli, siparis.getNumara());
                    sayfaAc("gorevli");
                } catch (IllegalArgumentException | IllegalStateException hata) {
                    hataGoster(hata);
                }
            });
            JButton ret = dugme("Reddet", false);
            ret.addActionListener(olay -> {
                try {
                    sistem.siparisReddet(gorevli, siparis.getNumara());
                    sayfaAc("gorevli");
                } catch (IllegalArgumentException | IllegalStateException hata) {
                    hataGoster(hata);
                }
            });
            islemler.add(ret);
            islemler.add(kabul);
            kart.add(islemler, BorderLayout.EAST);
            kart.setMaximumSize(new Dimension(1500, 105));
            liste.add(kart);
            liste.add(Box.createVerticalStrut(10));
        }
        if (!bekleyen) {
            liste.add(yazi("Bekleyen sipariş yok.", 13, Font.PLAIN, SOLUK));
        }
        liste.add(Box.createVerticalStrut(28));
        liste.add(yazi("Müşteri gönderi talepleri", 20, Font.BOLD, LACIVERT));
        liste.add(Box.createVerticalStrut(14));
        boolean talepVar = false;
        for (GonderiTalebi talep : sistem.getGonderiler()) {
            if (talep.getDurum() != GonderiDurumu.GOREVLI_ONAYI) continue;
            talepVar = true;
            JPanel satir = kart();
            satir.setLayout(new BorderLayout(12, 0));
            satir.add(yazi(talep.getNumara() + "  ·  " + talep.getGonderici().getAd()
                + " → " + talep.getAlici().getAd() + "  ·  " + talep.getUrun().getAd()
                + " x" + talep.getAdet(), 13, Font.BOLD, LACIVERT), BorderLayout.CENTER);
            JPanel islemler = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            islemler.setOpaque(false);
            JButton reddet = dugme("Reddet", false);
            reddet.addActionListener(olay -> {
                try {
                    sistem.gonderiReddet(gorevli, talep.getNumara());
                    sayfaAc("gorevli");
                } catch (IllegalArgumentException | IllegalStateException hata) { hataGoster(hata); }
            });
            JButton kabul = dugme("Kabul et", true);
            kabul.addActionListener(olay -> {
                try {
                    sistem.gonderiKabulEt(gorevli, talep.getNumara());
                    sayfaAc("gorevli");
                } catch (IllegalArgumentException | IllegalStateException hata) { hataGoster(hata); }
            });
            islemler.add(reddet);
            islemler.add(kabul);
            satir.add(islemler, BorderLayout.EAST);
            satir.setMaximumSize(new Dimension(1500, 85));
            liste.add(satir);
            liste.add(Box.createVerticalStrut(9));
        }
        if (!talepVar) liste.add(yazi("Bekleyen gönderi talebi yok.", 13, Font.PLAIN, SOLUK));
        liste.add(Box.createVerticalStrut(28));
        liste.add(yazi("İade talepleri", 20, Font.BOLD, LACIVERT));
        liste.add(Box.createVerticalStrut(14));
        boolean iadeVar = false;
        for (IadeTalebi iade : sistem.getIadeler()) {
            if (iade.getDurum() != IadeDurumu.BEKLIYOR) continue;
            iadeVar = true;
            JPanel satir = kart();
            satir.setLayout(new BorderLayout(12, 0));
            satir.add(yazi(iade.getNumara() + "  ·  " + iade.getSiparis().getHesap().getAd()
                + "  ·  " + iade.getSiparis().getOzet() + "  ·  " + iade.getNeden(),
                13, Font.BOLD, LACIVERT), BorderLayout.CENTER);
            JPanel islemler = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            islemler.setOpaque(false);
            JButton reddet = dugme("Reddet", false);
            reddet.addActionListener(olay -> {
                try {
                    sistem.iadeReddet(gorevli, iade.getNumara());
                    sayfaAc("gorevli");
                } catch (IllegalArgumentException | IllegalStateException hata) { hataGoster(hata); }
            });
            JButton kabul = dugme("Kabul et", true);
            kabul.addActionListener(olay -> {
                try {
                    sistem.iadeKabulEt(gorevli, iade.getNumara());
                    sayfaAc("gorevli");
                } catch (IllegalArgumentException | IllegalStateException hata) { hataGoster(hata); }
            });
            islemler.add(reddet);
            islemler.add(kabul);
            satir.add(islemler, BorderLayout.EAST);
            satir.setMaximumSize(new Dimension(1500, 85));
            liste.add(satir);
            liste.add(Box.createVerticalStrut(9));
        }
        if (!iadeVar) liste.add(yazi("Bekleyen iade yok.", 13, Font.PLAIN, SOLUK));
        liste.add(Box.createVerticalStrut(28));
        liste.add(yazi("Kargolar", 20, Font.BOLD, LACIVERT));
        liste.add(Box.createVerticalStrut(14));
        for (Kargo kargo : sistem.kargolariGetir()) {
            JPanel kart = kart();
            kart.setLayout(new BorderLayout(15, 0));
            JPanel bilgi = dikeyAlan();
            bilgi.add(yazi(kargo.getTakipNumarasi() + "  ·  " + kargo.getAlici().getAd(), 15, Font.BOLD, LACIVERT));
            bilgi.add(Box.createVerticalStrut(5));
            bilgi.add(yazi(kargo.getGorunenDurum() + "  ·  "
                + sistem.getRota(kargo).get(kargo.getKonumSirasi()).getAd(), 12, Font.PLAIN, SOLUK));
            kart.add(bilgi, BorderLayout.CENTER);
            if (kargo.getDurum() != KargoDurumu.TESLIM_EDILDI) {
                JButton ilerlet = dugme(kargo.teslimatBasarisizMi() ? "Yeniden dağıt"
                    : kargo.getDurum() == KargoDurumu.DAGITIMDA
                        ? (kargo.getTeslimatTercihi() == TeslimatTercihi.SUBEDEN ? "Şubeden teslim et" : "Teslimatı tamamla")
                        : "Sonraki aşama", true);
                ilerlet.addActionListener(olay -> {
                    try {
                        if (kargo.teslimatBasarisizMi()) {
                            sistem.yenidenDagitimaCikar(gorevli, kargo.getTakipNumarasi());
                        } else if (kargo.getDurum() == KargoDurumu.DAGITIMDA) {
                            JPanel form = new JPanel(new GridLayout(0, 1, 5, 5));
                            JTextField kod = new JTextField();
                            JTextField teslimAlan = new JTextField(sistem.iadeKargosuMu(kargo)
                                ? "TK Mağaza İade Birimi" : kargo.getAlici().getAd());
                            if (!sistem.iadeKargosuMu(kargo)) {
                                form.add(new JLabel(kargo.getTeslimatTercihi() == TeslimatTercihi.SUBEDEN
                                    ? "Şubeden alım için 4 haneli teslimat kodu" : "Alıcının 4 haneli teslimat kodu"));
                                form.add(kod);
                            }
                            form.add(new JLabel("Teslim alan kişi"));
                            form.add(teslimAlan);
                            if (JOptionPane.showConfirmDialog(this, form, "Teslimatı tamamla",
                                    JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
                            sistem.kargoIlerlet(gorevli, kargo.getTakipNumarasi(),
                                sistem.iadeKargosuMu(kargo) ? null : kod.getText().trim(), teslimAlan.getText().trim());
                        } else {
                            sistem.kargoIlerlet(gorevli, kargo.getTakipNumarasi());
                        }
                        sayfaAc("gorevli");
                    } catch (IllegalArgumentException | IllegalStateException hata) {
                        hataGoster(hata);
                    }
                });
                JPanel islemler = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
                islemler.setOpaque(false);
                if (kargo.getDurum() == KargoDurumu.DAGITIMDA && !kargo.teslimatBasarisizMi()
                        && kargo.getTeslimatTercihi() == TeslimatTercihi.ADRESE) {
                    JButton basarisiz = dugme("Teslim edilemedi", false);
                    basarisiz.addActionListener(olay -> {
                        String neden = JOptionPane.showInputDialog(this, "Teslim edilememe nedeni:");
                        if (neden == null) return;
                        try {
                            sistem.teslimEdilemedi(gorevli, kargo.getTakipNumarasi(), neden);
                            sayfaAc("gorevli");
                        } catch (IllegalArgumentException | IllegalStateException hata) { hataGoster(hata); }
                    });
                    islemler.add(basarisiz);
                }
                islemler.add(ilerlet);
                kart.add(islemler, BorderLayout.EAST);
            }
            kart.setMaximumSize(new Dimension(1500, 99));
            liste.add(kart);
            liste.add(Box.createVerticalStrut(10));
        }
        sayfa.add(kaydir(liste), BorderLayout.CENTER);
        return sayfa;
    }

    private JPanel kullanicilarSayfasi() {
        JPanel sayfa = sayfaIskeleti("Kullanıcılar", "Müşteri ve görevli hesaplarını yönetin.");
        JPanel liste = dikeyAlan();
        JButton yeni = dugme("Yeni kullanıcı oluştur", true);
        yeni.setMaximumSize(new Dimension(240, 43));
        yeni.addActionListener(olay -> kullaniciFormu());
        liste.add(yeni);
        liste.add(Box.createVerticalStrut(20));
        for (Hesap hesap : hesapServisi.hesaplariGetir(aktifHesap)) {
            JPanel kart = kart();
            kart.setLayout(new BorderLayout());
            kart.add(yazi(hesap.getAd() + "  ·  @" + hesap.getKullaniciAdi(),
                15, Font.BOLD, LACIVERT), BorderLayout.WEST);
            if (hesap.getRol() == HesapRolu.MUSTERI) {
                JButton yukle = dugme("Bakiye yükle", false);
                yukle.addActionListener(olay -> {
                    String metin = JOptionPane.showInputDialog(this,
                        hesap.getAd() + " için yüklenecek demo tutar (TL):", "500");
                    if (metin == null) return;
                    try {
                        hesapServisi.bakiyeYukle(aktifHesap, hesap.getKullaniciAdi(), Integer.parseInt(metin.trim()));
                        sayfaAc("kullanicilar");
                    } catch (IllegalArgumentException hata) { hataGoster(hata); }
                });
                kart.add(yukle, BorderLayout.EAST);
            } else {
                kart.add(yazi(hesap.getRol().getBaslik(), 12, Font.PLAIN, SOLUK), BorderLayout.EAST);
            }
            kart.setMaximumSize(new Dimension(1500, 66));
            liste.add(kart);
            liste.add(Box.createVerticalStrut(10));
        }
        sayfa.add(kaydir(liste), BorderLayout.CENTER);
        return sayfa;
    }

    private void kullaniciFormu() {
        JTextField ad = new JTextField(20);
        JTextField kullaniciAdi = new JTextField(20);
        JTextField telefon = new JTextField(20);
        JPasswordField parola = new JPasswordField(20);
        JComboBox<String> rol = new JComboBox<>(new String[]{"Müşteri", "Görevli"});
        JPanel form = new JPanel(new GridLayout(10, 1, 0, 4));
        form.add(new JLabel("Ad soyad"));
        form.add(ad);
        form.add(new JLabel("Kullanıcı adı"));
        form.add(kullaniciAdi);
        form.add(new JLabel("Telefon (05xxxxxxxxx)"));
        form.add(telefon);
        form.add(new JLabel("Parola (en az 4 karakter)"));
        form.add(parola);
        form.add(new JLabel("Rol"));
        form.add(rol);
        int secim = JOptionPane.showConfirmDialog(this, form, "Yeni kullanıcı",
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (secim != JOptionPane.OK_OPTION) return;
        try {
            HesapRolu secilenRol = rol.getSelectedIndex() == 0 ? HesapRolu.MUSTERI : HesapRolu.GOREVLI;
            hesapServisi.kullaniciOlustur(aktifHesap, kullaniciAdi.getText(),
                new String(parola.getPassword()), ad.getText(), telefon.getText(), secilenRol);
            sayfaAc("kullanicilar");
        } catch (IllegalArgumentException hata) {
            hataGoster(hata);
        }
    }

    private JPanel dikeyAlan() {
        JPanel alan = new JPanel();
        alan.setOpaque(false);
        alan.setLayout(new BoxLayout(alan, BoxLayout.Y_AXIS));
        return alan;
    }

    private JPanel kart() {
        return new YuvarlakKart();
    }

    private JLabel yazi(String metin, int boyut, int kalinlik, Color renk) {
        JLabel etiket = new JLabel(metin);
        etiket.setFont(ArayuzStili.yazi(boyut, kalinlik));
        etiket.setForeground(renk);
        etiket.setAlignmentX(Component.LEFT_ALIGNMENT);
        return etiket;
    }

    private JButton dugme(String metin, boolean ana) {
        return new ModernDugme(metin, ana ? MAVI : new Color(231, 237, 244),
            ana ? Color.WHITE : LACIVERT);
    }

    private JScrollPane kaydir(JPanel panel) {
        JScrollPane kaydir = new JScrollPane(panel);
        kaydir.setBorder(null);
        kaydir.getViewport().setBackground(ZEMIN);
        kaydir.getVerticalScrollBar().setUnitIncrement(22);
        kaydir.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        return kaydir;
    }

    private void hataGoster(Exception hata) {
        JOptionPane.showMessageDialog(this, hata.getMessage(), "İşlem yapılamadı", JOptionPane.WARNING_MESSAGE);
    }
}
