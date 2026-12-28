import javax.swing.*;
import java.awt.*;
import java.util.Set;

// Geçmiş ve demo için bağımsız bir rota. Canlı saati ve gerçek araç konumunu değiştirmez.
final class SevkHaritasi extends JPanel {
    private final YolRotasi.Hat hat;
    private HaritaZemini zemin;
    private YolServisi yollar;
    double oran;

    SevkHaritasi(KargoSistemi sistem,Kargo k,boolean donus) {
        var bas=k.cikisSubesi()==k.varisSubesi()?sistem.getRota(k).get(2):k.cikisSubesi().konum();
        var son=k.varisSubesi().konum();
        hat=donus?new YolRotasi.Hat(son,bas):new YolRotasi.Hat(bas,son);
        setBackground(ArayuzStili.KOYU);
    }

    public void addNotify() {
        super.addNotify();
        zemin=new HaritaZemini(this,true);
        yollar=new YolServisi(this::repaint);
        yollar.iste(Set.of(hat));
    }

    public void removeNotify() {
        yollar.kapat();
        zemin.kapat();
        super.removeNotify();
    }

    protected void paintComponent(Graphics grafik) {
        super.paintComponent(grafik);
        if(yollar==null)return;
        var g=(Graphics2D)grafik.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        var yol=yollar.bul(hat);
        int w=getWidth(),h=getHeight();
        if(yol!=null) {
            var r=yol.sinirlar();
            int z=16;
            while(z>4 && (r.getWidth()*(256<<z)>w-120 || r.getHeight()*(256<<z)>h-110)) z--;
            int boy=256<<z,sol=(int)(r.getCenterX()*boy)-w/2,ust=(int)(r.getCenterY()*boy)-h/2;
            zemin.guncelle(z,sol,ust);
            zemin.ciz(g,sol,ust);
            g.translate(-sol,-ust);
            g.setStroke(new BasicStroke(7,1,1));
            g.setColor(ArayuzStili.KOYU);
            g.draw(yol.cizgi(boy));
            g.setStroke(new BasicStroke(4,1,1));
            g.setColor(new Color(0x57ecce));
            g.draw(yol.cizgi(boy));
            g.translate(sol,ust);
            for(double yer:new double[]{0,1,oran}) {
                var p=yol.konum(yer);
                int x=(int)(p.x*boy)-sol,y=(int)(p.y*boy)-ust;
                g.setColor(Color.WHITE);
                g.fillOval(x-8,y-8,16,16);
                if(yer==oran) {
                    g.setColor(ArayuzStili.SECILI);
                    g.fillOval(x-21,y-21,42,42);
                    g.setColor(ArayuzStili.KOYU);
                    new Simge("kurye",26).paintIcon(this,g,x-13,y-13);
                }
            }
        } else {
            g.setColor(Color.WHITE);
            g.drawString("Yol verisi bekleniyor…",w/2-64,h/2);
        }
        g.setColor(ArayuzStili.KOYU);
        g.fillRoundRect(8,h-33,270,26,12,12);
        g.setColor(Color.WHITE);
        g.drawString("Rota canlandırması  ·  © OpenStreetMap  ·  OSRM",16,h-15);
        g.dispose();
    }
}
