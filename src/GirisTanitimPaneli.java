import java.awt.*;
import java.awt.geom.*;
import javax.swing.JPanel;

final class GirisTanitimPaneli extends JPanel {
    private final boolean afis;

    GirisTanitimPaneli(boolean afis) {
        this.afis = afis;
        setOpaque(false);
        setLayout(new BorderLayout());
    }

    private void sekil(Graphics2D g, int renk, int... noktalar) {
        Polygon p = new Polygon();
        for (int i = 0; i < noktalar.length; i += 2) p.addPoint(noktalar[i], noktalar[i+1]);
        g.setColor(new Color(renk));
        g.fill(p);
    }

    protected void paintComponent(Graphics grafik) {
        Graphics2D g = (Graphics2D) grafik.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        AffineTransform ilk = g.getTransform();
        int w = getWidth(), h = getHeight();
        if (afis) g.clip(new RoundRectangle2D.Double(0,0,w,h,32,32));
        g.setPaint(new LinearGradientPaint(0,0,0,Math.max(h,1),new float[]{0,afis?.12f:.39f,afis?.54f:.68f,1},
            new Color[]{new Color(0x0c2732),new Color(0x195263),new Color(0xff9766),new Color(0xffdf96)}));
        g.fillRect(0,0,w,h);
        double s = afis ? Math.min(h/306.0, w/1240.0) : Math.min(w / 560.0, h / 630.0);
        g.translate(w - 560*s, h - 425*s);
        g.scale(s,s);
        for(int i=0;i<60;i++) {
            int x=i*83%560, y=(i*i*17+43)%280-140;
            if(x<390 && y<74) continue;
            g.setColor(new Color(255,255,255,80+i%4*38));
            g.fillOval(x,y,2+i%3,2+i%3);
        }
        int ySun=afis?191:121;
        g.setPaint(new RadialGradientPaint(421,ySun,182,new float[]{0,.4f,1},
            new Color[]{new Color(0xffd495),new Color(255,169,84,132),new Color(255,145,91,0)}));
        g.fillOval(239,ySun-182,364,364);
        g.setPaint(new GradientPaint(0,ySun-72,new Color(0xffecae),0,ySun+72,new Color(0xff8b40)));
        g.fillOval(349,ySun-72,144,144);
        g.setColor(new Color(255,238,201,110));
        for(int i=0;i<3;i++) g.drawOval(334-i*13,ySun-87-i*13,174+i*26,174+i*26);
        g.setColor(new Color(255,255,255,70));
        for (int[] n : new int[][]{{20,148},{234,93},{450,185},{156,199}}) {
            int x=n[0], y=n[1];
            g.fillRoundRect(x,y,91,7,7,7);
            g.fillRoundRect(x+28,y-7,44,10,10,10);
        }
        if (afis) {
            sekil(g,0x8096a1,-980,256,-490,187,-380,229,-290,175,-210,212,-132,164,50,238,65,388,-900,388);
        }
        sekil(g,0x8096a1,-1200,238,0,189,53,205,134,153,202,193,278,139,361,202,430,177,562,239,562,435,-1200,435);
        sekil(g,0xeaf3ff,231,174,278,139,324,175,286,158,275,165,265,156);
        sekil(g,0xeaf3ff,107,170,134,153,166,172,131,163,124,168,122,164);
        sekil(g,0x477883,-1200,288,0,206,131,239,237,200,345,237,486,210,565,178,565,425,-1200,425);
        for (int i=afis?-25:0;i<28;i++) {
            int x=i*22-14, y=243+(i*47%27);
            g.setColor(new Color(i%3==0 ? 0x264858 : 0x386471));
            g.fillRect(x,y,23,66);
            g.setColor(new Color(0xffca82));
            for (int j=0;j<3;j++) g.fillRect(x+4+j*6,y+5,3,6);
            if (i%2==0) g.fillRect(x+4,y+16,3,6);
        }
        g.setColor(new Color(0x162f3e));
        g.fillArc(360,214,64,62,0,180);
        g.fillRect(356,245,72,48);
        for (int x : new int[]{345,430}) {
            g.fillRect(x,207,6,80);
            g.fillRect(x-2,222,10,4);
            sekil(g,0x162f3e,x-1,207,x+3,181,x+7,207);
        }
        sekil(g,0x193f4c,-1200,306,-5,270,111,291,300,281,425,286,561,242,561,425,-1200,425);
        for (int[] n : new int[][]{{34,272,66},{78,285,43},{508,265,80},{551,257,47},{470,279,35}}) {
            int x=n[0], y=n[1], r=n[2];
            g.setColor(new Color(0x24444d));
            g.fillRect(x-3,y-4,6,58);
            g.setColor(new Color(0x248a77));
            g.fillOval(x-r/2,y-r,r,r+10);
            g.setColor(new Color(0x126051));
            g.fillArc(x-r/2,y-r,r,r+10,110,180);
            g.setColor(new Color(0xffaf50));
            g.fillOval(x+5,y-r/2,8,8);
            g.fillOval(x-12,y-r/2+10,7,7);
        }
        g.setColor(new Color(0x102b37));
        g.fillRect(-1200,318,1760,108);
        g.setColor(new Color(0x55808b));
        g.fillRect(-1200,322,1760,3);
        for (int x=-1200;x<560;x+=128) g.fillRoundRect(x,384,75,4,4,4);
        arac(g);
        if (afis) {
            g.setTransform(ilk);
            g.setPaint(new LinearGradientPaint(0,0,w,0,new float[]{0,.36f,.75f,1},
                new Color[]{new Color(0x102c38),new Color(0x12404a),new Color(15,54,60,5),new Color(15,54,60,0)}));
            g.fillRect(0,0,w,h);
            g.translate(w-560*s,h-425*s);
            g.scale(s,s);
            g.translate(155,0);
            g.setStroke(new BasicStroke(3,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND,10,new float[]{8,10},0));
            g.setColor(new Color(255,255,245,184));
            g.draw(new CubicCurve2D.Double(-335,234,-281,357,-154,114,-48,220));
            g.setColor(new Color(0xffaf63));
            g.fillOval(-358,189,46,46);
            sekil(g,0xffaf63,-355,223,-335,248,-315,223);
            g.setColor(new Color(0x143642));
            g.fillOval(-345,202,20,20);
        }
        g.dispose();
    }

    private void arac(Graphics2D g) {
        g.setColor(new Color(0x071b24));
        g.fillOval(79,345,394,25);
        g.setColor(new Color(0x163e4c));
        g.fillRoundRect(120,292,322,44,12,12);
        g.setPaint(new GradientPaint(120,211,new Color(0xff9d4d),300,330,new Color(0xed531b)));
        g.fillRoundRect(106,202,226,125,15,15);
        g.setColor(new Color(0xffd395));
        g.fillRoundRect(117,204,202,3,4,4);
        sekil(g,0xf8fbff,336,227,388,227,405,237,430,283,456,295,460,331,336,331);
        sekil(g,0x1c3d4b,351,239,385,239,395,246,415,281,351,281);
        sekil(g,0x66b9bc,356,244,385,244,403,276,356,276);
        sekil(g,0xc4f4ed,356,244,378,244,356,267);
        g.setColor(new Color(0xd8e8e9));
        g.fillRect(336,311,123,17);
        g.setColor(new Color(0x112b36));
        g.fillRoundRect(350,290,15,4,4,4);
        g.fillRoundRect(409,269,13,17,5,5);
        g.fillRoundRect(439,321,27,12,6,6);
        g.setColor(new Color(0xffad44));
        g.fillRoundRect(442,300,17,9,5,5);
        g.fillRoundRect(103,302,9,17,4,4);
        for (int x : new int[]{167,390}) {
            g.setColor(new Color(0x0b202a));
            g.fillOval(x-30,302,60,60);
            g.setColor(new Color(0xcadce3));
            g.fillOval(x-17,315,34,34);
            g.setColor(new Color(0x395866));
            g.fillOval(x-9,323,18,18);
        }
        sekil(g,0xf47428,283,208,326,208,326,260);
        g.setColor(new Color(0x102e38));
        g.setFont(ArayuzStili.yazi(28,Font.BOLD).deriveFont(Font.BOLD | Font.ITALIC));
        g.drawString("TK Kargo",157,274);
        g.setColor(new Color(0xfff3c9));
        g.fillRoundRect(130,251,27,5,5,5);
        g.fillRoundRect(124,260,25,5,5,5);
        g.fillRoundRect(119,269,22,5,5,5);
    }
}
