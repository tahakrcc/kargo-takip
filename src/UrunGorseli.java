import javax.swing.JPanel;
import java.awt.*;
import java.awt.geom.AffineTransform;

public class UrunGorseli extends JPanel {
    private final int urunId;

    public UrunGorseli(int urunId) {
        this.urunId = urunId;
        setOpaque(false);
    }

    protected void paintComponent(Graphics grafik) {
        Graphics2D g = (Graphics2D) grafik.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        int w=getWidth(), h=getHeight();
        int renk = urunId == 1 ? 0xd8e4ff : urunId == 2 ? 0xffe7ca : 0xd4ede6;
        g.setPaint(new GradientPaint(0,0,new Color(renk).brighter(),w/2f,h,new Color(renk)));
        g.fillRoundRect(0,0,w,h,20,20);
        g.translate(w/2.0,h/2.0);
        double olcek=Math.min(w/184.0,h/182.0);
        g.scale(olcek,olcek);
        for(int i=0;i<7;i++) {
            g.setColor(new Color(14,38,70,8));
            g.fillOval(-64+i*4,64+i,128-i*8,17-i*2);
        }
        switch(urunId) {
            case 1 -> kulaklik(g);
            case 2 -> canta(g);
            case 3 -> termos(g);
            default -> {
                g.setColor(new Color(0xc88b52));
                g.fillRoundRect(-58,-42,116,103,10,10);
                g.setColor(new Color(0xe4b57e));
                g.fillRect(-58,-42,116,22);
                g.setColor(new Color(0xffda9e));
                g.fillRect(-9,-42,18,44);
                g.setColor(Color.WHITE);
                g.setFont(ArayuzStili.yazi(18,Font.BOLD));
                g.drawString("TK",-45,45);
            }
        }
        g.dispose();
    }

    private void kulaklik(Graphics2D g) {
        g.rotate(-0.22);
        g.setStroke(new BasicStroke(11,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.setColor(new Color(0x7789ad));
        g.drawArc(-60,-63,120,139,-16,214);
        g.setStroke(new BasicStroke(16,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.setColor(new Color(0x162448));
        g.drawArc(-60,-65,120,139,24,134);
        g.setStroke(new BasicStroke(3,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.setColor(new Color(0x5a72a2));
        g.drawArc(-64,-70,128,146,36,111);
        AffineTransform t=g.getTransform();
        for(int dir : new int[]{1,-1}) {
            g.setTransform(t);
            g.scale(dir,1);
            g.translate(48,33);
            g.rotate(0.25);
            g.setPaint(new GradientPaint(-16,0,new Color(0x101d3a),4,0,new Color(0x394d74)));
            g.fillRoundRect(-21,-32,28,67,22,22);
            g.setColor(new Color(0x0f1b33));
            g.fillRoundRect(-4,-34,28,70,25,25);
            g.setPaint(new GradientPaint(2,-26,new Color(0x719aff),24,21,new Color(0x21449d)));
            g.fillRoundRect(0,-30,26,60,22,22);
            g.setColor(new Color(0x294483));
            g.fillRoundRect(10,-14,7,27,7,7);
            g.setColor(new Color(0x9fbfff));
            g.fillOval(12,-10,3,3);
        }
    }

    private void canta(Graphics2D g) {
        g.setStroke(new BasicStroke(7));
        g.setColor(new Color(0x6f3a28));
        g.drawRoundRect(-17,-71,34,24,16,16);
        g.fillRoundRect(-60,3,120,57,18,18);
        g.setPaint(new GradientPaint(-49,0,new Color(0xad502a),24,42,new Color(0x703e27)));
        g.fillRoundRect(-52,-57,104,127,37,37);
        g.setPaint(new GradientPaint(-32,-50,new Color(0xffb368),39,58,new Color(0xc46632)));
        g.fillRoundRect(-48,-58,94,120,35,35);
        g.setColor(new Color(0x813b23));
        g.setStroke(new BasicStroke(2));
        g.drawArc(-41,-52,78,43,0,180);
        g.fillRoundRect(-42,2,84,57,17,17);
        g.setPaint(new GradientPaint(0,2,new Color(0xe78c41),0,62,new Color(0xbe5426)));
        g.fillRoundRect(-41,1,81,54,13,13);
        g.setColor(new Color(0x642f25));
        g.fillRoundRect(-38,12,75,4,4,4);
        g.fillRoundRect(-17,-34,31,17,6,6);
        g.setColor(new Color(0xffdb9a));
        g.fillRoundRect(-10,-27,18,3,2,2);
        g.fillRoundRect(24,13,5,13,3,3);
        g.fillRoundRect(-43,-36,5,15,3,3);
    }

    private void termos(Graphics2D g) {
        g.rotate(0.14);
        g.setStroke(new BasicStroke(8));
        g.setColor(new Color(0x193e3b));
        g.drawRoundRect(9,-60,37,44,18,18);
        g.fillRoundRect(-30,-65,60,135,15,15);
        g.setPaint(new GradientPaint(-34,0,new Color(0x439985),29,0,new Color(0x104741)));
        g.fillRoundRect(-34,-47,68,116,19,19);
        g.setColor(new Color(0x112e30));
        g.fillRoundRect(-35,-66,70,22,9,9);
        g.setColor(new Color(0x90b3a5));
        g.fillRoundRect(-33,-47,66,4,4,4);
        g.setColor(new Color(255,255,255,40));
        g.fillRoundRect(-25,-36,5,91,5,5);
        g.setColor(new Color(0xe3e9cc));
        g.setFont(ArayuzStili.yazi(14,Font.BOLD));
        g.drawString("TK",-9,27);
        g.fillRoundRect(-9,31,18,2,2,2);
    }
}
