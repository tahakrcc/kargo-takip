import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.Arrays;

// X sağa, Y yukarı, Z öne. Her pikselde kameraya en yakın yüz görünür.
final class Cizim3D {
    record Nokta(double x, double y, double derinlik) {}
    private BufferedImage resim;
    private int[] renkler;
    private float[] derinlik;
    private Kargo[] paketler;
    private int w,h;
    private double sin,cos,egim,ufuk,olcek,mx,my;
    private boolean gece;
    Kargo paket;

    void basla(int en,int boy,double aci,double yukselis,double zoom,double x,double y,double z,boolean karanlik) {
        if (w!=en || h!=boy) {
            w=en; h=boy;
            resim=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
            renkler=((DataBufferInt)resim.getRaster().getDataBuffer()).getData();
            derinlik=new float[w*h];
            paketler=new Kargo[w*h];
        }
        Arrays.fill(derinlik,Float.NEGATIVE_INFINITY);
        Arrays.fill(renkler,0);
        Arrays.fill(paketler,null);
        gece=karanlik;
        sin=Math.sin(aci); cos=Math.cos(aci);
        egim=Math.sin(yukselis); ufuk=Math.cos(yukselis);
        double dx=Math.abs(cos), dz=Math.abs(sin);
        olcek=zoom*Math.min(w/(21*dx+13*dz+1),h/((21*dz+13*dx)*egim+6*ufuk+1));
        mx=w*.5-(x*cos-z*sin)*olcek;
        my=h*.5-((x*sin+z*cos)*egim-y*ufuk)*olcek;
    }

    void goster(Graphics2D g,int en,int boy) {
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(resim,0,0,en,boy,null);
    }

    Kargo sec(Point p,int en,int boy) {
        if(resim==null || p.x<0 || p.y<0 || p.x>=en || p.y>=boy) return null;
        return paketler[(p.y*h/boy)*w+p.x*w/en];
    }

    Nokta nokta(double x,double y,double z) {
        double uzak=x*sin+z*cos;
        return new Nokta(mx+(x*cos-z*sin)*olcek,my+(uzak*egim-y*ufuk)*olcek,uzak*ufuk+y*egim);
    }

    private int ton(int renk,double isik) {
        if (renk<0) return renk; // Lambalar kendi renklerini korur.
        int r=(renk>>16)&255, g=(renk>>8)&255, b=renk&255;
        return 0xff000000 | (int)(r*isik*(gece?.55:1))<<16 |
            (int)(g*isik*(gece?.68:1))<<8 | (int)(b*isik*(gece?.88:1));
    }

    // Konum tabanın merkezidir.
    void kutu(double x,double y,double z,double en,double boy,double derin,int renk) {
        double a=x-en/2,b=x+en/2,c=z-derin/2,d=z+derin/2,t=y+boy;
        double yan=sin<0?a:b, on=cos<0?c:d;
        yuz(nokta(a,t,c),nokta(b,t,c),nokta(a,t,d),ton(renk,1));
        yuz(nokta(a,t,on),nokta(b,t,on),nokta(a,y,on),ton(renk,cos<0?.61:.87));
        yuz(nokta(yan,t,c),nokta(yan,t,d),nokta(yan,y,c),ton(renk,sin<0?.71:.57));
    }

    void yuz(Nokta a,Nokta b,Nokta c,int renk) {
        boya(a,b,c,renk,null);
    }

    void etiket(Nokta a,Nokta b,Nokta c,BufferedImage doku) {
        boya(a,b,c,0,doku);
    }

    // Bir paralelkenarın yatay ve dikey eksenlerinde u ve v, 0 ile 1 arasındadır.
    private void boya(Nokta a,Nokta b,Nokta c,int renk,BufferedImage doku) {
        double ux=b.x-a.x,uy=b.y-a.y,vx=c.x-a.x,vy=c.y-a.y;
        double alan=ux*vy-uy*vx;
        if(Math.abs(alan)<.05) return;
        int sol=Math.max(0,(int)(a.x+Math.min(0,ux)+Math.min(0,vx)));
        int sag=Math.min(w,(int)(a.x+Math.max(0,ux)+Math.max(0,vx))+1);
        int ust=Math.max(0,(int)(a.y+Math.min(0,uy)+Math.min(0,vy)));
        int alt=Math.min(h,(int)(a.y+Math.max(0,uy)+Math.max(0,vy))+1);
        if(sol>=sag || ust>=alt)return;
        double du=vy/alan, dv=-uy/alan, dz=b.derinlik-a.derinlik, ez=c.derinlik-a.derinlik;
        for(int j=ust;j<alt;j++) {
            double u=(sol+.5-a.x)*du-(j+.5-a.y)*vx/alan;
            double v=(sol+.5-a.x)*dv+(j+.5-a.y)*ux/alan;
            for(int i=sol;i<sag;i++,u+=du,v+=dv) {
                if(u<0 || v<0 || u>=1 || v>=1)continue;
                int p=j*w+i;
                float mesafe=(float)(a.derinlik+u*dz+v*ez);
                if(mesafe<derinlik[p]) continue;
                if(doku!=null) {
                    renk=doku.getRGB((int)(u*doku.getWidth()),(int)(v*doku.getHeight()));
                    if((renk>>>24)<128)continue;
                }
                renkler[p]=renk;
                derinlik[p]=mesafe;
                paketler[p]=paket;
            }
        }
    }

    // Mafsallar, kollar ve yürüyen kişilerin uzuvları için iki nokta arasında çubuk.
    void cubuk(double x,double y,double z,double a,double b,double c,double kalinlik,int renk) {
        double dx=a-x,dy=b-y,dz=c-z;
        double yatay=Math.hypot(dx,dz), boy=Math.hypot(yatay,dy);
        if(boy<.001)return;
        double r=kalinlik/2, ux=yatay==0?1:dz/yatay, uz=yatay==0?0:-dx/yatay;
        double vx=uz*dy/boy,vy=yatay/boy,vz=-ux*dy/boy;
        for(int yon : new int[]{-1,1}) {
            double i=yon*r*ux,k=yon*r*uz,p=yon*r*vx,q=yon*r*vy,s=yon*r*vz;
            var uc=nokta(x+i+p,y+q,z+k+s);
            var son=nokta(a+i+p,b+q,c+k+s);
            yuz(uc,son,nokta(x-i+p,y+q,z-k+s),ton(renk,yon>0?1:.65));
            yuz(uc,son,nokta(x+i-p,y-q,z+k-s),ton(renk,.8));
        }
    }

    void teker(double x,double y,double z,double r,double genislik,int renk) {
        double on=z+Math.copySign(genislik/2,cos);
        for(int i=0;i<14;i++) {
            double a=i*Math.PI/7, b=(i+1)*Math.PI/7;
            double ax=x+r*Math.cos(a), ay=y+r*Math.sin(a);
            double bx=x+r*Math.cos(b), by=y+r*Math.sin(b);
            yuz(nokta(ax,ay,on),nokta(bx,by,on),nokta(ax,ay,2*z-on),ton(renk,.75+.23*Math.sin(a)));
            // Eş merkezli dilimlerin uçları göbeğin altında birleşir.
            yuz(nokta(ax,ay,on),nokta(bx,by,on),nokta(x,y,on),ton(renk,.85));
        }
    }
}
