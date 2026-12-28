import java.awt.*;
import java.awt.event.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import javax.swing.*;

final class PaketModeli extends JPanel {
    private final BufferedImage etiket;
    private final double en,boy,yukseklik;
    private double aci=.42, acilis;
    private int sonX;

    PaketModeli(Kargo k) {
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
        setToolTipText("Kutuyu döndürmek için sürükleyin. Başlangıca dönmek için çift tıklayın.");
        getAccessibleContext().setAccessibleName("Üç boyutlu paket · "+k.getTakipNumarasi());
        etiket=KargoEtiketi.kare(k.getTakipNumarasi());
        Paket paket=k.getPaket();
        double olcek=95.0/Math.max(1,Math.max(paket.en(),Math.max(paket.boy(),paket.yukseklik())));
        en=paket.en()==0?94:Math.max(45,paket.en()*olcek);
        boy=paket.boy()==0?58:Math.max(32,paket.boy()*olcek);
        yukseklik=paket.yukseklik()==0?69:Math.clamp(paket.yukseklik()*olcek,35,76);
        var fare=new MouseAdapter(){
            public void mousePressed(MouseEvent e){sonX=e.getX();}
            public void mouseDragged(MouseEvent e){
                aci+=(e.getX()-sonX)*.016;
                sonX=e.getX();
                repaint();
            }
            public void mouseClicked(MouseEvent e){if(e.getClickCount()==2){aci=.42;repaint();}}
        };
        addMouseListener(fare);
        addMouseMotionListener(fare);
        if(k.getDurum()==KargoDurumu.TESLIM_EDILDI) {
            Timer saat=new Timer(20,e->{
                acilis=Math.min(1,acilis+.015);
                repaint();
                if(acilis>=1)((Timer)e.getSource()).stop();
            });
            addHierarchyListener(e->{if(isShowing() && acilis<1)saat.start();else saat.stop();});
        }
    }

    // Kutunun merkezi orijin. x sağa, y aşağıya, z izleyiciye doğru artar.
    private Point nokta(double x,double y,double z) {
        double cos=Math.cos(aci), sin=Math.sin(aci), egim=.35+.28*acilis;
        return new Point((int)Math.round(x*cos-z*sin),(int)Math.round(y*Math.cos(egim)+(z*cos+x*sin)*Math.sin(egim)));
    }

    private void yuz(Graphics2D g,int renk,Point... noktalar){
        Polygon p=new Polygon();
        for(Point a:noktalar)p.addPoint(a.x,a.y);
        g.setColor(new Color(renk));g.fill(p);
        g.setColor(new Color(111,60,24,115));g.draw(p);
    }

    private void ust(Graphics2D g,int renk,double x,double z){
        double y=-yukseklik;
        yuz(g,renk,nokta(-x,y,-z),nokta(x,y,-z),nokta(x,y,z),nokta(-x,y,z));
    }

    protected void paintComponent(Graphics grafik) {
        Graphics2D g=(Graphics2D)grafik.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.translate(getWidth()/2.,getHeight()/2.);
        double oran=Math.min(getWidth()/310.,getHeight()/240.)*(1-.19*acilis);
        g.scale(oran,oran);
        g.translate(0,19*acilis);
        g.setColor(new Color(19,43,63,26));g.fillOval(-113,(int)yukseklik-3,226,30);
        double x=Math.sin(aci)>=0?en:-en;
        double z=Math.cos(aci)>=0?boy:-boy;
        double y=yukseklik;
        yuz(g,0x78472c,nokta(-x,-y,-z),nokta(x,-y,-z),nokta(x,-y,z),nokta(-x,-y,z));
        yuz(g,0xc17b43,nokta(x,-y,-z),nokta(x,-y,z),nokta(x,y,z),nokta(x,y,-z));
        Point a=nokta(-en,-y,z),b=nokta(en,-y,z),c=nokta(-en,y,z);
        yuz(g,0xf1b570,a,b,nokta(en,y,z),c);
        if(acilis>0){
            ust(g,0x203e58,.82*en,.8*boy);
            ust(g,0xff812b,.14*en,.8*boy);
            ust(g,0xff812b,.82*en,.14*boy);
        }
        double donus=2.46*acilis*acilis*(3-2*acilis);
        for(double kenar:new double[]{-x,x}){
            double u=kenar*(1-Math.cos(donus)),v=-y-en*Math.sin(donus);
            yuz(g,0xffd99e,nokta(kenar,-y,-boy),nokta(u,v,-boy),nokta(u,v,boy),nokta(kenar,-y,boy));
        }
        if(acilis==0){
            yuz(g,0xffedc3,nokta(-13,-y,-boy),nokta(13,-y,-boy),nokta(13,-y,boy),nokta(-13,-y,boy));
        }
        if(z>0){
            var yuz=(Graphics2D)g.create();
            yuz.transform(new AffineTransform((b.x-a.x)/(2*en),(b.y-a.y)/(2*en),0,(c.y-a.y)/(2*y),a.x,a.y));
            yuz.setColor(new Color(0xffedc3));yuz.fillRect((int)en-13,0,26,(int)(2*y));
            int boyut=(int)Math.min(2*y-12,2*en-12);
            yuz.drawImage(etiket,(int)en-boyut/2,(int)y-boyut/2,boyut,boyut,null);
            yuz.dispose();
        }
        g.dispose();
    }
}
