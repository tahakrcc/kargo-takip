import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.*;

final class HaritaZemini {
    private record Kare(int z,int x,int y){}
    private final Map<Kare,BufferedImage> resimler=new LinkedHashMap<>(128,.75f,true);
    private final Map<Kare,Long> eksik=new HashMap<>();
    private final Set<Kare> yuklenen=new HashSet<>();
    private final Set<Kare> gorunen=new LinkedHashSet<>();
    private final ExecutorService calisan=Executors.newFixedThreadPool(3,Thread.ofVirtual().factory());
    private final javax.swing.Timer bekle;
    private final JComponent panel;
    private boolean kapali;
    private final boolean gece;

    private BufferedImage geceRenkleri(BufferedImage kaynak) {
        int[] p = kaynak.getRGB(0,0,256,256,null,0,256);
        for (int i=0;i<p.length;i++) {
            int gri = ((p[i]>>16 & 255) + (p[i]>>8 & 255)*2 + (p[i]&255))/4;
            int ton = (255-gri)*3/4;
            p[i] = (14+ton/2)<<16 | (32+ton*3/4)<<8 | (51+ton);
        }
        var resim = new BufferedImage(256,256,BufferedImage.TYPE_INT_RGB);
        resim.setRGB(0,0,256,256,p,0,256);
        return resim;
    }

    HaritaZemini(JComponent panel,boolean gece){
        this.gece=gece;
        this.panel=panel;
        bekle=new javax.swing.Timer(170,e->yukle());
        bekle.setRepeats(false);
    }
    void kapat(){kapali=true;bekle.stop();calisan.shutdownNow();}
    void guncelle(int z,int sol,int ust){
        var yeni=new LinkedHashSet<Kare>();
        for(int x=Math.max(0,sol>>8);x<=Math.min((1<<z)-1,(sol+panel.getWidth()-1)>>8);x++)
            for(int y=Math.max(0,ust>>8);y<=Math.min((1<<z)-1,(ust+panel.getHeight()-1)>>8);y++)
                yeni.add(new Kare(z,x,y));
        if(gorunen.equals(yeni)) return;
        gorunen.clear();gorunen.addAll(yeni);
        if(!kapali) bekle.restart();
    }
    private void yukle(){
        if(kapali || !panel.isShowing() || bekle.isRunning()) return;
        for(var k:gorunen){
            if(yuklenen.size()>=3) break;
            if(resimler.containsKey(k)||eksik.getOrDefault(k,0L)>System.currentTimeMillis()||!yuklenen.add(k)) continue;
            calisan.submit(()->{
                BufferedImage resim=null;
                try{resim=HaritaParcasi.getir(k.z,k.x,k.y);}
                catch(InterruptedException e){Thread.currentThread().interrupt();return;}
                catch(IOException|IllegalArgumentException e){ /* Görünen alanda tekrar denenecek. */ }
                var sonuc=gece && resim!=null ? geceRenkleri(resim) : resim;
                SwingUtilities.invokeLater(()->{
                    if(kapali) return;
                    yuklenen.remove(k);
                    if(sonuc==null) eksik.put(k,System.currentTimeMillis()+45000);
                    else {
                        eksik.remove(k);
                        resimler.put(k,sonuc);
                        if(resimler.size()>160) resimler.remove(resimler.keySet().iterator().next());
                    }
                    panel.repaint();yukle();
                });
            });
        }
    }
    boolean ciz(Graphics2D g,int sol,int ust){
        boolean tamam=true;
        for(var k:gorunen){
            var resim=resimler.get(k);
            int x=k.x*256-sol,y=k.y*256-ust;
            if(resim!=null) g.drawImage(resim,x,y,null);
            else{
                tamam=false;
                for(int d=1;d<=4 && k.z>d;d++){
                    var ana=resimler.get(new Kare(k.z-d,k.x>>d,k.y>>d));
                    if(ana==null) continue;
                    int boy=256>>d,a=k.x*boy%256,b=k.y*boy%256;
                    g.drawImage(ana,x,y,x+256,y+256,a,b,a+boy,b+boy,null);break;
                }
            }
        }
        if(!tamam && !kapali && !bekle.isRunning() && yuklenen.isEmpty() &&
            gorunen.stream().anyMatch(k->!resimler.containsKey(k) && eksik.getOrDefault(k,0L)<System.currentTimeMillis())) bekle.start();
        return tamam;
    }
    boolean eksik(){return gorunen.stream().anyMatch(eksik::containsKey);}
}
