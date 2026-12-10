import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

public class YuvarlakKart extends JPanel {
    private Color dolgu = Color.WHITE;

    public YuvarlakKart() {
        setOpaque(false);
        setBorder(javax.swing.BorderFactory.createEmptyBorder(20, 22, 22, 22));
    }

    @Override
    public void setBackground(Color renk) {
        super.setBackground(renk);
        dolgu = renk;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics grafik) {
        Graphics2D g = (Graphics2D) grafik.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(24, 49, 78, 12));
        g.fillRoundRect(2, 4, getWidth() - 4, getHeight() - 5, 19, 19);
        g.setColor(dolgu == null ? Color.WHITE : dolgu);
        g.fillRoundRect(0, 0, getWidth() - 2, getHeight() - 6, 19, 19);
        g.setColor(ArayuzStili.CIZGI);
        g.drawRoundRect(0, 0, getWidth() - 3, getHeight() - 7, 19, 19);
        g.dispose();
        super.paintComponent(grafik);
    }
}
