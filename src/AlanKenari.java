import javax.swing.border.AbstractBorder;
import java.awt.*;

final class AlanKenari extends AbstractBorder {
    private final String simge;
    AlanKenari() { this(null); }
    AlanKenari(String simge) { this.simge = simge; }

    public Insets getBorderInsets(Component alan, Insets pay) {
        pay.set(10,simge == null ? 12 : 40,10,12);
        return pay;
    }

    public void paintBorder(Component alan, Graphics grafik, int x, int y, int w, int h) {
        Graphics2D g = (Graphics2D) grafik.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        boolean odakta = alan.isFocusOwner();
        g.setColor(odakta ? (Tema.koyu ? new Color(0x62cfc0) : ArayuzStili.ANA)
            : (Tema.koyu ? new Color(0x547086) : ArayuzStili.KENAR));
        g.setStroke(new BasicStroke(odakta ? 2f : 1f));
        g.drawRoundRect(x+1,y+1,w-3,h-3,14,14);
        if (simge != null) new Simge(simge,18).paintIcon(alan,g,x+14,y+(h-18)/2);
        g.dispose();
    }
}
