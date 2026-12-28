import java.awt.*;
import java.awt.geom.Point2D;
import java.util.ArrayDeque;

final class AracIzi {
    private record Iz(Point2D.Double nokta, long zaman) {}
    private final ArrayDeque<Iz> izler = new ArrayDeque<>();
    private Point2D.Double son;
    private double aci;
    private boolean gps;

    double ciz(Graphics2D g,Point2D.Double p,boolean telefon,int olcek,int sol,int ust) {
        long simdi = System.currentTimeMillis();
        if (son == null || gps != telefon || son.distance(p)*olcek > 120) {
            izler.clear();
            son = p;
            gps = telefon;
        }
        if (son.distance(p)*olcek >= 2) {
            aci = Math.atan2(p.y-son.y,p.x-son.x);
            izler.addLast(new Iz(son,simdi));
            son = p;
        }
        while (!izler.isEmpty() && simdi-izler.getFirst().zaman > 4500) izler.removeFirst();
        for (var iz : izler) {
            int alfa = Math.clamp(220-(simdi-iz.zaman)/21,0,220);
            g.setColor(new Color(255,154,62,alfa));
            g.fillOval((int)(iz.nokta.x*olcek)-sol-4,(int)(iz.nokta.y*olcek)-ust-4,8,8);
        }
        return aci;
    }
}
