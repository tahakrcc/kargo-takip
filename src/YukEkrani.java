import java.awt.*;
import java.awt.event.*;
import javax.swing.*;

final class YukEkrani extends JPanel {
    private final Cizim3D c=new Cizim3D();
    private final DepoModelleri m=new DepoModelleri(c);
    private final YukPlani plan;
    private final JComboBox<YukPlani.Yer> secim;
    private String son="";
    private double aci=-.32;

    private YukEkrani(YukPlani plan){
        this.plan=plan;
        secim=new JComboBox<>(plan.yerler().toArray(YukPlani.Yer[]::new));
        secim.addActionListener(e->repaint());
        setPreferredSize(new Dimension(720,340));
        setBackground(new Color(0x10283e));
        var fare=new MouseAdapter(){
            int x;
            public void mousePressed(MouseEvent e){ x=e.getX(); }
            public void mouseDragged(MouseEvent e){
                aci=Math.clamp(aci+(e.getX()-x)*.01,-1,1);
                x=e.getX();repaint();
            }
            public void mouseClicked(MouseEvent e){
                var k=c.sec(e.getPoint(),getWidth(),getHeight());
                for(var y:plan.yerler()) if(y.k()==k) secim.setSelectedItem(y);
            }
        };
        addMouseListener(fare);addMouseMotionListener(fare);
    }

    protected void paintComponent(Graphics g){
        super.paintComponent(g);
        var secili=(YukPlani.Yer)secim.getSelectedItem();
        int ilk=secili==null?0:(secili.bolme()-1)/6*6;
        c.basla(getWidth(),getHeight(),aci,.45,1.65,-.65,1.6,0,false);
        c.kutu(-1,.55,0,11.1,.32,2.7,0x4e7187);
        c.kutu(-5.4,.83,0,2.25,2.8,2.7,0xf47430);
        c.kutu(-5.5,2.04,0,1.8,1.21,2.74,0x284867);
        c.kutu(.08,.84,-1.2,8.66,3.03,.16,0x254358);
        c.kutu(.08,2.21,.02,8.66,.1,2.52,0x9cb8cd);
        for(int i=0;i<=6;i++) c.kutu(-4.24+i*1.44,.88,1.17,.06,2.92,.08,0x74a2bb);
        for(double x:new double[]{-5.4,3.23}){
            c.kutu(x,0,1,1,.94,.8,0x081625);
            c.kutu(x+.01,.22,1.41,.51,.51,.08,0x98afbb);
        }
        m.yazi("TK",-5.42,1.51,1.36,.74,.51,0xffffff);
        m.yazi("KAPI",4.94,1.12,1.38,1,.34,0x70f5cc);
        for(var y:plan.yerler()){
            int i=y.bolme()-ilk;
            if(i<1 || i>6) continue;
            double x=5.12-i*1.44,h=y.ust()?2.32:.9;
            if(y==secili) c.kutu(x,h,.12,1.36,.07,2.65,0xff4cf3bd);
            m.koli(y.k(),x,h+.08,.48,1.18,0,true);
            m.yazi(y.durak()==0?"–":""+y.durak(),x-.32,h+.62,1.09,.32,.35,0x162f46);
            if(y==secili) c.kutu(x,h+1.14,.53,1.18,.05,1.17,0xff4cf3bd);
        }
        c.goster((Graphics2D)g,getWidth(),getHeight());
    }

    static void ac(Component ekran,KargoSistemi s,Kurye kurye){
        var plan=YukPlani.olustur(s,kurye);
        var alan=new YukEkrani(plan);
        var saat=new Timer(500,e->{
            String no=s.akis().secilenPaket.getOrDefault(kurye,"");
            if(alan.son.equals(no)) return;
            alan.son=no;
            for(var y:plan.yerler()) if(y.k().getTakipNumarasi().equals(no)) alan.secim.setSelectedItem(y);
        });
        saat.start();
        try {
            Pencere.bilgi(ekran,new Object[]{alan.secim,alan,
                "Yükleme sırası   "+String.join(" → ",plan.yerler().reversed().stream().map(y->y.k().getTakipNumarasi()).limit(7).toList())+
                (plan.yerler().size()>7?" …":""),"Paketi seçin veya aracı sürükleyin. Seçilen bölümün 6 rafı gösterilir."},kurye.plaka()+"   /   "+plan.yerler().size()+" paket   /   %"+plan.doluluk()+" dolu",JOptionPane.PLAIN_MESSAGE);
        } finally { saat.stop(); }
    }
}
