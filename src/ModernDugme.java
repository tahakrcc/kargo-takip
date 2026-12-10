import javax.swing.JButton;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class ModernDugme extends JButton {
    private Color zemin;
    private Color yazi;
    private boolean uzerinde;

    public ModernDugme(String metin, Color zemin, Color yazi) {
        super(metin);
        this.zemin = zemin;
        this.yazi = yazi;
        setUI(new BasicButtonUI());
        setFont(ArayuzStili.yazi(13, Font.BOLD));
        setForeground(yazi);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(11, 17, 11, 17));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent olay) { uzerinde = true; repaint(); }

            @Override
            public void mouseExited(MouseEvent olay) { uzerinde = false; repaint(); }
        });
    }

    public void renkleriAyarla(Color yeniZemin, Color yeniYazi) {
        zemin = yeniZemin;
        yazi = yeniYazi;
        setForeground(yazi);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics grafik) {
        Graphics2D g = (Graphics2D) grafik.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color renk = zemin;
        if (!isEnabled()) renk = new Color(180, 190, 202);
        else if (getModel().isPressed()) renk = zemin.darker();
        else if (uzerinde) renk = zemin.brighter();
        g.setColor(renk);
        g.fillRoundRect(0, 0, getWidth(), getHeight(), 13, 13);
        if (isFocusOwner()) {
            g.setColor(ArayuzStili.MAVI);
            g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 13, 13);
        }
        g.dispose();
        super.paintComponent(grafik);
    }
}
