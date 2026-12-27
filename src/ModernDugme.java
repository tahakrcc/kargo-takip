import javax.swing.JButton;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

public class ModernDugme extends JButton {
    private Color zemin;
    private int sayac;

    void sayac(int adet) {
        sayac = adet;
        getAccessibleContext().setAccessibleDescription(adet > 0 ? getText() + " " + adet : null);
        repaint();
    }

    public ModernDugme(String metin, Color zemin, Color yazi) {
        super(metin);
        this.zemin = zemin;

        setUI(new BasicButtonUI());
        setFont(ArayuzStili.yazi(14, Font.BOLD));
        setAlignmentX(LEFT_ALIGNMENT);
        setIconTextGap(10);
        setForeground(yazi);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(11, 15, 11, 15));
        setRolloverEnabled(true);
    }

    public void renkleriAyarla(Color yeniZemin, Color yeniYazi) {
        zemin = yeniZemin;
        setForeground(yeniYazi);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics grafik) {
        Graphics2D g = (Graphics2D) grafik.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        boolean secili = zemin.equals(ArayuzStili.SECILI);
        boolean menu = zemin.getAlpha()==0 || secili;
        boolean ana = zemin.equals(ArayuzStili.ANA);
        boolean beyaz = zemin.equals(Color.WHITE);
        boolean uzerinde = getModel().isRollover() && isEnabled();
        Color renk = zemin;
        if (!isEnabled()) renk = new Color(0xe4ebeb);
        else if (getModel().isPressed() || uzerinde) {
            if (menu && !secili) renk = new Color(0x244850);
            else if (ana) renk = new Color(0x00564e);
            else renk = beyaz ? new Color(0xf0f7f7) : new Color(0xc9e9e2);
            if (getModel().isPressed()) renk = renk.darker();
        }
        int w=getWidth(), h=getHeight();
        g.setPaint(ana && renk.equals(zemin)
            ? new java.awt.GradientPaint(0,0,new Color(0x007b6d),0,h,ArayuzStili.ANA) : renk);
        g.fillRoundRect(0,0,w,h,19,19);
        if (beyaz) {
            g.setColor(ArayuzStili.CIZGI);
            g.drawRoundRect(0,0,w-1,h-1,19,19);
        }
        if (sayac>0) {
            String metin = sayac>99 ? "99+" : Integer.toString(sayac);
            g.setFont(ArayuzStili.yazi(12,Font.BOLD));
            var olcu=g.getFontMetrics();
            int genislik=Math.max(23,olcu.stringWidth(metin)+12);
            int x=w-genislik-11;
            g.setColor(secili ? ArayuzStili.KOYU : ArayuzStili.ALTIN);
            g.fillRoundRect(x,(h-21)/2,genislik,21,20,20);
            g.setColor(secili ? Color.WHITE : ArayuzStili.KOYU);
            g.drawString(metin,x+(genislik-olcu.stringWidth(metin))/2,(h+olcu.getAscent()-olcu.getDescent())/2);
        }
        if (isFocusOwner()) {
            g.setColor(ana || menu && !secili ? ArayuzStili.ALTIN : ArayuzStili.ANA);
            g.setStroke(new java.awt.BasicStroke(2));
            g.drawRoundRect(1,1,w-3,h-3,17,17);
        }
        g.dispose();
        super.paintComponent(grafik);
    }
}
