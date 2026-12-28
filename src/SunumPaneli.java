import java.awt.*;
import java.util.Map;
import javax.swing.*;

final class SunumPaneli extends JPanel {
    private final SunumHatti hat;
    private final DepoKamerasi kamera=new DepoKamerasi((k,p)->{});
    private final PaketYolculugu tur=PaketYolculugu.ornek();
    private final Timer saat=new Timer(40,e->tik());
    private final JLabel baslik=Sayfa.yazi("",21,Font.BOLD,Color.WHITE);
    private final JLabel detay=Sayfa.yazi("",14,Font.BOLD,new Color(0x75e7ca));
    private final JLabel kod=new JLabel("",SwingConstants.CENTER);
    private final JProgressBar ilerleme=new JProgressBar(0,1000);
    private final JComboBox<String> hiz=new JComboBox<>(new String[]{"1×","2×","4×","8×","16×"});
    private final JButton oynat=tus("Duraklat",this::oynat);
    private final JCheckBox bekle=new JCheckBox("Telefondan QR bekle");
    private SunumTuru demo=new SunumTuru();
    private SevkHaritasi yol;
    private boolean durdu;
    private long son;

    SunumPaneli(SunumHatti hat){
        super(new BorderLayout(8,12));
        this.hat=hat;
        setBackground(ArayuzStili.KOYU);
        setBorder(BorderFactory.createEmptyBorder(16,16,16,16));
        setPreferredSize(new Dimension(928,535));
        var ust=new JPanel(new GridLayout(2,1,0,5));
        ust.setOpaque(false);
        ust.add(baslik);ust.add(detay);
        add(ust,BorderLayout.NORTH);
        var alt=new JPanel(new BorderLayout(0,8));
        var tuslar=new JPanel(new FlowLayout(FlowLayout.CENTER,8,0));
        alt.setOpaque(false);tuslar.setOpaque(false);
        tuslar.add(tus("Önceki",()->git(tur.sira()-1)));
        tuslar.add(oynat);
        tuslar.add(tus("Sonraki",()->git(tur.sira()+1)));
        tuslar.add(hiz);
        bekle.setOpaque(false);bekle.setForeground(Color.WHITE);
        bekle.setToolTipText("Kurye telefonunda Hesabım → Sunuma katıl. Kamera için uygulamayı kullanın.");
        tuslar.add(bekle);
        ilerleme.setUI(new javax.swing.plaf.basic.BasicProgressBarUI());
        ilerleme.setBorder(null);
        ilerleme.setPreferredSize(new Dimension(100,5));
        ilerleme.setBackground(new Color(0x304c5d));
        ilerleme.setForeground(new Color(0x79d8c7));
        alt.add(tuslar);alt.add(ilerleme,BorderLayout.NORTH);add(alt,BorderLayout.SOUTH);
        kod.setPreferredSize(new Dimension(240,300));
        kod.setForeground(Color.WHITE);
        kod.setVerticalTextPosition(JLabel.BOTTOM);
        kod.setHorizontalTextPosition(JLabel.CENTER);
        add(kod,BorderLayout.EAST);
        kamera.sifirla(true);
        sahne();
    }
    private JButton tus(String ad,Runnable islem){
        var b=new ModernDugme(ad,new Color(0x28475c),Color.WHITE);
        b.addActionListener(e->islem.run());
        return b;
    }
    private void oynat(){
        if(tur.bitti()){git(0);return;}
        durdu=!durdu;
        oynat.setText(durdu?"Oynat":"Duraklat");
    }
    private void git(int hedef){
        if(hedef<=tur.sira()) demo=new SunumTuru();
        tur.git(hedef);
        durdu=false;
        oynat.setText("Duraklat");
        sahne();
    }
    private void sahne(){
        demo.ilerle(tur.sira());
        var asama=tur.adim().sahne();
        baslik.setText("SUNUM    /    "+(tur.sira()+1)+"  ·  "+(tur.sira()==0?"Sipariş, paketleme ve tartım":asama.ad));
        detay.setText(demo.aciklama());
        if(yol!=null){remove(yol);yol=null;}
        if(asama==PaketYolculugu.Asama.YOL){
            remove(kamera);
            yol=new SevkHaritasi(demo.sistem,demo.kargo,false);
            add(yol);
        }else{
            if(kamera.getParent()==null)add(kamera);
            kamera.goster(tur,demo.kargo,Map.of(),0);
        }
        ilerleme.setValue(tur.sira()*1000/tur.adet());
        hat.yayinla(demo.qr);
        kod.setVisible(!demo.qr.isEmpty());
        if(kod.isVisible()){
            var resim=new TakipKaresi("SUNUM|"+demo.qr,true).resim();
            kod.setIcon(new ImageIcon(resim.getScaledInstance(210,210,Image.SCALE_REPLICATE)));
            kod.setText("Sunum QR  ·  Sıra sizde");
        }
        revalidate();repaint();
    }
    void tik(){
        long simdi=System.nanoTime();
        double dt=Math.min(.2,(simdi-son)/1e9)*(1<<hiz.getSelectedIndex());
        son=simdi;
        if(!demo.qr.isEmpty())hat.yayinla(demo.qr);
        if(durdu || tur.bitti())return;
        if(tur.sira()==9 && tur.oran()>=.56 && !demo.qr.isEmpty()){
            boolean tarandi=!hat.onay().isEmpty();
            if(bekle.isSelected() && !tarandi){kod.setText("Kurye taraması bekleniyor");return;}
            demo.teslim(tarandi?hat.onay():demo.qr);
            hat.yayinla("");
            kod.setIcon(null);
            kod.setText(tarandi?"Telefondan doğrulandı":"Otomatik QR doğrulandı");
            detay.setText(demo.aciklama());
        }
        tur.ilerle(dt);
        if(demo.adim!=tur.sira())sahne();
        ilerleme.setValue((int)((tur.sira()+tur.oran())*1000/tur.adet()));
        if(yol!=null){yol.oran=tur.oran();yol.repaint();}
        else{kamera.zaman+=dt;kamera.kamera(dt);kamera.repaint();}
        if(tur.bitti()){
            baslik.setText("Operasyon özeti    /    1 sipariş   ·   1 teslimat   ·   0 açık paket");
            oynat.setText("Baştan");
        }
    }
    static void ac(Component parent,SunumHatti hat){
        var p=new SunumPaneli(hat);
        p.son=System.nanoTime();
        p.saat.start();
        try {Pencere.bilgi(parent,p,"TK Kargo  /  Örnek sipariş",JOptionPane.PLAIN_MESSAGE);}
        finally {p.saat.stop();hat.yayinla("");}
    }
}
