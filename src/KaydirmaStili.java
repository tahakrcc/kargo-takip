import java.awt.*;
import javax.swing.*;
import javax.swing.plaf.basic.BasicScrollBarUI;

final class KaydirmaStili extends BasicScrollBarUI {
    static void uygula(JScrollPane panel) {
        var cubuk=panel.getVerticalScrollBar();
        cubuk.setUI(new KaydirmaStili());
        cubuk.setPreferredSize(new Dimension(12,0));
        cubuk.setOpaque(false);
    }

    private JButton bos() {
        var tus = new JButton();
        tus.setPreferredSize(new Dimension(0,0));
        return tus;
    }
    protected JButton createDecreaseButton(int yon) { return bos(); }
    protected JButton createIncreaseButton(int yon) { return bos(); }
    protected void paintTrack(Graphics g,JComponent c,Rectangle r) {}
    protected void paintThumb(Graphics grafik,JComponent c,Rectangle r) {
        var g=(Graphics2D)grafik.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(isDragging || isThumbRollover()?ArayuzStili.SOLUK:new Color(0xb1c3c6));
        g.fillRoundRect(r.x+4,r.y+1,7,r.height-2,7,7);
        g.dispose();
    }
}
