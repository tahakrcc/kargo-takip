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

    private int kayma;
    private final JPanel icerik = new JPanel(new BorderLayout()){
        protected void paintChildren(java.awt.Graphics g) {
            var kat=g.create();
            kat.translate(0,kayma);
            super.paintChildren(kat);
            kat.dispose();
        }
    };
    private final JPanel kimlik = new JPanel(new BorderLayout(10,0));
    private String acikSayfa;
    private boolean eceyeOtomatikAta;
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
                if (depo!=null && depo.bulut!=null) {
                    bulutDurumu("Bulut");
                    depo.bulut.izle(UygulamaPenceresi.this,veri);
                }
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
                katman.setColor(ArayuzStili.KOYU);
                katman.fillRect(0,0,getWidth(),getHeight());
                katman.setColor(new Color(255,255,255,30));
                katman.drawLine(20,getHeight()-57,getWidth()-20,getHeight()-57);
                katman.dispose();
            }
        };
        menu.setLayout(new BoxLayout(menu,BoxLayout.Y_AXIS));
        menu.setOpaque(true);
        menu.setPreferredSize(new Dimension(224, 0));
        menu.setBorder(BorderFactory.createEmptyBorder(17,14,10,14));
        JLabel marka = Sayfa.yazi("TK Kargo", 22, Font.BOLD, Color.WHITE);
        marka.setIcon(new Simge("logo",34));
        marka.setIconTextGap(10);
        marka.setBorder(BorderFactory.createEmptyBorder(0,10,0,0));
        menu.add(Tema.marka(marka));
        menu.add(Box.createVerticalStrut(6));
        var rol = aktifHesap.getRol();
        if (rol == HesapRolu.MUSTERI) {
            menuBolumu(menu, "ALIŞVERİŞ");
            menuButonu(menu, "Mağaza", "magaza");
            menuButonu(menu, "Sepetim", "sepet");
            menuButonu(menu, "Siparişlerim", "siparisler");
            menuButonu(menu, "İadelerim", "iadeler");
            menuBolumu(menu, "KARGO");
            menuButonu(menu, "Kargo takibi", "takip");
            menuButonu(menu, "Gönderilerim", "gonderiler");
            menuButonu(menu, "Envanterim", "envanter");
            menuButonu(menu, "Kargo işlemleri", "operasyon");
            menuBolumu(menu, "HESAP");
            menuButonu(menu, "Cüzdanım", "cuzdan");
            menuButonu(menu, "Bildirimler", "bildirimler");
            menuButonu(menu, "Hesabım", "profil");
        } else if (rol == HesapRolu.KURYE) {
            menuBolumu(menu, "DAĞITIM");
            menuButonu(menu, "Görevlerim", "kurye");
            menuButonu(menu, "Operasyon", "operasyon");
        } else {
            menuBolumu(menu, "KARGO");
            menuButonu(menu, rol == HesapRolu.YONETICI ? "Yönetici paneli" : "Görevli paneli", "gorevli");
            menuButonu(menu, "Şube ve depo", "depo");
            menuButonu(menu, "Kargo takibi", "takip");
            menuBolumu(menu, "SAHA");
            if (rol == HesapRolu.YONETICI) {
                menuButonu(menu, "Canlı harita", "canli");
                menuButonu(menu, "3D Operasyon", "merkez3d");
            }
            menuButonu(menu, "Operasyon", "operasyon");
            if (rol == HesapRolu.YONETICI) {
                menuBolumu(menu, "YÖNETİM");
                menuButonu(menu, "Kullanıcılar", "kullanicilar");
                menuButonu(menu, "İşletme", "isletme");
                menuButonu(menu, "Raporlar", "raporlar");
                menuButonu(menu, "İşlem günlüğü", "gunluk");
            }
        }
        if (rol != HesapRolu.KURYE) menuButonu(menu, "Destek", "destek");
        menu.add(Box.createVerticalGlue());
        kimlik.setOpaque(false);
        kimlik.setAlignmentX(LEFT_ALIGNMENT);
        kimlik.setBorder(BorderFactory.createEmptyBorder(5,6,9,0));
        kimlik.setMaximumSize(new Dimension(200,54));
        menu.add(kimlik);
        menuButonu(menu,"Çıkış yap","cikis");
        return menu;
    }

    private void kimligiGuncelle() {
        String tamAd = aktifHesap.getAd();
        kimlik.removeAll();
        kimlik.add(Rozet.avatar(tamAd), BorderLayout.WEST);
        JPanel bilgi = new JPanel(new java.awt.GridLayout(2,1));
        bilgi.setOpaque(false);
        JLabel ad = Sayfa.yazi(tamAd,13,Font.BOLD,Color.WHITE);
        ad.setToolTipText(tamAd);
        String[] adlar = tamAd.split("\\s+");
        if (ad.getPreferredSize().width > 140 && adlar.length > 2)
            ad.setText(adlar[0] + " " + adlar[adlar.length - 1]);
        bilgi.add(ad);
        bilgi.add(Sayfa.yazi(aktifHesap.getRol().getBaslik(),12,Font.PLAIN,ArayuzStili.MENU));
        kimlik.add(bilgi);
        kimlik.revalidate();
        kimlik.repaint();
    }

    private void menuBolumu(JPanel menu, String baslik) {
        JLabel etiket = Sayfa.yazi(baslik, 11, Font.BOLD, new Color(0xa6bfd6));
        etiket.setBorder(BorderFactory.createEmptyBorder(10,13,5,0));
        menu.add(etiket);
    }

    private void menuButonu(JPanel menu, String metin, String sayfa) {
        ModernDugme dugme = new ModernDugme(metin, new Color(0,true), ArayuzStili.MENU);
        dugme.setFont(ArayuzStili.yazi(14, Font.PLAIN));
        dugme.setIcon(new Simge(sayfa,19));
        dugme.setIconTextGap(12);
        dugme.setBorder(BorderFactory.createEmptyBorder(6,13,6,6));
        dugme.setMaximumSize(new Dimension(200,36));
        dugme.setPreferredSize(new Dimension(196,36));
        dugme.setHorizontalAlignment(SwingConstants.LEFT);
        menuDugmeleri.put(sayfa, dugme);
        dugme.addActionListener(olay -> {
            if (sayfa.equals("takip")) {
                takipSec("", "");
            }
            sayfaAc(sayfa);
        });
        menu.add(dugme);
        menu.add(Box.createVerticalStrut(1));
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
            int x=yaklasma.getX();
            Hareket.oynat(280,t->yaklasma.setLocation(x+(int)(yaklasma.getWidth()*(1-t)*(1-t)),24));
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

    void bulutDurumu(String durum) {
        setTitle("TK Kargo · " + aktifHesap.getRol().getBaslik() + " · " + durum);
    }

    void buluttanYenile(UygulamaVerisi yeni) {
        var guncel = yeni.getHesapServisi().guncelHesap(aktifHesap);
        if (guncel == null) {
            dispose();
            new GirisPenceresi(yeni,depo).setVisible(true);
            return;
        }
        var ekran = new UygulamaPenceresi(yeni,depo,guncel);
        if (eceyeOtomatikAta()) ekran.otomatikAtamaSec(true);
        ekran.magaza.sepetSeciminiAl(magaza);
        ekran.setBounds(getBounds());
        ekran.setExtendedState(getExtendedState());
        ekran.takipSec(seciliTakip,seciliTakipKodu);
        ekran.saha.subeSec(saha.sube());
        for (var pencere : getOwnedWindows()) {
            if (pencere instanceof javax.swing.JDialog d && d.isShowing() && d.getContentPane() instanceof Operasyon3D eski) {
                var ayri = new Operasyon3D(ekran);
                ayri.gorunumuKopyala(eski);
                ayri.ayriAc();
                javax.swing.SwingUtilities.getWindowAncestor(ayri).setBounds(d.getBounds());
            }
        }
        ekran.sayfaAc(acikSayfa);
        if (icerik.getComponent(0) instanceof Operasyon3D eski &&
            ekran.icerik.getComponent(0) instanceof Operasyon3D simdi) simdi.gorunumuKopyala(eski);
        ekran.setAutoRequestFocus(isActive());
        ekran.setVisible(true);
        dispose();
    }

    static void mobildenYenile(UygulamaVerisi veri) {
        javax.swing.SwingUtilities.invokeLater(() -> {
            for (var pencere : java.awt.Window.getWindows()) {
                if (pencere instanceof UygulamaPenceresi ekran && ekran.veri == veri && ekran.isShowing()) {
                    ekran.sayaclariGuncelle();
                    if (!java.util.Set.of("magaza", "profil", "destek", "operasyon", "canli", "merkez3d").contains(ekran.acikSayfa))
                        ekran.sayfaAc(ekran.acikSayfa);
                }
            }
        });
    }

    void sepeteUcur(java.awt.Component kaynak,Urun urun){
        Hareket.sepete(this,kaynak,menuDugmeleri.get("sepet"),urun);
    }

    void kaydet() {
        if (depo == null || SunumSaati.aktif()) return;
        try {
            depo.kaydet(veri);
        } catch (IOException hata) {
            Pencere.bilgi(this,"Değişiklikler kaydedilemedi. " + hata.getMessage(),"Kayıt hatası",JOptionPane.ERROR_MESSAGE);
        }
    }

    String acikSayfa() { return acikSayfa; }

    boolean geciciOturum() { return depo == null || SunumSaati.aktif(); }

    boolean bulutYoneticisi() {
        return !geciciOturum() && depo.bulut != null && aktifHesap.getRol() == HesapRolu.YONETICI;
    }

    boolean eceyeOtomatikAta() {
        return bulutYoneticisi() && eceyeOtomatikAta;
    }

    void otomatikAtamaSec(boolean acik) {
        if (!bulutYoneticisi()) return;
        eceyeOtomatikAta = acik;
        personel.atamaUyarisi = acik ? veri.eceyeHazirla(aktifHesap) : "";
    }

    void depoAc(Sube sube) {
        saha.subeSec(sube);
        sayfaAc("depo");
    }

    void adresGuncelle(String eski, String yeni) {
        magaza.adresGuncelle(eski, yeni);
    }

    void iadeFormu(java.util.List<IadeSecimi> secimler) {
        magaza.iadeFormu(secimler);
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
            if (!Pencere.onay(this,aktifHesap.getAd()+" hesabının oturumu kapatılacak.","Çıkış yapılsın mı?","Çıkış yap")) return;
            new GirisPenceresi(veri, depo).setVisible(true);
            dispose();
            return;
        }
        if (!menuDugmeleri.containsKey(sayfa)) return;
        menuyuGuncelle(sayfa);
        if (!sayfa.equals("takip")) {
            takipSec("", "");
        }
        if(!sayfa.equals(acikSayfa)) Hareket.oynat(190,t->{
            kayma=(int)(14*(1-t)*(1-t));
            icerik.repaint();
        });
        acikSayfa = sayfa;
        if ("bildirimler".equals(sayfa)) yaklasma.setVisible(false);
        icerik.removeAll();
        icerik.add(sayfaOlustur(sayfa), BorderLayout.CENTER);
        Tema.uygula(getContentPane());
        icerik.revalidate();
        icerik.repaint();
    }

    private void menuyuGuncelle(String sayfa) {
        kimligiGuncelle();
        if (aktifHesap.getRol() == HesapRolu.MUSTERI) {
            var cuzdan = menuDugmeleri.get("cuzdan");
            String tutar = hesap.para(aktifHesap.getBakiye());
            cuzdan.setText("Cüzdan   ·   " + tutar);
            cuzdan.setToolTipText("Cüzdanım  ·  " + tutar);
        }
        for (Map.Entry<String, ModernDugme> kayit : menuDugmeleri.entrySet()) {
            boolean secili = kayit.getKey().equals(sayfa);
            kayit.getValue().setFont(ArayuzStili.yazi(14,secili ? Font.BOLD : Font.PLAIN));
            kayit.getValue().renkleriAyarla(secili ? ArayuzStili.AKTIF : new Color(0,true),
                secili ? Color.WHITE : ArayuzStili.MENU);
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
            case "merkez3d" -> new Operasyon3D(this);
            case "canli" -> {
                var ekran=saha.sayfaIskeleti("Canlı operasyon haritası","Aracı izlemek için haritada seçin. Örnek akışta 6 sn = 15 dk.");
                ekran.add(new CanliHarita(veri,aktifHesap));
                yield ekran;
            }
            case "kullanicilar" -> yonetim.kullanicilarSayfasi();
            case "magaza" -> magaza.magazaSayfasi();
            default -> throw new IllegalArgumentException("Bilinmeyen sayfa: " + sayfa);
        };
    }

    private JPanel operasyonSayfasi(){
        String baslik = aktifHesap.getRol() == HesapRolu.MUSTERI ? "Kargo işlemleri" : "Operasyon";
        var sayfa=saha.sayfaIskeleti(baslik,"İşlem grubunu ve yapmak istediğiniz işlemi seçin.");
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
