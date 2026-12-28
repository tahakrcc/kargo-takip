import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

abstract class Sayfa {
    protected static final Color ZEMIN = ArayuzStili.ZEMIN;
    protected static final Color LACIVERT = ArayuzStili.KOYU;
    protected static final Color ANA = ArayuzStili.ANA;
    protected static final Color SOLUK = ArayuzStili.SOLUK;
    protected final UygulamaPenceresi pencere;
    protected final KargoSistemi sistem;
    protected final HesapServisi hesapServisi;
    protected final Hesap aktifHesap;

    Sayfa(UygulamaPenceresi pencere) {
        this.pencere = pencere;
        sistem = pencere.sistem;
        hesapServisi = pencere.hesapServisi;
        aktifHesap = pencere.aktifHesap;
    }

    protected void sayfaAc(String ad) {
        pencere.sayfaAc(ad);
    }

    protected String agirlik(double kg) {
        return String.format(java.util.Locale.forLanguageTag("tr-TR"),"%.1f kg",kg);
    }

    protected void kuryeSec(Kargo k) {
        var ekip = sistem.yonetim().ekip(aktifHesap).stream().filter(t -> hesapServisi.kuryeHesabi(t) != null
            && sistem.filo().uygun(t) && !t.equals(k.getKurye())).toList();
        if (ekip.isEmpty()) throw new IllegalStateException("Hesabı açık ve mesai içinde başka bir kurye gerekli.");
        Kurye oneri = sistem.dagitim().oner(aktifHesap,k);
        Object secilen = Pencere.sec(pencere,k.getTakipNumarasi() + "  ·  " + k.varisSubesi()
            + " şubesi","Dağıtım ekibi",ekip.toArray(),ekip.contains(oneri) ? oneri : ekip.getFirst(),"Kuryeyi ata");
        if (secilen != null) sistem.kuryeAta(aktifHesap,k.getTakipNumarasi(),(Kurye)secilen);
    }

    protected JPanel yatay(int bosluk) {
        JPanel satir = new JPanel(new BorderLayout(bosluk,0));
        satir.setAlignmentX(Component.LEFT_ALIGNMENT);
        satir.setOpaque(false);
        return satir;
    }

    protected JPanel islemler(Component... ogeler) {
        JPanel grup = new JPanel(new FlowLayout(FlowLayout.LEFT,7,0));
        grup.setOpaque(false);
        grup.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (Component oge : ogeler) grup.add(oge);
        return grup;
    }

    protected JButton git(String metin, String sayfa, boolean ana) {
        JButton buton = dugme(metin,ana);
        buton.addActionListener(e -> sayfaAc(sayfa));
        return buton;
    }

    protected String para(int tutar) {
        return String.format(java.util.Locale.forLanguageTag("tr-TR"), "%,d TL", tutar);
    }

    protected JPanel sayfaIskeleti(String baslik, String aciklama) {
        return sayfaIskeleti(baslik, aciklama, null);
    }

    protected JPanel sayfaIskeleti(String baslik, String aciklama, JButton islem) {
        JPanel sayfa = new JPanel(new BorderLayout(0,16));
        sayfa.setBackground(ZEMIN);
        sayfa.setBorder(BorderFactory.createEmptyBorder(20,24,16,24));
        Manzara ust = new Manzara(false,sistem.sim());
        ust.setPreferredSize(new Dimension(720, islem == null ? 88 : 136));
        ust.setBorder(BorderFactory.createEmptyBorder(0,22,0,18));
        JPanel metin = dikeyAlan();
        metin.add(Box.createVerticalGlue());
        metin.add(yazi(baslik,23,Font.BOLD,Color.WHITE));
        metin.add(Box.createVerticalStrut(6));
        var alt = yazi(aciklama,14,Font.PLAIN,ArayuzStili.MENU);
        alt.setToolTipText(aciklama);
        alt.setMaximumSize(new Dimension(558,22));
        metin.add(alt);
        if (islem != null) {
            metin.add(Box.createVerticalStrut(12));
            metin.add(islem);
        }
        metin.add(Box.createVerticalGlue());
        ust.add(metin);
        sayfa.add(ust,BorderLayout.NORTH);
        return sayfa;
    }

    protected JPanel bosDurum(String simge, String baslik, String aciklama, JButton islem) {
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

    protected JPanel istatistik(String etiket, long adet, String simge, Color renk) {
        JPanel kart = kart();
        kart.setLayout(new BorderLayout(10,0));
        kart.setBorder(BorderFactory.createEmptyBorder(14,16,14,16));
        kart.add(new Rozet(simge,renk),BorderLayout.WEST);
        kart.add(yazi(etiket,13,Font.BOLD,SOLUK));
        kart.add(yazi(Long.toString(adet),24,Font.BOLD,LACIVERT),BorderLayout.EAST);
        return kart;
    }

    protected JPanel dikeyAlan() {
        JPanel alan = new JPanel();
        alan.setOpaque(false);
        alan.setAlignmentX(Component.LEFT_ALIGNMENT);
        alan.setLayout(new BoxLayout(alan, BoxLayout.Y_AXIS));
        return alan;
    }

    protected JPanel listeKarti() {
        JPanel liste = kart();
        liste.setLayout(new BoxLayout(liste, BoxLayout.Y_AXIS));
        liste.setBorder(BorderFactory.createEmptyBorder(4,18,4,18));
        return liste;
    }

    protected JPanel listeSatiri(JPanel liste) {
        JPanel satir = yatay(12);
        int cizgi = liste.getComponentCount() == 0 ? 0 : 1;
        satir.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(cizgi,0,0,0,ArayuzStili.CIZGI),
            BorderFactory.createEmptyBorder(13,0,13,0)));
        liste.add(satir);
        return satir;
    }

    protected JPanel kart() {
        return new YuvarlakKart();
    }

    protected static JLabel yazi(String metin, int boyut, int kalinlik, Color renk) {
        JLabel etiket = new JLabel();
        etiket.putClientProperty("html.disable", Boolean.TRUE);
        etiket.setText(metin);
        etiket.setFont(ArayuzStili.yazi(boyut, kalinlik));
        etiket.setForeground(renk);
        etiket.setAlignmentX(Component.LEFT_ALIGNMENT);
        return etiket;
    }

    protected ModernDugme dugme(String metin, boolean ana) {
        return new ModernDugme(metin, ana ? ANA : Color.WHITE,
            ana ? Color.WHITE : ModernDugme.kritik(metin) ? ArayuzStili.UYARI : LACIVERT);
    }

    protected JScrollPane kaydir(JPanel panel) {
        JScrollPane kaydir = new JScrollPane(new SayfaAkisi(panel));
        kaydir.setBorder(null);
        kaydir.getViewport().setBackground(ZEMIN);
        KaydirmaStili.uygula(kaydir);
        kaydir.getVerticalScrollBar().setUnitIncrement(22);
        SwingUtilities.invokeLater(()->kaydir.getViewport().setViewPosition(new java.awt.Point()));
        kaydir.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        return kaydir;
    }

    protected void hataGoster(Exception hata) {
        Pencere.bilgi(pencere,hata.getMessage(),"İşlem yapılamadı",JOptionPane.WARNING_MESSAGE);
    }

    protected JButton anaIslem(String ad, String sayfa, Runnable eylem) {
        return islem(ad, sayfa, eylem, true);
    }

    protected JButton islem(String ad, String sayfa, Runnable eylem) {
        return islem(ad, sayfa, eylem, false);
    }

    protected JButton islem(String ad, String sayfa, Runnable eylem, boolean ana) {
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

    protected JButton iptal(String no, String sayfa) {
        return islem("İptal et",sayfa,() -> {
            if (Pencere.onay(pencere,no + " iptal edilsin mi? Ödenen tutar cüzdana dönecek.","İptal onayı","Siparişi iptal et")) sistem.iptalEt(aktifHesap,no);
        });
    }

    protected void randevu(String no) {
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
        if (form.onay(pencere,"Teslimat randevusu","Randevu al")) {
            var gun = gunler.get(tarih.getSelectedIndex());
            int baslangic = Randevu.saatler(gun,simdi).get(saat.getSelectedIndex());
            sistem.randevuAl(aktifHesap,no,gun.atTime(baslangic,0));
        }
    }

    protected void satirEkle(JPanel liste, String ad, String alt, JButton... tuslar) {
        simgeliSatir(liste,null,ad,alt,tuslar);
    }

    protected void simgeliSatir(JPanel liste, String simge, String ad, String alt, JButton... tuslar) {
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
            metin.setAlignmentX(Component.LEFT_ALIGNMENT);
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

    protected void baslikEkle(JPanel liste, String ad, JButton... tuslar) {
        JPanel baslik = yatay(12);
        baslik.add(yazi(ad,19,Font.BOLD,LACIVERT),BorderLayout.CENTER);
        if (tuslar.length > 0) baslik.add(islemler(tuslar),BorderLayout.EAST);
        liste.add(Box.createVerticalStrut(10));
        liste.add(baslik);
        liste.add(Box.createVerticalStrut(12));
    }

}
