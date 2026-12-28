import javax.swing.*;
import java.awt.*;
import java.util.function.DoubleConsumer;

final class Hareket {
    static void oynat(int sure,DoubleConsumer kare) {
        long bas=System.nanoTime();
        Timer saat=new Timer(16,e->{
            double t=Math.min(1,(System.nanoTime()-bas)/(sure*1_000_000.0));
            if(t>=1)((Timer)e.getSource()).stop();
            kare.accept(t);
        });
        saat.start();
    }

    static void basari(JFrame pencere,String mesaj){
        var rozet=new Rozet("✓   "+mesaj,Color.WHITE,ArayuzStili.ANA,24);
        var kat=pencere.getLayeredPane();
        kat.add(rozet,JLayeredPane.POPUP_LAYER);
        int w=rozet.getPreferredSize().width+18;
        oynat(1700,t->{
            int kayma=(int)(Math.max(0,Math.abs(t-.5)-.38)*500);
            rozet.setBounds((kat.getWidth()-w)/2,kat.getHeight()-70+kayma,w,42);
            if(t>=1){kat.remove(rozet);kat.repaint();}
        });
    }

    static void sepete(JFrame pencere,Component kaynak,Component hedef,Urun urun) {
        var kat=pencere.getLayeredPane();
        Point a=SwingUtilities.convertPoint(kaynak,kaynak.getWidth()/2,0,kat);
        Point b=SwingUtilities.convertPoint(hedef,hedef.getWidth()/2,hedef.getHeight()/2,kat);
        var simge=new UrunGorseli(urun.getId());
        kat.add(simge,JLayeredPane.POPUP_LAYER);
        oynat(480,t->{
            int boy=(int)(72-52*t);
            int x=(int)(a.x+(b.x-a.x)*t);
            int y=(int)(a.y+(b.y-a.y)*t-100*Math.sin(t*Math.PI));
            simge.setBounds(x-boy/2,y-boy/2,boy,boy);
            if(t>=1){kat.remove(simge);kat.repaint();}
        });
    }
}
