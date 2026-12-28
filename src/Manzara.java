import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.time.format.DateTimeFormatter;
import javax.swing.*;

final class Manzara extends JPanel {
    private static final Color MINT = new Color(0x7ae0ca);
    private static final DateTimeFormatter SAAT = DateTimeFormatter.ofPattern("HH:mm");
    private final boolean giris;
    private final Simulasyon sim;
    private final Timer zaman = new Timer(240, e -> repaint(Math.max(0,getWidth()-230),0,230,getHeight()));

    Manzara(boolean giris, Simulasyon sim) {
        super(new BorderLayout());
        this.giris = giris;
        this.sim = sim;
        setOpaque(false);
        addHierarchyListener(e -> {
            if (!giris && isShowing()) zaman.start();
            else zaman.stop();
        });
    }

    protected void paintComponent(Graphics grafik) {
        Graphics2D g = (Graphics2D) grafik.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w=getWidth(), h=getHeight();
        if (!giris) g.clip(new RoundRectangle2D.Double(0,0,w,h,20,20));
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0,0,ArayuzStili.KOYU,giris?0:w,h,new Color(0x174955)));
        g.fillRect(0,0,w,h);
        if (giris) ag(g,w,h);
        else if (w>740) durum(g,w,h);
        g.dispose();
    }

    private void durum(Graphics2D g,int w,int h) {
        int y=h/2-11;
        g.setColor(new Color(255,255,255,88));
        g.drawLine(w-185,y,w-35,y);
        for(int x=w-185;x<=w-35;x+=75) durak(g,x,y,4);
        int konum=(int)(System.currentTimeMillis()%18000/120);
        g.setColor(MINT);
        g.fillOval(w-188+konum,y-3,6,6);
        g.setFont(ArayuzStili.yazi(13,Font.PLAIN));
        g.setColor(ArayuzStili.MENU);
        String bilgi="Hava  ·  "+sim.hava()+"   /   "+SunumSaati.simdi().format(SAAT);
        g.drawString(bilgi,w-110-g.getFontMetrics().stringWidth(bilgi)/2,y+29);
    }

    private void ag(Graphics2D g,int w,int h) {
        g.translate(0,h);
        g.scale(w/540.,Math.min((h-295)/330.,1.6));
        g.setColor(new Color(158,218,222,28));
        for(int i=-300;i<850;i+=35) {
            g.drawLine(i,0,i+230,-305);
            g.drawLine(i,-305,i+405,0);
        }
        int[] x={-10,85,153,245,324,400,474,555};
        int[] y={-105,-105,-196,-196,-90,-90,-188,-188};
        g.setStroke(new BasicStroke(3,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.setColor(MINT);
        g.drawPolyline(x,y,x.length);
        g.setFont(ArayuzStili.yazi(15,Font.BOLD));
        durak(g,85,-105,7);
        g.drawString("Merkez",55,-72);
        durak(g,245,-196,7);
        g.drawString("Yeşilyurt",213,-220);
        durak(g,400,-90,7);
        g.drawString("Battalgazi",362,-57);
    }

    private void durak(Graphics2D g,int x,int y,int r) {
        g.setColor(new Color(122,224,202,40));
        g.fillOval(x-r*2,y-r*2,r*4,r*4);
        g.setColor(MINT);
        g.fillOval(x-r,y-r,r*2,r*2);
        g.setColor(ArayuzStili.KOYU);
        g.fillOval(x-r/2,y-r/2,r,r);
        g.setColor(Color.WHITE);
    }
}
