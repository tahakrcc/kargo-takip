import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

public class UygulamaPenceresi extends JFrame {
    private static final Color ZEMIN = ArayuzStili.ZEMIN;
    private static final Color LACIVERT = ArayuzStili.KOYU;
    private static final Color ANA = ArayuzStili.ANA;
    private static final Color SOLUK = ArayuzStili.SOLUK;
    private final UygulamaVerisi veri;
    private final VeriDeposu depo;
    final KargoSistemi sistem;
    final HesapServisi hesapServisi;
    final Hesap aktifHesap;

    private final JPanel icerik = new JPanel(new BorderLayout());
    private String acikSayfa;
    private int sonBildirimSayisi = -1;
    private Bildirim gosterilenYaklasma;
    private final ModernDugme yaklasma = new ModernDugme("", ANA, Color.WHITE);
    private final javax.swing.Timer gizle = new javax.swing.Timer(7000, e -> yaklasma.setVisible(false));
    private String seciliTakip = "";
    private String seciliTakipKodu = "";

    private final Map<String, ModernDugme> menuDugmeleri = new LinkedHashMap<>();

    private final MagazaSayfalari magaza;
    private final GonderiSayfalari gonderi;
    private final TakipSayfasi takip;
    private final HesapSayfalari hesap;
    private final SahaSayfalari saha;
    private final GorevliSayfasi personel;
    private final YonetimSayfalari yonetim;

    public UygulamaPenceresi(UygulamaVerisi veri, VeriDeposu depo, Hesap aktifHesap) {
        super("TK Mağaza | Kargo Takip");
        this.veri = veri;
        this.depo = depo;
        this.sistem = veri.getKargoSistemi();
        this.hesapServisi = veri.getHesapServisi();
        this.aktifHesap = aktifHesap;
        magaza = new MagazaSayfalari(this);
        gonderi = new GonderiSayfalari(this);
        takip = new TakipSayfasi(this);
        hesap = new HesapSayfalari(this);
        saha = new SahaSayfalari(this);
        personel = new GorevliSayfasi(this);
        yonetim = new YonetimSayfalari(this);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 700));
        java.awt.Rectangle ekran = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(1320,ekran.width), Math.min(840,ekran.height));
        setLocationRelativeTo(null);
        getContentPane().setBackground(ZEMIN);
        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(yanMenu(), BorderLayout.WEST);
        icerik.setBackground(ZEMIN);
        getContentPane().add(icerik, BorderLayout.CENTER);
        javax.swing.Timer kontrol = new javax.swing.Timer(30000, e -> {
            if (sistem.bildirimleriKontrolEt(SunumSaati.simdi())) {
                sayaclariGuncelle();
                kaydet();
            }
        });
        javax.swing.Timer bildirim = new javax.swing.Timer(1000, e -> yeniBildirimleriGoster());
        if (aktifHesap.getRol() == HesapRolu.MUSTERI) {
            yaklasma.setIcon(new Simge("bildirimler", 21));
            yaklasma.setVisible(false);
            yaklasma.setToolTipText("Bildirimlerimi aç");
            yaklasma.addActionListener(e -> sayfaAc("bildirimler"));
            getLayeredPane().add(yaklasma, javax.swing.JLayeredPane.POPUP_LAYER);
            gizle.setRepeats(false);
            getLayeredPane().addComponentListener(new java.awt.event.ComponentAdapter() {
                public void componentResized(java.awt.event.ComponentEvent e) { uyariyiKonumlandir(); }
            });
        }
        addWindowListener(new java.awt.event.WindowAdapter() {
            public void windowOpened(java.awt.event.WindowEvent e) {
                kontrol.start();
                if (aktifHesap.getRol() == HesapRolu.MUSTERI) {
                    yeniBildirimleriGoster();
                    bildirim.start();
                }
            }
            public void windowClosed(java.awt.event.WindowEvent e) {
                kontrol.stop();
                bildirim.stop();
                gizle.stop();
            }
        });
        String ilkSayfa = switch (aktifHesap.getRol()) {
            case KURYE -> "kurye";
            case MUSTERI -> "magaza";
            case GOREVLI, YONETICI -> "gorevli";
        };
        sayfaAc(ilkSayfa);
    }

    private JPanel yanMenu() {
        JPanel menu = new JPanel() {
            protected void paintComponent(java.awt.Graphics g) {
                var katman=(java.awt.Graphics2D)g.create();
                katman.setPaint(new java.awt.GradientPaint(0,0,new Color(0x123841),getWidth(),getHeight(),new Color(0x0a202b)));
                katman.fillRect(0,0,getWidth(),getHeight());
                katman.setColor(new Color(255,255,255,30));
                katman.drawLine(20,getHeight()-63,getWidth()-20,getHeight()-63);
                katman.dispose();
            }
        };
        menu.setLayout(new BoxLayout(menu,BoxLayout.Y_AXIS));
        menu.setOpaque(true);
        menu.setPreferredSize(new Dimension(222, 0));
        menu.setBorder(BorderFactory.createEmptyBorder(23,15,15,15));
        JLabel marka = Sayfa.yazi("TK Kargo", 22, Font.BOLD, Color.WHITE);
        marka.setIcon(new Simge("logo",34));
        marka.setIconTextGap(10);
        marka.setBorder(BorderFactory.createEmptyBorder(0,10,0,0));
        menu.add(marka);
        menu.add(Box.createVerticalStrut(18));
        if (aktifHesap.getRol() == HesapRolu.MUSTERI) {
            menuBolumu(menu,"ALIŞVERİŞ");
            menuButonu(menu,"Mağaza","magaza");
            menuButonu(menu,"Sepetim","sepet");
            menuButonu(menu,"Siparişlerim","siparisler");
            menuButonu(menu,"İadelerim","iadeler");
            menu.add(Box.createVerticalStrut(19));
            menuBolumu(menu,"GÖNDERİ VE HESAP");
            menuButonu(menu,"Kargo takibi","takip");
            menuButonu(menu,"Gönderilerim","gonderiler");
            menuButonu(menu,"Envanterim","envanter");
            menuButonu(menu,"Cüzdanım","cuzdan");
            menuButonu(menu,"Bildirimler","bildirimler");
            menuButonu(menu,"Hesabım","profil");
        } else if (aktifHesap.getRol() == HesapRolu.KURYE) {
            menuBolumu(menu,"DAĞITIM");
            menuButonu(menu,"Görevlerim","kurye");
        } else {
            menuBolumu(menu,"KARGO YÖNETİMİ");
            menuButonu(menu,"Şube ve depo","depo");
            menuButonu(menu,"Görevli paneli","gorevli");
            menuButonu(menu,"Kargo takibi","takip");
            if (aktifHesap.getRol() == HesapRolu.YONETICI) {
                menu.add(Box.createVerticalStrut(18));
                menuBolumu(menu,"İŞLETME");
                menuButonu(menu,"Kullanıcılar","kullanicilar");
                menuButonu(menu,"İşletme","isletme");
                menuButonu(menu,"Raporlar","raporlar");
                menuButonu(menu,"İşlem günlüğü","gunluk");
            }
        }
        if (aktifHesap.getRol() == HesapRolu.YONETICI) {
            menu.add(Box.createVerticalStrut(18));
            menuBolumu(menu,"SAHA");
        }
        menuButonu(menu,"Operasyon","operasyon");
        if (aktifHesap.getRol()==HesapRolu.YONETICI) menuButonu(menu,"Canlı harita","canli");
        if (aktifHesap.getRol() != HesapRolu.KURYE) menuButonu(menu,"Destek","destek");
        menu.add(Box.createVerticalGlue());
        menuButonu(menu,"Çıkış yap","cikis");
        return menu;
    }

    private void menuBolumu(JPanel menu, String baslik) {
        JLabel etiket = Sayfa.yazi(baslik, 11, Font.BOLD, new Color(0x9dbec3));
        etiket.setBorder(BorderFactory.createEmptyBorder(0,13,10,0));
        menu.add(etiket);
    }

    private void menuButonu(JPanel menu, String metin, String sayfa) {
        ModernDugme dugme = new ModernDugme(metin, new Color(0,true), ArayuzStili.MENU);
        dugme.setFont(ArayuzStili.yazi(14, Font.PLAIN));
        dugme.setIcon(new Simge(sayfa,19));
        dugme.setIconTextGap(12);
        dugme.setBorder(BorderFactory.createEmptyBorder(8,13,8,6));
        dugme.setMaximumSize(new Dimension(200,38));
        dugme.setPreferredSize(new Dimension(188,38));
        dugme.setHorizontalAlignment(SwingConstants.LEFT);
        menuDugmeleri.put(sayfa, dugme);
        dugme.addActionListener(olay -> {
            if (sayfa.equals("takip")) {
                takipSec("", "");
            }
            sayfaAc(sayfa);
        });
        menu.add(dugme);
        menu.add(Box.createVerticalStrut(2));
    }

    private void uyariyiKonumlandir() {
        Dimension boyut = yaklasma.getPreferredSize();
        yaklasma.setBounds(getLayeredPane().getWidth() - boyut.width - 28, 24, boyut.width, Math.max(56, boyut.height));
    }

    private void yeniBildirimleriGoster() {
        if (sonBildirimSayisi == sistem.bildirimSayisi()) return;
        boolean ilk = sonBildirimSayisi < 0;
        sayaclariGuncelle();
        Bildirim yeni = sistem.yeniYaklasma(aktifHesap, Math.max(0, sonBildirimSayisi));
        sonBildirimSayisi = sistem.bildirimSayisi();
        if (yeni != null) yeni.gosterildi();
        if ("bildirimler".equals(acikSayfa)) {
            sayfaAc("bildirimler");
            return;
        }
        if (yeni != null) {
            gosterilenYaklasma = yeni;
            yaklasma.setText(yeni.getMesaj() + "    →");
            uyariyiKonumlandir();
            yaklasma.setVisible(true);
            gizle.restart();
        } else if (yaklasma.isVisible() && !sistem.yaklasmaGuncel(aktifHesap, gosterilenYaklasma)) {
            yaklasma.setVisible(false);
        }
        if (!ilk || yeni != null) kaydet();
    }

    private void sayaclariGuncelle() {
        if (aktifHesap.getRol() != HesapRolu.MUSTERI) return;
        int adet = aktifHesap.getSepetKalemleri().stream().mapToInt(SepetKalemi::getAdet).sum();
        int yeni = sistem.okunmamisBildirimSayisi(aktifHesap);
        menuDugmeleri.get("sepet").sayac(adet);
        menuDugmeleri.get("bildirimler").sayac(yeni);
    }

    static void mobildenYenile(UygulamaVerisi veri) {
        javax.swing.SwingUtilities.invokeLater(() -> {
            for (var pencere : java.awt.Window.getWindows()) {
                if (pencere instanceof UygulamaPenceresi ekran && ekran.veri == veri && ekran.isShowing()) {
                    ekran.sayaclariGuncelle();
                    if (!java.util.Set.of("magaza", "profil", "destek", "operasyon", "canli").contains(ekran.acikSayfa))
                        ekran.sayfaAc(ekran.acikSayfa);
                }
            }
        });
    }

    void kaydet() {
        if (depo == null || SunumSaati.aktif()) return;
        try {
            depo.kaydet(veri);
        } catch (IOException hata) {
            JOptionPane.showMessageDialog(this,"Değişiklikler kaydedilemedi. " + hata.getMessage(),
                "Kayıt hatası",JOptionPane.ERROR_MESSAGE);
        }
    }

    String acikSayfa() { return acikSayfa; }

    boolean geciciOturum() { return depo == null || SunumSaati.aktif(); }

    void depoAc(Sube sube) {
        saha.subeSec(sube);
        sayfaAc("depo");
    }

    void adresGuncelle(String eski, String yeni) {
        magaza.adresGuncelle(eski, yeni);
    }

    String takipNo() { return seciliTakip; }
    String takipKodu() { return seciliTakipKodu; }

    void takipSec(String no, String kod) {
        seciliTakip = no;
        seciliTakipKodu = kod;
    }

    void takipAc(String numara) {
        takipSec(numara, "");
        sayfaAc("takip");
    }

    void sayfaAc(String sayfa) {
        if (SunumSaati.aktif()) setTitle("TK Kargo  ·  Sunum  ·  " + SunumSaati.tarih() + "  ·  Geçici oturum");
        sistem.bildirimleriKontrolEt(SunumSaati.simdi());
        sayaclariGuncelle();
        kaydet();
        if (sayfa.equals("cikis")) {
            new GirisPenceresi(veri, depo).setVisible(true);
            dispose();
            return;
        }
        if (!menuDugmeleri.containsKey(sayfa)) return;
        menuyuGuncelle(sayfa);
        if (!sayfa.equals("takip")) {
            takipSec("", "");
        }
        acikSayfa = sayfa;
        if ("bildirimler".equals(sayfa)) yaklasma.setVisible(false);
        icerik.removeAll();
        icerik.add(sayfaOlustur(sayfa), BorderLayout.CENTER);
        icerik.revalidate();
        icerik.repaint();
    }

    private void menuyuGuncelle(String sayfa) {
        for (Map.Entry<String, ModernDugme> kayit : menuDugmeleri.entrySet()) {
            boolean secili = kayit.getKey().equals(sayfa);
            kayit.getValue().setFont(ArayuzStili.yazi(14,secili ? Font.BOLD : Font.PLAIN));
            kayit.getValue().renkleriAyarla(secili ? ArayuzStili.SECILI : new Color(0,true),
                secili ? LACIVERT : ArayuzStili.MENU);
        }
    }

    private JPanel sayfaOlustur(String sayfa) {
        return switch (sayfa) {
            case "profil" -> hesap.profilSayfasi();
            case "destek" -> hesap.destekSayfasi();
            case "isletme" -> yonetim.isletmeSayfasi();
            case "gunluk" -> yonetim.gunlukSayfasi();
            case "raporlar" -> yonetim.raporSayfasi();
            case "siparisler" -> magaza.siparislerSayfasi();
            case "bildirimler" -> hesap.bildirimlerSayfasi();
            case "iadeler" -> magaza.iadelerSayfasi();
            case "sepet" -> magaza.sepetSayfasi();
            case "envanter" -> gonderi.envanterSayfasi();
            case "gonderiler" -> gonderi.gonderilerSayfasi();
            case "cuzdan" -> hesap.cuzdanSayfasi();
            case "takip" -> takip.takipSayfasi();
            case "gorevli" -> personel.gorevliSayfasi();
            case "depo" -> saha.depoSayfasi();
            case "kurye" -> saha.kuryeSayfasi();
            case "operasyon" -> operasyonSayfasi();
            case "canli" -> {
                var ekran=saha.sayfaIskeleti("Canlı operasyon haritası","Örnek akışta 6 saniye = 15 dakika    ·    Aracı izlemek için üzerine tıklayın.");
                ekran.add(new CanliHarita(veri,aktifHesap));
                yield ekran;
            }
            case "kullanicilar" -> yonetim.kullanicilarSayfasi();
            case "magaza" -> magaza.magazaSayfasi();
            default -> throw new IllegalArgumentException("Bilinmeyen sayfa: " + sayfa);
        };
    }

    private JPanel operasyonSayfasi(){
        var sayfa=saha.sayfaIskeleti("Operasyon","İşlem grubunu ve yapmak istediğiniz işlemi seçin.");
        sayfa.add(new OperasyonPaneli(()->new OperasyonMenu(veri,aktifHesap,depo),geri->{
            if(geri!=null){
                dispose();
                new GirisPenceresi(geri,depo).setVisible(true);
            }else{
                kaydet();sayaclariGuncelle();
                if(SunumSaati.aktif()) setTitle("TK Kargo · Geçici oturum · "+SunumSaati.tarih());
            }
        }));
        return sayfa;
    }

}
