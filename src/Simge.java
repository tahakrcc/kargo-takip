import java.awt.*;
import java.awt.geom.Path2D;
import javax.swing.Icon;

final class Simge implements Icon {
    private final String ad;
    private final int boy;

    Simge(String ad, int boy) {
        this.ad = ad;
        this.boy = boy;
    }

    public int getIconWidth() { return boy; }
    public int getIconHeight() { return boy; }

    public void paintIcon(Component c, Graphics grafik, int x, int y) {
        Graphics2D g = (Graphics2D) grafik.create();
        g.translate(x, y);
        g.scale(boy / 24.0, boy / 24.0);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(c.getForeground());
        switch (ad) {
            case "uyari" -> {
                yol(g,12,3,22,20,2,20,12,3);
                g.drawLine(12,9,12,13);
                g.fillOval(11,15,2,2);
            }
            case "bilgi" -> {
                g.drawOval(3,3,18,18);
                g.drawLine(12,10,12,16);
                g.fillOval(11,6,2,2);
            }
            case "islem" -> {
                g.drawOval(3,3,18,18);
                yol(g,8,12,11,15,16,9);
            }
            case "kupon" -> {
                yol(g,2,5,22,5,22,10,20,12,22,14,22,19,2,19,2,14,4,12,2,10,2,5);
                g.drawLine(9,15,15,9);
                g.fillOval(8,8,3,3);
                g.fillOval(14,13,3,3);
            }
            case "tema" -> {
                g.drawOval(5,5,14,14);
                g.fillArc(5,5,14,14,90,180);
                for(int i=0;i<8;i++){g.drawLine(12,1,12,2);g.rotate(Math.PI/4,12,12);}
            }
            case "saat" -> {
                g.drawOval(2,2,20,20);
                yol(g,12,6,12,12,16,14);
            }
            case "yildiz", "favori" -> {
                var yildiz = new Path2D.Double();
                for (int i=0;i<10;i++) {
                    double a=Math.PI*i/5-Math.PI/2, r=i%2==0?10:5.3;
                    double px=12+r*Math.cos(a), py=12+r*Math.sin(a);
                    if(i==0) yildiz.moveTo(px,py); else yildiz.lineTo(px,py);
                }
                yildiz.closePath();
                if(ad.equals("favori")) g.fill(yildiz); else g.draw(yildiz);
            }
            case "logo" -> {
                g.setColor(new Color(0xffb574));
                g.fillPolygon(new int[]{1,12,23,12}, new int[]{6,1,6,12},4);
                g.setColor(new Color(0xff853c));
                g.fillPolygon(new int[]{1,12,12,1}, new int[]{6,12,24,18},4);
                g.setColor(new Color(0xe9571d));
                g.fillPolygon(new int[]{12,23,23,12}, new int[]{12,6,18,24},4);
                g.setColor(new Color(0xfff2d8));
                g.fillPolygon(new int[]{5,8,19,19,16,16}, new int[]{4,3,8,13,15,10},6);
            }
            case "magaza", "isletme" -> {
                yol(g, 4,11,4,21,20,21,20,11, 4,11, 2,9,5,3,19,3,22,9,20,11);
                yol(g, 9,21,9,15,15,15,15,21);
                yol(g, 9,4,8,10);
                yol(g, 15,4,16,10);
            }
            case "sepet" -> {
                yol(g, 2,3,5,3,8,16,19,16,22,7,6,7);
                g.fillOval(7,19,3,3);
                g.fillOval(17,19,3,3);
            }
            case "siparisler", "gunluk" -> {
                g.drawRoundRect(5,4,14,17,3,3);
                g.drawRoundRect(9,2,6,4,2,2);
                g.drawLine(9,11,15,11);
                g.drawLine(9,15,13,15);
            }
            case "bildirimler" -> {
                g.drawArc(5,3,14,14,0,180);
                yol(g,5,10,5,14,3,17,21,17,19,14,19,10);
                g.drawArc(10,18,4,3,180,180);
            }
            case "iadeler" -> {
                g.drawArc(4,4,16,16,-135,270);
                yol(g,4,3,4,9,10,9);
            }
            case "gonderiler" -> {
                yol(g, 2,3,22,12,2,21,5,12,2,3);
                g.drawLine(5,12,15,12);
            }
            case "cuzdan" -> {
                g.drawRoundRect(3,6,18,15,4,4);
                yol(g,3,8,3,5,17,2,17,6);
                g.drawRoundRect(14,11,7,5,2,2);
            }
            case "takip" -> {
                g.drawArc(4,2,16,16,-35,250);
                yol(g,5.5,14.5,12,22,18.5,14.5);
                g.drawOval(9,7,6,6);
            }
            case "destek" -> {
                g.drawRoundRect(3,4,18,13,6,6);
                g.drawLine(7,17,6,21);
                g.drawLine(6,21,12,17);
                g.drawLine(8,10,16,10);
            }
            case "raporlar" -> {
                g.drawLine(4,20,21,20);
                g.drawLine(6,16,6,11);
                g.drawLine(12,16,12,4);
                g.drawLine(18,16,18,8);
            }
            case "kullanicilar", "kullanici", "profil" -> {
                g.drawOval(8,3,8,8);
                g.drawArc(4,14,16,13,0,180);
            }
            case "parola" -> {
                g.drawRoundRect(4,10,16,11,3,3);
                g.drawArc(8,3,8,11,0,180);
                g.drawLine(12,14,12,17);
            }
            case "depo" -> {
                yol(g,3,21,3,8,12,3,21,8,21,21,3,21);
                yol(g,7,21,7,11,17,11,17,21);
                g.drawLine(7,14,17,14);
                g.drawLine(7,17,17,17);
            }
            case "kurye" -> {
                yol(g,3,17,2,17,2,5,14,5,14,17,8,17);
                yol(g,14,9,18,9,22,13,22,17,20,17);
                g.drawOval(4,15,5,5);
                g.drawOval(15,15,5,5);
            }
            case "gorevli" -> {
                for (int i : new int[]{3,14}) for (int j : new int[]{3,14}) g.drawRoundRect(i,j,7,7,2,2);
            }
            case "cikis" -> {
                yol(g,11,3,4,3,4,21,11,21);
                yol(g,16,7,21,12,16,17);
                g.drawLine(9,12,21,12);
            }
            case "merkez3d" -> {
                yol(g,12,2,22,7,22,17,12,22,2,17,2,7,12,2);
                yol(g,2,7,12,12,22,7);
                g.drawLine(12,12,12,22);
                g.drawLine(7,5,17,10);
            }
            case "canli" -> {
                yol(g,2,6,9,3,15,6,22,3,22,18,15,21,9,18,2,21,2,6);
                g.drawLine(9,3,9,18);
                g.drawLine(15,6,15,21);
            }
            case "operasyon" -> {
                for(int i=0;i<3;i++){
                    int a=i==1?16:8,b=5+i*7;
                    g.drawLine(3,b,a-3,b);g.drawLine(a+3,b,21,b);g.drawOval(a-3,b-3,6,6);
                }
            }
            case "ara" -> {
                g.drawOval(3,3,14,14);
                g.drawLine(15,15,21,21);
            }
            case "ok" -> {
                g.drawLine(3,12,21,12);
                yol(g,15,6,21,12,15,18);
            }
            default -> {
                yol(g,3,7,12,2,21,7,21,17,12,22,3,17,3,7,12,12,21,7);
                g.drawLine(12,12,12,22);
                g.drawLine(8,5,16,9);
            }
        }
        g.dispose();
    }

    private void yol(Graphics2D g, double... xy) {
        Path2D p = new Path2D.Double();
        p.moveTo(xy[0],xy[1]);
        for (int i = 2; i < xy.length; i += 2) p.lineTo(xy[i],xy[i+1]);
        g.draw(p);
    }
}
