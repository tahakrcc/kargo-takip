import javax.swing.*;
import java.awt.*;

public class YuvarlakKart extends JPanel {
    public YuvarlakKart() {
        setOpaque(false);
        setBackground(Color.WHITE);
        setAlignmentX(LEFT_ALIGNMENT);
        setBorder(BorderFactory.createEmptyBorder(17,21,21,21));
    }

    @Override
    protected void paintComponent(Graphics grafik) {
        Graphics2D g = (Graphics2D) grafik.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w=getWidth()-5, h=getHeight()-8;
        g.setColor(new Color(12,49,57,7));
        g.fillRoundRect(0,4,w+4,h+2,36,36);
        g.setColor(new Color(12,49,57,10));
        g.fillRoundRect(1,3,w+2,h,34,34);
        boolean koyu=ArayuzStili.KOYU.equals(getBackground());
        g.setPaint(koyu ? new GradientPaint(0,0,ArayuzStili.KOYU,w,h,new Color(0x007668)) : getBackground());
        g.fillRoundRect(2,1,w,h,32,32);
        if (koyu) {
            g.setColor(new Color(255,255,255,26));
            for(int i=0;i<6;i++) g.drawArc(w-260+i*15,8+i*7,230-i*20,h*2,35,120);
        } else {
            g.setColor(ArayuzStili.CIZGI);
            g.drawRoundRect(2,1,w,h,32,32);
        }
        g.dispose();
    }
}
