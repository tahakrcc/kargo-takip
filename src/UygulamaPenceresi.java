import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;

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
    private static final Color ANA = ArayuzStili.ANA;
    private static final Color SOLUK = ArayuzStili.SOLUK;
    private final UygulamaVerisi veri;
    private final VeriDeposu depo;
    private final KargoSistemi sistem;
    private final HesapServisi hesapServisi;
    private final Hesap aktifHesap;
    private final Gorevli gorevli;
    private final JPanel icerik = new JPanel(new BorderLayout());
    private String acikSayfa;
    private int sonBildirimSayisi = -1;
    private Bildirim gosterilenYaklasma;
    private final ModernDugme yaklasma = new ModernDugme("", ANA, Color.WHITE);
    private final javax.swing.Timer gizle = new javax.swing.Timer(7000, e -> yaklasma.setVisible(false));
    private String seciliTakip = "";
    private String seciliTakipKodu = "";
    private String magazaAramasi = "";
    private boolean favoriler;
    private int donem;
    private int kargoFiltresi;
    private String teslimAdresi = "";
    private final Map<String, ModernDugme> menuDugmeleri = new LinkedHashMap<>();

    public UygulamaPenceresi(UygulamaVerisi veri, VeriDeposu depo, Hesap aktifHesap) {
        super("TK Mağaza | Kargo Takip");
        this.veri = veri;
        this.depo = depo;
        this.sistem = veri.getKargoSistemi();
        this.hesapServisi = veri.getHesapServisi();
        this.aktifHesap = aktifHesap;
        this.gorevli = aktifHesap.getRol() == HesapRolu.MUSTERI || aktifHesap.getRol() == HesapRolu.KURYE ? null : new Gorevli(aktifHesap.getAd(), aktifHesap.getTelefon());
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
        sayfaAc(aktifHesap.getRol() == HesapRolu.KURYE ? "kurye" : aktifHesap.getRol() == HesapRolu.MUSTERI ? "magaza" : "gorevli");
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
        JLabel marka = yazi("TK Kargo", 22, Font.BOLD, Color.WHITE);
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
        JLabel etiket = yazi(baslik, 11, Font.BOLD, new Color(0x9dbec3));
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
                seciliTakip = "";
                seciliTakipKodu = "";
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

    private void kaydet() {
        if (depo == null || SunumSaati.aktif()) return;
        try {
            depo.kaydet(veri);
        } catch (IOException hata) {
            JOptionPane.showMessageDialog(this,"Değişiklikler kaydedilemedi. " + hata.getMessage(),
                "Kayıt hatası",JOptionPane.ERROR_MESSAGE);
        }
    }

    private void sayfaAc(String sayfa) {
        if (SunumSaati.aktif()) setTitle("TK Kargo  ·  Sunum  ·  " + SunumSaati.tarih() + "  ·  Geçici oturum");
        sistem.bildirimleriKontrolEt(SunumSaati.simdi());
        sayaclariGuncelle();
        kaydet();
        if (sayfa.equals("cikis")) {
            new GirisPenceresi(veri, depo).setVisible(true);
            dispose();
            return;
        }
        if (!sayfa.equals("operasyon") && sayfa.equals("kurye") != (aktifHesap.getRol() == HesapRolu.KURYE)) return;
        if (aktifHesap.getRol() == HesapRolu.MUSTERI
                && (sayfa.equals("depo") || sayfa.equals("gorevli") || sayfa.equals("kullanicilar"))) return;
        if (aktifHesap.getRol() != HesapRolu.MUSTERI
                && (sayfa.equals("magaza") || sayfa.equals("siparisler") || sayfa.equals("bildirimler") || sayfa.equals("iadeler") || sayfa.equals("sepet")
                    || sayfa.equals("envanter") || sayfa.equals("gonderiler") || sayfa.equals("cuzdan"))) return;
        if (List.of("kullanicilar","isletme","raporlar","gunluk","canli").contains(sayfa) && aktifHesap.getRol() != HesapRolu.YONETICI) return;
        for (Map.Entry<String, ModernDugme> kayit : menuDugmeleri.entrySet()) {
            boolean secili = kayit.getKey().equals(sayfa);
            kayit.getValue().setFont(ArayuzStili.yazi(14,secili ? Font.BOLD : Font.PLAIN));
            kayit.getValue().renkleriAyarla(secili ? ArayuzStili.SECILI : new Color(0,true),
                secili ? LACIVERT : ArayuzStili.MENU);
        }
        if (!sayfa.equals("takip")) {
            seciliTakip = "";
            seciliTakipKodu = "";
        }
        acikSayfa = sayfa;
        if ("bildirimler".equals(sayfa)) yaklasma.setVisible(false);
        icerik.removeAll();
        JPanel panel = switch (sayfa) {
            case "profil" -> profilSayfasi();
            case "destek" -> destekSayfasi();
            case "isletme" -> isletmeSayfasi();
            case "gunluk" -> gunlukSayfasi();
            case "raporlar" -> raporSayfasi();
            case "siparisler" -> siparislerSayfasi();
            case "bildirimler" -> bildirimlerSayfasi();
            case "iadeler" -> iadelerSayfasi();
            case "sepet" -> sepetSayfasi();
            case "envanter" -> envanterSayfasi();
            case "gonderiler" -> gonderilerSayfasi();
            case "cuzdan" -> cuzdanSayfasi();
            case "takip" -> takipSayfasi();
            case "gorevli" -> gorevliSayfasi();
            case "depo" -> depoSayfasi();
            case "kurye" -> kuryeSayfasi();
            case "operasyon" -> operasyonSayfasi();
            case "canli" -> {
                var ekran=sayfaIskeleti("Canlı operasyon haritası","Örnek akışta 6 saniye = 15 dakika    ·    Aracı izlemek için üzerine tıklayın.");
                ekran.add(new CanliHarita(veri,aktifHesap));
                yield ekran;
            }
            case "kullanicilar" -> kullanicilarSayfasi();
            default -> magazaSayfasi();
        };
        icerik.add(panel, BorderLayout.CENTER);
        icerik.revalidate();
        icerik.repaint();
    }

    private JPanel yatay(int bosluk) {
        JPanel satir = new JPanel(new BorderLayout(bosluk,0));
        satir.setAlignmentX(LEFT_ALIGNMENT);
        satir.setOpaque(false);
        return satir;
    }

    private JPanel islemler(Component... ogeler) {
        JPanel grup = new JPanel(new FlowLayout(FlowLayout.LEFT,7,0));
        grup.setOpaque(false);
        grup.setAlignmentX(LEFT_ALIGNMENT);
        for (Component oge : ogeler) grup.add(oge);
        return grup;
    }

    private JButton git(String metin, String sayfa, boolean ana) {
        JButton buton = dugme(metin,ana);
        buton.addActionListener(e -> sayfaAc(sayfa));
        return buton;
    }

    private String para(int tutar) {
        return String.format(java.util.Locale.forLanguageTag("tr-TR"), "%,d TL", tutar);
    }

    private JPanel sayfaIskeleti(String baslik, String aciklama) {
        JPanel sayfa = new JPanel(new BorderLayout(0,19));
        sayfa.setBackground(ZEMIN);
        sayfa.setBorder(BorderFactory.createEmptyBorder(24,28,18,28));
        JPanel ust = yatay(15);
        JPanel basliklar = dikeyAlan();
        basliklar.add(yazi(baslik,29,Font.BOLD,LACIVERT));
        basliklar.add(Box.createVerticalStrut(5));
        basliklar.add(yazi(aciklama,14,Font.PLAIN,SOLUK));
        ust.add(basliklar,BorderLayout.CENTER);
        JPanel hesap = dikeyAlan();
        hesap.add(yazi(aktifHesap.getAd(),14,Font.BOLD,LACIVERT));
        hesap.add(Box.createVerticalStrut(4));
        hesap.add(yazi(aktifHesap.getRol().getBaslik(),12,Font.PLAIN,SOLUK));
        JPanel sag = islemler();
        if (aktifHesap.getRol() == HesapRolu.MUSTERI) {
            JButton bakiye = git(para(aktifHesap.getBakiye()),"cuzdan",false);
            bakiye.setIcon(new Simge("cuzdan",18));
            bakiye.setToolTipText("Cüzdanı aç");
            sag.add(bakiye);
            sag.add(Box.createHorizontalStrut(8));
        }
        sag.add(Rozet.avatar(aktifHesap.getAd()));
        sag.add(hesap);
        sag.setBorder(BorderFactory.createEmptyBorder(8,0,0,0));
        ust.add(sag,BorderLayout.EAST);
        sayfa.add(ust,BorderLayout.NORTH);
        return sayfa;
    }

    private JPanel bosDurum(String simge, String baslik, String aciklama, JButton islem) {
        JPanel panel = kart();
        panel.setLayout(new BorderLayout(18,0));
        panel.add(islemler(new Rozet(simge,ANA)),BorderLayout.WEST);
        JPanel bilgi = dikeyAlan();
        bilgi.add(yazi(baslik,17,Font.BOLD,LACIVERT));
        bilgi.add(Box.createVerticalStrut(6));
        bilgi.add(yazi(aciklama,13,Font.PLAIN,SOLUK));
        panel.add(bilgi,BorderLayout.CENTER);
        if (islem!=null) panel.add(islemler(islem),BorderLayout.EAST);
        return panel;
    }

    private JPanel magazaSayfasi() {
        JPanel sayfa = sayfaIskeleti("Mağaza","Ürünleri keşfedin ve sepetinize ekleyin.");
        JPanel alan = dikeyAlan();
        GirisTanitimPaneli afis = new GirisTanitimPaneli(true);
        afis.setAlignmentX(LEFT_ALIGNMENT);
        afis.setPreferredSize(new Dimension(700,164));
        afis.setMaximumSize(new Dimension(Integer.MAX_VALUE,164));
        afis.setBorder(BorderFactory.createEmptyBorder(16,26,14,20));
        JPanel mesaj = dikeyAlan();
        mesaj.add(yazi("MALATYA     /     ŞEHİR İÇİ TESLİMAT",12,Font.BOLD,ArayuzStili.ALTIN));
        mesaj.add(Box.createVerticalStrut(8));
        mesaj.add(yazi("Kargom nerede?",27,Font.BOLD,Color.WHITE));
        mesaj.add(Box.createVerticalStrut(6));
        mesaj.add(yazi("Gönderinizin konumunu ve teslimat sırasını görün.",14,Font.PLAIN,ArayuzStili.MENU));
        mesaj.add(Box.createVerticalStrut(10));
        JButton takip = new ModernDugme("Kargo takibi",Color.WHITE,LACIVERT);
        takip.addActionListener(e -> menuDugmeleri.get("takip").doClick());
        takip.setIcon(new Simge("ok",16));
        takip.setHorizontalTextPosition(SwingConstants.LEFT);
        mesaj.add(takip);
        afis.add(mesaj,BorderLayout.WEST);
        alan.add(afis);
        alan.add(Box.createVerticalStrut(16));
        JPanel araclar = yatay(10);
        JLabel baslik = yazi("",20,Font.BOLD,LACIVERT);
        araclar.add(baslik,BorderLayout.CENTER);
        JTextField arama = new JTextField(magazaAramasi,15) {
            protected void paintComponent(java.awt.Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty() && !isFocusOwner()) {
                    g.setColor(SOLUK);
                    g.drawString("Ürün ara",14,getHeight()/2+5);
                }
            }
        };
        ArayuzStili.alan(arama);
        arama.getAccessibleContext().setAccessibleName("Ürün ara");
        arama.setToolTipText("Ürün adına göre ara");
        JButton ara = dugme("Ara",false);
        ara.setIcon(new Simge("ara",17));
        ara.addActionListener(e -> {
            magazaAramasi = arama.getText().trim();
            sayfaAc("magaza");
        });
        arama.addActionListener(e -> ara.doClick());
        String sepetBasligi = !aktifHesap.sepetBosMu() && aktifHesap.getSepetKutusu().siniriAsiyor()
            ? "Sepeti düzenle" : "Sepetim   ·   " + para(sistem.sepetToplam(aktifHesap));
        JButton sepet = git(sepetBasligi,"sepet",true);
        sepet.setIcon(new Simge("sepet",17));
        JButton filtre = dugme(favoriler ? "Tümü" : "Favoriler",false);
        filtre.setIcon(new Simge(favoriler ? "favori" : "yildiz",16));
        filtre.addActionListener(e -> { favoriler = !favoriler; sayfaAc("magaza"); });
        araclar.add(islemler(arama,ara,filtre,sepet),BorderLayout.EAST);
        alan.add(araclar);
        alan.add(Box.createVerticalStrut(15));
        List<Urun> bulunanlar = sistem.urunAra(magazaAramasi);
        if (favoriler) bulunanlar = bulunanlar.stream().filter(aktifHesap.getFavoriler()::contains).toList();
        baslik.setText(favoriler ? "Favorilerim" : magazaAramasi.isEmpty() ? "Tüm ürünler" : "Arama sonuçları (" + bulunanlar.size() + ")");
        if (!magazaAramasi.isEmpty()) {
            JButton temizle = dugme("Aramayı temizle",false);
            temizle.addActionListener(e -> { magazaAramasi = ""; sayfaAc("magaza"); });
            alan.add(temizle);
            alan.add(Box.createVerticalStrut(10));
        }
        if (bulunanlar.isEmpty()) {
            alan.add(bosDurum("ara","Ürün bulunamadı",favoriler ? "Mağazada yıldızla işaretlediğiniz ürünler burada görünür." : "Ürün adını kısaltarak tekrar deneyin.",null));
        } else {
            JPanel urunler = new JPanel(new GridLayout(0,3,16,16));
            urunler.setAlignmentX(LEFT_ALIGNMENT);
            urunler.setOpaque(false);
            for (Urun urun : bulunanlar) urunler.add(urunKarti(urun));
            while (urunler.getComponentCount()%3 != 0) urunler.add(Box.createGlue());
            alan.add(urunler);
        }
        sayfa.add(kaydir(alan),BorderLayout.CENTER);
        return sayfa;
    }

    private JPanel urunKarti(Urun urun) {
        JPanel panel = kart();
        panel.setBorder(BorderFactory.createEmptyBorder(13,13,19,15));
        panel.setLayout(new BoxLayout(panel,BoxLayout.Y_AXIS));
        UrunGorseli resim = new UrunGorseli(urun.getId());
        resim.setPreferredSize(new Dimension(190,152));
        resim.setMaximumSize(new Dimension(Integer.MAX_VALUE,152));
        resim.setLayout(new FlowLayout(FlowLayout.RIGHT,9,9));
        boolean secili = aktifHesap.getFavoriler().contains(urun);
        JButton favori = new ModernDugme("",Color.WHITE,secili ? new Color(0xb54c0a) : LACIVERT);
        favori.setIcon(new Simge(secili ? "favori" : "yildiz",18));
        favori.setBorder(BorderFactory.createEmptyBorder(8,8,8,8));
        String ipucu = secili ? "Favorilerden çıkar" : "Favorilere ekle";
        favori.getAccessibleContext().setAccessibleName(urun.getAd() + " · " + ipucu);
        favori.setToolTipText(ipucu);
        favori.addActionListener(e -> { aktifHesap.favoriDegistir(urun); sayfaAc("magaza"); });
        resim.add(favori);
        resim.setAlignmentX(LEFT_ALIGNMENT);
        panel.add(resim);
        panel.add(Box.createVerticalStrut(12));
        JPanel ad = yatay(4);
        ad.add(yazi(urun.getAd(),18,Font.BOLD,LACIVERT),BorderLayout.CENTER);
        ad.add(yazi(para(urun.getFiyat()),17,Font.BOLD,ANA),BorderLayout.EAST);
        panel.add(ad);
        panel.add(Box.createVerticalStrut(7));
        panel.add(yazi(urun.getAciklama(),14,Font.PLAIN,SOLUK));
        panel.add(Box.createVerticalStrut(12));
        JPanel stok = yatay(6);
        boolean var = urun.getStok()>0;
        stok.add(new Rozet(var ? urun.getStok() + " adet" : "Tükendi",var ? ArayuzStili.YESIL : SOLUK,
            var ? ArayuzStili.ACIK : ZEMIN,22),BorderLayout.WEST);
        String kargo = para(sistem.tarife().hesapla(urun.getAgirlikKg(), urun.getKutu().paket(new StandartKargo())));
        var bilgi = yazi(agirlik(urun.getAgirlikKg()) + "   ·   Kargo " + kargo,13,Font.PLAIN,SOLUK);
        bilgi.setToolTipText(bilgi.getText());
        bilgi.setHorizontalAlignment(SwingConstants.RIGHT);
        stok.add(bilgi,BorderLayout.CENTER);
        panel.add(stok);
        panel.add(Box.createVerticalStrut(14));
        int adet = aktifHesap.getSepetKalemleri().stream().filter(k -> k.getUrun()==urun)
            .mapToInt(SepetKalemi::getAdet).sum();
        if (adet == 0) {
            JButton ekle = dugme(urun.getStok() == 0 ? "Tükendi" : "Sepete ekle",true);
            ekle.setEnabled(urun.getStok() > 0);
            ekle.setIcon(new Simge("sepet",17));
            ekle.setMaximumSize(new Dimension(Integer.MAX_VALUE,40));
            ekle.addActionListener(e -> adetDegistir(urun,1,"magaza"));
            panel.add(ekle);
        } else panel.add(adetSecici(urun,adet,"magaza"));
        return panel;
    }

    private String agirlik(double kg) {
        return String.format(java.util.Locale.forLanguageTag("tr-TR"),"%.1f kg",kg);
    }

    private JPanel adetSecici(Urun urun, int adet, String sayfa) {
        JPanel satir = yatay(6);
        JButton azalt = dugme("−",false);
        JButton artir = dugme("+",false);
        azalt.setToolTipText(adet==1 ? "Sepetten çıkar" : "Bir azalt");
        artir.setToolTipText("Bir artır");
        azalt.addActionListener(e -> adetDegistir(urun,adet-1,sayfa));
        artir.addActionListener(e -> adetDegistir(urun,adet+1,sayfa));
        artir.setEnabled(urun.aktifMi() && adet < Math.min(20,urun.getStok()));
        satir.add(azalt,BorderLayout.WEST);
        JLabel miktar = yazi(adet + " adet",14,Font.BOLD,ANA);
        miktar.setHorizontalAlignment(SwingConstants.CENTER);
        satir.add(miktar,BorderLayout.CENTER);
        satir.add(artir,BorderLayout.EAST);
        satir.setPreferredSize(new Dimension(168,40));
        satir.setMaximumSize(new Dimension(Integer.MAX_VALUE,40));
        return satir;
    }

    private void adetDegistir(Urun urun, int adet, String sayfa) {
        try {
            aktifHesap.sepetAdediAyarla(urun,adet);
            sayfaAc(sayfa);
        } catch (IllegalArgumentException | IllegalStateException hata) { hataGoster(hata); }
    }

    private JPanel sepetSayfasi() {
        JPanel sayfa = sayfaIskeleti("Sepetim","Miktarları düzenleyin ve teslimat adresinizi girin.");
        if (aktifHesap.sepetBosMu()) {
            teslimAdresi = "";
            sayfa.add(kaydir(bosDurum("sepet","Sepetiniz boş","Mağazadan ürün ekleyerek başlayın.",
                git("Mağazaya git","magaza",true))),BorderLayout.CENTER);
            return sayfa;
        }
        JPanel alan = yatay(16);
        JPanel liste = dikeyAlan();
        for (SepetKalemi kalem : aktifHesap.getSepetKalemleri()) {
            JPanel satir = kart();
            satir.setLayout(new BorderLayout(12,0));
            Urun urun = kalem.getUrun();
            UrunGorseli resim = new UrunGorseli(urun.getId());
            resim.setPreferredSize(new Dimension(78,82));
            satir.add(resim,BorderLayout.WEST);
            JPanel bilgi = dikeyAlan();
            bilgi.add(yazi(urun.getAd(),17,Font.BOLD,LACIVERT));
            bilgi.add(Box.createVerticalStrut(6));
            bilgi.add(yazi(para(urun.getFiyat()) + " / adet",13,Font.PLAIN,SOLUK));
            bilgi.add(Box.createVerticalStrut(7));
            bilgi.add(yazi(para(kalem.getTutar()),15,Font.BOLD,ANA));
            satir.add(bilgi,BorderLayout.CENTER);
            JPanel eylem = dikeyAlan();
            eylem.add(adetSecici(urun,kalem.getAdet(),"sepet"));
            JButton kaldir = dugme("Sepetten çıkar",false);
            kaldir.setMaximumSize(new Dimension(168,36));
            kaldir.addActionListener(e -> adetDegistir(urun,0,"sepet"));
            eylem.add(Box.createVerticalStrut(6));
            eylem.add(kaldir);
            satir.add(eylem,BorderLayout.EAST);
            liste.add(satir);
            liste.add(Box.createVerticalStrut(10));
        }
        liste.add(git("Alışverişe devam et","magaza",false));
        JPanel kalemler = yatay(0);
        kalemler.add(liste,BorderLayout.NORTH);
        alan.add(kalemler,BorderLayout.CENTER);
        JPanel ozet = kart();
        ozet.setLayout(new BoxLayout(ozet,BoxLayout.Y_AXIS));
        ozet.add(yazi("Sipariş özeti",20,Font.BOLD,LACIVERT));
        ozet.add(Box.createVerticalStrut(21));
        ozetSatiri(ozet,"Ürünler",para(aktifHesap.getSepetUrunTutari()));
        Kutu kutu = aktifHesap.getSepetKutusu();
        if (kutu.siniriAsiyor()) {
            ozet.add(yazi("30 desi aşıldı. Adedi azaltın.",13,Font.BOLD,new Color(0xb73545)));
            ozet.add(Box.createVerticalStrut(10));
        } else {
            ozetSatiri(ozet,"Kutu",kutu.toString());
            ozetSatiri(ozet,"Kargo  ·  "+agirlik(aktifHesap.getSepetAgirligi()),para(sistem.sepetKargo(aktifHesap)));
            ozetSatiri(ozet,"Tahmini toplam",para(sistem.sepetToplam(aktifHesap)));
        }
        ozetSatiri(ozet,"Cüzdan bakiyesi",para(aktifHesap.getBakiye()));
        ozet.add(Box.createVerticalStrut(13));
        ozet.add(yazi("Teslimat adresi",14,Font.BOLD,LACIVERT));
        ozet.add(Box.createVerticalStrut(9));
        String gecerli = teslimAdresi.isBlank() ? aktifHesap.sepetAdresi() : teslimAdresi;
        JTextArea adres = new JTextArea(gecerli.isBlank() ? "Adres seçilmedi" : gecerli,3,18);
        adres.setLineWrap(true);
        adres.setWrapStyleWord(true);
        adres.setEditable(false);
        adres.setOpaque(false);
        adres.setForeground(SOLUK);
        adres.setFont(ArayuzStili.yazi(13,Font.PLAIN));
        adres.setAlignmentX(LEFT_ALIGNMENT);
        adres.setMaximumSize(new Dimension(280,110));
        ozet.add(adres);
        JButton sec = dugme(gecerli.isBlank() ? "+  Adres ekle" : "Adres değiştir",false);
        sec.addActionListener(e -> {
            String yer = AdresFormu.sec(this,aktifHesap,gecerli);
            if (yer != null) {
                teslimAdresi = yer;
                sayfaAc("sepet");
            }
        });
        ozet.add(sec);
        ozet.add(Box.createVerticalStrut(16));
        JButton tamamla = dugme("Teslimat ve kupon  →",true);
        tamamla.setEnabled(!kutu.siniriAsiyor());
        tamamla.setMaximumSize(new Dimension(Integer.MAX_VALUE,43));
        tamamla.addActionListener(e -> sepettenSiparisVer());
        ozet.add(tamamla);
        JPanel yan = yatay(0);
        yan.add(ozet,BorderLayout.NORTH);
        yan.setPreferredSize(new Dimension(310,ozet.getPreferredSize().height));
        alan.add(yan,BorderLayout.EAST);
        sayfa.add(kaydir(alan),BorderLayout.CENTER);
        return sayfa;
    }

    private void ozetSatiri(JPanel panel,String ad,String deger) {
        JPanel satir = yatay(10);
        satir.add(yazi(ad,14,Font.PLAIN,SOLUK),BorderLayout.WEST);
        satir.add(yazi(deger,15,Font.BOLD,LACIVERT),BorderLayout.EAST);
        panel.add(satir);
        panel.add(Box.createVerticalStrut(12));
    }

    private void sepettenSiparisVer() {
        if (teslimAdresi.isBlank()) teslimAdresi = aktifHesap.sepetAdresi();
        if (teslimAdresi.isBlank()) {
            String yer = AdresFormu.sec(this,aktifHesap,"");
            if (yer == null) return;
            teslimAdresi = yer;
            sayfaAc("sepet");
        }
        PaketSecimi form = new PaketSecimi(sistem, aktifHesap.getSepetAgirligi(), aktifHesap.getSepetUrunTutari(),
            aktifHesap.getSepetKutusu(), aktifHesap);
        Paket paket = form.sec(this);
        if (paket == null) return;
        int indirim = sistem.yonetim().indirim(aktifHesap,form.kod(),aktifHesap.getSepetUrunTutari());
        int ucret = sistem.tarife().hesapla(aktifHesap.getSepetAgirligi(),paket);
        int toplam = aktifHesap.getSepetUrunTutari() + ucret - indirim;
        String ozet = aktifHesap.getAd() + "  ·  " + aktifHesap.getTelefon() + "\n" + teslimAdresi
            + "\n" + paket + "  ·  " + para(ucret) + "\nİndirim  " + para(indirim)
            + "\nCüzdanınızdan " + para(toplam) + " çekilecek.\n" + aktifHesap.bakiyeOzeti(toplam);
        if (JOptionPane.showConfirmDialog(this,ozet,"Siparişi onayla",
                JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)!=JOptionPane.OK_OPTION) return;
        try {
            sistem.sepettenSiparisOlustur(aktifHesap,teslimAdresi,paket,form.kod());
            teslimAdresi="";
            sayfaAc("siparisler");
        } catch (IllegalArgumentException | IllegalStateException hata) { hataGoster(hata); }
    }

    private JPanel siparislerSayfasi() {
        JPanel sayfa = sayfaIskeleti("Siparişlerim", "Sipariş durumu ve uygulama içi bildirimler.");
        JPanel liste = dikeyAlan();

        boolean var = false;
        for (Siparis siparis : sistem.getSiparisler(aktifHesap).reversed()) {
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
                bilgi.add(yazi("Takip no: " + siparis.getTakipNumarasi(), 13, Font.BOLD, ANA));
                JButton takip = dugme("Kargoyu takip et", true);
                takip.addActionListener(olay -> {
                    seciliTakip = siparis.getTakipNumarasi();
                    seciliTakipKodu = "";
                    sayfaAc("takip");
                });
                kart.add(islemler(takip), BorderLayout.EAST);
            }
            kart.add(bilgi, BorderLayout.CENTER);
            JButton tekrar = islem("Tekrar sepete ekle", "sepet", () -> { sistem.tekrarSepeteEkle(aktifHesap, siparis.getNumara()); teslimAdresi = ""; });
            JPanel eylem = islemler(tekrar);
            if ((siparis.getDurum() == SiparisDurumu.BEKLIYOR || siparis.getDurum() == SiparisDurumu.KABUL_EDILDI)
                    && sistem.iptalOlur(siparis.getTakipNumarasi())) eylem.add(iptal(siparis.getNumara(),"siparisler"));
            bilgi.add(yazi(siparis.getPaket() + "  ·  İndirim " + para(siparis.getIndirim()),13,Font.PLAIN,SOLUK));
            kart.add(eylem,BorderLayout.SOUTH);
            kart.setMaximumSize(new Dimension(1500, 185));
            liste.add(kart);
            liste.add(Box.createVerticalStrut(12));
        }
        if (!var) {
            liste.add(bosDurum("siparisler","Henüz siparişiniz yok","İlk siparişinizi mağazadan verebilirsiniz.",git("Mağazaya git","magaza",true)));
        }
        liste.add(Box.createVerticalStrut(24));
        int yeni = sistem.okunmamisBildirimSayisi(aktifHesap);
        if (yeni > 0) liste.add(git("Bildirimleri aç  (" + yeni + ")", "bildirimler", false));
        sayfa.add(kaydir(liste), BorderLayout.CENTER);
        return sayfa;
    }

    private boolean kodGonderiliyor;

    private void telefonAyari(JButton dugme) {
        if (aktifHesap.telefonBagli()) {
            if (JOptionPane.showConfirmDialog(this, "Telefonunuza kurye uyarıları gönderilmesini durdurmak istiyor musunuz?",
                    "Telefon bağlantısı", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                aktifHesap.telefonAyir();
                sayfaAc("bildirimler");
            }
            return;
        }
        if (kodGonderiliyor) return;
        var esleme = new TelefonBildirimi.Eslestirme(aktifHesap);
        var konu = new JTextField(esleme.konu());
        konu.setEditable(false);
        konu.setFont(new Font(Font.MONOSPACED, Font.BOLD, 17));
        konu.setForeground(ANA);
        var aciklama = new Object[]{
            "1. Telefonunuza ntfy uygulamasını yükleyin ve bildirimlere izin verin.",
            "2. ntfy.sh üzerinde aşağıdaki konuya abone olun. Konuyu gizli tutun.",
            konu,
            "3. Kodu gönderin ve telefonunuza gelen altı haneyi girin.",
            "ntfy.sh yalnızca bu konuyu, eşleştirme kodunu ve sıra mesajlarını alır."
        };
        if (JOptionPane.showOptionDialog(this, aciklama, "Telefonu bağla", JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE, null, new String[]{"Kodu gönder", "Vazgeç"}, "Kodu gönder") != 0) return;
        kodGonderiliyor = true;
        dugme.setEnabled(false);
        dugme.setText("Kod gönderiliyor…");
        new javax.swing.SwingWorker<Void, Void>() {
            protected Void doInBackground() throws Exception {
                esleme.kodGonder(new TelefonBildirimi.Ntfy());
                return null;
            }
            protected void done() {
                kodGonderiliyor = false;
                if (!isShowing()) return;
                try {
                    get();
                    for (int i = 3; i > 0; i--) {
                        String kod = JOptionPane.showInputDialog(UygulamaPenceresi.this,
                            i == 3 ? "ntfy bildirimindeki 6 haneli kodu girin. Kod 5 dakika geçerli."
                                : "Kod eşleşmedi. Kalan deneme hakkı " + i, "Telefonu doğrula", JOptionPane.PLAIN_MESSAGE);
                        if (kod == null) return;
                        if (esleme.dogrula(kod)) return;
                    }
                    JOptionPane.showMessageDialog(UygulamaPenceresi.this, "Kod doğrulanamadı. Yeniden eşleştirin.");
                } catch (java.util.concurrent.ExecutionException hata) {
                    JOptionPane.showMessageDialog(UygulamaPenceresi.this,
                        "Kod gönderilemedi. İnternet bağlantınızı kontrol edip yeniden deneyin.");
                } catch (InterruptedException hata) {
                    Thread.currentThread().interrupt();
                } finally {
                    if ("bildirimler".equals(acikSayfa)) sayfaAc("bildirimler");
                    else kaydet();
                }
            }
        }.execute();
    }

    private JPanel bildirimlerSayfasi() {
        JPanel sayfa = sayfaIskeleti("Bildirimlerim", sistem.okunmamisBildirimSayisi(aktifHesap) + " okunmamış bildirim");
        JPanel liste = dikeyAlan();
        boolean bagli = aktifHesap.telefonBagli();
        boolean sunum = SunumSaati.aktif() || depo == null;
        JButton telefon = dugme(kodGonderiliyor ? "Kod gönderiliyor…" : bagli ? "Bağlantıyı kes" : "Telefonu bağla", !bagli);
        telefon.setEnabled(!sunum && !kodGonderiliyor);
        telefon.addActionListener(e -> telefonAyari(telefon));
        liste.add(bosDurum("bildirimler", bagli ? "Telefon bildirimleri açık" : "Telefon bildirimleri",
            sunum ? "Telefon eşleştirmek için normal oturum açın."
                : "Önünüzde 3 teslimat kaldığında ve sıra size geldiğinde ntfy ile haber alın.", telefon));
        liste.add(Box.createVerticalStrut(14));
        JButton tumu = dugme("Tümünü okundu işaretle", false);
        tumu.setEnabled(sistem.okunmamisBildirimSayisi(aktifHesap)>0);
        tumu.addActionListener(olay -> { sistem.tumBildirimleriOku(aktifHesap); sayfaAc("bildirimler"); });
        liste.add(tumu);
        liste.add(Box.createVerticalStrut(15));
        List<Bildirim> bildirimler = sistem.bildirimleriGetir(aktifHesap);
        if (bildirimler.isEmpty()) {
            liste.add(bosDurum("bildirimler","Henüz bildirim yok","Sipariş ve teslimat güncellemeleri burada görünecek.",null));
        }
        for (int i = bildirimler.size() - 1; i >= 0; i--) {
            Bildirim bildirim = bildirimler.get(i);
            JPanel kart = kart();
            kart.setLayout(new BorderLayout(10,0));
            if (bildirim.oncekiTeslimat() != null) {
                kart.add(new Rozet("kurye",bildirim.okunduMu() ? SOLUK : ANA),BorderLayout.WEST);
            }
            JTextArea mesaj = new JTextArea((bildirim.okunduMu() ? "" : "●  ") + bildirim.getMesaj());
            mesaj.setEditable(false);
            mesaj.setOpaque(false);
            mesaj.setLineWrap(true);
            mesaj.setWrapStyleWord(true);
            mesaj.setFont(ArayuzStili.yazi(14,bildirim.okunduMu() ? Font.PLAIN : Font.BOLD));
            mesaj.setForeground(bildirim.oncekiTeslimat() != null && !bildirim.okunduMu()
                ? ArayuzStili.YESIL : LACIVERT);
            int metinEni = bildirim.oncekiTeslimat() == null ? 470 : 400;
            mesaj.setSize(metinEni,Short.MAX_VALUE);
            mesaj.setPreferredSize(new Dimension(metinEni,Math.max(40,mesaj.getPreferredSize().height)));
            kart.add(mesaj,BorderLayout.CENTER);
            JPanel sag = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
            sag.setOpaque(false);
            sag.add(yazi(bildirim.getZaman(), 11, Font.PLAIN, SOLUK));
            String no = sistem.bildirimTakipNo(aktifHesap,bildirim);
            if (no != null) {
                JButton takip = dugme("Takip",false);
                takip.addActionListener(e -> {
                    seciliTakip = no;
                    seciliTakipKodu = "";
                    sayfaAc("takip");
                });
                sag.add(takip);
            }
            if (!bildirim.okunduMu()) {
                JButton oku = dugme("Okundu", false);
                int sira = i + 1;
                oku.addActionListener(olay -> { sistem.bildirimiOku(aktifHesap, sira); sayfaAc("bildirimler"); });
                sag.add(oku);
            }
            kart.add(sag, BorderLayout.EAST);

            liste.add(kart);
            liste.add(Box.createVerticalStrut(8));
        }
        sayfa.add(kaydir(liste), BorderLayout.CENTER);
        return sayfa;
    }

    private JPanel cuzdanSayfasi() {
        JPanel sayfa = sayfaIskeleti("Cüzdanım", "Demo bakiye ve para hareketleri.");
        JPanel liste = dikeyAlan();
        JPanel bakiye = kart();
        bakiye.setBackground(LACIVERT);
        bakiye.setLayout(new BorderLayout(10,10));
        bakiye.add(yazi("KULLANILABİLİR BAKİYE",12,Font.BOLD,ArayuzStili.MENU),BorderLayout.NORTH);
        bakiye.add(yazi(para(aktifHesap.getBakiye()),30,Font.BOLD,Color.WHITE),BorderLayout.CENTER);
        bakiye.add(git("Mağazaya git","magaza",true),BorderLayout.EAST);
        liste.add(bakiye);
        liste.add(Box.createVerticalStrut(20));
        liste.add(yazi("Hareketler", 18, Font.BOLD, LACIVERT));
        liste.add(Box.createVerticalStrut(12));
        for (ParaHareketi hareket : aktifHesap.getParaHareketleri().reversed()) {
            JPanel satir = kart();
            satir.setLayout(new BorderLayout());
            satir.add(yazi(hareket.getAciklama() + "  ·  " + hareket.getZaman(), 13, Font.PLAIN, LACIVERT), BorderLayout.CENTER);
            satir.add(yazi((hareket.getTutar() > 0 ? "+" : "") + para(hareket.getTutar()),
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
        if (urunler.isEmpty()) liste.add(bosDurum("envanter","Envanteriniz boş","Teslim aldığınız ürünler burada görünecek.",git("Siparişlerim","siparisler",true)));
        for (Map.Entry<Urun, Integer> kayit : urunler.entrySet()) {
            JPanel satir = kart();
            satir.setLayout(new BorderLayout());
            Urun urun = kayit.getKey();
            satir.add(yazi(urun.getAd() + "  ·  " + kayit.getValue() + " adet  ·  "
                + urun.getAgirlikKg() + " kg/adet", 15, Font.BOLD, LACIVERT), BorderLayout.CENTER);
            JButton gonder = dugme("Kargo gönder", true);
            gonder.addActionListener(olay -> gonderiFormu(urun));
            satir.add(gonder, BorderLayout.EAST);
            satir.setMaximumSize(new Dimension(1500, 86));
            liste.add(satir);
            liste.add(Box.createVerticalStrut(10));
        }
        sayfa.add(kaydir(liste), BorderLayout.CENTER);
        return sayfa;
    }

    private void gonderiFormu(Urun urun) {
        int sinir = aktifHesap.gonderilebilirAdet(urun);
        if (sinir == 0) {
            JOptionPane.showMessageDialog(this,"Ürün paket sınırını aşıyor.");
            return;
        }
        IslemFormu form = new IslemFormu();
        var adet = form.sayi("Adet  ·  En fazla " + sinir,1,1,sinir);
        JTextField ad = form.metin("Alıcının kullanıcı adı","");
        JComboBox<String> odeme = new JComboBox<>(new String[]{"Ben ödeyeceğim","Alıcı ödeyecek"});
        form.ekle("Kargo ücreti",odeme);
        while (form.onay(this,urun.getAd() + "  ·  Adresi alıcı seçecek")) {
            try {
                Hesap alici = hesapServisi.musteriBul(ad.getText());
                if (alici == aktifHesap) throw new IllegalArgumentException("Kendinize kargo gönderemezsiniz.");
                if (JOptionPane.showConfirmDialog(this, alici.iletisimOzeti(), "Alıcı doğru mu?",
                        JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) continue;
                int miktar = (int) adet.getValue();
                boolean ben = odeme.getSelectedIndex() == 0;
                OdemeTipi tip = ben ? OdemeTipi.GONDERICI : OdemeTipi.ALICI;
                double kg = urun.getAgirlikKg() * miktar;
                Kutu kutu = urun.getKutu().cogalt(miktar);
                Paket paket = new PaketSecimi(sistem,kg,0,kutu,ben ? aktifHesap : null).sec(this);
                if (paket == null) continue;
                int ucret = sistem.tarife().hesapla(kg,paket);
                String ozet = urun.getAd() + " × " + miktar + " → " + alici.iletisimOzeti()
                    + "\nAdresi alıcı onaylayacak.\n" + paket + "\nKargo ücreti  " + ucret + " TL  ·  " + tip.getBaslik()
                    + (ben ? "\n" + aktifHesap.bakiyeOzeti(ucret) : "");
                if (JOptionPane.showConfirmDialog(this,ozet,"Gönderiyi onayla",
                        JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
                sistem.gonderiTalebiOlustur(aktifHesap,alici,urun,miktar,"",tip,paket);
                sayfaAc("gonderiler");
                return;
            } catch (IllegalArgumentException | IllegalStateException hata) { hataGoster(hata); }
        }
    }

    private JPanel gonderilerSayfasi() {
        JPanel sayfa = sayfaIskeleti("Gönderilerim", "Gönderilen ve gelen kargolar, alıcı onayı.");
        JPanel liste = dikeyAlan();
        List<GonderiTalebi> gonderiler = sistem.getGonderiler(aktifHesap);
        if (gonderiler.isEmpty()) liste.add(bosDurum("gonderiler","Henüz gönderiniz yok","Envanterden bir ürün seçerek kargo gönderebilirsiniz.",git("Envanterim","envanter",true)));
        for (GonderiTalebi talep : gonderiler) {
            JPanel satir = kart();
            satir.setLayout(new BorderLayout(12, 0));
            JPanel bilgi = dikeyAlan();
            String yon = talep.getGonderici() == aktifHesap ? "Gönderilen" : "Gelen";
            bilgi.add(yazi(talep.getNumara() + "  ·  " + yon + "  ·  " + talep.getUrunAdi()
                + " x" + talep.getAdet(), 15, Font.BOLD, LACIVERT));
            bilgi.add(Box.createVerticalStrut(5));
            bilgi.add(yazi(talep.getDurum().getBaslik() + "  ·  " + talep.getOdemeTipi().getBaslik()
                + "  ·  " + talep.getUcret() + " TL", 12, Font.PLAIN, SOLUK));
            if (talep.getAlici() == aktifHesap && !talep.getAdres().isBlank())
                bilgi.add(yazi(talep.getAdres(),12,Font.PLAIN,SOLUK));
            if (talep.getTakipNumarasi() != null) {
                bilgi.add(yazi("Takip no: " + talep.getTakipNumarasi(), 12, Font.PLAIN, ANA));
                JButton takip = dugme("Kargoyu takip et",true);
                takip.addActionListener(e -> {
                    seciliTakip = talep.getTakipNumarasi();
                    seciliTakipKodu = "";
                    sayfaAc("takip");
                });
                satir.add(islemler(takip),BorderLayout.EAST);
            }
            satir.add(bilgi, BorderLayout.CENTER);
            if (talep.getAlici() == aktifHesap && talep.getDurum() == GonderiDurumu.ALICI_ONAYI) {
                JPanel islemler = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
                islemler.setOpaque(false);
                JButton reddet = dugme("Reddet", false);
                reddet.addActionListener(olay -> {
                    try {
                        if (JOptionPane.showConfirmDialog(this,talep.getNumara() + " numaralı gönderiyi reddetmek istiyor musunuz?",
                                "Gönderi reddi",JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
                        sistem.aliciReddet(aktifHesap, talep.getNumara());
                        sayfaAc("gonderiler");
                    } catch (IllegalArgumentException | IllegalStateException hata) { hataGoster(hata); }
                });
                JButton onayla = dugme("Adres seç ve incele", true);
                onayla.addActionListener(olay -> {
                    try {
                        String yer = AdresFormu.sec(this,aktifHesap,aktifHesap.varsayilanAdres());
                        if (yer == null) return;
                        if (talep.getOdemeTipi() == OdemeTipi.ALICI && talep.getUcret() > aktifHesap.getBakiye()) {
                            JOptionPane.showMessageDialog(this,talep.onayOzeti(yer),"Yetersiz bakiye",JOptionPane.WARNING_MESSAGE);
                            return;
                        }
                        String soru = talep.getOdemeTipi() == OdemeTipi.ALICI ? "Onaylayıp ödemek istiyor musunuz?" : "Gönderiyi onaylıyor musunuz?";
                        if (JOptionPane.showConfirmDialog(this,talep.onayOzeti(yer),soru,JOptionPane.YES_NO_OPTION)
                                != JOptionPane.YES_OPTION) return;
                        sistem.aliciOnayla(aktifHesap,talep.getNumara(),yer);
                        sayfaAc("gonderiler");
                    } catch (IllegalArgumentException | IllegalStateException hata) { hataGoster(hata); }
                });
                islemler.add(reddet);
                islemler.add(onayla);
                satir.add(islemler, BorderLayout.EAST);
            }
            bilgi.add(yazi(talep.getPaket().toString(),12,Font.PLAIN,SOLUK));
            if (talep.getGonderici() == aktifHesap && talep.getDurum() != GonderiDurumu.REDDEDILDI
                    && talep.getDurum() != GonderiDurumu.IPTAL && sistem.iptalOlur(talep.getTakipNumarasi()))
                satir.add(islemler(iptal(talep.getNumara(),"gonderiler")),BorderLayout.SOUTH);
            satir.setMaximumSize(new Dimension(1500, 170));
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
        if (iadeler.isEmpty()) liste.add(bosDurum("iadeler","Henüz iade talebiniz yok","Teslim aldığınız siparişlerin iadesini buradan başlatabilirsiniz.",null));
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
        for (Siparis siparis : sistem.getSiparisler(aktifHesap).reversed()) {
            if (siparis.getTakipNumarasi() == null
                    || sistem.kargoBul(siparis.getTakipNumarasi()).getDurum() != KargoDurumu.TESLIM_EDILDI) continue;
            JPanel satir = kart();
            satir.setLayout(new BorderLayout());
            satir.add(yazi(siparis.getNumara() + "  ·  " + siparis.getOzet()
                + "  ·  " + siparis.getGenelToplam() + " TL", 14, Font.BOLD, LACIVERT), BorderLayout.CENTER);
            if (sistem.iadeUygun(siparis)) {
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
        JPanel fis = new JPanel(new BorderLayout(0,8));
        fis.add(new JLabel(new javax.swing.ImageIcon(KargoEtiketi.olustur(kargo.getTakipNumarasi()))),BorderLayout.NORTH);
        fis.add(new JScrollPane(alan));
        JOptionPane.showMessageDialog(this, fis, "Kargo fişi", JOptionPane.PLAIN_MESSAGE);
    }

    private void fisKaydet(Kargo kargo) {
        try {
            String metin = sistem.fisMetni(aktifHesap, kargo.getTakipNumarasi(), seciliTakipKodu);
            String yol = new KargoFisi().kaydet(kargo.getTakipNumarasi(), metin).toString();
            JOptionPane.showMessageDialog(this, "Fiş ve QR kodlu barkod etiketi kaydedildi (TXT ve PNG)\n" + yol);
        } catch (IOException | IllegalArgumentException hata) { hataGoster(hata); }
    }

    private JPanel takipSayfasi() {
        JPanel sayfa = sayfaIskeleti("Kargo takibi", "Takip numaranızı veya takip bağlantınızı girin.");
        JPanel alan = dikeyAlan();
        boolean musteri = aktifHesap.getRol() == HesapRolu.MUSTERI;
        JPanel arama = kart();
        arama.setLayout(new BorderLayout(12,0));
        JTextField numara = new JTextField(seciliTakip);
        JPasswordField kod = new JPasswordField(seciliTakipKodu,7);
        kod.setEchoChar('*');
        ArayuzStili.alan(numara);
        ArayuzStili.alan(kod);
        arama.add(yazi("Takip numarası",14,Font.BOLD,LACIVERT),BorderLayout.WEST);
        arama.add(numara,BorderLayout.CENTER);
        JButton ara = dugme("Kargoyu göster",true);
        arama.add(musteri ? islemler(yazi("Doğrulama kodu",13,Font.BOLD,LACIVERT),kod,ara) : ara, BorderLayout.EAST);
        ara.addActionListener(e -> {
            seciliTakip = numara.getText().trim();
            seciliTakipKodu = new String(kod.getPassword()).trim();
            if (seciliTakip.isBlank()) {
                numara.requestFocusInWindow();
                numara.setBorder(BorderFactory.createLineBorder(new Color(0xbf3e38),2));
                return;
            }
            sayfaAc("takip");
        });
        numara.addActionListener(e -> {
            if (musteri && kod.getPassword().length==0) kod.requestFocusInWindow();
            else ara.doClick();
        });
        kod.addActionListener(e -> ara.doClick());
        alan.add(arama);
        alan.add(Box.createVerticalStrut(14));
        Kargo bulunan = null;
        if (!seciliTakip.isBlank()) {
            try {
                String no = new TakipBaglantisi().numara(seciliTakip);
                if (musteri && seciliTakipKodu.isBlank()) {
                    alan.add(yazi("Gönderinizin 6 haneli doğrulama kodunu girin.",14,Font.BOLD,ANA));
                    SwingUtilities.invokeLater(kod::requestFocusInWindow);
                } else bulunan = sistem.kargoBul(aktifHesap,no,seciliTakipKodu);
            } catch (IllegalArgumentException hata) {
                alan.add(yazi(hata.getMessage() + " Tekrar deneyin.",14,Font.BOLD,new Color(0xb73545)));
                kod.setText("");
                SwingUtilities.invokeLater(() -> (musteri ? kod : numara).requestFocusInWindow());
            }
        }
        if (bulunan == null) {
            alan.add(Box.createVerticalStrut(18));
            alan.add(yazi(musteri ? "Kargolarım" : "Kayıtlı kargolar",19,Font.BOLD,LACIVERT));
            alan.add(Box.createVerticalStrut(12));
            List<Kargo> kayitlar = sistem.kargolariGetir(aktifHesap);
            if (kayitlar.isEmpty()) alan.add(bosDurum("takip","Henüz kargonuz yok",
                "Görevli siparişinizi kabul ettiğinde burada görünecek.",null));
            for (Kargo kayit : kayitlar.reversed()) {
                JPanel satir = kart();
                satir.setLayout(new BorderLayout(13,0));
                satir.add(new Rozet("envanter",ANA),BorderLayout.WEST);
                JPanel bilgi = dikeyAlan();
                bilgi.add(yazi(kayit.getIcerik(),16,Font.BOLD,LACIVERT));
                bilgi.add(Box.createVerticalStrut(7));
                bilgi.add(yazi(new TakipBaglantisi().olustur(kayit.getTakipNumarasi()),14,Font.PLAIN,SOLUK));
                satir.add(bilgi,BorderLayout.CENTER);
                JButton sec = dugme(musteri ? "Seç" : "İncele",true);
                sec.addActionListener(e -> {
                    seciliTakip = kayit.getTakipNumarasi();
                    seciliTakipKodu = "";
                    sayfaAc("takip");
                });
                JButton goster = dugme("Kodu göster",false);
                goster.addActionListener(e -> JOptionPane.showMessageDialog(this,
                    sistem.takipBilgisi(aktifHesap,kayit.getTakipNumarasi()),"Takip bilgileri",JOptionPane.PLAIN_MESSAGE));
                var durum = new Rozet(kayit.getGorunenDurum(),kayit.kapandiMi()?SOLUK:ArayuzStili.YESIL,
                    kayit.kapandiMi()?ZEMIN:new Color(0xe3f8ef),24);
                satir.add(musteri ? islemler(durum,goster,sec) : islemler(durum,sec), BorderLayout.EAST);
                alan.add(satir);
                alan.add(Box.createVerticalStrut(9));
            }
        } else {
            takipDetayi(alan,bulunan);
        }
        sayfa.add(kaydir(alan),BorderLayout.CENTER);
        return sayfa;
    }

    private void takipDetayi(JPanel alan, Kargo kargo) {
        var ozet=new TakipOzeti(sistem,kargo);
        alan.add(ozet);
        alan.add(Box.createVerticalStrut(12));
        var asama=kargo.getGorunenDurum();
        HaritaPaneli harita = new HaritaPaneli(sistem,kargo,null,()->{
            ozet.guncelle();
            if(!asama.equals(kargo.getGorunenDurum())) SwingUtilities.invokeLater(()->{
                if(alan.isShowing()) sayfaAc("takip");
            });
        });
        harita.setAlignmentX(LEFT_ALIGNMENT);
        Runnable boyutlandir=()->{
            int uygun=getContentPane().getHeight()-386-ozet.ekYukseklik();
            int yukseklik=Math.clamp(uygun,240,ozet.ekYukseklik()>0?332:370);
            if(harita.isPreferredSizeSet() && harita.getPreferredSize().height==yukseklik) return;
            harita.setPreferredSize(new Dimension(680,yukseklik));
            harita.setMaximumSize(new Dimension(Integer.MAX_VALUE,yukseklik));
            alan.revalidate();
        };
        boyutlandir.run();
        alan.addHierarchyBoundsListener(new java.awt.event.HierarchyBoundsAdapter(){
            public void ancestorResized(java.awt.event.HierarchyEvent e){boyutlandir.run();}
        });
        alan.add(harita);
        alan.add(Box.createVerticalStrut(12));
        JButton fis = dugme("Fişi göster",false);
        fis.addActionListener(e -> fisGoster(kargo));
        JButton kaydet = dugme("Fişi kaydet",false);
        kaydet.addActionListener(e -> fisKaydet(kargo));
        JButton diger = dugme("Kargo listesi",true);
        diger.addActionListener(e -> menuDugmeleri.get("takip").doClick());
        JPanel tuslar = islemler(diger,fis,kaydet);
        String no = kargo.getTakipNumarasi();
        if (!kargo.kapandiMi() && aktifHesap.getRol() != HesapRolu.MUSTERI) {
            if (sistem.elleKayit(kargo) && sistem.iptalOlur(no)) {
                tuslar.add(islem("İptal et","takip",() -> {
                    if (JOptionPane.showConfirmDialog(this,no + " iptal edilsin mi?","Kargo iptali",
                            JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION) sistem.kayitIptal(aktifHesap,no);
                }));
            }
            if (kargo.atanabilir()) tuslar.add(islem("Kurye ata","takip",() -> kuryeSec(kargo)));
        }
        if (aktifHesap.getRol() == HesapRolu.MUSTERI && aktifHesap.getTelefon().equals(kargo.getAlici().getTelefon())) {
            if (kargo.getDurum() == KargoDurumu.TESLIM_EDILDI && kargo.getPuan() == 0)
                tuslar.add(islem("Puan ver","takip",() -> {
                    IslemFormu form = new IslemFormu();
                    var puan = form.sayi("Teslimat puanı",5,1,5);
                    var yorum = form.metin("Yorum","");
                    if (form.onay(this,"Teslimatı değerlendir")) sistem.puanla(aktifHesap,no,(int)puan.getValue(),yorum.getText());
                }));
            if (kargo.getDurum().dagitimOncesi() && kargo.getTeslimatTercihi() == TeslimatTercihi.ADRESE)
                tuslar.add(islem("Randevu","takip",() -> randevu(no)));
        }
        alan.add(tuslar);
        alan.add(Box.createVerticalStrut(18));
        JPanel detay = kart();
        detay.setLayout(new BoxLayout(detay,BoxLayout.Y_AXIS));
        detay.add(yazi(kargo.getIcerik() + "   ·   " + agirlik(kargo.getAgirlikKg()) + "   ·   " + para(kargo.getUcret()),17,Font.BOLD,LACIVERT));
        detay.add(Box.createVerticalStrut(9));
        detay.add(yazi(kargo.getPaket().toString(),14,Font.BOLD,ANA));
        if (kargo.getKurye() != null) detay.add(yazi("Kurye   " + kargo.getKurye(),14,Font.PLAIN,LACIVERT));
        if(sistem.kasa().tutar(kargo)>0) detay.add(yazi("Teslimde ödeme · "+sistem.kasa().tutar(kargo)+" TL",14,Font.BOLD,ANA));
        if (kargo.getPuan() > 0) detay.add(yazi("★".repeat(kargo.getPuan()) + "    " + kargo.getYorum(),14,Font.BOLD,ArayuzStili.YESIL));
        detay.add(yazi("Teslimat tercihi   " + kargo.getTeslimatTercihi().getBaslik() + "    " + kargo.getSubeBeklemeBilgisi(),14,Font.PLAIN,SOLUK));
        if (kargo.getTeslimAlan()!=null) {
            detay.add(Box.createVerticalStrut(7));
            detay.add(yazi("Teslim alan   " + kargo.getTeslimAlan() + "    ·    Deneme sayısı   " + (kargo.getTeslimatDenemesi()+1),14,Font.PLAIN,SOLUK));
        }
        if (aktifHesap.getRol()==HesapRolu.MUSTERI && kargo.getAlici().getTelefon().equals(aktifHesap.getTelefon())
                && !sistem.iadeKargosuMu(kargo) && kargo.getDurum().dagitimOncesi()) {
            JPanel secenekler = islemler();
            for (TeslimatTercihi tercih : TeslimatTercihi.values()) {
                JButton sec = dugme(tercih.getBaslik(), kargo.getTeslimatTercihi()==tercih);
                sec.addActionListener(e -> {
                    try {
                        sistem.teslimatTercihiDegistir(aktifHesap,kargo.getTakipNumarasi(),seciliTakipKodu,tercih);
                        sayfaAc("takip");
                    } catch (IllegalArgumentException | IllegalStateException hata) { hataGoster(hata); }
                });
                secenekler.add(sec);
            }
            detay.add(Box.createVerticalStrut(14));
            detay.add(secenekler);
        }
        alan.add(detay);
        alan.add(Box.createVerticalStrut(18));
        alan.add(yazi("Hareket geçmişi",19,Font.BOLD,LACIVERT));
        for (KargoHareketi h : kargo.getHareketler().reversed()) {
            alan.add(Box.createVerticalStrut(9));
            JPanel satir = kart();
            satir.setLayout(new BorderLayout(12,8));
            satir.add(yazi(h.getKonum() + "   ·   " + h.getDurum().getBaslik(),14,Font.BOLD,LACIVERT),BorderLayout.CENTER);
            satir.add(yazi(h.getZaman(),13,Font.PLAIN,SOLUK),BorderLayout.EAST);
            satir.add(yazi(h.getAciklama(),13,Font.PLAIN,SOLUK),BorderLayout.SOUTH);
            alan.add(satir);
        }
    }

    private JPanel istatistik(String etiket, long adet, String simge, Color renk) {
        JPanel kart = kart();
        kart.setLayout(new BorderLayout(10,7));
        JPanel deger = dikeyAlan();
        deger.add(yazi(etiket,14,Font.BOLD,SOLUK));
        deger.add(Box.createVerticalStrut(4));
        deger.add(yazi(Long.toString(adet),30,Font.BOLD,LACIVERT));
        kart.add(deger,BorderLayout.CENTER);
        var ikon = new Rozet(simge,renk);
        ikon.setBorder(BorderFactory.createEmptyBorder(13,13,13,13));
        kart.add(islemler(ikon), BorderLayout.WEST);
        return kart;
    }

    private void sunumGunuSec() {
        IslemFormu form = new IslemFormu();
        var gun = form.sayi("İlerlenecek gün",1,1,30);
        String aciklama = "Teslimat kodu girilmezse ertesi gün kargo şubeye geçer.\n"
            + "Üç gün alınmazsa iadeye çıkar, ertesi gün göndericiye döner.\n\n"
            + "Sunumda yapılan değişiklikler uygulama kapanınca silinir.";
        if (JOptionPane.showConfirmDialog(this,new Object[]{aciklama,form},"Gün ilerlet  ·  " + SunumSaati.tarih(),
                JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        try {
            gun.commitEdit();
            var sonuc = sistem.gunIlerlet(aktifHesap,(int)gun.getValue());
            kargoFiltresi = 0;
            sayfaAc("gorevli");
            JTextArea metin = new JTextArea(String.join("\n\n",sonuc),Math.min(15,sonuc.size()*2),50);
            metin.setEditable(false);
            metin.setLineWrap(true);
            metin.setWrapStyleWord(true);
            metin.setFont(ArayuzStili.yazi(14,Font.PLAIN));
            metin.setForeground(LACIVERT);
            metin.setBorder(BorderFactory.createEmptyBorder(12,14,12,14));
            metin.setCaretPosition(0);
            JOptionPane.showMessageDialog(this,new JScrollPane(metin),"Gün sonu  ·  " + SunumSaati.tarih(),
                JOptionPane.PLAIN_MESSAGE);
        } catch (java.text.ParseException hata) {
            JOptionPane.showMessageDialog(this,"1 ile 30 arasında gün seçin.");
        } catch (IllegalArgumentException | IllegalStateException hata) { hataGoster(hata); }
    }

    private Sube seciliSube = Sube.MERKEZ;
    private DepoIslemi depoIslemi = DepoIslemi.VARIS;

    private JPanel sayilar(String a, long x, String b, long y, String c, long z) {
        JPanel ozet = new JPanel(new GridLayout(1,3,12,0));
        ozet.setOpaque(false);
        ozet.setAlignmentX(LEFT_ALIGNMENT);
        ozet.add(istatistik(a,x,"envanter",ArayuzStili.MAVI));
        ozet.add(istatistik(b,y,"takip",ArayuzStili.YESIL));
        ozet.add(istatistik(c,z,"gonderiler",new Color(0xa65b14)));
        return ozet;
    }

    private JPanel depoSayfasi() {
        Depo depo = sistem.depo(aktifHesap,seciliSube);
        JPanel sayfa = sayfaIskeleti("Şube ve depo",seciliSube.il()+"   /   " + seciliSube + " şubesi   ·   "
            + String.format("%.2f kg",depo.agirlik()) + " depoda");
        JPanel liste = dikeyAlan();
        liste.add(sayilar("Depodaki paketler",depo.stok().size(),"Yoldaki paketler",depo.gelen().size(),
            "Kurye zimmetinde",depo.sahada().size()));
        liste.add(Box.createVerticalStrut(18));
        JPanel araclar = islemler();
        JComboBox<Sube> subeler = new JComboBox<>(Sube.values());
        subeler.setSelectedItem(seciliSube);
        subeler.addActionListener(e -> {
            seciliSube = (Sube) subeler.getSelectedItem();
            sayfaAc("depo");
        });
        JComboBox<DepoIslemi> tur = new JComboBox<>(DepoIslemi.values());
        tur.setSelectedItem(depoIslemi);
        tur.addActionListener(e -> depoIslemi = (DepoIslemi) tur.getSelectedItem());
        JTextField no = new JTextField(12);
        ArayuzStili.alan(no);
        JButton uygula = anaIslem("Uygula","depo",() -> sistem.depoIslemi(aktifHesap,seciliSube,no.getText(),depoIslemi));
        no.addActionListener(e -> uygula.doClick());
        araclar.add(subeler);
        araclar.add(tur);
        araclar.add(yazi("Takip no / barkod",13,Font.BOLD,SOLUK));
        araclar.add(no);
        araclar.add(uygula);
        araclar.add(islem("Geçmiş","depo",() -> zimmetGoster(sistem.kargoBul(new TakipBaglantisi().numara(no.getText())))));
        JPanel tarama = kart();
        tarama.setLayout(new BorderLayout());
        tarama.setBorder(BorderFactory.createEmptyBorder(12,9,17,9));
        tarama.add(araclar);
        liste.add(tarama);
        if (depo.stok().isEmpty() && depo.gelen().isEmpty() && depo.sahada().isEmpty()) {
            liste.add(Box.createVerticalStrut(18));
            liste.add(bosDurum("depo","Şubede aktif paket yok","Başka bir şube seçebilir veya yeni bir kargo kabul edebilirsiniz.",null));
        }
        depoGrubu(liste,"Şubeye gelenler",depo.gelen());
        depoGrubu(liste,"Depodaki paketler",depo.stok());
        depoGrubu(liste,"Kurye zimmetinde",depo.sahada());
        depoGrubu(liste,"Kabul bekleyen kayıtlar",sistem.kargolariGetir().stream()
            .filter(k -> k.getDurum() == KargoDurumu.HAZIRLANIYOR).toList());
        sayfa.add(kaydir(liste));
        return sayfa;
    }

    private void depoGrubu(JPanel liste, String baslik, List<Kargo> kargolar) {
        if (kargolar.isEmpty()) return;
        baslikEkle(liste,baslik + "   ·   " + kargolar.size());
        for (Kargo k : kargolar) {
            String no = k.getTakipNumarasi();
            var tuslar = new java.util.ArrayList<JButton>();
            DepoIslemi beklenen = DepoIslemi.beklenen(k);
            if (beklenen != null) tuslar.add(anaIslem(beklenen.toString(),"depo",() ->
                sistem.depoIslemi(aktifHesap,seciliSube,no,beklenen)));
            if (k.getTeslimatTercihi() == TeslimatTercihi.SUBEDEN && k.getDurum() == KargoDurumu.DAGITIMDA)
                tuslar.add(git("Görevli paneli","gorevli",false));
            if (k.getDurum() == KargoDurumu.VARIS_SUBESINDE)
                tuslar.add(islem(k.getKurye() == null ? "Kurye ata" : "Değiştir","depo",() -> kuryeSec(k)));
            tuslar.add(islem("Geçmiş","depo",() -> zimmetGoster(k)));
            simgeliSatir(liste,"depo",no + "   ·   " + k.getGorunenDurum(),k.cikisSubesi() + " → " + k.varisSubesi()
                + "    ·    " + k.getAgirlikKg() + " kg" + (k.getKurye() == null ? "" : "    ·    " + k.getKurye()),
                tuslar.toArray(JButton[]::new));
        }
    }

    private void zimmetGoster(Kargo k) {
        JTextArea alan = new JTextArea(13,54);
        alan.setEditable(false);
        alan.setLineWrap(true);
        alan.setWrapStyleWord(true);
        if (k.zimmetler().isEmpty()) alan.setText("Zimmet hareketi yok.");
        for (Zimmet z : k.zimmetler().reversed()) alan.append(z + "\n\n");
        alan.setCaretPosition(0);
        JOptionPane.showMessageDialog(this,new JScrollPane(alan),k.getTakipNumarasi()+"  ·  Zimmet geçmişi",
            JOptionPane.PLAIN_MESSAGE);
    }

    private void kuryeSec(Kargo k) {
        var ekip = sistem.yonetim().ekip(aktifHesap).stream().filter(t -> hesapServisi.kuryeHesabi(t) != null
            && sistem.filo().uygun(t) && !t.equals(k.getKurye())).toList();
        if (ekip.isEmpty()) throw new IllegalStateException("Hesabı açık ve mesai içinde başka bir kurye gerekli.");
        Kurye oneri = sistem.dagitim().oner(aktifHesap,k);
        Object secilen = JOptionPane.showInputDialog(this,k.getTakipNumarasi() + "  ·  " + k.varisSubesi()
            + " şubesi","Dağıtım ekibi",JOptionPane.PLAIN_MESSAGE,null,ekip.toArray(),
            ekip.contains(oneri) ? oneri : ekip.getFirst());
        if (secilen != null) sistem.kuryeAta(aktifHesap,k.getTakipNumarasi(),(Kurye)secilen);
    }

    private JPanel kuryeSayfasi() {
        Kurye kurye = aktifHesap.getKurye();
        JPanel sayfa = sayfaIskeleti("Kurye paneli",kurye.arac() + "    ·    " + kurye.plaka());
        JPanel liste = dikeyAlan();
        var rota=KuryeRotasi.olustur(sistem,aktifHesap);
        int sahada=rota.duraklar().size();
        long basarisiz=rota.duraklar().stream().filter(d->d.sira()==0).count();
        liste.add(sayilar("Atanan paketler",sahada+rota.atananlar().size(),"Zimmetimde",sahada,"Teslim edilemedi",basarisiz));
        liste.add(Box.createVerticalStrut(10));
        var tarama=yatay(12);
        var baslik=yazi("Dağıtım rotam",20,Font.BOLD,LACIVERT);
        baslik.setIcon(new Simge("canli",21));
        baslik.setIconTextGap(9);
        tarama.add(baslik,BorderLayout.WEST);
        JTextField no=new JTextField(13);
        ArayuzStili.alan(no);
        var etiket=yazi("Takip no / barkod",13,Font.BOLD,SOLUK);
        etiket.setLabelFor(no);
        JButton al=anaIslem("Zimmete al","kurye",()->sistem.zimmetAl(aktifHesap,no.getText()));
        no.addActionListener(e->al.doClick());
        tarama.add(islemler(etiket,no,al),BorderLayout.EAST);
        liste.add(tarama);
        liste.add(Box.createVerticalStrut(12));

        var detay=dikeyAlan();
        var alan=yatay(12);
        int h=Math.clamp(getContentPane().getHeight()-415,292,422);
        alan.setPreferredSize(new Dimension(740,h));
        alan.setMaximumSize(new Dimension(Integer.MAX_VALUE,h));
        var isaretler=new KuryeIsaretleri(rota);
        var asamalar=rota.atananlar().stream().map(Kargo::getDurum).toList();
        var harita=new HaritaPaneli(sistem,isaretler,()->{
            if(rota.equals(KuryeRotasi.olustur(sistem,aktifHesap)) &&
                asamalar.equals(rota.atananlar().stream().map(Kargo::getDurum).toList())) return;
            SwingUtilities.invokeLater(()->{
                if(alan.isShowing()) sayfaAc("kurye");
            });
        });
        var duraklar=new KuryeDurakListesi(rota,harita);
        isaretler.secildiginde(d->{
            duraklar.sec(d);
            detay.removeAll();
            kuryePaketi(detay,d.kargo(),d.sira()==0?"":d.sira()+". durak    ·    ");
            detay.revalidate();
            detay.repaint();
        });
        alan.add(harita);
        alan.add(duraklar,BorderLayout.EAST);
        liste.add(alan);
        liste.add(Box.createVerticalStrut(12));
        liste.add(detay);
        if(sahada>0) isaretler.sec(rota.duraklar().getFirst());
        if(!rota.atananlar().isEmpty()) {
            baslikEkle(liste,"Zimmet bekleyenler   ·   "+rota.atananlar().size());
            for(var k:rota.atananlar()) kuryePaketi(liste,k,k.varisSubesi()+" şubesi   ·   ");
        }
        sayfa.add(kaydir(liste));
        return sayfa;
    }

    private void kuryePaketi(JPanel liste,Kargo k,String baslik) {
        String takip = k.getTakipNumarasi();
        var tuslar = new java.util.ArrayList<JButton>();
        if (k.getDurum() == KargoDurumu.VARIS_SUBESINDE) {
            tuslar.add(anaIslem("Zimmete al","kurye",() -> sistem.zimmetAl(aktifHesap,takip)));
        } else if (k.teslimatBasarisizMi() && k.getTeslimatDenemesi() < 2) {
            tuslar.add(islem("Yeniden dağıt","kurye",() -> sistem.kuryeYenidenDene(aktifHesap,takip)));
        } else if (k.zimmetli() && !k.teslimatBasarisizMi()) {
            tuslar.add(islem("Teslim edilemedi","kurye",() -> {
                String neden = JOptionPane.showInputDialog(this,"Teslim edilememe nedeni");
                if (neden != null) sistem.kuryeTeslimEdemedi(aktifHesap,takip,neden);
            }));
            JButton teslim = anaIslem("Teslim et","kurye",() -> kuryeTeslimFormu(k));
            teslim.setIcon(new Simge("envanter",17));
            tuslar.add(teslim);
        }
        simgeliSatir(liste,"kurye",baslik + takip + "   ·   " + k.kuryeDurumu(),
            k.getAlici().getAd() + "   ·   " + k.getAlici().getTelefon() + "   ·   " + k.getAgirlikKg()
            + " kg\n" + k.getAlici().getAdres() + "\n" + sistem.dagitim().sira(k)+" · "+sistem.dagitim().bilgi(k)+" · Tahsilat "+sistem.kasa().tutar(k)+" TL",tuslar.toArray(JButton[]::new));
    }

    private void kuryeTeslimFormu(Kargo k) {
        IslemFormu form = new IslemFormu();
        JTextField kod = sistem.iadeKargosuMu(k) ? null : form.metin("Teslimat kodu","");
        JTextField ad = form.metin("Teslim alan kişi",k.getAlici().getAd());
        if (form.onay(this,k.getTakipNumarasi() + "  ·  Teslim et"))
            sistem.kuryeTeslimEt(aktifHesap,k.getTakipNumarasi(),kod == null ? null : kod.getText().strip(),ad.getText());
    }

    private void kuryeHesabiAc(Kurye k) {
        IslemFormu form = new IslemFormu();
        var ad = form.metin("Kullanıcı adı","");
        var tel = form.metin("Telefon","");
        JPasswordField parola = new JPasswordField(18);
        form.ekle("Parola",parola);
        if (form.onay(this,k.ad() + "  ·  Kurye hesabı"))
            hesapServisi.kuryeHesabiAc(aktifHesap,sistem,k,ad.getText(),new String(parola.getPassword()),tel.getText());
    }

    private JPanel gorevliSayfasi() {
        JPanel sayfa = sayfaIskeleti("Görevli Paneli", "Siparişleri kabul et ve kargoların durumunu güncelle.");
        JPanel liste = dikeyAlan();
        long siparisSayisi = sistem.getSiparisler().stream().filter(s -> s.getDurum()==SiparisDurumu.BEKLIYOR).count();
        long gonderiSayisi = sistem.getGonderiler().stream().filter(g -> g.getDurum()==GonderiDurumu.GOREVLI_ONAYI).count();
        long iadeSayisi = sistem.getIadeler().stream().filter(i -> i.getDurum()==IadeDurumu.BEKLIYOR).count();
        long teslim = sistem.kargolariGetir().stream().filter(k -> k.getDurum()==KargoDurumu.TESLIM_EDILDI).count();
        JPanel ozet = new JPanel(new GridLayout(1,3,12,0));
        ozet.setOpaque(false);
        ozet.setAlignmentX(LEFT_ALIGNMENT);
        ozet.add(istatistik("Onay bekleyen",siparisSayisi+gonderiSayisi+iadeSayisi,"siparisler",new Color(0xa65b14)));
        ozet.add(istatistik("Yoldaki kargolar",sistem.kargolariGetir().stream().filter(k -> !k.kapandiMi()).count(),"takip",ArayuzStili.MAVI));
        ozet.add(istatistik("Teslim edilen",teslim,"envanter",ArayuzStili.YESIL));
        liste.add(ozet);
        liste.add(Box.createVerticalStrut(14));
        if (aktifHesap.getRol() == HesapRolu.YONETICI) {
            JButton ileri = dugme("Gün ilerlet",true);
            ileri.addActionListener(e -> sunumGunuSec());
            String bilgi = SunumSaati.aktif() ? "Geçici oturum açık. Değişiklikler kaydedilmez."
                : "Teslimat ve iade sürelerini geçici bir oturumda dene.";
            var afis = new GirisTanitimPaneli(true);
            afis.setAlignmentX(LEFT_ALIGNMENT);
            afis.setBorder(BorderFactory.createEmptyBorder(20,25,18,20));
            var yazi = dikeyAlan();
            yazi.add(yazi("Sunum   ·   " + SunumSaati.tarih(),19,Font.BOLD,Color.WHITE));
            yazi.add(Box.createVerticalStrut(7));
            yazi.add(yazi(bilgi,14,Font.PLAIN,ArayuzStili.MENU));
            yazi.add(Box.createVerticalStrut(14));
            var harita = git("Canlı harita","canli",false);
            harita.setIcon(new Simge("canli",18));
            yazi.add(islemler(harita,ileri));
            afis.add(yazi,BorderLayout.WEST);
            liste.add(afis);
        }
        if (siparisSayisi>0) liste.add(yazi("Onay bekleyen siparişler", 20, Font.BOLD, LACIVERT));
        liste.add(Box.createVerticalStrut(14));

        for (Siparis siparis : sistem.getSiparisler()) {
            if (siparis.getDurum() != SiparisDurumu.BEKLIYOR) {
                continue;
            }

            JPanel kart = kart();
            kart.setLayout(new BorderLayout(15, 0));
            JPanel bilgi = dikeyAlan();
            bilgi.add(yazi(siparis.getNumara() + "  ·  " + siparis.getOzet(), 16, Font.BOLD, LACIVERT));
            bilgi.add(Box.createVerticalStrut(5));
            bilgi.add(yazi(siparis.getPaket() + "  ·  " + para(siparis.getKargoUcreti()),12,Font.BOLD,ANA));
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
        if (gonderiSayisi>0) {
            liste.add(yazi("Müşteri gönderi talepleri", 20, Font.BOLD, LACIVERT));
            liste.add(Box.createVerticalStrut(14));
        }
        for (GonderiTalebi talep : sistem.getGonderiler()) {
            if (talep.getDurum() != GonderiDurumu.GOREVLI_ONAYI) continue;

            JPanel satir = kart();
            satir.setLayout(new BorderLayout(12, 0));
            JPanel bilgiler = dikeyAlan();
            bilgiler.add(yazi(talep.getNumara() + "  ·  " + talep.getGonderici().getAd()
                + " → " + talep.getAlici().getAd() + "  ·  " + talep.getUrunAdi()
                + " x" + talep.getAdet(), 13, Font.BOLD, LACIVERT));
            bilgiler.add(yazi(talep.getAdres(),12,Font.PLAIN,SOLUK));
            satir.add(bilgiler,BorderLayout.CENTER);
            satir.add(yazi(talep.getPaket() + "  ·  " + para(talep.getUcret()),12,Font.BOLD,ANA), BorderLayout.SOUTH);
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
            satir.setMaximumSize(new Dimension(1500, 112));
            liste.add(satir);
            liste.add(Box.createVerticalStrut(9));
        }
        if (iadeSayisi>0) {
            liste.add(yazi("İade talepleri", 20, Font.BOLD, LACIVERT));
            liste.add(Box.createVerticalStrut(14));
        }
        for (IadeTalebi iade : sistem.getIadeler()) {
            if (iade.getDurum() != IadeDurumu.BEKLIYOR) continue;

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
        JPanel baslik = yatay(8);
        baslik.add(yazi("Kargolar",21,Font.BOLD,LACIVERT),BorderLayout.WEST);
        JButton yeni = dugme("+  Yeni kargo",true);
        yeni.addActionListener(e -> {
            if (new KargoKayitFormu(hesapServisi, aktifHesap).goster(this,sistem,gorevli)!=null) {
                kargoFiltresi=0;
                sayfaAc("gorevli");
            }
        });
        JComboBox<String> filtre = new JComboBox<>(new String[]{"Tümü","Devam edenler","Teslim edilenler","Teslim edilemeyenler","İptal edilenler"});
        filtre.setSelectedIndex(kargoFiltresi);
        filtre.addActionListener(e -> {
            kargoFiltresi = filtre.getSelectedIndex();
            sayfaAc("gorevli");
        });
        baslik.add(islemler(filtre,yeni),BorderLayout.EAST);
        liste.add(baslik);
        liste.add(Box.createVerticalStrut(14));
        int gosterilen=0;
        for (Kargo kargo : sistem.kargolariGetir().reversed()) {
            boolean tamam = kargo.getDurum()==KargoDurumu.TESLIM_EDILDI;
            if ((kargoFiltresi==1 && kargo.kapandiMi()) || (kargoFiltresi==2 && !tamam)
                    || (kargoFiltresi==3 && !kargo.teslimatBasarisizMi())
                    || (kargoFiltresi==4 && kargo.getDurum()!=KargoDurumu.IPTAL)) continue;
            gosterilen++;
            JPanel kart = kart();
            kart.setLayout(new BorderLayout(15, 0));
            JPanel bilgi = dikeyAlan();
            Color durumRengi = kargo.teslimatBasarisizMi() ? new Color(0xa54a1a)
                : tamam ? ArayuzStili.YESIL : kargo.kapandiMi() ? SOLUK : ArayuzStili.MAVI;
            String simge = kargo.zimmetli() ? "kurye" : kargo.getDurum()==KargoDurumu.TRANSFERDE ? "gonderiler" : "envanter";
            kart.add(islemler(new Rozet(simge,durumRengi)),BorderLayout.WEST);
            bilgi.add(yazi(kargo.getTakipNumarasi() + "  ·  " + kargo.getAlici().getAd(), 15, Font.BOLD, LACIVERT));
            bilgi.add(Box.createVerticalStrut(5));
            bilgi.add(yazi(kargo.getGorunenDurum() + "  ·  "
                + sistem.getRota(kargo).get(kargo.getKonumSirasi()).getAd(), 12, Font.PLAIN, SOLUK));
            if (!kargo.getSubeBeklemeBilgisi().isEmpty())
                bilgi.add(yazi(kargo.getSubeBeklemeBilgisi(),12,Font.BOLD,ANA));
            else if (!kargo.kapandiMi()) bilgi.add(yazi(kargo.getTahminiTeslimat() + "  ·  "
                + kargo.sorumlu(),12,Font.BOLD,ANA));
            kart.add(bilgi, BorderLayout.CENTER);
            JButton izle = dugme("Takip",false);
            izle.addActionListener(e -> {
                seciliTakip = kargo.getTakipNumarasi();
                seciliTakipKodu = "";
                sayfaAc("takip");
            });
            if (kargo.getDurum() == KargoDurumu.VARIS_SUBESINDE ||
                    kargo.teslimatBasarisizMi() && kargo.getTeslimatDenemesi() >= 2) {
                JButton depo = dugme("Depoya git",true);
                depo.addActionListener(e -> { seciliSube = kargo.varisSubesi(); sayfaAc("depo"); });
                kart.add(islemler(izle,depo),BorderLayout.EAST);
            } else if (!kargo.kapandiMi()) {
                JButton ilerlet = dugme(kargo.teslimatBasarisizMi() ? "Yeniden dağıt"
                    : kargo.magazaTeslimiBekliyor() ? "Mağazaya teslim et"
                    : kargo.subeSuresiDoldu() ? "İadeyi başlat"
                    : kargo.getDurum() == KargoDurumu.IADE_YOLUNDA ? "İadeyi tamamla"
                    : kargo.getDurum() == KargoDurumu.DAGITIMDA
                        ? (kargo.getTeslimatTercihi() == TeslimatTercihi.SUBEDEN ? "Şubeden teslim et" : "Teslimatı tamamla")
                        : DepoIslemi.beklenen(kargo).toString(), true);
                ilerlet.addActionListener(olay -> {
                    try {
                        if (kargo.teslimatBasarisizMi()) {
                            sistem.yenidenDagitimaCikar(gorevli, kargo.getTakipNumarasi());
                        } else if (kargo.getDurum() == KargoDurumu.DAGITIMDA && !kargo.subeSuresiDoldu()) {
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
                islemler.add(izle);
                islemler.add(ilerlet);
                kart.add(islemler, BorderLayout.EAST);
            } else kart.add(izle,BorderLayout.EAST);
            kart.setMaximumSize(new Dimension(1500, 99));
            liste.add(kart);
            liste.add(Box.createVerticalStrut(10));
        }
        if (gosterilen==0) liste.add(bosDurum("takip","Bu filtrede kargo yok","Diğer gönderiler için Tümü seçeneğini kullanın.",null));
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
                        sistem.yonetim().kaydet(aktifHesap.getAd(),hesap.getKullaniciAdi() + " hesabına " + metin.trim() + " TL yüklendi");
                        sayfaAc("kullanicilar");
                    } catch (IllegalArgumentException | IllegalStateException hata) { hataGoster(hata); }
                });
                kart.add(yukle, BorderLayout.EAST);
            } else {
                kart.add(yazi(hesap.getRol().getBaslik(), 12, Font.PLAIN, SOLUK), BorderLayout.EAST);
            }
            kart.setMaximumSize(new Dimension(1500, 82));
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
            sistem.yonetim().kaydet(aktifHesap.getAd(),kullaniciAdi.getText().strip() + " hesabı oluşturuldu");
            sayfaAc("kullanicilar");
        } catch (IllegalArgumentException hata) {
            hataGoster(hata);
        }
    }

    private JPanel dikeyAlan() {
        JPanel alan = new JPanel();
        alan.setOpaque(false);
        alan.setAlignmentX(LEFT_ALIGNMENT);
        alan.setLayout(new BoxLayout(alan, BoxLayout.Y_AXIS));
        return alan;
    }

    private JPanel kart() {
        return new YuvarlakKart();
    }

    private JLabel yazi(String metin, int boyut, int kalinlik, Color renk) {
        JLabel etiket = new JLabel();
        etiket.putClientProperty("html.disable", Boolean.TRUE);
        etiket.setText(metin);
        etiket.setFont(ArayuzStili.yazi(boyut, kalinlik));
        etiket.setForeground(renk);
        etiket.setAlignmentX(Component.LEFT_ALIGNMENT);
        return etiket;
    }

    private ModernDugme dugme(String metin, boolean ana) {
        return new ModernDugme(metin, ana ? ANA : ArayuzStili.ACIK,
            ana ? Color.WHITE : ANA);
    }

    private JScrollPane kaydir(JPanel panel) {
        JScrollPane kaydir = new JScrollPane(new SayfaAkisi(panel));
        kaydir.setBorder(null);
        kaydir.getViewport().setBackground(ZEMIN);
        KaydirmaStili.uygula(kaydir);
        kaydir.getVerticalScrollBar().setUnitIncrement(22);
        SwingUtilities.invokeLater(()->kaydir.getViewport().setViewPosition(new java.awt.Point()));
        kaydir.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        return kaydir;
    }

    private void hataGoster(Exception hata) {
        JOptionPane.showMessageDialog(this, hata.getMessage(), "İşlem yapılamadı", JOptionPane.WARNING_MESSAGE);
    }

    private JButton anaIslem(String ad, String sayfa, Runnable eylem) {
        return islem(ad, sayfa, eylem, true);
    }

    private JButton islem(String ad, String sayfa, Runnable eylem) {
        return islem(ad, sayfa, eylem, false);
    }

    private JButton islem(String ad, String sayfa, Runnable eylem, boolean ana) {
        JButton tus = dugme(ad,ana);
        tus.addActionListener(e -> {
            try {
                eylem.run();
                sayfaAc(sayfa);
            } catch (NumberFormatException hata) {
                hataGoster(new IllegalArgumentException("Sayısal alanları kontrol edin."));
            } catch (IllegalArgumentException | IllegalStateException hata) { hataGoster(hata); }
        });
        return tus;
    }

    private JButton iptal(String no, String sayfa) {
        return islem("İptal et",sayfa,() -> {
            if (JOptionPane.showConfirmDialog(this,no + " iptal edilsin mi? Ödenen tutar cüzdana dönecek.",
                    "İptal onayı",JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) sistem.iptalEt(aktifHesap,no);
        });
    }

    private void randevu(String no) {
        IslemFormu form = new IslemFormu();
        var simdi = SunumSaati.simdi();
        var gunler = Randevu.gunler(simdi);
        var tarih = new JComboBox<>(gunler.toArray(java.time.LocalDate[]::new));
        JComboBox<String> saat = new JComboBox<>();
        tarih.addActionListener(e -> {
            saat.removeAllItems();
            for (int s : Randevu.saatler(gunler.get(tarih.getSelectedIndex()),simdi)) saat.addItem(Randevu.aralik(s));
        });
        tarih.setSelectedIndex(0);
        form.ekle("Teslimat günü",tarih);
        form.ekle("Saat aralığı",saat);
        if (form.onay(this,"Teslimat randevusu")) {
            var gun = gunler.get(tarih.getSelectedIndex());
            int baslangic = Randevu.saatler(gun,simdi).get(saat.getSelectedIndex());
            sistem.randevuAl(aktifHesap,no,gun.atTime(baslangic,0));
        }
    }

    private void satirEkle(JPanel liste, String ad, String alt, JButton... tuslar) {
        simgeliSatir(liste,null,ad,alt,tuslar);
    }

    private void simgeliSatir(JPanel liste, String simge, String ad, String alt, JButton... tuslar) {
        JPanel satir = kart();
        satir.setLayout(new BorderLayout(12,6));
        if(simge!=null) {
            var ikon = new Rozet(simge,switch(simge) {
                case "kurye","cuzdan" -> ArayuzStili.YESIL;
                case "kupon","takip" -> new Color(0xaa5711);
                default -> ANA;
            });
            var sol = yatay(0);
            sol.add(ikon,BorderLayout.NORTH);
            satir.add(sol,BorderLayout.WEST);
        }
        JPanel bilgi = dikeyAlan();
        bilgi.add(yazi(ad,16,Font.BOLD,LACIVERT));
        if (!alt.isEmpty()) {
            bilgi.add(Box.createVerticalStrut(6));
            JTextArea metin = new JTextArea(alt);
            metin.setLineWrap(true);
            metin.setWrapStyleWord(true);
            metin.setEditable(false);
            metin.setOpaque(false);
            metin.setForeground(SOLUK);
            metin.setFont(ArayuzStili.yazi(14,Font.PLAIN));
            metin.setAlignmentX(LEFT_ALIGNMENT);
            metin.setCaretPosition(0);
            metin.setSize(440,Short.MAX_VALUE);
            metin.setMaximumSize(new Dimension(Integer.MAX_VALUE,metin.getPreferredSize().height));
            bilgi.add(metin);
        }
        satir.add(bilgi,BorderLayout.CENTER);
        if (tuslar.length > 0) satir.add(islemler(tuslar),BorderLayout.EAST);
        liste.add(satir);
        liste.add(Box.createVerticalStrut(10));
    }

    private void baslikEkle(JPanel liste, String ad, JButton... tuslar) {
        JPanel baslik = yatay(12);
        baslik.add(yazi(ad,19,Font.BOLD,LACIVERT),BorderLayout.CENTER);
        if (tuslar.length > 0) baslik.add(islemler(tuslar),BorderLayout.EAST);
        liste.add(Box.createVerticalStrut(10));
        liste.add(baslik);
        liste.add(Box.createVerticalStrut(12));
    }

    private JPanel profilSayfasi() {
        JPanel sayfa = sayfaIskeleti("Hesabım","İletişim bilgileri ve kayıtlı teslimat adresleri");
        JPanel liste = dikeyAlan();
        Hesap h = aktifHesap;
        simgeliSatir(liste,"profil",h.getAd(),"@" + h.getKullaniciAdi() + "   ·   " + h.getTelefon(),
            islem("Profili düzenle","profil",() -> {
                IslemFormu form = new IslemFormu();
                var ad = form.metin("Ad soyad",h.getAd());
                var tel = form.metin("Telefon",h.getTelefon());
                JPasswordField eski = new JPasswordField(), yeni = new JPasswordField();
                form.ekle("Mevcut parola",eski);
                form.ekle("Yeni parola (isteğe bağlı)",yeni);
                if (form.onay(this,"Profili düzenle")) hesapServisi.profilGuncelle(h,new String(eski.getPassword()),
                    ad.getText(),tel.getText(),new String(yeni.getPassword()),sistem);
            }));
        baslikEkle(liste,"Adreslerim",islem("+  Adres ekle","profil",() -> {
            String adres = AdresFormu.sor(this,"");
            if (adres != null) h.adresEkle(adres);
        }));
        int sira = 1;
        for (String adres : h.getAdresler()) simgeliSatir(liste,"takip",Sube.adresten(adres).il()+"  /  " + sira++
                + (adres.equals(h.varsayilanAdres()) ? "  ·  Varsayılan" : ""),adres,
            islem("Varsayılan yap","profil",() -> { h.varsayilanSec(adres); teslimAdresi = ""; }),
            islem("Düzenle","profil",() -> {
                String yeni = AdresFormu.sor(this,adres);
                if (yeni != null && !adres.equals(yeni.strip())) {
                    boolean secili = adres.equals(h.varsayilanAdres());
                    h.adresEkle(yeni);
                    if (secili) h.varsayilanSec(yeni);
                    if (teslimAdresi.equals(adres)) teslimAdresi = yeni;
                    h.adresSil(adres);
                }
            }),islem("Sil","profil",() -> {
                if (JOptionPane.showConfirmDialog(this,"Adres silinsin mi?","Adreslerim",JOptionPane.YES_NO_OPTION)
                        == JOptionPane.YES_OPTION) {
                    h.adresSil(adres);
                    if (teslimAdresi.equals(adres)) teslimAdresi = "";
                }
            }));
        if (h.getAdresler().isEmpty()) satirEkle(liste,"Henüz kayıtlı adres yok","Eklediğiniz adresleri sepetinizden seçebilirsiniz.");
        baslikEkle(liste,"Favorilerim",git("Mağazaya git","magaza",false));
        if(h.getFavoriler().isEmpty()) liste.add(bosDurum("magaza","Henüz favori ürün yok",
            "Mağazada yıldızla işaretlediğiniz ürünler burada görünür.",null));
        for (Urun u : h.getFavoriler()) simgeliSatir(liste,"envanter",u.getAd(),u.aktifMi() ? para(u.getFiyat()) : "Satışa kapalı",
            islem("Kaldır","profil",() -> h.favoriDegistir(u)),islem("Sepete ekle","sepet",() -> h.sepeteEkle(u,1)));
        sayfa.add(kaydir(liste));
        return sayfa;
    }

    private JPanel destekSayfasi() {
        boolean musteri = aktifHesap.getRol() == HesapRolu.MUSTERI;
        JPanel sayfa = sayfaIskeleti("Destek merkezi",musteri ? "Yanıtlar bildirimlerinize de gelir." : "Müşteri mesajları ve yanıtları");
        JPanel liste = dikeyAlan();
        Yonetim y = sistem.yonetim();
        if (musteri) baslikEkle(liste,"Taleplerim",islem("+  Talep oluştur","destek",() -> {
            IslemFormu form = new IslemFormu();
            JComboBox<Object> siparisler = new JComboBox<>();
            siparisler.addItem("Genel destek");
            sistem.getSiparisler(aktifHesap).reversed().forEach(siparisler::addItem);
            siparisler.setPreferredSize(new Dimension(300,32));
            form.ekle("İlgili sipariş",siparisler);
            var mesaj = form.metin("Mesajınız","");
            if (form.onay(this,"Yeni talep")) y.talepAc(aktifHesap,
                siparisler.getSelectedItem() instanceof Siparis s ? s : null,mesaj.getText());
        }));
        var talepler = y.talepler(aktifHesap);
        if (talepler.isEmpty()) satirEkle(liste,"Henüz bir talep yok","");
        for (DestekTalebi t : talepler) {
            if (musteri || !t.acikMi()) simgeliSatir(liste,"destek",t.acikMi() ? "Yanıt bekleniyor" : "Yanıtlandı",t.toString());
            else simgeliSatir(liste,"destek","Yeni talep",t.toString(),islem("Yanıtla","destek",() -> {
                String mesaj = JOptionPane.showInputDialog(this,"Müşteriye yanıtınız");
                if (mesaj != null) sistem.yanitla(aktifHesap,t,mesaj);
            }));
        }
        sayfa.add(kaydir(liste));
        return sayfa;
    }

    private JPanel isletmeSayfasi() {
        Hesap h = aktifHesap;
        Yonetim y = sistem.yonetim();
        JPanel sayfa = sayfaIskeleti("İşletme","Mağaza, teslimat ücretleri ve dağıtım ekibi");
        JPanel liste = dikeyAlan();
        Tarife t = sistem.tarife();
        simgeliSatir(liste,"cuzdan","Kargo tarifesi",t.taban()+" TL taban  ·  "+t.birim()+" TL/kg veya desi  ·  Ekspres +"+t.ekspres()
            +" TL  ·  Aynı gün +"+t.ayniGun()+" TL  ·  Kırılabilir +"+t.hassas()+" TL",islem("Ücretleri düzenle","isletme",() -> {
                IslemFormu f = new IslemFormu();
                var a = f.sayi("Taban (TL)",t.taban(),1,10000);
                var b = f.sayi("Kg / desi",t.birim(),1,10000);
                var c = f.sayi("Ekspres farkı",t.ekspres(),1,10000);
                var d = f.sayi("Aynı gün farkı",t.ayniGun(),1,10000);
                var e = f.sayi("Kırılabilir farkı",t.hassas(),1,10000);
                if (f.onay(this,"Yeni tarife")) y.tarifeDegistir(h,new Tarife((int)a.getValue(),(int)b.getValue(),
                    (int)c.getValue(),(int)d.getValue(),(int)e.getValue()));
            }));
        String kuponlar = y.kuponlar(h).entrySet().stream().map(e -> e.getKey() + "  %" + e.getValue() + "  ·  " + y.kuponHedefi(h,e.getKey()))
            .collect(java.util.stream.Collectors.joining("     ·     "));
        simgeliSatir(liste,"kupon","İndirim kuponları",kuponlar.isEmpty() ? "Aktif kupon yok" : kuponlar,islem("Kupon yönet","isletme",() -> {
            IslemFormu f = new IslemFormu();
            var kod = f.metin("Kupon kodu","");
            var oran = f.sayi("İndirim % (0 kaldırır)",10,0,100);
            JComboBox<String> hedef = new JComboBox<>();
            hedef.addItem("Herkes");
            hesapServisi.musteriler(h).forEach(hedef::addItem);
            f.ekle("Kullanabilecek müşteri",hedef);
            if (f.onay(this,"Kupon ekle veya güncelle")) y.kuponAyarla(h,kod.getText(),(int)oran.getValue(),
                hedef.getSelectedIndex() == 0 ? null : hesapServisi.musteriBul((String)hedef.getSelectedItem()));
        }));
        baslikEkle(liste,"Ürünler",islem("+  Ürün ekle","isletme",() -> urunFormu(null)));
        for (Urun u : sistem.katalog(h)) simgeliSatir(liste,"envanter",u.getAd(),para(u.getFiyat())+"    ·    Stok "+u.getStok()+"    ·    "
            + (u.aktifMi() ? "Satışta" : "Arşiv"),islem("Düzenle","isletme",() -> urunFormu(u)));
        baslikEkle(liste,"Dağıtım ekibi",islem("+  Kurye ekle","isletme",() -> kuryeFormu(null)));
        for (Kurye k : y.ekip(h)) {
            Hesap hesap = hesapServisi.kuryeHesabi(k);
            JButton duzenle = islem("Düzenle","isletme",() -> kuryeFormu(k));
            JButton kaldir = islem("Kaldır","isletme",() -> {
                if (JOptionPane.showConfirmDialog(this,"Kurye ve araç ekipten çıkarılsın mı?","Dağıtım ekibi",
                    JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION) hesapServisi.ekipDuzenle(h,sistem,k,null);
            });
            String alt = k.arac() + "   ·   " + k.plaka();
            if (hesap == null) simgeliSatir(liste,"kurye",k.ad(),alt,islem("Hesap aç","isletme",()->kuryeHesabiAc(k)),duzenle,kaldir);
            else simgeliSatir(liste,"kurye",k.ad(),alt + "   ·   @" + hesap.getKullaniciAdi(),duzenle,kaldir);
        }
        sayfa.add(kaydir(liste));
        return sayfa;
    }

    private void urunFormu(Urun u) {
        IslemFormu f = new IslemFormu();
        var ad = f.metin("Ürün adı",u == null ? "" : u.getAd());
        var metin = f.metin("Açıklama",u == null ? "" : u.getAciklama());
        var kg = f.metin("Ağırlık (kg)",u == null ? "" : u.getAgirlikKg());
        kg.setEditable(u == null);
        var fiyat = f.sayi("Fiyat (TL)",u == null ? 1 : u.getFiyat(),1,100000);
        var stok = f.sayi("Stok",u == null ? 1 : u.getStok(),0,1000000);
        Kutu kutu = u == null ? Kutu.varsayilan(0) : u.getKutu();
        var en = f.sayi("Kutu eni (cm)",kutu.en(),1,500);
        var boy = f.sayi("Kutu boyu (cm)",kutu.boy(),1,500);
        var yukseklik = f.sayi("Kutu yüksekliği (cm)",kutu.yukseklik(),1,500);
        var hassas = new javax.swing.JCheckBox("Kırılabilir",kutu.hassas());
        f.ekle("Paketleme",hassas);
        var aktif = new javax.swing.JCheckBox("Satışa açık",u == null || u.aktifMi());
        if (u != null) f.ekle("Mağaza",aktif);
        if (!f.onay(this,"Ürün bilgileri")) return;
        Kutu yeniKutu = new Kutu((int)en.getValue(),(int)boy.getValue(),(int)yukseklik.getValue(),hassas.isSelected());
        if (u == null) sistem.urunEkle(aktifHesap,ad.getText(),metin.getText(),Double.parseDouble(kg.getText().replace(',','.')),
            (int)fiyat.getValue(),(int)stok.getValue(),yeniKutu);
        else sistem.urunDuzenle(aktifHesap,u,ad.getText(),metin.getText(),(int)fiyat.getValue(),(int)stok.getValue(),aktif.isSelected(),yeniKutu);
    }

    private void kuryeFormu(Kurye k) {
        IslemFormu f = new IslemFormu();
        var ad = f.metin("Ad soyad",k == null ? "" : k.ad());
        var arac = f.metin("Araç modeli",k == null ? "" : k.arac());
        var plaka = f.metin("Plaka",k == null ? "" : k.plaka());
        if (f.onay(this,"Dağıtım ekibi")) hesapServisi.ekipDuzenle(aktifHesap,sistem,k,new Kurye(ad.getText(),arac.getText(),plaka.getText()));
    }

    private JPanel gunlukSayfasi() {
        JPanel sayfa = sayfaIskeleti("İşlem günlüğü","En yeni işlemler önce gösterilir.");
        JPanel liste = dikeyAlan();
        for (String satir : sistem.yonetim().gunluk(aktifHesap)) satirEkle(liste,satir,"");
        if (liste.getComponentCount()==0) satirEkle(liste,"Henüz işlem kaydı yok","");
        sayfa.add(kaydir(liste));
        return sayfa;
    }

    private JPanel raporSayfasi() {
        JPanel sayfa = sayfaIskeleti("Raporlar","Onaylanan siparişler · İptaller ve tamamlanan iadeler hariç");
        JPanel liste = dikeyAlan();
        SatisRaporu rapor = new SatisRaporu(sistem,aktifHesap,donem);
        JButton[] tuslar = new JButton[3];
        String[] donemler = {"Günlük","Haftalık","Aylık"};
        for (int i=0; i<tuslar.length; i++) {
            int sira = i;
            tuslar[i] = dugme(donemler[i],donem == i);
            tuslar[i].addActionListener(e -> { donem = sira; sayfaAc("raporlar"); });
        }
        baslikEkle(liste,"Mağaza cirosu",tuslar);
        liste.add(new GelirGrafigi(rapor.gelir()));
        baslikEkle(liste,"Çok satanlar");
        if (rapor.urunler().isEmpty()) satirEkle(liste,"Bu dönemde onaylanmış satış yok","");
        for (String urun : rapor.urunler()) simgeliSatir(liste,"magaza",urun,"");
        baslikEkle(liste,"Kurye performansı  ·  Tüm zamanlar");
        for (String kurye : rapor.kuryeler()) simgeliSatir(liste,"kurye",kurye,"");
        sayfa.add(kaydir(liste));
        return sayfa;
    }

    private JPanel operasyonSayfasi(){
        var sayfa=sayfaIskeleti("Operasyon","İşlem grubunu ve yapmak istediğiniz işlemi seçin.");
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
