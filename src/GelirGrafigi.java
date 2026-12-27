import java.awt.*;
import java.util.Map;

final class GelirGrafigi extends YuvarlakKart {
    private final Map<String,Long> gelir;

    GelirGrafigi(Map<String, Long> gelir) {
        this.gelir = gelir;
        setPreferredSize(new Dimension(630,256));
        setMaximumSize(new Dimension(Integer.MAX_VALUE,256));
        getAccessibleContext().setAccessibleName("Satışlar (TL) " + gelir);
    }

    protected void paintComponent(Graphics grafik) {
        super.paintComponent(grafik);
        Graphics2D g = (Graphics2D) grafik.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        long enBuyuk = gelir.values().stream().mapToLong(x -> x).max().orElse(0);
        long toplam = gelir.values().stream().mapToLong(x -> x).sum();
        int sutun = (getWidth()-44)/gelir.size();
        int taban = getHeight()-43;
        g.setColor(ArayuzStili.KOYU);
        g.setFont(ArayuzStili.yazi(20,Font.BOLD));
        g.drawString(java.text.NumberFormat.getIntegerInstance(java.util.Locale.forLanguageTag("tr-TR")).format(toplam) + " TL",26,36);
        g.setFont(ArayuzStili.yazi(13,Font.PLAIN));
        g.setColor(ArayuzStili.CIZGI);
        for (int i=0; i<=3; i++) g.drawLine(24,taban-i*44,getWidth()-24,taban-i*44);
        int x = 22 + sutun/2;
        for (var kayit : gelir.entrySet()) {
            int h = (int) Math.round(132.0 * kayit.getValue() / Math.max(1,enBuyuk));
            g.setPaint(new GradientPaint(0,taban-h,new Color(0x38b299),0,taban,ArayuzStili.ANA));
            int genislik=Math.min(sutun-8,46);
            g.fillRoundRect(x-genislik/2,taban-h,genislik,Math.max(h,2),12,12);
            g.setColor(ArayuzStili.ANA);
            String etiket = kayit.getValue()+" TL";
            g.drawString(etiket,x-g.getFontMetrics().stringWidth(etiket)/2,taban-h-10);
            g.setColor(ArayuzStili.SOLUK);
            g.drawString(kayit.getKey(),x-g.getFontMetrics().stringWidth(kayit.getKey())/2,taban+24);
            x += sutun;
        }
        g.dispose();
    }
}
