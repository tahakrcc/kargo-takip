import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

final class YogunlukHaritasi extends JPanel {
    private final List<YolRotasi.Nokta> noktalar;
    private HaritaZemini zemin;

    YogunlukHaritasi(KargoSistemi sistem) {
        noktalar=sistem.kargolariGetir().stream()
            .filter(k->!k.kapandiMi() && k.varisSubesi().il().equals("Malatya"))
            .map(k->new YolRotasi.Nokta(sistem.getRota(k).getLast())).toList();
        setOpaque(false);
        getAccessibleContext().setAccessibleName("Malatya · "+noktalar.size()+" açık gönderi");
    }
    public void addNotify(){super.addNotify();zemin=new HaritaZemini(this,false);}
    public void removeNotify(){zemin.kapat();super.removeNotify();}

    protected void paintComponent(Graphics grafik) {
        if(zemin==null)return;
        var g=(Graphics2D)grafik.create();
        int w=getWidth(),h=getHeight();
        int z=w>=610?13:12;
        int olcek=256<<z;
        var merkez=new YolRotasi.Nokta(38.35,38.314);
        int sol=(int)(merkez.x()*olcek)-w/2,ust=(int)(merkez.y()*olcek)-h/2;
        g.clip(new RoundRectangle2D.Double(0,0,w,h,24,24));
        g.setColor(ArayuzStili.CIZGI);g.fillRect(0,0,w,h);
        zemin.guncelle(z,sol,ust);
        boolean hazir=zemin.ciz(g,sol,ust);
        g.setColor(new Color(255,255,255,55));g.fillRect(0,0,w,h);
        for(var p:noktalar){
            int x=(int)(p.x()*olcek)-sol,y=(int)(p.y()*olcek)-ust;
            g.setPaint(new RadialGradientPaint(x,y,42,new float[]{0,.4f,1},
                new Color[]{new Color(215,47,22,218),new Color(255,120,22,123),new Color(255,205,0,0)}));
            g.fillOval(x-42,y-42,84,84);
        }
        g.setColor(ArayuzStili.KOYU);g.fillRoundRect(10,10,215,30,14,14);
        g.setColor(Color.WHITE);g.setFont(ArayuzStili.yazi(13,Font.BOLD));
        g.drawString("Malatya   ·   "+noktalar.size()+" açık gönderi",21,30);
        g.setColor(Color.WHITE);g.fillRect(0,h-21,w,21);
        g.setColor(ArayuzStili.KOYU);g.setFont(ArayuzStili.yazi(11,Font.PLAIN));
        g.drawString("© OpenStreetMap contributors"+(hazir?"":zemin.eksik()?"    ·    Çevrimdışı":"    ·    Yükleniyor…"),10,h-6);
        g.dispose();
    }
}
