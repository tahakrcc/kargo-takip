import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.*;

final class KuryeDurakListesi extends YuvarlakKart {
    private final Map<KuryeRotasi.Durak,ModernDugme> satirlar=new LinkedHashMap<>();

    KuryeDurakListesi(KuryeRotasi rota, HaritaPaneli harita) {
        setLayout(new BorderLayout(0,12));
        setPreferredSize(new Dimension(282,0));
        setBorder(BorderFactory.createEmptyBorder(17,15,19,15));
        var baslik=etiket("Teslim sırası",17,Font.BOLD,ArayuzStili.KOYU);
        baslik.setIcon(new Simge("takip",19));
        baslik.setIconTextGap(8);
        add(baslik,BorderLayout.NORTH);
        if(rota.duraklar().isEmpty()){
            var bos=new JTextArea(rota.atananlar().isEmpty()
                ? "Zimmetinizde paket yok. Yeni görevlerinizi buradan izleyebilirsiniz."
                : "Atanan paketi zimmete aldığınızda teslimat noktası haritada görünür.");
            bos.setLineWrap(true);
            bos.setWrapStyleWord(true);
            bos.setEditable(false);
            bos.setOpaque(false);
            bos.setFont(ArayuzStili.yazi(14,Font.PLAIN));
            bos.setForeground(ArayuzStili.SOLUK);
            add(bos);
            return;
        }
        var liste=new JPanel();
        liste.setLayout(new BoxLayout(liste,BoxLayout.Y_AXIS));
        liste.setBackground(Color.WHITE);
        for(var d:rota.duraklar()){
            var k=d.kargo();
            var renk=KuryeIsaretleri.renk(d);
            var tus=new ModernDugme("",Color.WHITE,ArayuzStili.KOYU);
            tus.setLayout(new BorderLayout(10,0));
            tus.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));
            tus.setMaximumSize(new Dimension(Integer.MAX_VALUE,78));
            var numara=new Rozet(d.numara(),Color.WHITE,renk,32);
            numara.setBorder(null);
            numara.setPreferredSize(new Dimension(32,32));
            var sol=new JPanel(new GridBagLayout());
            sol.setOpaque(false);
            sol.add(numara);
            tus.add(sol,BorderLayout.WEST);
            var detay=new JPanel(new BorderLayout(4,3));
            detay.setOpaque(false);
            var ust=new JPanel(new BorderLayout(4,0));
            ust.setOpaque(false);
            ust.add(etiket(k.getTakipNumarasi(),14,Font.BOLD,ArayuzStili.KOYU));
            if(d.sira()>0) ust.add(etiket(d.durum(),11,Font.BOLD,renk),BorderLayout.EAST);
            detay.add(ust,BorderLayout.NORTH);
            detay.add(etiket(k.getAlici().getAd(),13,Font.PLAIN,ArayuzStili.METIN));
            detay.add(etiket(d.sira()==0?d.durum():Dagitim.mahalle(k)+" · "+k.varisSubesi().il(),
                12,Font.PLAIN,d.sira()==0?renk:ArayuzStili.SOLUK),BorderLayout.SOUTH);
            tus.add(detay);
            tus.setToolTipText(k.getTakipNumarasi()+" · "+k.getAlici().getAdres());
            tus.getAccessibleContext().setAccessibleName(d.numara()+" · "+tus.getToolTipText());
            tus.addActionListener(e->harita.duragaGit(d));
            satirlar.put(d,tus);
            liste.add(tus);
            liste.add(Box.createVerticalStrut(5));
        }
        var kaydir=new JScrollPane(new SayfaAkisi(liste));
        kaydir.setBorder(null);
        kaydir.getViewport().setBackground(Color.WHITE);
        kaydir.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        KaydirmaStili.uygula(kaydir);
        add(kaydir);
    }

    void sec(KuryeRotasi.Durak durak){
        satirlar.forEach((d,tus)->tus.renkleriAyarla(d.equals(durak)?ArayuzStili.ACIK:Color.WHITE,ArayuzStili.KOYU));
        var tus=satirlar.get(durak);
        if(tus.isShowing()) tus.scrollRectToVisible(new Rectangle(tus.getSize()));
    }

    private JLabel etiket(String metin,int boy,int stil,Color renk){
        var y=new JLabel();
        y.putClientProperty("html.disable",true);
        y.setText(metin);
        y.setForeground(renk);
        y.setFont(ArayuzStili.yazi(boy,stil));
        return y;
    }
}
