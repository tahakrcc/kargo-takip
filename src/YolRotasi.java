import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.Arrays;
import java.util.Locale;

final class YolRotasi {
    record Nokta(double enlem,double boylam) {
        Nokta(Konum k){this(k.getEnlem(),k.getBoylam());}
        Nokta {
            if(!Double.isFinite(enlem) || !Double.isFinite(boylam) || Math.abs(enlem)>85.05113 || Math.abs(boylam)>180)
                throw new IllegalArgumentException("Geçersiz yol koordinatı.");
        }
        double x(){return (boylam+180)/360;}
        double y(){
            double r=Math.toRadians(enlem);
            return (1-Math.log(Math.tan(Math.PI/4+r/2))/Math.PI)/2;
        }
        public String toString(){return String.format(Locale.ROOT,"%.5f,%.5f",boylam,enlem);}
    }
    record Hat(Nokta bas,Nokta son){
        Hat(Konum bas,Konum son){this(new Nokta(bas),new Nokta(son));}
        public String toString(){return bas+";"+son;}
    }

    private final double[] x,y,metre;
    private final java.awt.geom.Rectangle2D.Double sinir=new java.awt.geom.Rectangle2D.Double();

    java.awt.geom.Rectangle2D sinirlar(){return sinir.getBounds2D();}
    private int cizimOlcegi;
    private Path2D.Double cizim;

    YolRotasi(String kod){
        if(kod.length()<4 || kod.length()>2_000_000) throw new IllegalArgumentException("Eksik veya çok uzun yol.");
        int adet=0;
        for(int i=0;i<kod.length();i++) if(kod.charAt(i)<95) adet++;
        if(adet<4 || adet%2!=0) throw new IllegalArgumentException("Eksik yol noktası.");
        x=new double[adet/2]; y=new double[x.length]; metre=new double[x.length];
        int a=0,b=0;
        var oku=new Okuyucu(kod);
        for(int i=0;i<x.length;i++){
            a+=oku.fark(); b+=oku.fark();
            var p=new Nokta(a/1e5,b/1e5);
            x[i]=p.x(); y[i]=p.y();
            if(i==0) sinir.setRect(x[i],y[i],0,0);
            else sinir.add(x[i],y[i]);
            if(i>0) metre[i]=metre[i-1]+Math.hypot(x[i]-x[i-1],y[i]-y[i-1])
                *40_075_017*Math.cos(Math.toRadians(p.enlem()));
        }
        if(oku.sira!=kod.length()) throw new IllegalArgumentException("Yarım kalan yol.");
    }
    private static final class Okuyucu {
        private final String kod;
        private int sira;
        Okuyucu(String kod){this.kod=kod;}
        int fark(){
            int n=0;
            for(int i=0;i<=25 && sira<kod.length();i+=5){
                int parca=kod.charAt(sira++)-63;
                if(parca<0 || parca>63) break;
                n|=(parca&31)<<i;
                if(parca<32) return (n>>>1)^-(n&1);
            }
            throw new IllegalArgumentException("Geçersiz polyline.");
        }
    }
    java.util.List<double[]> mobilCizgi() {
        var noktalar = new java.util.ArrayList<double[]>();
        for (int i = 0; i < x.length; i++) {
            noktalar.add(new double[]{x[i], y[i]});
        }
        return noktalar;
    }

    int adet(){return x.length;}
    double uzunluk(){return metre[x.length-1];}
    Point2D.Double konum(double oran){
        double m=Math.clamp(oran,0,1)*uzunluk();
        int i=Arrays.binarySearch(metre,m);
        if(i>=0) return new Point2D.Double(x[i],y[i]);
        i=-i-1;
        double t=(m-metre[i-1])/(metre[i]-metre[i-1]);
        return new Point2D.Double(x[i-1]+t*(x[i]-x[i-1]),y[i-1]+t*(y[i]-y[i-1]));
    }
    // Yalnız çizimde aynı piksele düşen ayrıntıları atla. Araç tam yolu izler.
    Path2D cizgi(int olcek){
        if(olcek!=cizimOlcegi){
            cizimOlcegi=olcek;
            cizim=new Path2D.Double();
            cizim.moveTo(x[0]*olcek,y[0]*olcek);
            int son=0;
            for(int i=1;i<x.length;i++){
                if(i<x.length-1 && Math.hypot(x[i]-x[son],y[i]-y[son])*olcek<0.7) continue;
                cizim.lineTo(x[i]*olcek,y[i]*olcek);
                son=i;
            }
        }
        return cizim;
    }
}
