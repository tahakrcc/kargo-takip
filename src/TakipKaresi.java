import java.nio.charset.StandardCharsets;

final class TakipKaresi {
    private final boolean[][] alan = new boolean[21][21];
    private final boolean[][] ayrilmis = new boolean[21][21];

    TakipKaresi(String metin) {
        byte[] veri = metin.getBytes(StandardCharsets.US_ASCII);
        if (veri.length > 17) throw new IllegalArgumentException("Takip bağlantısı çok uzun.");
        for (int i=0; i<21; i++) {
            sabit(i,6,i%2==0);
            sabit(6,i,i%2==0);
        }
        hedef(3,3);
        hedef(17,3);
        hedef(3,17);
        bicim();
        yerlestir(kodla(veri));
    }

    boolean siyah(int x, int y) { return alan[y][x]; }

    private void sabit(int x, int y, boolean deger) {
        alan[y][x] = deger;
        ayrilmis[y][x] = true;
    }

    private void hedef(int x, int y) {
        for (int i=-4; i<=4; i++) {
            for (int j=-4; j<=4; j++) {
                int uzaklik = Math.max(Math.abs(i),Math.abs(j));
                if (x+i>=0 && x+i<21 && y+j>=0 && y+j<21) sabit(x+i,y+j,uzaklik!=2 && uzaklik!=4);
            }
        }
    }

    private void bicim() {
        for (int i=0; i<15; i++) {
            boolean bit = (0x77c4 & (1<<i)) != 0;
            if (i<8) sabit(8,i<6 ? i : i+1,bit);
            else sabit(i==8 ? 7 : 14-i,8,bit);
            if (i<8) sabit(20-i,8,bit);
            else sabit(8,6+i,bit);
        }
        sabit(8,13,true);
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
        int[] veri = new int[26];
        veri[0] = 0x40 | (metin.length >> 4);
        veri[1] = (metin.length & 15) << 4;
        for (int i=0; i<metin.length; i++) {
            veri[i+1] |= (metin[i]&255) >> 4;
            veri[i+2] = (metin[i]&15) << 4;
        }
        for (int i=metin.length+2; i<19; i++) veri[i] = (i-metin.length)%2==0 ? 236 : 17;
        int[] katsayi = {127,122,154,164,11,68,117};
        for (int i=0; i<19; i++) {
            int faktor = veri[i] ^ veri[19];
            System.arraycopy(veri,20,veri,19,6);
            veri[25] = 0;
            for (int j=0; j<7; j++) veri[19+j] ^= carp(faktor,katsayi[j]);
        }
        return veri;
    }

    private void yerlestir(int[] veri) {
        int bit = 0;
        boolean yukari = true;
        for (int sag=20; sag>0; sag-=2) {
            if (sag==6) sag--;
            for (int i=0; i<21; i++) {
                int y = yukari ? 20-i : i;
                for (int x=sag; x>=sag-1; x--) {
                    if (ayrilmis[y][x]) continue;
                    boolean deger = (veri[bit/8] & (128 >> (bit%8))) != 0;
                    alan[y][x] = deger ^ ((x+y)%2==0);
                    bit++;
                }
            }
            yukari = !yukari;
        }
    }
}
