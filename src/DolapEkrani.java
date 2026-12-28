import java.awt.*;
import javax.swing.*;

final class DolapEkrani extends JPanel {
    private final Cizim3D c=new Cizim3D();
    private final DepoModelleri m=new DepoModelleri(c);
    private final Kargo[] gozler=new Kargo[13];
    private final Timer saat=new Timer(40,e->repaint());
    private final long baslangic=System.currentTimeMillis();
    private int son;
    DolapEkrani(KargoSistemi s,Sube sube){
        setBackground(new Color(0x122c42));
        setPreferredSize(new Dimension(680,224));
        setMaximumSize(new Dimension(Integer.MAX_VALUE,224));
        setAlignmentX(LEFT_ALIGNMENT);
        long zaman=baslangic-10000;
        for(var k:s.kargolariGetir()) if(k.varisSubesi()==sube && k.dolapGoz()>0){
            if(!k.kapandiMi() && !k.iadedeMi()) gozler[k.dolapGoz()]=k;
            if(k.kapakZamani()>zaman){son=k.dolapGoz();zaman=k.kapakZamani();}
        }
    }
    public void addNotify(){super.addNotify();if(son>0)saat.start();}
    public void removeNotify(){saat.stop();super.removeNotify();}
    protected void paintComponent(Graphics g){
        super.paintComponent(g);
        int w=Math.min(getWidth()/2,420),h=getHeight();
        c.basla(w,h,-.31,.22,2.19,0,2.1,0,false);
        c.kutu(0,0,0,6.2,4.1,1.5,0x254b6c);
        double t=(System.currentTimeMillis()-baslangic)/1000.;
        if(t>4)saat.stop();
        int dolu=0;
        for(int i=1;i<=12;i++){
            double x=(i-1)%4*1.5-2.25,y=2.73-(i-1)/4*1.31;
            var k=gozler[i];
            boolean hazir=k!=null && k.depoSubesi()!=null && k.getDurum()==KargoDurumu.DAGITIMDA;
            if(hazir)dolu++;
            c.kutu(x,y,.76,1.42,1.22,.04,0x071929);
            if(hazir)m.koli(k,x,y+.08,1.25,.91,0,true);
            double ac=i==son?Math.clamp(Math.min(t,4-t)*1.6,0,1)*1.45:0;
            double a=x-.71,b=a+1.42*Math.cos(ac),z=1.8+1.42*Math.sin(ac);
            int renk=hazir?0xff18ab93:k==null?0xff46627b:0xffed9335;
            c.yuz(c.nokta(a,y,1.8),c.nokta(b,y,z),c.nokta(a,y+1.21,1.8),renk);
            if(ac<.05) m.yazi("%02d".formatted(i),x,y+.62,1.82,.62,.38,0xffffff);
        }
        c.goster((Graphics2D)g,w,h);
        g.setColor(Color.WHITE);g.setFont(ArayuzStili.yazi(19,Font.BOLD));
        g.drawString("Şube dolabı   ·   "+dolu+" / 12",w,71);
        g.setFont(ArayuzStili.yazi(13,Font.PLAIN));
        g.drawString("Üstten alta   /   S · M · L",w,100);
        g.setColor(new Color(0x6ce7cb));g.drawString("Yeşil   ·   Teslime hazır",w,127);
        g.setColor(new Color(0xffb663));g.drawString("Turuncu   ·   Rezerve",w,149);
        if(son>0)g.drawString("Son açılan göz   "+son,w,180);
    }
}
