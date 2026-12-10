import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

public class UrunGorseli extends JPanel {
    private final int urunId;

    public UrunGorseli(int urunId) {
        this.urunId = urunId;
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics grafik) {
        super.paintComponent(grafik);
        Graphics2D g = (Graphics2D) grafik.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        g.setColor(urunId == 1 ? new Color(228, 236, 255) :
            urunId == 2 ? new Color(237, 231, 218) : new Color(224, 239, 231));
        g.fillRoundRect(0, 0, w, h, 22, 22);
        g.setColor(new Color(255, 255, 255, 85));
        g.fillOval(w / 2 - 75, h / 2 - 70, 150, 150);
        int x = w / 2;
        int y = h / 2;
        if (urunId == 1) {
            g.setStroke(new BasicStroke(15, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(31, 49, 76));
            g.drawArc(x - 51, y - 55, 102, 100, 0, 180);
            g.setColor(new Color(67, 103, 180));
            g.fillRoundRect(x - 68, y - 12, 28, 67, 13, 13);
            g.fillRoundRect(x + 40, y - 12, 28, 67, 13, 13);
            g.setColor(new Color(28, 43, 68));
            g.fillRoundRect(x - 60, y - 5, 12, 51, 7, 7);
            g.fillRoundRect(x + 48, y - 5, 12, 51, 7, 7);
        } else if (urunId == 2) {
            g.setColor(new Color(72, 59, 47));
            g.setStroke(new BasicStroke(9, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawArc(x - 29, y - 74, 58, 45, 0, 180);
            g.setColor(new Color(140, 112, 82));
            g.fillRoundRect(x - 53, y - 47, 106, 120, 26, 26);
            g.setColor(new Color(115, 88, 63));
            g.fillRoundRect(x - 43, y + 13, 86, 48, 17, 17);
            g.setColor(new Color(191, 165, 128));
            g.fillRoundRect(x - 18, y - 26, 36, 7, 4, 4);
            g.fillRoundRect(x - 14, y + 23, 28, 6, 4, 4);
        } else {
            g.setColor(new Color(53, 85, 71));
            g.fillRoundRect(x - 43, y - 49, 86, 120, 22, 22);
            g.setColor(new Color(225, 234, 222));
            g.fillRoundRect(x - 43, y - 8, 86, 21, 2, 2);
            g.setColor(new Color(38, 59, 49));
            g.fillRoundRect(x - 47, y - 61, 94, 20, 7, 7);
            g.setColor(new Color(105, 139, 117));
            g.fillRoundRect(x - 24, y + 29, 48, 6, 3, 3);
        }
        g.dispose();
    }
}
