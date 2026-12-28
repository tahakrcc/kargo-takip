import java.awt.*;
import java.awt.image.BufferedImage;

final class KargoEtiketi {
    private static final String KARAKTERLER = "0123456789KT-*";
    private static final int[] CODE39 = {
        0x034,0x121,0x061,0x160,0x031,0x130,0x070,0x025,0x124,0x064,0x103,0x016,0x085,0x094
    };

    static BufferedImage kare(String no) {
        String baglanti = new TakipBaglantisi().olustur(no);
        return new TakipKaresi(baglanti.length() <= 17 ? baglanti : no).resim();
    }

    static BufferedImage paket(String no) {
        var resim = new BufferedImage(316, 232, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = resim.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0xf5c287));
        g.fillRoundRect(4, 24, 276, 204, 8, 8);
        g.setColor(new Color(0xffdda8));
        g.fillPolygon(new int[]{5, 42, 312, 279}, new int[]{25, 4, 4, 25}, 4);
        g.setColor(new Color(0xbe773f));
        g.fillPolygon(new int[]{278, 312, 312, 278}, new int[]{25, 4, 207, 228}, 4);
        g.setColor(new Color(0xffedc7));
        g.fillPolygon(new int[]{113, 150, 197, 160, 160, 113}, new int[]{25, 4, 4, 25, 228, 228}, 6);
        g.setColor(new Color(0x113941));
        g.fillRoundRect(18, 40, 72, 56, 10, 10);
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 22));
        g.drawString("TK", 38, 65);
        g.setFont(new Font("SansSerif", Font.BOLD, 12));
        g.drawString("KARGO", 30, 83);
        g.fillRoundRect(12, 134, 82, 38, 8, 8);
        g.setColor(new Color(0x113941));
        g.setFont(new Font("Monospaced", Font.BOLD, Math.min(14, 116 / no.length())));
        g.drawString(no, 53 - g.getFontMetrics().stringWidth(no) / 2, 158);
        g.drawImage(kare(no), 96, 39, null);
        g.dispose();
        return resim;
    }

    static BufferedImage olustur(String no) {
        String kod = "*" + no + "*";
        int genislik = Math.max(548, 230 + 32*kod.length());
        BufferedImage resim = new BufferedImage(genislik,174,BufferedImage.TYPE_INT_RGB);
        Graphics2D g = resim.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0,0,genislik,174);
        g.setColor(Color.BLACK);
        g.drawImage(kare(no), 0, 0, null);
        int x = (genislik+174-32*kod.length())/2;
        for (char c : kod.toCharArray()) {
            int desen = CODE39[KARAKTERLER.indexOf(c)];
            for (int i=0; i<9; i++) {
                int kalinlik = (desen & (256>>i)) == 0 ? 2 : 6;
                if (i%2==0) g.fillRect(x,49,kalinlik,68);
                x += kalinlik;
            }
            x += 2;
        }
        g.setFont(new Font("SansSerif",Font.BOLD,16));
        g.drawString("TK KARGO",(genislik+174-g.getFontMetrics().stringWidth("TK KARGO"))/2,33);
        g.setFont(new Font("Monospaced",Font.BOLD,18));
        g.drawString(no,(genislik+174-g.getFontMetrics().stringWidth(no))/2,144);
        g.dispose();
        return resim;
    }
}
