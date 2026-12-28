import java.awt.*;
import java.time.LocalTime;
import java.util.prefs.Preferences;
import javax.swing.*;

final class Tema {
    private static final Preferences ayar=Preferences.userRoot().node("tk-kargo");
    private static final String[] adlar={"Açık","Koyu","Otomatik"};
    private static int secim=Math.clamp(ayar.getInt("tema",0),0,2);
    static boolean koyu=karanlik(secim,LocalTime.now().getHour());
    static final Color ZEMIN=new Color(0x0d1923), KART=new Color(0x192d3c), METIN=new Color(0xf0f6ff);
    private static final Color SOLUK=new Color(0xb3c6d9);

    static boolean karanlik(int mod,int saat) {
        return mod==1 || mod==2 && (saat>=19 || saat<7);
    }

    static JPanel marka(JLabel logo){
        var satir=new JPanel(new BorderLayout());
        satir.setOpaque(false);
        satir.setAlignmentX(Component.LEFT_ALIGNMENT);
        satir.setMaximumSize(new Dimension(198,38));
        satir.add(logo);
        var tus=new ModernDugme("",new Color(0x294660),Color.WHITE);
        tus.setIcon(new Simge("tema",18));
        tus.setBorder(BorderFactory.createEmptyBorder(7,8,7,8));
        tus.getAccessibleContext().setAccessibleName("Tema seç");
        tus.setToolTipText("Tema seç");
        tus.addActionListener(e->{
            var menu=new JPopupMenu();
            for(int i=0;i<adlar.length;i++){
                int mod=i;
                var oge=new JRadioButtonMenuItem(adlar[i],i==secim);
                oge.addActionListener(o->{
                    secim=mod;
                    ayar.putInt("tema",mod);
                    yenile();
                });
                menu.add(oge);
            }
            menu.show(tus,0,tus.getHeight());
        });
        satir.add(tus,BorderLayout.EAST);
        var saat=new Timer(30000,e->{if(secim==2)yenile();});
        satir.addHierarchyListener(e->{if(satir.isShowing()) saat.start();else saat.stop();});
        return satir;
    }

    private static void yenile(){
        boolean gece=karanlik(secim,LocalTime.now().getHour());
        if(gece==koyu)return;
        koyu=gece;
        for(Window w:Window.getWindows()){
            if((w instanceof UygulamaPenceresi || w instanceof GirisPenceresi) && w.isDisplayable()){
                uygula(((JFrame)w).getContentPane());
                w.repaint();
            }
        }
    }

    static void uygula(Component oge) {
        if(!(oge instanceof JComponent c) || c instanceof Manzara || c instanceof JProgressBar || c instanceof UrunGorseli) return;
        if(c instanceof JButton){
            for(Component alt:c.getComponents())uygula(alt);
            return;
        }
        if(c instanceof HaritaPaneli harita) {harita.tema();return;}
        if(c instanceof Rozet rozet && rozet.sabit())return;
        if(c instanceof javax.swing.text.JTextComponent t) t.setCaretColor(koyu ? METIN : ArayuzStili.ANA);
        Color arka=c.getBackground(), yazi=c.getForeground();
        if(koyu && c.getClientProperty("acikZemin")==null && arka!=null && yazi!=null){
            c.putClientProperty("acikZemin",arka);
            c.putClientProperty("acikMetin",yazi);
            if(c instanceof javax.swing.text.JTextComponent && c.isOpaque()) c.setBackground(KART);
            else if(c instanceof YuvarlakKart && !arka.equals(ArayuzStili.KOYU)) c.setBackground(KART);
            else if(arka.equals(Color.WHITE)) c.setBackground(KART);
            else if(arka.equals(ArayuzStili.ZEMIN)) c.setBackground(ZEMIN);
            if(yazi.equals(ArayuzStili.UYARI) || yazi.equals(new Color(0xb73545))) c.setForeground(new Color(0xffabb0));
            else if(yazi.equals(ArayuzStili.SOLUK)) c.setForeground(SOLUK);
            else if(yazi.equals(ArayuzStili.ANA) || yazi.equals(ArayuzStili.YESIL)) c.setForeground(new Color(0x70e3bd));
            else if(yazi.equals(ArayuzStili.MAVI)) c.setForeground(new Color(0x8bbfff));
            else if(yazi.getRed()<200 && yazi.getGreen()<180) c.setForeground(METIN);
        }else if(!koyu && c.getClientProperty("acikZemin")!=null){
            c.setBackground((Color)c.getClientProperty("acikZemin"));
            c.setForeground((Color)c.getClientProperty("acikMetin"));
            c.putClientProperty("acikZemin",null);
            c.putClientProperty("acikMetin",null);
        }
        if(c instanceof JComboBox || c instanceof AbstractButton)return;
        for(Component alt:c.getComponents())uygula(alt);
    }
}
