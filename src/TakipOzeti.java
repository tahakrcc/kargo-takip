import javax.swing.*;
import java.awt.*;
import java.util.List;

final class TakipOzeti extends YuvarlakKart {
    private final Kargo kargo;
    private final List<Konum> rota;

    private final KargoSistemi sistem;
    private final JLabel durum = new Rozet("",ArayuzStili.MAVI,new Color(0xe8efff),24);
    private final JLabel sure = new JLabel();
    private final JLabel kalan = new JLabel("",SwingConstants.CENTER);
    private final JPanel dagitim = new JPanel(new GridLayout(1,2,12,0));
    private final JLabel sira = new Rozet("",ArayuzStili.KOYU,new Color(0xdff2ef),21);
    private final JLabel varis = new Rozet("",ArayuzStili.KOYU,new Color(0xdff2ef),21);
    private static final int EK_YUKSEKLIK=62;
    private final JPanel duraklar=new JPanel(new FlowLayout(FlowLayout.CENTER,4,0));
    private final JPanel ekip=new JPanel(new BorderLayout(8,0));
    private int onceki=-1;
    private Kurye kurye;
    private final Timer vurgu=new Timer(30,e->{
        int boy=varis.getFont().getSize()-1;
        varis.setFont(ArayuzStili.yazi(Math.max(17,boy),Font.BOLD));
        if(boy<=17)((Timer)e.getSource()).stop();
    });

    TakipOzeti(KargoSistemi sistem, Kargo kargo) {
        this.sistem = sistem;
        this.kargo = kargo;
        rota = sistem.getRota(kargo);
        setLayout(new BorderLayout(0,10));
        var ust = new JPanel(new BorderLayout(8,0));
        ust.setOpaque(false);
        var baslik = new JPanel(new BorderLayout(12,0));
        baslik.setOpaque(false);
        JLabel ad = new JLabel(kargo.getTakipNumarasi());
        ad.setForeground(ArayuzStili.KOYU);
        ad.setFont(ArayuzStili.yazi(19,Font.BOLD));
        baslik.add(ad,BorderLayout.WEST);
        baslik.add(durum);
        ust.add(baslik,BorderLayout.WEST);
        sure.setForeground(ArayuzStili.SOLUK);
        ust.add(sure,BorderLayout.EAST);
        kalan.setForeground(ArayuzStili.MAVI);
        kalan.setFont(ArayuzStili.yazi(13,Font.BOLD));
        ust.add(kalan,BorderLayout.CENTER);
        add(ust,BorderLayout.NORTH);
        dagitim.setOpaque(false);
        sira.setIcon(new Simge("kurye",19));
        varis.setIcon(new Simge("saat",18));
        ekip.setOpaque(false);
        duraklar.setOpaque(false);
        JPanel siraKutusu=new JPanel(new BorderLayout(0,3));
        siraKutusu.setOpaque(false);
        siraKutusu.add(sira);
        siraKutusu.add(duraklar,BorderLayout.SOUTH);
        dagitim.add(ekip);
        dagitim.add(siraKutusu);
        dagitim.add(varis);
        varis.setFont(ArayuzStili.yazi(17,Font.BOLD));
        for(JLabel bilgi : List.of(sira,varis)) {
            bilgi.setIconTextGap(9);
            if(bilgi==sira) bilgi.setFont(ArayuzStili.yazi(14,Font.BOLD));
        }
        var bant=new JPanel(new BorderLayout());
        bant.setOpaque(false);
        bant.add(dagitim,BorderLayout.NORTH);
        add(bant,BorderLayout.CENTER);
        Timer zaman = new Timer(1000,e -> guncelle());
        addHierarchyListener(e -> {
            if (isShowing()) zaman.start();
            else {zaman.stop();vurgu.stop();}
        });
        guncelle();
    }

    int ekYukseklik() { return dagitim.isVisible()?EK_YUKSEKLIK:0; }

    private void kuryeBilgisi(CanliAkis.VarisTahmini tahmin) {
        if(!isPreferredSizeSet() || dagitim.isVisible()!=(tahmin!=null)) {
            dagitim.setVisible(tahmin!=null);
            int h=131+ekYukseklik();
            setPreferredSize(new Dimension(680,h));
            setMaximumSize(new Dimension(Integer.MAX_VALUE,h));
            revalidate();
        }
        if(tahmin==null) return;
        if(kurye!=kargo.getKurye()){
            kurye=kargo.getKurye();
            ekip.removeAll();
            if(kurye!=null){
                ekip.add(Rozet.avatar(kurye.ad()),BorderLayout.WEST);
                var bilgi=new JPanel(new GridLayout(2,1));
                bilgi.setOpaque(false);
                bilgi.add(Sayfa.yazi(kurye.ad().split(" ")[0],15,Font.BOLD,ArayuzStili.KOYU));
                bilgi.add(Sayfa.yazi(kurye.arac(),13,Font.PLAIN,ArayuzStili.SOLUK));
                ekip.add(bilgi);
            }
            Tema.uygula(ekip);
            ekip.revalidate();
        }
        if(onceki!=tahmin.onceki()){
            onceki=tahmin.onceki();
            duraklar.removeAll();
            for(int i=1;i<=Math.min(3,onceki);i++){
                var adim=new Rozet(""+i,ArayuzStili.KOYU,ArayuzStili.ZEMIN,18);
                adim.setBorder(BorderFactory.createEmptyBorder(1,7,1,7));
                duraklar.add(adim);
            }
            if(onceki>3) duraklar.add(new JLabel("…"));
            if(onceki>0) duraklar.add(Sayfa.yazi("→ Siz",13,Font.BOLD,ArayuzStili.ANA));
            duraklar.revalidate();
        }
        String eski=varis.getText();
        sira.setText(tahmin.onceki()==0 ? "Sıradaki sizsiniz" :
            "Önünüzde " + tahmin.onceki() + " teslimat var");
        if(kargo.randevuBekliyor()) varis.setText("Randevu saati bekleniyor");
        else if(tahmin.dakika()==null) varis.setText("Varış tahmini beklemede");
        else if(tahmin.dakika()==0) varis.setText("Teslim onayı bekleniyor");
        else varis.setText("Yaklaşık  " + tahmin.dakika() + " dk");
        if(!eski.equals(varis.getText()) && isShowing() && tahmin.dakika()!=null && tahmin.dakika()>0){
            varis.setFont(ArayuzStili.yazi(22,Font.BOLD));
            vurgu.restart();
        }
    }

    void guncelle() {
        durum.setText(kargo.getGorunenDurum());
        durum.setForeground(kargo.teslimatBasarisizMi()?new Color(0xa93220):
            kargo.getDurum()==KargoDurumu.TESLIM_EDILDI?ArayuzStili.YESIL:ArayuzStili.MAVI);
        boolean teslim = kargo.getDurum()==KargoDurumu.TESLIM_EDILDI;
        var akis = sistem.akis();
        var tahmin=akis.tahmin(kargo);
        kuryeBilgisi(tahmin);
        sure.setText(teslim ? "Teslim zamanı   " + kargo.getTeslimZamani() :
            kargo.kapandiMi() ? "" : (tahmin==null ? "Tahmini teslim   " : "Teslimat hedefi   ") + kargo.getTahminiTeslimat());
        var t = akis.arac(kargo);
        String mesafe = KargoSistemi.mesafe(kargo,rota);
        Konum gps = akis.telefonKonumu(t);
        if (gps != null && t.k() == kargo) {
            mesafe = String.format(java.util.Locale.forLanguageTag("tr"), "GPS · %.1f km kuş uçuşu",
                Dagitim.km(gps, rota.getLast()));
        } else if(t!=null && t.k()==kargo && akis.yollar()!=null) {
            var yol=akis.yollar().bul(t.hat());
            if(yol!=null) mesafe=String.format(java.util.Locale.forLanguageTag("tr"),
                "Bu etapta %.1f km",(1-akis.oran(t))*yol.uzunluk()/1000);
        }
        if(tahmin!=null) {
            kalan.setText(tahmin.onceki()==0 && tahmin.dakika()!=null ? mesafe : "");
        } else {
            String kalanSure=kargo.kalanSure();
            kalan.setText(kargo.kapandiMi()?"":kalanSure.equals(kargo.getTahminiTeslimat())?
                mesafe:mesafe + "    ·    " + kalanSure);
        }
        kalan.setToolTipText(kalan.getText());
        repaint();
    }

    protected void paintComponent(Graphics grafik) {
        super.paintComponent(grafik);
        Graphics2D g = (Graphics2D) grafik.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.translate(0,ekYukseklik()-10);
        int sira = kargo.getKonumSirasi();
        int adim = (getWidth()-48)/rota.size();
        int ilk = (getWidth()-adim*(rota.size()-1))/2;
        g.setStroke(new BasicStroke(4));
        g.setColor(ArayuzStili.CIZGI);
        g.drawLine(ilk,80,getWidth()-ilk,80);
        g.setPaint(new GradientPaint(ilk,80,ArayuzStili.YESIL,ilk+sira*adim,80,ArayuzStili.MAVI));
        g.drawLine(ilk,80,ilk+sira*adim,80);
        for (int i=0;i<rota.size();i++) {
            int x=ilk+i*adim;
            if (i==sira) {
                g.setColor(new Color(0xdce8ff));
                g.fillOval(x-15,65,30,30);
            }
            g.setColor(i<sira ? ArayuzStili.YESIL : i==sira ? ArayuzStili.MAVI : new Color(0xb2c1d5));
            g.fillOval(x-10,70,20,20);
            g.setColor(Color.WHITE);
            if (i<sira) {
                g.setStroke(new BasicStroke(1.7f));
                g.drawPolyline(new int[]{x-4,x-1,x+4}, new int[]{80,83,77},3);
            } else g.fillOval(x-3,77,6,6);
            String ad = rota.get(i).getAd();
            g.setFont(ArayuzStili.yazi(adim < 155 ? 12 : 13, i==sira ? Font.BOLD : Font.PLAIN));
            g.setColor(getBackground().equals(Tema.KART)?Tema.METIN:i==sira ? ArayuzStili.MAVI : ArayuzStili.SOLUK);
            g.drawString(ad,x-g.getFontMetrics().stringWidth(ad)/2,117);
        }
        g.dispose();
    }

    static void misafir(JFrame pencere, KargoSistemi sistem, Kargo kargo) {
        JDialog dialog = new JDialog(pencere, "Kargo takibi", true);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        JPanel panel = new JPanel(new BorderLayout(0,12));
        panel.setBorder(BorderFactory.createEmptyBorder(18,20,18,20));
        var ozet = new TakipOzeti(sistem,kargo);
        panel.add(ozet,BorderLayout.NORTH);
        JTextArea metin = new JTextArea(ozet.ekYukseklik()>0 ? 5 : 7,40);
        Runnable guncelle = () -> {
            ozet.guncelle();
            int onceki = metin.getCaretPosition();
            misafirBilgisi(metin,kargo);
            metin.setCaretPosition(Math.min(onceki,metin.getDocument().getLength()));
        };
        panel.add(new HaritaPaneli(sistem,kargo,null,guncelle),BorderLayout.CENTER);
        metin.setEditable(false);
        metin.setLineWrap(true);
        metin.setWrapStyleWord(true);
        ArayuzStili.alan(metin);
        JScrollPane kaydir = new JScrollPane(metin);
        kaydir.setBorder(null);
        var kapat = new ModernDugme("Kapat",Color.WHITE,ArayuzStili.KOYU);
        kapat.addActionListener(e->dialog.dispose());
        var alt = new JPanel(new BorderLayout(12,0));
        alt.add(kaydir);
        alt.add(kapat,BorderLayout.EAST);
        panel.add(alt,BorderLayout.SOUTH);
        panel.registerKeyboardAction(e->dialog.dispose(),KeyStroke.getKeyStroke("ESCAPE"),JComponent.WHEN_IN_FOCUSED_WINDOW);
        Tema.uygula(panel);
        dialog.setContentPane(panel);
        dialog.setSize(Math.min(970,pencere.getWidth()),Math.min(710,pencere.getHeight()));
        dialog.setLocationRelativeTo(pencere);
        dialog.setVisible(true);
    }

    private static void misafirBilgisi(JTextArea metin,Kargo kargo) {
        KisiselBilgiMaskeleyici maske = new KisiselBilgiMaskeleyici();
        String bilgi = "Gönderici   " + maske.ad(kargo.getGonderici().getAd())
            + "       Alıcı   " + maske.ad(kargo.getAlici().getAd())
            + "       Telefon   " + maske.telefon(kargo.getAlici().getTelefon())
            + "\nAdres   " + maske.adres(kargo.getAlici().getAdres())
            + "\n" + kargo.getTeslimatTercihi().getBaslik() + "   " + kargo.getSubeBeklemeBilgisi();
        if (kargo.getTeslimAlan()!=null) bilgi += "    Teslim alan   " + maske.ad(kargo.getTeslimAlan());
        if (kargo.getKurye() != null) bilgi += "\nKurye   " + maske.ad(kargo.getKurye().ad()) + "    ·    " + kargo.getKurye().arac();
        metin.setText(bilgi + "\n");
        for (KargoHareketi h : kargo.getHareketler().reversed()) {
            metin.append("\n" + h.getZaman() + "     " + h.getKonum() + "     " + HalkaAcikTakipGorunumu.guvenliAciklama(h));
        }
    }
}
