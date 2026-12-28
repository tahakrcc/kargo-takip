import java.awt.*;
import java.util.Map;

final class GelirGrafigi extends YuvarlakKart {
    private final Map<String,Long> gelir;
    private double oran;
    private final javax.swing.Timer buyut = new javax.swing.Timer(20,e->{
        oran=Math.min(1,oran+.045);
        repaint();
        if(oran>=1)((javax.swing.Timer)e.getSource()).stop();
    });

    public void addNotify(){super.addNotify();if(oran<1)buyut.start();}
    public void removeNotify(){buyut.stop();super.removeNotify();}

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
        long enBuyuk = gelir.values().stream().mapToLong(Math::abs).max().orElse(0);
        long toplam = gelir.values().stream().mapToLong(x -> x).sum();
        int sutun = (getWidth()-44)/gelir.size();
        boolean zarar=gelir.values().stream().anyMatch(x->x<0);
        int taban = getHeight()-(zarar?110:43);
        g.setColor(Tema.koyu?Tema.METIN:ArayuzStili.KOYU);
        g.setFont(ArayuzStili.yazi(20,Font.BOLD));
        g.drawString(java.text.NumberFormat.getIntegerInstance(java.util.Locale.forLanguageTag("tr-TR")).format(toplam) + " TL",26,36);
        g.setFont(ArayuzStili.yazi(13,Font.PLAIN));
        g.setColor(ArayuzStili.CIZGI);
        for (int i=0; i<=3; i++) g.drawLine(24,getHeight()-43-i*44,getWidth()-24,getHeight()-43-i*44);
        int x = 22 + sutun/2;
        for (var kayit : gelir.entrySet()) {
            int h = (int) Math.round(oran*(2-oran)*(zarar?60.:132.) * Math.abs(kayit.getValue()) / Math.max(1,enBuyuk));
            boolean eksi=kayit.getValue()<0;
            g.setPaint(eksi?new Color(0xd74853):new GradientPaint(0,taban-h,zarar?ArayuzStili.YESIL:ArayuzStili.ALTIN,0,taban,zarar?new Color(0x15b8a6):new Color(0xef682c)));
            int genislik=Math.min(sutun-8,46);
            g.fillRoundRect(x-genislik/2,eksi?taban:taban-h,genislik,Math.max(h,2),12,12);
            g.setColor(Tema.koyu?Tema.METIN:ArayuzStili.KOYU);
            String etiket = kayit.getValue()+" TL";
            g.drawString(etiket,x-g.getFontMetrics().stringWidth(etiket)/2,eksi?taban+h+17:taban-h-10);
            g.setColor(Tema.koyu?Tema.METIN:ArayuzStili.SOLUK);
            g.drawString(kayit.getKey(),x-g.getFontMetrics().stringWidth(kayit.getKey())/2,getHeight()-17);
            x += sutun;
        }
        g.dispose();
    }
}
