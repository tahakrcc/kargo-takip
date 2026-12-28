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
        setFont(ArayuzStili.yazi(13, Font.BOLD));
        setAlignmentX(LEFT_ALIGNMENT);
        setIconTextGap(10);
        setForeground(yazi);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 15, 10, 15));
        setRolloverEnabled(true);
    }

    public void renkleriAyarla(Color yeniZemin, Color yeniYazi) {
        zemin = yeniZemin;
        setForeground(yeniYazi);
        repaint();
    }

    private boolean koyuTus(){
        return Tema.koyu && (Color.WHITE.equals(zemin) || ArayuzStili.ZEMIN.equals(zemin) || ArayuzStili.ACIK.equals(zemin));
    }

    static boolean kritik(String metin) {
        return switch (metin) {
            case "Sil", "Adresi sil", "İptal et", "Kargoyu iptal et", "Siparişi iptal et",
                 "Reddet", "Gönderiyi reddet", "Ekipten çıkar", "Yedeğe dön", "Bağlantıyı durdur",
                 "Bağlantıyı kes", "Çıkar", "Kaldır", "Sepetten çıkar", "Teslim edilemedi", "Çıkış yap" -> true;
            default -> false;
        };
    }

    @Override
    public Color getForeground(){
        if (!koyuTus()) return super.getForeground();
        return ArayuzStili.UYARI.equals(super.getForeground()) ? new Color(0xffabac) : Tema.METIN;
    }

    @Override
    protected void paintComponent(Graphics grafik) {
        Graphics2D g = (Graphics2D) grafik.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        boolean secili = ArayuzStili.AKTIF.equals(zemin);
        boolean menu = zemin.getAlpha()==0 || secili;
        boolean beyaz = Color.WHITE.equals(zemin);
        int w=getWidth(), h=getHeight();
        Color renk = zemin;
        if(koyuTus()) renk = ArayuzStili.ACIK.equals(zemin) ? ArayuzStili.AKTIF : new Color(0x243e51);
        if (!isEnabled()) renk = Tema.koyu ? new Color(0x344959) : new Color(0xe6ebef);
        else if (getModel().isPressed() || getModel().isRollover()) {
            if (menu && !secili) renk = new Color(0x213c51);
            else if (koyuTus()) renk = new Color(0x325167);
            else if (beyaz) renk = new Color(0xf0f5f7);
            else if (Color.WHITE.equals(getForeground())) renk = renk.darker();
            else renk = renk.brighter();
            if (getModel().isPressed()) renk = beyaz && !koyuTus() ? ArayuzStili.CIZGI : renk.darker();
        }
        g.setColor(renk);
        g.fillRoundRect(0,0,w,h,14,14);
        if (beyaz) {
            g.setColor(koyuTus()?new Color(0x506a7f):ArayuzStili.KENAR);
            g.drawRoundRect(0,0,w-1,h-1,14,14);
        }
        if(secili) {
            g.setColor(new Color(0x76deca));
            g.fillRoundRect(0,8,3,h-16,3,3);
        }
        if (sayac>0) {
            String metin = sayac>99 ? "99+" : Integer.toString(sayac);
            g.setFont(ArayuzStili.yazi(12,Font.BOLD));
            var olcu=g.getFontMetrics();
            int genislik=Math.max(23,olcu.stringWidth(metin)+12);
            int x=w-genislik-11;
            g.setColor(new Color(0x325269));
            g.fillRoundRect(x,(h-21)/2,genislik,21,20,20);
            g.setColor(Color.WHITE);
            g.drawString(metin,x+(genislik-olcu.stringWidth(metin))/2,(h+olcu.getAscent()-olcu.getDescent())/2);
        }
        if (isFocusOwner()) {
            g.setColor(menu || koyuTus() || Color.WHITE.equals(getForeground()) ? ArayuzStili.ALTIN : ArayuzStili.ANA);
            g.setStroke(new java.awt.BasicStroke(2));
            g.drawRoundRect(1,1,w-3,h-3,12,12);
        }
        g.dispose();
        super.paintComponent(grafik);
    }
}
