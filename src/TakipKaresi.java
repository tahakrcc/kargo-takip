import java.nio.charset.StandardCharsets;
import java.awt.*;
import java.awt.image.BufferedImage;

final class TakipKaresi {
    private final boolean[][] alan;
    private final boolean[][] ayrilmis;
    final int boyut;

    TakipKaresi(String metin) {
        this(metin, false);
    }

    TakipKaresi(String metin, boolean uzun) {
        // QR-L sürüm 1 kısa etiketler, sürüm 3 teslimat, sürüm 5 uzun bulut adresleri için.
        boyut = !uzun ? 21 : metin.length() <= 53 ? 29 : 37;
        alan = new boolean[boyut][boyut];
        ayrilmis = new boolean[boyut][boyut];
        byte[] veri = metin.getBytes(StandardCharsets.US_ASCII);
        if (veri.length > (uzun ? 106 : 17)) throw new IllegalArgumentException("Takip bağlantısı çok uzun.");
        for (int i=0; i<boyut; i++) {
            sabit(i,6,i%2==0);
            sabit(6,i,i%2==0);
        }
        hedef(3,3);
        hedef(boyut-4,3);
        hedef(3,boyut-4);
        if (uzun) {
            for (int y = -2; y <= 2; y++) {
                for (int x = -2; x <= 2; x++)
                    sabit(boyut-7 + x, boyut-7 + y, Math.max(Math.abs(x), Math.abs(y)) != 1);
            }
        }
        bicim();
        yerlestir(kodla(veri));
    }

    boolean siyah(int x, int y) { return alan[y][x]; }

    BufferedImage resim() {
        int birim = 6;
        int kenar = (boyut + 8) * birim;
        var resim = new BufferedImage(kenar, kenar, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = resim.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, kenar, kenar);
        g.setColor(Color.BLACK);
        for (int y = 0; y < boyut; y++) {
            for (int x = 0; x < boyut; x++) {
                if (siyah(x, y)) g.fillRect((x + 4) * birim, (y + 4) * birim, birim, birim);
            }
        }
        g.dispose();
        return resim;
    }

    private void sabit(int x, int y, boolean deger) {
        alan[y][x] = deger;
        ayrilmis[y][x] = true;
    }

    private void hedef(int x, int y) {
        for (int i=-4; i<=4; i++) {
            for (int j=-4; j<=4; j++) {
                int uzaklik = Math.max(Math.abs(i),Math.abs(j));
                if (x+i>=0 && x+i<boyut && y+j>=0 && y+j<boyut) sabit(x+i,y+j,uzaklik!=2 && uzaklik!=4);
            }
        }
    }

    private void bicim() {
        for (int i=0; i<15; i++) {
            boolean bit = (0x77c4 & (1<<i)) != 0;
            if (i<8) sabit(8,i<6 ? i : i+1,bit);
            else sabit(i==8 ? 7 : 14-i,8,bit);
            if (i<8) sabit(boyut-1-i,8,bit);
            else sabit(8,6+i,bit);
        }
        sabit(8,boyut-8,true);
    }

    private int carp(int a, int b) {
        int sonuc = 0;
        while (b>0) {
            if ((b&1)!=0) sonuc ^= a;
            a <<= 1;
            if (a>255) a ^= 0x11d;
            b >>= 1;
        }
        return sonuc;
    }

    private int[] kodla(byte[] metin) {
        int uzunluk = boyut == 21 ? 19 : boyut == 29 ? 55 : 108;
        int denetim = boyut == 21 ? 7 : boyut == 29 ? 15 : 26;
        int[] veri = new int[uzunluk + denetim];
        veri[0] = 0x40 | (metin.length >> 4);
        veri[1] = (metin.length & 15) << 4;
        for (int i=0; i<metin.length; i++) {
            veri[i+1] |= (metin[i]&255) >> 4;
            veri[i+2] = (metin[i]&15) << 4;
        }
        for (int i=metin.length+2; i<uzunluk; i++) veri[i] = (i-metin.length)%2==0 ? 236 : 17;
        int[] katsayi = new int[denetim];
        katsayi[denetim-1] = 1;
        int kok = 1;
        for (int i=0; i<denetim; i++) {
            for (int j=0; j<denetim; j++) {
                katsayi[j] = carp(katsayi[j], kok);
                if (j+1<denetim) katsayi[j] ^= katsayi[j+1];
            }
            kok = carp(kok, 2);
        }
        for (int i=0; i<uzunluk; i++) {
            int faktor = veri[i] ^ veri[uzunluk];
            System.arraycopy(veri,uzunluk+1,veri,uzunluk,denetim-1);
            veri[veri.length-1] = 0;
            for (int j=0; j<denetim; j++) veri[uzunluk+j] ^= carp(faktor,katsayi[j]);
        }
        return veri;
    }

    private void yerlestir(int[] veri) {
        int bit = 0;
        boolean yukari = true;
        for (int sag=boyut-1; sag>0; sag-=2) {
            if (sag==6) sag--;
            for (int i=0; i<boyut; i++) {
                int y = yukari ? boyut-1-i : i;
                for (int x=sag; x>=sag-1; x--) {
                    if (ayrilmis[y][x]) continue;
                    boolean deger = bit/8 < veri.length && (veri[bit/8] & (128 >> (bit%8))) != 0;
                    alan[y][x] = deger ^ ((x+y)%2==0);
                    bit++;
                }
            }
            yukari = !yukari;
        }
    }
}
