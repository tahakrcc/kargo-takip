import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

final class KuryeIsaretleri {
    final KuryeRotasi rota;
    private Consumer<KuryeRotasi.Durak> sec=d->{};
    private final Map<Point,KuryeRotasi.Durak> yerler=new LinkedHashMap<>();
    private KuryeRotasi.Durak secili;

    KuryeIsaretleri(KuryeRotasi rota) {
        this.rota=rota;
    }

    void secildiginde(Consumer<KuryeRotasi.Durak> sec) {
        this.sec=sec;
    }

    static Color renk(KuryeRotasi.Durak d) {
        if(d.bekliyor()) return new Color(0xb5520c);
        return d.sira()==1 ? ArayuzStili.YESIL : ArayuzStili.MAVI;
    }

    KuryeRotasi.Durak yakin(Point p) {
        for(var e:yerler.entrySet()) if(e.getKey().distance(p)<=17) return e.getValue();
        return null;
    }

    void sec(KuryeRotasi.Durak d) {
        secili=d;
        sec.accept(d);
    }

    // Aynı binadaki paketlerin numaralarını ayır, bağlantı çizgisini gerçek hedefte bırak.
    private Point konum(int x,int y,int w,int h,Point arac) {
        for(int halka=1;halka<=6;halka++) {
            int r=halka*40;
            for(int i=0;i<6*halka;i++) {
                double aci=i*Math.PI/(3*halka)+(y>h/2?Math.PI:0);
                var p=new Point(x+(int)Math.round(r*Math.sin(aci)),y-(int)Math.round(r*Math.cos(aci)));
                if(p.x<20 || p.x>w-20 || p.y<62 || p.y>h-48) continue;
                if(arac!=null && arac.distance(p)<39) continue;
                if(yerler.keySet().stream().noneMatch(q->q.distance(p)<38)) return p;
            }
        }
        return new Point(x,y);
    }

    void ciz(Graphics2D g,int sol,int ust,int olcek,int w,int h,Point arac) {
        yerler.clear();
        g.setStroke(new BasicStroke(2,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        for(var d:rota.duraklar()){
            int x=(int)Math.round(d.hedef().x()*olcek)-sol;
            int y=(int)Math.round(d.hedef().y()*olcek)-ust;
            if(x<0 || y<0 || x>w || y>h) continue;
            Point p=konum(x,y,w,h,arac);
            yerler.put(p,d);
            g.setColor(renk(d));
            g.drawLine(x,y,p.x,p.y);
            g.fillOval(x-5,y-5,10,10);
            g.setColor(Color.WHITE);
            g.fillOval(x-2,y-2,4,4);
        }
        for(var e:yerler.entrySet()) {
            int x=e.getKey().x,y=e.getKey().y;
            var d=e.getValue();
            if(d.equals(secili)) {
                g.setColor(ArayuzStili.KOYU);
                g.fillOval(x-19,y-19,38,38);
            }
            g.setColor(Color.WHITE);
            g.fillOval(x-16,y-16,32,32);
            g.setColor(renk(d));
            g.fillOval(x-14,y-14,28,28);
            g.setColor(Color.WHITE);
            g.setFont(ArayuzStili.yazi(d.sira()<100?14:11,Font.BOLD));
            g.drawString(d.numara(),x-g.getFontMetrics().stringWidth(d.numara())/2,y+5);
        }
    }
}
