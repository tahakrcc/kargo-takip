import java.awt.*;
import java.awt.image.BufferedImage;

final class KargoEtiketi {
    private static final String KARAKTERLER = "0123456789KT-*";
    private static final int[] CODE39 = {
        0x034,0x121,0x061,0x160,0x031,0x130,0x070,0x025,0x124,0x064,0x103,0x016,0x085,0x094
    };

    static BufferedImage olustur(String no) {
        String baglanti = new TakipBaglantisi().olustur(no);
        TakipKaresi qr = new TakipKaresi(baglanti.length() <= 17 ? baglanti : no);
        String kod = "*" + no + "*";
        int genislik = Math.max(548, 230 + 32*kod.length());
        BufferedImage resim = new BufferedImage(genislik,174,BufferedImage.TYPE_INT_RGB);
        Graphics2D g = resim.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0,0,genislik,174);
        g.setColor(Color.BLACK);
        for (int y=0; y<21; y++) {
            for (int x=0; x<21; x++) if (qr.siyah(x,y)) g.fillRect(24+6*x,24+6*y,6,6);
        }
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
