import java.awt.*;
import javax.swing.*;

final class Rozet extends JLabel {
    private final Color dolgu;
    private final int yay;

    Rozet(String simge, Color renk) {
        this("",renk,new Color(renk.getRed(),renk.getGreen(),renk.getBlue(),24),26);
        setIcon(new Simge(simge,22));
        setBorder(BorderFactory.createEmptyBorder(11,11,11,11));
    }

    Rozet(String metin, Color renk, Color dolgu, int yay) {
        super(metin,CENTER);
        putClientProperty("html.disable",true);
        this.dolgu=dolgu;
        this.yay=yay;
        setAlignmentX(LEFT_ALIGNMENT);
        setForeground(renk);
        setFont(ArayuzStili.yazi(13,Font.BOLD));
        setBorder(BorderFactory.createEmptyBorder(6,12,6,12));
    }

    static Rozet avatar(String ad) {
        String[] parca=ad.strip().split("\\s+");
        String harf=parca[0].isEmpty()?"?":parca[0].substring(0,1);
        if(parca.length>1) harf+=parca[parca.length-1].substring(0,1);
        var r=new Rozet(harf.toUpperCase(java.util.Locale.forLanguageTag("tr")),ArayuzStili.KOYU,ArayuzStili.SECILI,40);
        r.setBorder(null);
        r.setPreferredSize(new Dimension(40,40));
        return r;
    }

    protected void paintComponent(Graphics grafik) {
        Graphics2D g=(Graphics2D)grafik.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(dolgu);
        g.fillRoundRect(0,0,getWidth(),getHeight(),yay,yay);
        g.dispose();
        super.paintComponent(grafik);
    }
}
