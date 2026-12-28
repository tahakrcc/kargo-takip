import java.awt.*;
import javax.swing.*;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicComboBoxUI;

public final class SecimStili extends BasicComboBoxUI {
    public static ComponentUI createUI(JComponent c) { return new SecimStili(); }

    protected void installDefaults() {
        super.installDefaults();
        comboBox.setBorder(BorderFactory.createEmptyBorder(7,12,7,8));
        comboBox.setOpaque(false);
    }

    protected JButton createArrowButton() {
        JButton ok=new JButton(){
            protected void paintComponent(Graphics grafik){
                var g=(Graphics2D)grafik.create();
                g.translate(getWidth()/2,getHeight()/2);
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                g.setStroke(new BasicStroke(2,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
                g.setColor(comboBox.getForeground());
                g.drawPolyline(new int[]{-4,0,4},new int[]{-2,2,-2},3);
                g.dispose();
            }
        };
        ok.setBorder(null);
        ok.setOpaque(false);
        ok.setPreferredSize(new Dimension(20,20));
        return ok;
    }

    public void paint(Graphics g,JComponent c) {
        var g2=(Graphics2D)g.create();
        g2.setColor(c.getBackground());
        g2.fillRoundRect(1,1,c.getWidth()-2,c.getHeight()-2,14,14);
        new AlanKenari().paintBorder(c,g2,0,0,c.getWidth(),c.getHeight());
        paintCurrentValue(g2,rectangleForCurrentValue(),false);
        g2.dispose();
    }
}
