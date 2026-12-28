import javax.swing.*;
import java.awt.*;

public class YuvarlakKart extends JPanel {
    public YuvarlakKart() {
        setOpaque(false);
        setBackground(Color.WHITE);
        setAlignmentX(LEFT_ALIGNMENT);
        setBorder(BorderFactory.createEmptyBorder(16,18,18,18));
    }

    @Override
    protected void paintComponent(Graphics grafik) {
        Graphics2D g = (Graphics2D) grafik.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w=getWidth()-3, h=getHeight()-3;
        g.setColor(new Color(18,42,64,11));
        g.fillRoundRect(1,3,w,h,20,20);
        g.setColor(getBackground());
        g.fillRoundRect(1,1,w,h,20,20);
        if (!ArayuzStili.KOYU.equals(getBackground())) {
            g.setColor(Tema.KART.equals(getBackground()) ? new Color(0x30495b) : ArayuzStili.CIZGI);
            g.drawRoundRect(1,1,w,h,20,20);
        }
        g.dispose();
    }
}
