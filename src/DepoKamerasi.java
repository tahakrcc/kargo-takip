import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.Map;
import java.util.function.BiConsumer;

final class DepoKamerasi extends JPanel {
    private final DepoSahnesi sahne=new DepoSahnesi();
    private double aci,egim,zoom,merkezX,merkezZ;
    private boolean otomatik;
    private final Point etiket=new Point();
    private Kargo kargo;
    private int raf;
    private Map<String,Kargo> stok=Map.of();
    private PaketYolculugu tur;
    double zaman;
    boolean gece;

    DepoKamerasi(BiConsumer<Kargo,Point> bilgi) {
        sifirla(false);
        var fare=new MouseAdapter() {
            private Point bas;
            private boolean suruklendi;
            public void mousePressed(MouseEvent e) { bas=e.getPoint(); suruklendi=false; }
            public void mouseDragged(MouseEvent e) {
                if(bas==null || bas.distance(e.getPoint())<2)return;
                otomatik=false;
                suruklendi=true;
                if(e.isShiftDown() || SwingUtilities.isRightMouseButton(e)){
                    double dx=(e.getX()-bas.x)*23./getWidth()/zoom;
                    double dz=(e.getY()-bas.y)*23./getWidth()/zoom/Math.sin(egim);
                    merkezX=Math.clamp(merkezX-dx*Math.cos(aci)-dz*Math.sin(aci),-10,10);
                    merkezZ=Math.clamp(merkezZ+dx*Math.sin(aci)-dz*Math.cos(aci),-6,6);
                    bas=e.getPoint();
                    repaint();
                    return;
                }
                aci+=(e.getX()-bas.x)*.009;
                egim=Math.clamp(egim+(e.getY()-bas.y)*.006,.2,1.33);
                bas=e.getPoint();
                repaint();
            }
            public void mouseWheelMoved(MouseWheelEvent e) {
                otomatik=false;
                zoom=Math.clamp(zoom*Math.pow(.91,e.getPreciseWheelRotation()),.65,3);
                repaint();
            }
            public void mouseReleased(MouseEvent e) {
                if(suruklendi)return;
                var k=sec(e.getPoint());
                if(k!=null)bilgi.accept(k,e.getPoint());
                else if(e.getClickCount()==2)sifirla(false);
            }
            public void mouseMoved(MouseEvent e) {
                setCursor(Cursor.getPredefinedCursor(sec(e.getPoint())==null?Cursor.MOVE_CURSOR:Cursor.HAND_CURSOR));
            }
        };
        addMouseListener(fare);
        addMouseMotionListener(fare);
        addMouseWheelListener(fare);
        getAccessibleContext().setAccessibleName("3D depo. Döndürmek için sürükleyin. Yaklaşmak için tekerleği kullanın.");
    }

    private Kargo sec(Point p) {
        if(sahne.isaret && p.distance(etiket)<17)return kargo;
        return sahne.c.sec(p,getWidth(),getHeight());
    }

    void isiHaritasi(){
        sahne.yogunluk=!sahne.yogunluk;
        sifirla(false);
        if(sahne.yogunluk){
            aci=0; egim=.28; zoom=1.74; merkezZ=-4;
        }
    }
    String rafAdi(Kargo k){
        return stok.entrySet().stream().filter(e->e.getValue()==k).map(Map.Entry::getKey).findFirst().orElse("");
    }

    void sifirla(boolean izle) {
        aci=-.39; egim=.55; zoom=1;
        merkezX=merkezZ=0;
        otomatik=izle;
        repaint();
    }

    void goster(PaketYolculugu yol,Kargo k,Map<String,Kargo> plan,int yer) {
        tur=yol;
        kargo=k;
        stok=plan;
        raf=yer;
        repaint();
    }

    void kamera(double dt) {
        if(!otomatik || tur==null)return;
        double q=1-Math.exp(-dt*3.2);
        boolean teslim=tur.adim().sahne()==PaketYolculugu.Asama.TESLIM;
        double hedef=teslim?1.14:sahne.isaret?1.49:1.06;
        zoom+=(hedef-zoom)*q;
        aci+=(-.3+.31*Math.sin(zaman*.44)-aci)*q;
        merkezX+=((sahne.isaret?Math.clamp(sahne.x*.73,-5,5):0)-merkezX)*q;
        merkezZ+=((sahne.isaret?sahne.z*.58:0)-merkezZ)*q;
    }

    protected void paintComponent(Graphics grafik) {
        int w=getWidth(),h=getHeight();
        if(tur==null || w<3 || h<3)return;
        var g=(Graphics2D)grafik.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new RadialGradientPaint(w*.43f,h*.45f,Math.max(w,h)*.72f,new float[]{0,1},
            new Color[]{new Color(gece?0x183460:0x365c75),new Color(gece?0x060d22:0x0c2035)}));
        g.fillRect(0,0,w,h);
        g.setColor(new Color(197,229,255,38));
        for(int i=16;i<w;i+=24) for(int j=16;j<h;j+=24) g.fillRect(i,j,2,2);
        boolean ev=tur.adim().sahne()==PaketYolculugu.Asama.TESLIM;
        double oran=Math.min(2,Math.sqrt(1_650_000./w/h));
        int en=(int)(w*oran), boy=(int)(h*oran);
        sahne.c.basla(en,boy,aci,egim,zoom*(ev?1.66:1),merkezX,ev?1.65:1.85,merkezZ,gece);
        sahne.ciz(tur.adim(),tur.oran(),zaman,kargo,stok,raf,gece);
        sahne.c.goster(g,w,h);
        if(sahne.yogunluk && !ev){
            g.setFont(ArayuzStili.yazi(13,Font.BOLD));
            g.setColor(new Color(0x102a40));
            g.fillRoundRect(14,12,318,33,14,14);
            g.setColor(Color.WHITE);
            g.drawString("Raf yoğunluğu   ·   Yeşil boş, kırmızı dolu",26,34);
        }
        if(gece && !ev) {
            for(double a:new double[]{-9.75,9.74}) {
                parilti(g,a,2.85,3.9,oran,0xffd588);
                parilti(g,a,0,4.12,oran,0xffbc45);
            }
            for(int i=-9;i<=9;i+=2)parilti(g,i,3.61,-5.54,oran,0x78eaff);
        }
        if(sahne.isaret) {
            var p=sahne.c.nokta(sahne.x,sahne.y,sahne.z);
            int x=(int)(p.x()*w/en),y=(int)(p.y()*h/boy)-24;
            etiket.setLocation(x,y);
            g.setColor(new Color(255,145,52,67));
            g.fillOval(x-17,y-17,34,34);
            g.setColor(ArayuzStili.SECILI);
            g.fillOval(x-11,y-11,22,22);
            g.fillPolygon(new int[]{x-8,x+8,x},new int[]{y+6,y+6,y+17},3);
            g.setColor(Color.WHITE);
            g.fillOval(x-5,y-5,10,10);
        }
        if(ev && tur.oran()>.4) {
            String metin=tur.oran()<.69?"Teslimat kontrolü":"Teslimat tamamlandı";
            g.setFont(ArayuzStili.yazi(14,Font.BOLD));
            int genislik=g.getFontMetrics().stringWidth(metin)+36;
            g.setColor(new Color(tur.oran()<.69?0x173957:0x00685f));
            g.fillRoundRect(16,16,genislik,34,16,16);
            g.setColor(Color.WHITE);
            g.drawString(metin,34,38);
        }
        g.dispose();
    }

    private void parilti(Graphics2D g,double x,double y,double z,double oran,int renk) {
        var p=sahne.c.nokta(x,y,z);
        float a=(float)(p.x()/oran),b=(float)(p.y()/oran);
        int r=getHeight()/13+1;
        g.setPaint(new RadialGradientPaint(a,b,r,new float[]{0,1},
            new Color[]{new Color(renk|0x6f000000,true),new Color(renk,true)}));
        g.fillOval((int)a-r,(int)b-r,2*r,2*r);
    }
}
