import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

// Sahnedeki ölçüler metre cinsinden. Araçların önü +X yönüne bakar.
final class DepoModelleri {
    static final int LACIVERT=0x1b3854, TURUNCU=0xff7425, SARI=0xffbe32, BEYAZ=0xf9faff,
        CAM=0x4586a3, CELIK=0x8098ab, LASTIK=0x1a2636, ISIK=0xfffff1ad, TURKUAZ=0xff42f5cd;
    final Cizim3D c;
    private final Map<String,BufferedImage> yazilar=new HashMap<>();
    double zaman;
    boolean gece;

    DepoModelleri(Cizim3D c) { this.c=c; }

    void yazi(String ad,double x,double y,double z,double en,double boy,int renk) {
        if(yazilar.size()>32)yazilar.clear();
        var resim=yazilar.computeIfAbsent(ad+renk,k->{
            var t=new BufferedImage(480,96,BufferedImage.TYPE_INT_ARGB);
            var g=t.createGraphics();
            g.setColor(new Color(renk));
            g.setFont(ArayuzStili.yazi(74,Font.BOLD));
            g.scale(464./g.getFontMetrics().stringWidth(ad),1.12);
            g.drawString(ad,3,68);
            g.dispose();
            return t;
        });
        c.etiket(c.nokta(x-en/2,y+boy/2,z),c.nokta(x+en/2,y+boy/2,z),c.nokta(x-en/2,y-boy/2,z),resim);
    }

    void golge(double x,double z,double en,double derin) {
        c.kutu(x+.12,.012,z+.09,en+.16,.005,derin+.08,0x8799ab);
        c.kutu(x,.018,z,en,.005,derin,0x667c92);
    }

    void koli(Kargo k,double x,double y,double z,double boy,double ac,boolean etiket) {
        c.paket=k;
        int karton=0xe7a55b;
        double r=boy/2, t=y+boy*.88;
        c.kutu(x,y,z,boy,boy*.88,boy,karton);
        c.kutu(x-r*.38,y,z,boy*.16,boy*.885,boy+.006,0xfbd393);
        if(etiket) {
            c.kutu(x+r*.31,y+boy*.2,z+r,boy*.41,boy*.42,.02,BEYAZ);
            for(int i=0;i<6;i++) c.kutu(x+r*.05+i*boy*.05,y+boy*.31,z+r+.013,
                i%2==0?.016:.028,boy*.22,.01,LASTIK);
        }
        for(int yon : new int[]{-1,1}) {
            double a=x+yon*r,b=a-yon*r*Math.cos(ac*2.55);
            c.yuz(c.nokta(a,t,z-r),c.nokta(a,t,z+r),c.nokta(b,t+r*Math.sin(ac*2.55),z-r),0xffffc078);
        }
        if(ac>0) {
            c.kutu(x,t,z,boy*.96,.006,boy*.96,0x795034);
            c.kutu(x,t+.006,z,boy*.82,.008,boy*.8,LACIVERT);
            c.kutu(x,t+.014,z,boy*.14,.004,boy*.8,TURUNCU);
            c.kutu(x,t+.014,z,boy*.82,.004,boy*.14,TURUNCU);
        }
        c.paket=null;
    }

    void kisi(double x,double y,double z,double adim,boolean kurye,boolean tasiyor) {
        kisi(x,y,z,adim,kurye,tasiyor,1);
    }

    void kisi(double x,double y,double z,double adim,boolean kurye,boolean tasiyor,int yon) {
        int giysi=kurye?TURUNCU:0x05a79f;
        int ten=0xd89465;
        double b=Math.abs(adim)*.045;
        if(y==0)golge(x,z,.46,.34);
        for(int i : new int[]{-1,1}) {
            double ayak=x+i*adim*.26, d=z+i*.119;
            double kalk=Math.max(0,i*adim)*.09;
            c.cubuk(x,y+.68+b,d,ayak,y+.09+kalk,d,.178,LACIVERT);
            c.kutu(ayak+.04*yon,y+.02+kalk,d,.28,.12,.195,LASTIK);
            double el=x+(tasiyor?.46*yon:-i*adim*.23),h=y+b+(tasiyor?.97:.73);
            c.cubuk(x,y+1.17+b,z+i*.25,el,h,z+i*.25,.155,giysi);
            c.kutu(el,h-.05,z+i*.25,.15,.17,.15,ten);
        }
        y+=b;
        c.kutu(x,y+.65,z,.356,.6,.45,giysi);
        c.kutu(x,y+.8,z,.365,.084,.46,0xfff6b6);
        c.kutu(x,y+1.25,z,.33,.355,.345,ten);
        c.kutu(x-.148*yon,y+1.36,z,.07,.24,.35,0x3b2630);
        c.kutu(x+.097*yon,y+1.43,z,.038,.046,.355,LASTIK);
        c.kutu(x,y+1.55,z,.39,.159,.4,kurye?LACIVERT:SARI);
        c.kutu(x+.12*yon,y+1.55,z,.37,.052,.42,kurye?LACIVERT:SARI);
    }

    void kamyon(double x,double z,double kapi,boolean kucuk) {
        double boy=kucuk?2.5:3.72, t=kucuk?2.16:2.64, en=kucuk?1.62:1.94;
        double on=x+boy;
        c.kutu(x+boy*.5+.74,.043,z,boy+1.75,.015,en+.28,0x283e53);
        c.kutu(x+boy*.5+.72,.4,z,boy+1.48,.31,en-.16,LASTIK);
        c.kutu(x+boy/2,.7,z,boy,.1,en,CELIK);
        c.kutu(x+boy/2,t,z,boy,.14,en+.06,BEYAZ);
        c.kutu(on+.03,.74,z,.13,t-.74,en,LACIVERT);
        for(int i : new int[]{-1,1}) {
            double d=z+i*en/2;
            c.kutu(x+boy/2,.78,d,boy,t-.78,.07,BEYAZ);
            c.kutu(x+boy/2,.84,d,boy,.22,.095,TURUNCU);
            c.kutu(x+.12,.78,d,.15,t-.76,.1,LACIVERT);
            c.kutu(x+.38,.8,d,.21,t-.8,.098,TURUNCU);
            double fin=x+.82*Math.sin(kapi*1.62);
            double uc=d-i*en*.49*Math.cos(kapi*1.62);
            c.yuz(c.nokta(x-.03,.79,d),c.nokta(x-.03,t,d),c.nokta(x-.03-(fin-x),.79,uc),0xffd0dce5);
            c.kutu(x+.03,.56,d-i*.12,.07,.135,.22,0xffff3d27);
            for(double teker : new double[]{x+.72,on+.93}) {
                c.teker(teker,.38,d-i*.108,.37,.26,LASTIK);
                c.teker(teker,.38,d+i*.036,.192,.05,0xc7d6db);
                c.teker(teker,.38,d+i*.068,.089,.02,LACIVERT);
            }
        }
        yazi("TK Kargo",x+boy*.545,t*.5+.55,z+en/2+.043,boy*.72,.54,LACIVERT);
        c.kutu(on+.77,.62,z,1.32,.78,en,TURUNCU);
        c.kutu(on+.69,1.39,z,1.08,.71,en-.08,CAM);
        c.kutu(on+.69,2.09,z,1.18,.16,en+.03,TURUNCU);
        c.kutu(on+.68,1.4,z,.12,.7,en,TURUNCU);
        c.kutu(on+1.22,1.4,z,.11,.72,en,LACIVERT);
        c.kutu(on+1.28,.83,z,.35,.57,en,TURUNCU);
        c.kutu(on+1.46,.74,z,.05,.46,en*.51,LACIVERT);
        c.kutu(on+1.42,.53,z,.19,.16,en+.08,CELIK);
        for(int i:new int[]{-1,1}) {
            c.kutu(on+1.46,1.03,z+i*.67,.048,.2,.27,ISIK);
            c.kutu(on+1.1,1.55,z+i*en*.55,.17,.31,.14,LASTIK);
            if(gece)c.kutu(on+2.27,.07,z+i*.64,1.46,.014,.49,0xffccbf83);
        }
    }

    void forklift(double x,double z,double yuk) {
        // Çatalın merkezi (x,z). Araç raflara doğru ilerler.
        golge(x,z+1.25,1.06,1.56);
        for(int i:new int[]{-1,1}) {
            c.kutu(x+i*.24,yuk-.08,z,.115,.075,1.1,LASTIK);
            c.kutu(x+i*.34,.16,z+.56,.105,1.93,.11,LACIVERT);
            c.kutu(x+i*.39,.64,z+1.79,.074,1.27,.075,LASTIK);
            for(double d:new double[]{.88,1.77}) c.kutu(x+i*.51,.04,z+d,.19,.44,.44,LASTIK);
        }
        c.kutu(x,.27,z+1.34,1.05,.4,1.4,SARI);
        c.kutu(x,.64,z+1.71,1,.3,.61,SARI);
        c.kutu(x,1.88,z+1.26,1.03,.13,1.45,SARI);
        c.kutu(x,2.03,z+1.81,.17,.14,.18,Math.sin(zaman*8)>.1?ISIK:TURUNCU);
        c.kutu(x,.69,z+1.22,.45,.61,.44,TURUNCU);
        c.kutu(x,1.31,z+1.16,.33,.31,.31,0xe8a277);
        c.kutu(x,1.59,z+1.16,.39,.13,.41,SARI);
    }
}
