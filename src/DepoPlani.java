import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.function.Consumer;
import javax.swing.*;

final class DepoPlani extends YuvarlakKart {
    private final Map<Polygon,String> alanlar=new LinkedHashMap<>();
    private final Map<String,Kargo> stok;
    private final RafSistemi raflar;
    private final int kapasite;
    private final JLabel secim=Sayfa.yazi("",14,Font.BOLD,ArayuzStili.KOYU);
    private final JPanel plan=new JPanel(){
        protected void paintComponent(Graphics g){ ciz((Graphics2D)g.create()); }
    };
    private String secili;
    private int ilk;

    DepoPlani(RafSistemi raflar,Depo depo,Consumer<String> takip) {
        this.raflar=raflar;
        kapasite=raflar.sinir(depo.sube());
        stok=raflar.plan(depo);
        setLayout(new BorderLayout(8,8));
        setMaximumSize(new Dimension(Integer.MAX_VALUE,329));
        var ust=new JPanel(new BorderLayout());
        ust.setOpaque(false);
        ust.add(Sayfa.yazi("Raf planı    ·    "+stok.size()+" / "+kapasite+" dolu",17,Font.BOLD,ArayuzStili.KOYU));
        var blok=new JComboBox<String>();
        for(int i=0;i<kapasite;i+=40)
            blok.addItem(raflar.kod(i)+"  —  "+raflar.kod(Math.min(i+39,kapasite-1)));
        blok.addActionListener(e->{ilk=blok.getSelectedIndex()*40;sec(raflar.kod(ilk));});
        blok.getAccessibleContext().setAccessibleName("Raf aralığı");
        ust.add(blok,BorderLayout.EAST);
        add(ust,BorderLayout.NORTH);
        plan.setPreferredSize(new Dimension(650,190));
        plan.setOpaque(false);
        plan.setFocusable(true);
        plan.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        plan.addMouseListener(new MouseAdapter(){
            public void mousePressed(MouseEvent e){
                plan.requestFocusInWindow();
                for(var satir:alanlar.entrySet()) if(satir.getKey().contains(e.getPoint()))sec(satir.getValue());
            }
        });
        plan.addKeyListener(new KeyAdapter(){
            public void keyPressed(KeyEvent e){
                int adim=switch(e.getKeyCode()){
                    case KeyEvent.VK_LEFT -> -1;
                    case KeyEvent.VK_RIGHT -> 1;
                    case KeyEvent.VK_UP -> -10;
                    case KeyEvent.VK_DOWN -> 10;
                    default -> 0;
                };
                for(int i=ilk;i<Math.min(ilk+40,kapasite);i++) if(raflar.kod(i).equals(secili)){
                    sec(raflar.kod(Math.clamp(i+adim,ilk,Math.min(ilk+39,kapasite-1))));
                    break;
                }
            }
        });
        add(plan);
        var alt=new JPanel(new BorderLayout());
        alt.setOpaque(false);
        alt.add(secim);
        var ac=new ModernDugme("Kargo takibi",ArayuzStili.KOYU,Color.WHITE);
        ac.addActionListener(e->{
            var k=stok.get(secili);
            if(k!=null) takip.accept(k.getTakipNumarasi());
        });
        alt.add(ac,BorderLayout.EAST);
        add(alt,BorderLayout.SOUTH);
        secim.addPropertyChangeListener("text",e->ac.setEnabled(stok.containsKey(secili)));
        String kod=stok.keySet().stream().findFirst().orElse("A-01");
        blok.setSelectedIndex((kod.charAt(0)-'A')/4);
        sec(kod);
    }

    private void sec(String kod) {
        secili=kod;
        var k=stok.get(kod);
        secim.setText(kod+"   ·   "+(k==null?"Boş raf":k.getTakipNumarasi()+"   ·   "+k.getIcerik()+"   ·   "+k.getGorunenDurum()));
        plan.getAccessibleContext().setAccessibleName(secim.getText());
        plan.repaint();
    }

    private void ciz(Graphics2D g){
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        int w=plan.getWidth(),h=plan.getHeight();
        g.setColor(new Color(0xe7eef6));g.fillRoundRect(0,0,w,h,24,24);
        int ara=(w-186)/10;
        alanlar.clear();
        for(int i=ilk;i<Math.min(ilk+40,kapasite);i++){
            int satir=(i-ilk)/10;
            int x=58-satir*14+i%10*ara,y=22+satir*44;
            String kod=raflar.kod(i);
            boolean dolu=stok.containsKey(kod);
            int r=x+ara-7;
            var alan=new Polygon(new int[]{x,x+9,r+9,r+9,r,x},new int[]{y,y-8,y-8,y+15,y+23,y+23},6);
            alanlar.put(alan,kod);
            g.setColor(dolu?new Color(0xc87331):new Color(0x91a7bd));g.fill(alan);
            g.setColor(dolu?new Color(0xffca7e):Color.WHITE);
            g.fillPolygon(new int[]{x,x+9,r+9,r},new int[]{y,y-8,y-8,y},4);
            g.setColor(dolu?ArayuzStili.SECILI:new Color(0xd0ddeb));g.fillRect(x,y,r-x,23);
            if(secili.equals(kod)){
                g.setStroke(new BasicStroke(2));g.setColor(ArayuzStili.MAVI);g.draw(alan);
            }
            g.setColor(ArayuzStili.KOYU);g.setFont(ArayuzStili.yazi(12,Font.BOLD));
            g.drawString(kod,(x+r-g.getFontMetrics().stringWidth(kod))/2,y+16);
        }
        g.setColor(ArayuzStili.KOYU);g.fillRoundRect(w-108,10,97,h-20,15,15);
        g.setColor(ArayuzStili.ALTIN);g.drawString("YÜKLEME",w-90,41);
        for(int i=0;i<5;i++)g.fillRect(w-94,60+i*17,65,6);
        g.dispose();
    }
}
