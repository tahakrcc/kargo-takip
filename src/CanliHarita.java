import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;

final class CanliHarita extends JPanel {
    private static final Color LACIVERT=ArayuzStili.KOYU,MAVI=ArayuzStili.MAVI,
        YESIL=new Color(0x007e71),TURUNCU=new Color(0xcf6822),SOLUK=ArayuzStili.SOLUK;
    private final KargoSistemi s;
    private final HesapServisi hs;
    private final Hesap h;
    private final Simulasyon sim;
    private final JLabel saat=new JLabel(),durum=new JLabel(),kosul=new JLabel();
    private final JLabel depo = new Rozet("",LACIVERT,new Color(0xe3eaed),18);
    private final JLabel transfer = new Rozet("",MAVI,new Color(0xe4edff),18);
    private final JLabel zimmet = new Rozet("",ArayuzStili.ANA,ArayuzStili.ACIK,18);
    private final JLabel tamam = new Rozet("",ArayuzStili.YESIL,new Color(0xdaf1e1),18);
    private final JPanel ekip=new JPanel();
    private final HaritaPaneli alan;
    private final CanliAkis akis;
    private final JButton oynat,ornek;
    private final JLabel geciken=new Rozet("",new Color(0x9c351e),new Color(0xffe3d9),18);
    private final JTextArea olaylar=new JTextArea(4,16);
    private final JButton ekran=dugme("Tam ekran",false,this::ekranDegistir);
    private Sube secili;
    private List<Kargo> yolda=List.of();
    private final Map<Kurye,List<Kargo>> rotalar=new LinkedHashMap<>();
    private final Map<Sube,Integer> stok=new EnumMap<>(Sube.class);

    CanliHarita(UygulamaVerisi v,Hesap h){
        super(new BorderLayout(0,12));
        Yonetim.yetki(h);
        this.h=h;hs=v.getHesapServisi();s=v.getKargoSistemi();sim=s.sim();
        akis=s.akis();
        alan=new HaritaPaneli(s,null,b->{secili=b;yenile();},this::yenile);
        alan.aracSecildi(k->yenile());
        var kontrol=new JPanel(new BorderLayout());
        saat.setIcon(new Simge("saat",18));
        var sol=new JPanel(new FlowLayout(FlowLayout.LEFT,4,0));
        var sag=new JPanel(new FlowLayout(FlowLayout.RIGHT,4,0));
        oynat=dugme("Başlat",true,()->{
            if(akis.oynuyor()) dur();
            else if(gecici()) akis.baslat(h,hs);
        });
        ornek=dugme("Örnek akış",false,()->{if(gecici()){sim.baslat(h,hs);akis.yenile();}});
        sol.add(oynat);sol.add(ornek);
        for(int dk:new int[]{15,60,360}) sol.add(dugme(dk==15?"+15 dk":"+"+(dk/60)+" sa",false,()->{if(gecici()) ilerlet(dk);}));
        sag.add(dugme("Koşullar",false,this::kosullar));
        saat.setForeground(LACIVERT);saat.setFont(ArayuzStili.yazi(15,Font.BOLD));sag.add(saat);
        kontrol.add(sol);kontrol.add(sag,BorderLayout.EAST);add(kontrol,BorderLayout.NORTH);
        var govde=new JPanel(new BorderLayout(12,0));govde.add(alan);
        ekip.setLayout(new BoxLayout(ekip,BoxLayout.Y_AXIS));ekip.setBackground(Color.WHITE);
        ekip.setBorder(BorderFactory.createEmptyBorder(4,2,4,2));
        var liste=new JScrollPane(ekip,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        KaydirmaStili.uygula(liste);
        liste.setBackground(Color.WHITE);
        liste.setBorder(null);liste.getVerticalScrollBar().setUnitIncrement(16);
        var kart=new YuvarlakKart();
        kart.setLayout(new BorderLayout());
        kart.setPreferredSize(new Dimension(242,0));
        kart.setBorder(BorderFactory.createEmptyBorder(13,14,18,11));
        olaylar.setEditable(false);
        olaylar.setFont(ArayuzStili.yazi(12,Font.PLAIN));
        olaylar.setForeground(LACIVERT);
        olaylar.setOpaque(false);
        var akim=new JPanel(new BorderLayout(0,5));
        akim.setOpaque(false);
        akim.add(Sayfa.yazi("Son hareketler",15,Font.BOLD,LACIVERT),BorderLayout.NORTH);
        akim.add(olaylar);
        akim.setBorder(BorderFactory.createEmptyBorder(12,2,0,0));
        kart.add(ekran,BorderLayout.NORTH);
        kart.add(liste);
        kart.add(akim,BorderLayout.SOUTH);
        registerKeyboardAction(e->{if(tamEkran()) ekranDegistir();},
            KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE,0),WHEN_IN_FOCUSED_WINDOW);
        govde.add(kart,BorderLayout.EAST);add(govde);
        var alt=new JPanel(new BorderLayout(0,7));
        var ozet=new JPanel(new GridLayout(1,5,8,0));
        for (var etiket : List.of(depo,transfer,zimmet,tamam,geciken)) ozet.add(etiket);
        durum.setForeground(SOLUK);
        kosul.setForeground(LACIVERT);
        kosul.setFont(ArayuzStili.yazi(13,Font.BOLD));
        var bilgi=new JPanel(new BorderLayout(12,0));
        bilgi.add(durum);
        bilgi.add(kosul,BorderLayout.EAST);
        alt.add(ozet);alt.add(bilgi,BorderLayout.SOUTH);add(alt,BorderLayout.SOUTH);yenile();
    }
    private boolean tamEkran(){
        return getGraphicsConfiguration()!=null && getGraphicsConfiguration().getDevice().getFullScreenWindow()==SwingUtilities.getWindowAncestor(this);
    }
    private void ekranDegistir(){
        var pencere=(JFrame)SwingUtilities.getWindowAncestor(this);
        var cihaz=pencere.getGraphicsConfiguration().getDevice();
        boolean ac=!tamEkran();
        var sayfa=(JPanel)getParent();
        var ust=((BorderLayout)sayfa.getLayout()).getLayoutComponent(BorderLayout.NORTH);
        var menu=((BorderLayout)pencere.getContentPane().getLayout()).getLayoutComponent(BorderLayout.WEST);
        ust.setVisible(!ac);
        menu.setVisible(!ac);
        ekran.setText(ac?"Tam ekrandan çık  ·  Esc":"Tam ekran");
        cihaz.setFullScreenWindow(ac?pencere:null);
        pencere.validate();
    }

    private void hareketler(){
        record Olay(String no,KargoHareketi hareket) {}
        var liste=new ArrayList<Olay>();
        for(var k:s.kargolariGetir())
            for(var hareket:k.getHareketler().reversed().stream().limit(4).toList())
                liste.add(new Olay(k.getTakipNumarasi(),hareket));
        liste.sort(Comparator.comparing((Olay o)->o.hareket.getZamanDegeri()).reversed());
        var metin=new StringBuilder();
        for(var o:liste.stream().limit(4).toList()){
            metin.append(o.hareket.getZamanDegeri().toLocalTime().withSecond(0).withNano(0)).append("   ").append(o.no)
                 .append("  ·  ").append(o.hareket.getDurum().getBaslik()).append("\n");
        }
        olaylar.setText(metin.toString());
    }

    private JButton dugme(String yazi,boolean ana,Runnable eylem){
        var b=new ModernDugme(yazi,ana?LACIVERT:Color.WHITE,ana?Color.WHITE:ArayuzStili.ANA);
        b.setBorder(BorderFactory.createEmptyBorder(10,12,10,12));
        b.addActionListener(e->{try{eylem.run();}catch(IllegalArgumentException|IllegalStateException ex){dur();durum.setText(ex.getMessage());}});
        return b;
    }
    private boolean gecici(){
        return SunumSaati.aktif() || Pencere.onay(this,"Geçici oturumda yalnızca örnek akış otomatik ilerler.\nBu andan sonraki işlemler kaydedilmeyecek. Devam edilsin mi?","Operasyon simülasyonu","Simülasyonu başlat");
    }
    private void dur(){akis.duraklat();}
    private void ilerlet(int dakika){akis.ileri(h,hs,dakika);}
    private void kosullar(){
        if(akis.oynuyor()) dur();
        var hava=new JComboBox<>(Simulasyon.HAVA.toArray(String[]::new));
        var trafik=new JComboBox<>(Simulasyon.TRAFIK.toArray(String[]::new));
        hava.setSelectedItem(sim.hava());trafik.setSelectedItem(sim.trafik());
        var yogun=new JCheckBox("Kampanya yoğunluğu",sim.kampanya());
        var olay=new JCheckBox("Rastgele arıza, rapor, hava ve trafik",sim.olay());
        if(Pencere.onay(this,new Object[]{"Hava",hava,"Trafik",trafik,yogun,olay},"Simülasyon koşulları","Koşulları uygula")){
            sim.ayarla(h,hava.getSelectedItem().toString(),trafik.getSelectedItem().toString(),yogun.isSelected(),olay.isSelected());
            akis.yenile();
        }
    }
    private void odakSatiri(String metin,Color renk,int boy,int bosluk,Kargo k){
        satir(metin,renk,boy,bosluk);
        if(k==null) return;
        JLabel etiket=(JLabel)ekip.getComponent(ekip.getComponentCount()-1);
        etiket.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        etiket.setToolTipText(k.getTakipNumarasi()+" · Haritada göster");
        etiket.addMouseListener(new MouseAdapter(){
            public void mouseClicked(MouseEvent e){
                if(secili!=null){secili=null;yenile();}
                alan.odakla(k);
            }
        });
    }
    private void satir(String metin,Color renk,int boy,int bosluk){
        if(boy==14){
            ekip.add(Box.createVerticalStrut(bosluk));
            ekip.add(new Rozet(metin,renk,new Color(renk.getRed(),renk.getGreen(),renk.getBlue(),22),20));
            return;
        }
        var y=new JLabel(metin);y.setForeground(renk);y.setAlignmentX(LEFT_ALIGNMENT);
        if(boy>=17){
            y.setIcon(new Simge(boy==18?"kullanicilar":metin.equals("Transferler")?"kurye":"depo",19));
            y.setIconTextGap(8);
        }
        y.setFont(ArayuzStili.yazi(boy,boy>=14?Font.BOLD:Font.PLAIN));
        y.setBorder(BorderFactory.createEmptyBorder(bosluk,0,2,0));y.setToolTipText(metin);
        ekip.add(y);
    }
    private void yenile(){
        if(SunumSaati.aktif() && SwingUtilities.getWindowAncestor(this) instanceof JFrame f)
            f.setTitle("TK Kargo · Geçici oturum · "+SunumSaati.tarih());
        oynat.setText(akis.oynuyor()?"Duraklat":"Başlat");
        ornek.setVisible(!sim.basladi());
        saat.setText("   "+SunumSaati.tarih());
        yolda=s.kargolariGetir().stream().filter(k->k.getDurum()==KargoDurumu.TRANSFERDE || k.getDurum()==KargoDurumu.IADE_YOLUNDA).toList();
        for(Sube b:Sube.values()) stok.put(b,s.raflar().adet(b));
        rotalar.clear();ekip.removeAll();
        var odak=alan.odak();
        if(odak!=null){
            satir("Araç ayrıntıları",LACIVERT,17,8);
            satir(odak.getTakipNumarasi(),MAVI,14,5);
            satir(odak.getGorunenDurum()+"  ·  "+odak.varisSubesi(),LACIVERT,13,3);
            satir(odak.zimmetli()?odak.getKurye().toString():odak.sorumlu(),SOLUK,13,2);
            satir("Hedef  "+odak.getTahminiTeslimat(),SOLUK,13,2);
        }
        ekip.add(dugme(sim.kriz.durum().isEmpty()?"Kriz başlat":"Krizi yönet",false,()->{
            if(!sim.basladi()) throw new IllegalStateException("Önce örnek akışı başlatın.");
            if(akis.oynuyor()) dur();
            sim.kriz.ac(this,h);
        }));
        if(!sim.kriz.durum().isEmpty()) satir(sim.kriz.durum(),TURUNCU,13,5);
        satir("Sahadaki ekip",LACIVERT,18,10);
        for(Kurye k:s.yonetim().kayitliEkip()){
            var rota=sim.duraklar(k);rotalar.put(k,rota);
            boolean uygun=s.filo().uygun(k);
            odakSatiri(k.ad()+"   ·   "+k.plaka(),uygun?YESIL:TURUNCU,14,13,rota.isEmpty()?null:rota.getFirst());
            String neden=s.mesai().uygun(k)?s.filo().arac(k).durum():"Mesai dışı";
            satir(uygun?rota.size()+" durak   ·   "+s.filo().yuk(k).size()+" paket":"Bekliyor · "+neden,SOLUK,13,2);
            if(!s.filo().yuk(k).isEmpty()) ekip.add(dugme("3D araç yükü",false,()->YukEkrani.ac(this,s,k)));
            if(!rota.isEmpty()) ekip.add(dugme("Rotayı karşılaştır",false,()->RotaPlani.goster(this,s,k)));
            if(!rota.isEmpty()) odakSatiri(rota.getFirst().getTakipNumarasi()+"   "+Dagitim.mahalle(rota.getFirst()),LACIVERT,13,1,rota.getFirst());
        }
        if(secili!=null){
            satir(secili+" şubesi",LACIVERT,17,21);
            satir(stok.get(secili)+" / "+s.raflar().sinir(secili)+" raf dolu",SOLUK,13,3);
            for(var k:s.depo(h,secili).stok()) satir(k.getTakipNumarasi()+"   ·   "+s.raflar().raf(k),MAVI,13,5);
            ekip.add(dugme("Tüm hatlar",false,()->{secili=null;yenile();}));
        }
        satir("Transferler",LACIVERT,17,18);
        for(var k:yolda){
            if(secili!=null && k.cikisSubesi()!=secili && k.varisSubesi()!=secili) continue;
            String plaka=s.filo().plaka(k);
            odakSatiri(k.getTakipNumarasi()+(plaka==null?"":"   "+plaka),MAVI,14,10,k);
            String bas=k.cikisSubesi()==k.varisSubesi()?"Aktarma":k.cikisSubesi().toString();
            satir(k.iadedeMi()?k.varisSubesi()+" → "+bas:bas+" → "+k.varisSubesi(),SOLUK,13,3);
        }
        hareketler();
        var simdi=SunumSaati.simdi();
        geciken.setText("Geciken   "+s.kargolariGetir().stream().filter(k->k.gecikti(simdi)).count());
        long teslim=s.kargolariGetir().stream().filter(k->k.getDurum()==KargoDurumu.TESLIM_EDILDI).count();
        long saha=s.kargolariGetir().stream().filter(Kargo::zimmetli).count();
        depo.setText("Depoda   " + stok.values().stream().mapToInt(i->i).sum());
        transfer.setText("Transferde   " + yolda.size());
        zimmet.setText("Zimmetli   " + saha);
        tamam.setText("Teslim edilen   " + teslim);
        kosul.setText(sim.hava()+"   ·   "+sim.trafik()+" trafik");
        durum.setText((SunumSaati.aktif()?"Geçici oturum":"Kayıtlı oturum")+"    /    "+sim.son());
        Tema.uygula(ekip);
        ekip.revalidate();ekip.repaint();alan.filtre(secili);
    }

}
