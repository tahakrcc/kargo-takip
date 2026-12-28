import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.List;
import java.util.Map;

final class Operasyon3D extends JPanel {
    private enum Mod { CANLI, GECMIS, ORNEK }
    private final UygulamaPenceresi pencere;
    private final KargoSistemi sistem;
    private final DepoKamerasi kamera=new DepoKamerasi(this::bilgi);
    private final JPanel alan=new JPanel(new BorderLayout()) {
        public void doLayout() {
            if(canli!=null && canli.isVisible())
                canli.setPreferredSize(new Dimension(getWidth()/2, getHeight()));
            super.doLayout();
        }
    };
    private final JComboBox<String> secim=new JComboBox<>();
    private final JComboBox<String> hiz=new JComboBox<>(new String[]{"1×","2×","4×","8×","16×"});
    private final JLabel baslik=yazi(22,Color.WHITE), durum=yazi(13,new Color(0xbad5e7));
    private final JLabel stok=yazi(13,new Color(0x83e5cd));
    private final ModernDugme[] modlar=new ModernDugme[3];
    private final ModernDugme oynat=tus("Duraklat",this::oynat);
    private final JButton ayir=tus("Ayrı aç",this::ayriAc);
    private final ModernDugme gece=new ModernDugme("Gece",new Color(0x25425e),Color.WHITE);
    private final Timer saat=new Timer(40,e->tik());
    private final JPanel serit=new JPanel() {
        protected void paintComponent(Graphics g) {
            if(tur==null)return;
            for(int i=0;i<tur.adet();i++) {
                int a=i*getWidth()/tur.adet(), en=(i+1)*getWidth()/tur.adet()-a-3;
                g.setColor(new Color(0x40576c));
                g.fillRoundRect(a,6,en,6,6,6);
                g.setColor(i==tur.sira()?ArayuzStili.SECILI:new Color(0x4cd9bf));
                if(i<=tur.sira())g.fillRoundRect(a,6,i<tur.sira()?en:(int)(en*tur.oran()),6,6,6);
            }
        }
    };

    private Mod mod=Mod.CANLI;
    private Kargo kargo;
    private PaketYolculugu tur;
    private List<KargoHareketi> hareketler=List.of();
    private HaritaPaneli canli;
    private SevkHaritasi rota;
    private int sonSira=-1;
    private boolean durdu;
    private int oncekiRaf=-1;
    private Sube rafSubesi;
    private long son,kontrol;

    Operasyon3D(UygulamaPenceresi pencere) {
        super(new BorderLayout(0,0));
        this.pencere=pencere;
        Yonetim.yetki(pencere.aktifHesap);
        sistem=pencere.sistem;
        setBackground(new Color(0x0f2135));
        alan.setBackground(getBackground());
        alan.add(kamera);
        add(alan);
        add(ust(),BorderLayout.NORTH);
        add(alt(),BorderLayout.SOUTH);
        listele();
        if(secim.getItemCount()>0) secim.setSelectedIndex(0);
        secim.addActionListener(e->baslat(Mod.CANLI));
        baslat(Mod.CANLI);
    }

    private JLabel yazi(int boy,Color renk) {
        return Sayfa.yazi("",boy,Font.BOLD,renk);
    }

    private ModernDugme tus(String ad,Runnable islem) {
        var b=new ModernDugme(ad,new Color(0x25425e),Color.WHITE);
        b.setBorder(BorderFactory.createEmptyBorder(9,12,9,12));
        b.addActionListener(e->islem.run());
        return b;
    }

    private JPanel satir(Component... parcalar) {
        var p=new JPanel(new FlowLayout(FlowLayout.LEFT,6,0));
        p.setOpaque(false);
        for(var c:parcalar)p.add(c);
        return p;
    }

    private JPanel satirlar() {
        var p=new JPanel(new BorderLayout(4,10));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(14,14,14,14));
        return p;
    }

    private JPanel ust() {
        var p=satirlar();
        var ad=yazi(21,Color.WHITE);
        ad.setText("3D Operasyon Merkezi");
        ad.setIcon(new Simge("merkez3d",25));
        ad.setIconTextGap(9);
        secim.setPreferredSize(new Dimension(132,34));
        secim.getAccessibleContext().setAccessibleName("Kargo seç");
        var izle=tus("Canlı harita",()->pencere.sayfaAc("canli"));
        izle.setIcon(new Simge("canli",17));
        p.add(satir(ad,tus("Sunumu başlat",()->{
            saat.stop();
            try { SunumPaneli.ac(this,sistem.akis().sunum); }
            finally { son=System.nanoTime(); if(isShowing())saat.start(); }
        })));
        p.add(satir(secim,izle,ayir),BorderLayout.EAST);
        modlar[0]=tus("Canlı",()->baslat(Mod.CANLI));
        modlar[1]=tus("Yolculuk",()->baslat(Mod.GECMIS));
        modlar[2]=tus("Örnek tur",()->baslat(Mod.ORNEK));
        modlar[1].setToolTipText("Kayıtlı hareketleri baştan oynat");
        modlar[2].setToolTipText("Teslimata kadar tüm aşamaları kaydı değiştirmeden izle");
        var alt=new JPanel(new BorderLayout());
        alt.setOpaque(false);
        var raf=tus("Raf ısısı",kamera::isiHaritasi);
        raf.setToolTipText("Raflardaki paket sayısını göster. Shift ile sürükleyerek kamerayı kaydır.");
        alt.add(satir(modlar[0],modlar[1],modlar[2],raf));
        alt.add(satir(stok),BorderLayout.EAST);
        p.add(alt,BorderLayout.SOUTH);
        return p;
    }

    private JPanel alt() {
        var p=satirlar();
        var kontrol=new JPanel(new BorderLayout());
        kontrol.setOpaque(false);
        gece.addActionListener(e->{
            kamera.gece=!kamera.gece;
            gece.setText(kamera.gece?"Gündüz":"Gece");
            kamera.repaint();
        });
        var genel=tus("Genel",()->kamera.sifirla(false));
        genel.setToolTipText("Kamerayı sıfırla. Kaydırmak için Shift ile sürükle, döndürmek için sürükle, yakınlaştırmak için tekerleği kullan.");
        kontrol.add(satir(baslik));
        kontrol.add(satir(genel,tus("Paketi izle",()->kamera.sifirla(true)),gece),BorderLayout.EAST);
        p.add(kontrol,BorderLayout.NORTH);
        serit.setPreferredSize(new Dimension(600,19));
        serit.setOpaque(false);
        serit.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        serit.setToolTipText("Aşamaya git");
        serit.addMouseListener(new MouseAdapter(){
            public void mousePressed(MouseEvent e){git(e.getX()*tur.adet()/serit.getWidth());}
        });
        p.add(serit);
        var alt=new JPanel(new BorderLayout(10,0));
        alt.setOpaque(false);
        oynat.setPreferredSize(new Dimension(108,35));
        oynat.renkleriAyarla(ArayuzStili.ANA,Color.WHITE);
        hiz.setPreferredSize(new Dimension(75,34));
        hiz.getAccessibleContext().setAccessibleName("Oynatma hızı");
        hiz.setToolTipText("Yalnızca 3D oynatma hızını değiştirir.");
        alt.add(satir(tus("Önceki",()->git(tur.sira()-1)),oynat,tus("Sonraki",()->git(tur.sira()+1)),hiz),BorderLayout.WEST);
        alt.add(durum);
        p.add(alt,BorderLayout.SOUTH);
        return p;
    }

    private void listele() {
        var liste=sistem.kargolariGetir(pencere.aktifHesap);
        if(liste.size()==secim.getItemCount())return;
        for(var k:liste) if(((DefaultComboBoxModel<String>)secim.getModel()).getIndexOf(k.getTakipNumarasi())<0)
            secim.addItem(k.getTakipNumarasi());
    }

    private void baslat(Mod secilen) {
        if(secim.getSelectedItem()==null)return;
        mod=secilen;
        Kargo secilenKargo=sistem.kargoBul((String)secim.getSelectedItem());
        if(kargo!=secilenKargo)oncekiRaf=-1;
        kargo=secilenKargo;
        hareketler=kargo.getHareketler();
        tur=mod==Mod.ORNEK?PaketYolculugu.ornek():PaketYolculugu.gecmis(kargo);
        durdu=false;
        kamera.sifirla(mod!=Mod.CANLI);
        if(canli!=null) alan.remove(canli);
        canli=null;
        if(mod==Mod.CANLI) {
            canli=new HaritaPaneli(sistem,kargo,null,()->{});
            canli.setVisible(false);
            alan.add(canli,BorderLayout.EAST);
            tur.sonHareketeGit();
        }
        for(int i=0;i<modlar.length;i++) {
            boolean aktif=mod.ordinal()==i;
            modlar[i].renkleriAyarla(aktif?new Color(0x82ddca):new Color(0x25425e),
                aktif?ArayuzStili.KOYU:Color.WHITE);
        }
        sahne();
    }

    private void sahne() {
        var a=tur.adim().sahne();
        sonSira=tur.sira();
        boolean yolda=a==PaketYolculugu.Asama.YOL || a==PaketYolculugu.Asama.DONUS;
        if(rota!=null) {
            alan.remove(rota);
            alan.add(kamera);
        }
        rota=null;
        if(canli!=null) {
            canli.setVisible(yolda || a==PaketYolculugu.Asama.KURYE && tur.bitti());
        } else if(yolda) {
            rota=new SevkHaritasi(sistem,kargo,a==PaketYolculugu.Asama.DONUS);
            alan.remove(kamera);
            alan.add(rota);
        }

        if(rota!=null)rota.oran=tur.oran();
        rafGuncelle();
        baslik.setText((tur.sira()+1)+" / "+tur.adet()+"     "+a.ad);
        var kayit=tur.adim().kayit();
        String metin=mod==Mod.ORNEK?"Örnek tur   •   Kayıt değişmez":
            (mod==Mod.CANLI?"Canlı   •   ":"Geçmiş   •   ")+kayit.getZaman()+"   •   "+kayit.getDurum().getBaslik();
        durum.setText(metin);
        durum.setToolTipText(kayit==null?metin:kayit.getAciklama());
        alan.revalidate();
        alan.repaint();
        tusGuncelle();
    }

    private void rafGuncelle() {
        var asama=tur.adim().sahne();
        Sube sube=switch(asama) {
            case KAYIT,BANT,AYRIM,RAF,YUKLE,CIKIS,YOL,IADE -> kargo.cikisSubesi();
            default -> kargo.varisSubesi();
        };
        var raflar=sistem.raflar();
        var plan=raflar.onizle(sistem.depo(pencere.aktifHesap,sube));
        String raf=plan.entrySet().stream().filter(e->e.getValue()==kargo)
            .map(Map.Entry::getKey).findFirst().orElse(null);
        if(raf!=null) {
            oncekiRaf=DepoSahnesi.goz(raf);
            rafSubesi=sube;
        }
        int no=rafSubesi==sube && oncekiRaf>=0 ? oncekiRaf : 0;
        if(raf==null && plan.containsKey(raflar.kod(no))) {
            no=0;
            while(plan.containsKey(raflar.kod(no)))no++;
        }
        kamera.goster(tur,kargo,plan,no);
        String yer=raf==null?"":"   •   "+raf;
        stok.setText(sube+"   •   "+plan.size()+" / "+raflar.sinir(sube)+" raf dolu"+yer+"    ");
        stok.setToolTipText("Güncel stok. Gönderiyi seçince ilgili raf grubu açılır.");
    }

    private void git(int hedef) {
        if(mod==Mod.CANLI) {
            baslat(Mod.GECMIS);
        }
        tur.git(hedef);
        durdu=false;
        sahne();
    }

    private void tusGuncelle() {
        saat.setDelay(durdu || tur.bitti()?120:40);
        oynat.setText(tur.bitti()?"Baştan":durdu?"Oynat":"Duraklat");
    }

    private void oynat() {
        if(tur.bitti())git(0);
        else durdu=!durdu;
        tusGuncelle();
    }

    private void tik() {
        long simdi=System.nanoTime();
        double dt=Math.min(.25,(simdi-son)/1e9);
        son=simdi;
        if(tur==null || !isShowing())return;
        if(simdi-kontrol>600_000_000L) {
            kontrol=simdi;
            int adetOnce=secim.getItemCount();
            listele();
            if(mod==Mod.CANLI && secim.getItemCount()>adetOnce && !secim.isPopupVisible())
                secim.setSelectedIndex(secim.getItemCount()-1);
            if(mod==Mod.CANLI && !hareketler.equals(kargo.getHareketler())) {
                int adet=tur.adet();
                hareketler=kargo.getHareketler();
                var yeni=PaketYolculugu.gecmis(kargo);
                if(yeni.adet()>adet) {
                    tur=yeni;
                    tur.git(adet);
                    durdu=false;
                }
                sistem.akis().yenile();
                sahne();
            } else rafGuncelle();
        }
        if(durdu)return;
        double zaman=tur.bitti()?dt:dt*(1<<hiz.getSelectedIndex());
        if(!tur.bitti() || mod==Mod.CANLI)kamera.zaman+=zaman;
        if(!tur.bitti()) {
            tur.ilerle(zaman);
            if(tur.sira()!=sonSira)sahne();
            if(tur.bitti()) {
                if(canli!=null && tur.adim().sahne()==PaketYolculugu.Asama.KURYE) sahne();
                tusGuncelle();
            }
            serit.repaint();
        }
        kamera.kamera(zaman);
        if(rota!=null){rota.oran=tur.oran();rota.repaint();}
        else kamera.repaint();
    }

    private void bilgi(Kargo k,Point nokta) {
        var menu=new JPopupMenu();
        var no=k.getTakipNumarasi();
        var raf=kamera.rafAdi(k);
        if(!raf.isBlank()) menu.add("Raf "+raf).setEnabled(false);
        menu.add(no+"   ·   "+k.getGorunenDurum()).setEnabled(false);
        menu.add(k.getIcerik()+"   ·   "+k.getAgirlikKg()+" kg").setEnabled(false);
        menu.add(k.cikisSubesi()+" → "+k.varisSubesi()).setEnabled(false);
        menu.addSeparator();
        menu.add("Yolculuğu oynat").addActionListener(e->{secim.setSelectedItem(no);baslat(Mod.GECMIS);});
        menu.add("Kargo takibi").addActionListener(e->pencere.takipAc(no));
        menu.show(kamera,nokta.x,nokta.y);
    }

    void gorunumuKopyala(Operasyon3D eski) {
        secim.setSelectedItem(eski.secim.getSelectedItem());
        hiz.setSelectedIndex(eski.hiz.getSelectedIndex());
        if (eski.kamera.gece) gece.doClick(0);
        if (eski.mod != Mod.CANLI) {
            baslat(eski.mod);
            tur.git(eski.tur.sira());
            tur.ilerle(eski.tur.oran()*tur.adim().sahne().saniye);
            durdu = eski.durdu;
            sahne();
        }
    }

    void ayriAc() {
        var dialog=new JDialog(pencere,"TK Kargo   •   3D Operasyon Merkezi",false);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.setMinimumSize(new Dimension(830,590));
        dialog.setSize(1010,720);
        dialog.setLocationRelativeTo(pencere);
        ayir.setVisible(false);
        pencere.sayfaAc("gorevli");
        dialog.setContentPane(this);
        dialog.setVisible(true);
    }

    public void addNotify() { super.addNotify(); son=System.nanoTime(); saat.start(); }
    public void removeNotify() { saat.stop(); super.removeNotify(); }
}
