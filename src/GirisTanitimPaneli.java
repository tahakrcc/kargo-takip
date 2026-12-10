import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

public class GirisTanitimPaneli extends JPanel {
    public GirisTanitimPaneli() {
        setOpaque(false);
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(48, 52, 45, 48));

        JLabel logo = new JLabel("TK  /  KARGO");
        logo.setForeground(Color.WHITE);
        logo.setFont(ArayuzStili.yazi(19, Font.BOLD));
        add(logo, BorderLayout.NORTH);

        JPanel metin = new JPanel();
        metin.setOpaque(false);
        metin.setLayout(new BoxLayout(metin, BoxLayout.Y_AXIS));
        JLabel ust = yazi("MALATYA İÇİ TESLİMAT", 12, Font.BOLD, new Color(127, 196, 236));
        JLabel baslik1 = yazi("Gönderinin", 38, Font.BOLD, Color.WHITE);
        JLabel baslik2 = yazi("her adımı", 38, Font.BOLD, Color.WHITE);
        JLabel baslik3 = yazi("göz önünde.", 38, Font.BOLD, Color.WHITE);
        JLabel aciklama = yazi("Alışveriş, gönderi ve takip tek yerde.", 15, Font.PLAIN, new Color(187, 207, 225));
        metin.add(ust);
        metin.add(Box.createVerticalStrut(20));
        metin.add(baslik1);
        metin.add(baslik2);
        metin.add(baslik3);
        metin.add(Box.createVerticalStrut(20));
        metin.add(aciklama);
        add(metin, BorderLayout.CENTER);

        JLabel dip = yazi("01  MAĞAZA     02  GÖNDERİ     03  TAKİP", 11, Font.BOLD,
            new Color(166, 189, 211));
        add(dip, BorderLayout.SOUTH);
    }

    private JLabel yazi(String metin, int boyut, int stil, Color renk) {
        JLabel etiket = new JLabel(metin);
        etiket.setForeground(renk);
        etiket.setFont(ArayuzStili.yazi(boyut, stil));
        etiket.setAlignmentX(LEFT_ALIGNMENT);
        return etiket;
    }

    @Override
    protected void paintComponent(Graphics grafik) {
        Graphics2D g = (Graphics2D) grafik.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0, 0, new Color(17, 42, 70), getWidth(), getHeight(), new Color(24, 84, 137)));
        g.fillRect(0, 0, getWidth(), getHeight());
        g.setColor(new Color(255, 255, 255, 16));
        for (int x = 0; x < getWidth(); x += 46) g.drawLine(x, 0, x, getHeight());
        for (int y = 0; y < getHeight(); y += 46) g.drawLine(0, y, getWidth(), y);
        int y = getHeight() - 185;
        g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(127, 196, 236, 190));
        g.drawLine(78, y + 35, 190, y - 18);
        g.drawLine(190, y - 18, 284, y + 20);
        g.drawLine(284, y + 20, getWidth() - 75, y - 45);
        int[][] noktalar = {{78, y + 35}, {190, y - 18}, {284, y + 20}, {getWidth() - 75, y - 45}};
        for (int[] nokta : noktalar) {
            g.setColor(new Color(255, 255, 255, 38));
            g.fillOval(nokta[0] - 12, nokta[1] - 12, 24, 24);
            g.setColor(Color.WHITE);
            g.fillOval(nokta[0] - 4, nokta[1] - 4, 8, 8);
        }
        g.dispose();
        super.paintComponent(grafik);
    }
}
