import javax.swing.*;
import java.awt.*;

final class SayfaAkisi extends JPanel implements Scrollable {
    SayfaAkisi(JPanel icerik) {
        super(new BorderLayout());
        setOpaque(false);
        add(icerik, BorderLayout.NORTH);
    }

    public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
    public boolean getScrollableTracksViewportWidth() { return true; }
    public boolean getScrollableTracksViewportHeight() { return false; }
    public int getScrollableUnitIncrement(Rectangle alan, int yon, int isaret) { return 22; }
    public int getScrollableBlockIncrement(Rectangle alan, int yon, int isaret) { return Math.max(22, alan.height - 44); }
}
