import javax.swing.JPanel;
import javax.swing.Timer;
import java.util.List;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;
import java.util.function.Consumer;
import javax.swing.JButton;

public final class HaritaPaneli extends JPanel {
    private static final Color LACIVERT=ArayuzStili.KOYU,MAVI=ArayuzStili.MAVI,YESIL=ArayuzStili.YESIL,
        TURUNCU=new Color(0xb95613);
    private final KargoSistemi s;
    private final CanliAkis akis;
    private final Kargo takip;
    private final KuryeIsaretleri kurye;
    private final Consumer<Sube> sec;
    private final Runnable degisti;
    private Sube secili;
    private boolean ilk=true, tamRota, gpsGorunuyor;
    private KargoDurumu durum;
    private final JButton izle, onizle;
    private Kargo oncekiArac;
    private final List<CanliAkis.Sefer> seferler=new ArrayList<>();
    private final Timer tekrar=new Timer(30000,e->akisYenile());
    private void akisYenile(){akis.yenile();}
    private final Map<Sube,Rectangle> etiketler=new EnumMap<>(Sube.class);
    private final Map<Point,Kargo> araclar=new LinkedHashMap<>();
    private HaritaZemini zemin;
    private double cx,cy;
    private int z=13;
    private Point tut;
    private Kargo odak;
    private final Map<Kargo,AracIzi> izler = new HashMap<>();
    private boolean gece, otomatik=true;
    private Consumer<Kargo> secim = k -> {};
    void aracSecildi(Consumer<Kargo> dinleyici) { secim = dinleyici; }
    Kargo odak() { return odak; }

    HaritaPaneli(KargoSistemi s,Kargo takip,Consumer<Sube> sec,Runnable degisti){
        this(s,takip,sec,null,degisti);
    }
    HaritaPaneli(KargoSistemi s,KuryeIsaretleri kurye,Runnable degisti){
        this(s,null,null,Objects.requireNonNull(kurye),degisti);
    }
    private HaritaPaneli(KargoSistemi s,Kargo takip,Consumer<Sube> sec,KuryeIsaretleri kurye,Runnable degisti){
        this.s=s;this.takip=takip;this.sec=sec;this.kurye=kurye;this.degisti=degisti;
        gece=Tema.koyu || takip==null && kurye==null;
        akis=s.akis();
        izle=dugme("Aracı izle",()->{
            if(takip!=null){otomatik=true;odakla(takip);}
            else if(!seferler.isEmpty()) odakla(seferler.getFirst().k());
        });
        onizle=dugme("Müşteri görünümü",()->{
            if(odak!=null && javax.swing.SwingUtilities.getWindowAncestor(this) instanceof javax.swing.JFrame pencere)
                TakipOzeti.misafir(pencere,s,odak);
        });
        onizle.setVisible(false);
        setLayout(new FlowLayout(FlowLayout.LEFT,6,10));
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        add(dugme("−",()->zoom(z-1,getWidth()/2,getHeight()/2)));
        add(dugme("+",()->zoom(z+1,getWidth()/2,getHeight()/2)));
        if(kurye!=null){
            add(dugme("Tüm duraklar",this::sigdir));
            add(izle);
        }else if(takip==null){
            add(dugme("Malatya",this::malatya));
            add(dugme("Türkiye",this::turkiye));
            add(onizle);
            malatya();
        }else{
            add(dugme("Rota",()->{otomatik=false;sigdir();}));
            add(izle);
        }
        var fare=new MouseAdapter(){
            public void mousePressed(MouseEvent e){tut=e.getPoint();}
            public void mouseReleased(MouseEvent e){tut=null;}
            public void mouseDragged(MouseEvent e){
                if(tut==null) return;
                otomatik=false;
                odagiBirak();
                cx+=(tut.x-e.getX())/(double)olcek();
                cy+=(tut.y-e.getY())/(double)olcek();
                tut=e.getPoint();sinirla();repaint();
            }
            public void mouseWheelMoved(MouseWheelEvent e){
                zoom(z-Integer.signum(e.getWheelRotation()),e.getX(),e.getY());
            }
            public void mouseClicked(MouseEvent e){
                if(kurye!=null){
                    var durak=kurye.yakin(e.getPoint());
                    if(durak!=null){duragaGit(durak);return;}
                }
                var k=yakin(e.getPoint());
                if(k!=null){odakla(k);return;}
                for(var satir:etiketler.entrySet()) if(satir.getValue().contains(e.getPoint())){
                    Sube b=satir.getKey();
                    if(z<10){ortala(new YolRotasi.Nokta(b.konum()),13);return;}
                    odagiBirak();sec.accept(b==secili?null:b);return;
                }
                if(e.getClickCount()==2) zoom(z+1,e.getX(),e.getY());
                else {odagiBirak();if(secili!=null) sec.accept(null);repaint();}
            }
        };
        addComponentListener(new ComponentAdapter(){
            public void componentResized(ComponentEvent e){if(tamRota && isDisplayable()) sigdir();}
        });
        addMouseListener(fare);addMouseMotionListener(fare);addMouseWheelListener(fare);
        setToolTipText("");
    }
    private JButton dugme(String metin,Runnable eylem){
        var b=new ModernDugme(metin,Color.WHITE,LACIVERT);
        b.setBorder(javax.swing.BorderFactory.createEmptyBorder(8,12,8,12));
        b.addActionListener(e->eylem.run());
        b.getAccessibleContext().setAccessibleName(metin.equals("+")?"Yakınlaştır":metin.equals("−")?"Uzaklaştır":metin);
        return b;
    }
    void tema(){
        boolean yeni=Tema.koyu || takip==null && kurye==null;
        if(yeni==gece)return;
        gece=yeni;
        if(zemin!=null){zemin.kapat();zemin=new HaritaZemini(this,gece);}
        repaint();
    }
    public void addNotify(){
        super.addNotify();
        zemin=new HaritaZemini(this,gece);
        akis.bagla(this);
        tekrar.start();
    }
    public void removeNotify(){
        tekrar.stop();
        akis.ayir(this);
        if(zemin!=null) zemin.kapat();
        zemin=null;
        super.removeNotify();
    }
    void filtre(Sube b){
        secili=b;
        repaint();
    }
    private List<CanliAkis.Sefer> onizleme;
    void onizle(List<Kargo> sira){ onizleme=akis.etaplar(sira); }
    void yenile(){
        seferler.clear();
        if(kurye!=null){
            for(var t:onizleme==null?akis.seferler():onizleme) if(kurye.rota.kapsar(t)) seferler.add(t);
            izle.setVisible(!seferler.isEmpty());
            if(ilk){
                ilk=false;
                javax.swing.SwingUtilities.invokeLater(()->{if(isDisplayable()) sigdir();});
            }
        }else if(takip==null){
            seferler.addAll(akis.seferler());
            if(odak!=null && seferler.stream().noneMatch(t->t.aktif() && t.k()==odak)) odagiBirak();
        }else{
            var t=akis.arac(takip);
            if(t!=null) seferler.add(t);
            izle.setVisible(t!=null);
            var arac=t==null?null:t.k();
            if(ilk || durum!=takip.getDurum() || oncekiArac!=arac){
                ilk=false;durum=takip.getDurum();oncekiArac=arac;
                javax.swing.SwingUtilities.invokeLater(()->{if(isDisplayable()) sigdir();});
            }
        }
        izler.keySet().removeIf(k -> seferler.stream().noneMatch(t -> t.aktif() && t.k()==k));
        boolean gps = seferler.stream().anyMatch(t -> akis.telefonKonumu(t) != null);
        if (gps != gpsGorunuyor && (kurye != null || takip != null)) {
            javax.swing.SwingUtilities.invokeLater(() -> { if(isDisplayable()) sigdir(); });
        }
        gpsGorunuyor = gps;
        degisti.run();
        repaint();
    }
    void istekler(Set<YolRotasi.Hat> istek){
        for(var t:seferler) if(t.aktif()) istek.add(t.hat());
        for(var t:seferler) if(istek.size()<64) istek.add(t.hat());
    }
    void duragaGit(KuryeRotasi.Durak durak){
        if(kurye==null || !kurye.rota.duraklar().contains(durak)) return;
        kurye.sec(durak);
        ortala(durak.hedef(),16);
    }
    private void sigdir(){
        odagiBirak();
        if(kurye!=null){
            var rota=kurye.rota;
            if(rota.duraklar().isEmpty()){
                if(rota.atananlar().isEmpty()) malatya();
                else ortala(new YolRotasi.Nokta(rota.atananlar().getFirst().varisSubesi().konum()),13);
            }else{
                var ilk=rota.duraklar().getFirst().hedef();
                Rectangle2D alan=new Rectangle2D.Double(ilk.x(),ilk.y(),0,0);
                for(var d:rota.duraklar()) alan.add(d.hedef().x(),d.hedef().y());
                for(var t:seferler) hatEkle(alan,t);
                alanaSigdir(alan);
            }
            return;
        }
        var t=akis.arac(takip);
        if(t==null){
            var yol=s.getRota(takip);
            var hedef=takip.depoSubesi()!=null?takip.depoSubesi().konum():yol.get(takip.getKonumSirasi());
            ortala(new YolRotasi.Nokta(hedef),14);
        }else if(t.k()!=takip) odakla(takip);
        else{
            var bas=t.hat().bas();
            var alan=new Rectangle2D.Double(bas.x(),bas.y(),0,0);
            hatEkle(alan,t);
            alanaSigdir(alan);
        }
    }
    private void hatEkle(Rectangle2D alan,CanliAkis.Sefer t){
        var a=t.hat().bas();var b=t.hat().son();
        alan.add(a.x(),a.y());
        alan.add(b.x(),b.y());
        if (akis.telefonKonumu(t) != null) alan.add(akis.konum(t));
        var yol=akis.yollar().bul(t.hat());
        if(yol!=null) alan.add(yol.sinirlar());
    }
    private void alanaSigdir(Rectangle2D alan){
        tamRota=true;
        cx=alan.getCenterX();cy=alan.getCenterY();
        z=16;
        while(z>5 && (alan.getWidth()*olcek()>Math.max(150,getWidth()-166)
            || alan.getHeight()*olcek()>Math.max(70,getHeight()-132))) z--;
        repaint();
    }
    private Color renk(CanliAkis.Sefer t){
        if(kurye!=null && !t.aktif() && !t.bekliyor()) return MAVI;
        return t.bekliyor()?TURUNCU:t.k().zimmetli()?YESIL:MAVI;
    }
    private boolean gorunur(CanliAkis.Sefer t){
        return secili==null || t.k().varisSubesi()==secili || !t.k().zimmetli() && t.k().cikisSubesi()==secili;
    }
    private Kargo kim(CanliAkis.Sefer t){return takip==null?t.k():takip;}
    private Kargo yakin(Point p){
        for(var a:araclar.entrySet()) if(a.getKey().distance(p)<17) return a.getValue();
        return null;
    }
    public String getToolTipText(MouseEvent e){
        if(kurye!=null){
            var d=kurye.yakin(e.getPoint());
            if(d!=null) return d.kargo().getTakipNumarasi()+" · "+d.kargo().getAlici().getAdres();
        }
        var k=yakin(e.getPoint());
        if(k==null) return null;
        if(takip!=null) return "Gönderi aracı · "+takip.getTakipNumarasi();
        return k.getTakipNumarasi()+" · "+(k.zimmetli()?k.getKurye().ad():k.cikisSubesi()+" → "+k.varisSubesi());
    }
    private void malatya(){ortala(new YolRotasi.Nokta(38.351,38.318),13);}
    private void turkiye(){
        int yakinlik=6;
        while(yakinlik<10 && 11.5/360*(256<<(yakinlik+1))<getWidth()-95) yakinlik++;
        ortala(new YolRotasi.Nokta(39.75,34.12),yakinlik);
    }
    private void ortala(YolRotasi.Nokta p,int seviye){
        odagiBirak();cx=p.x();cy=p.y();z=seviye;
        if(secili!=null){sec.accept(null);}
        repaint();
    }
    private int olcek(){return 256<<z;}
    private void sinirla(){cx=Math.clamp(cx,0,1);cy=Math.clamp(cy,0,1);}
    private void zoom(int yeni,int x,int y){
        otomatik=false;
        odagiBirak();
        double once=1.0/olcek();z=Math.clamp(yeni,5,18);
        cx+=(x-getWidth()/2.)*(once-1.0/olcek());
        cy+=(y-getHeight()/2.)*(once-1.0/olcek());
        sinirla();repaint();
    }
    void yolGeldi(){
        if(tamRota) sigdir();
        else repaint();
    }
    private void odagiBirak(){
        tamRota=false;
        if (odak!=null) {
            odak=null;
            secim.accept(null);
        }
        onizle.setVisible(false);
    }
    void odakla(Kargo k){
        tamRota=false;
        onizle.setVisible(takip==null && kurye==null);
        odak=k;secim.accept(k);z=k.zimmetli()?15:k.cikisSubesi().saat(k.varisSubesi())>0?11:14;repaint();
    }
    private void hat(Graphics2D g,YolRotasi r,Color renk,boolean aktif){
        var c=r.cizgi(olcek());
        g.setStroke(new BasicStroke(aktif?6.5f:4,1,1));g.setColor(gece ? new Color(8,19,34) : new Color(255,255,255,208));g.draw(c);
        g.setStroke(aktif?new BasicStroke(3.6f,1,1):new BasicStroke(2f,1,1,1,new float[]{4,5},0));
        g.setColor(!gece ? renk : renk==MAVI ? new Color(0x65b8ff) : renk==YESIL ? new Color(0x4deac0) : ArayuzStili.ALTIN);g.draw(c);
    }
    private Point aracNoktasi(CanliAkis.Sefer t,int sol,int ust){
        var p=akis.konum(t);
        return new Point((int)Math.round(p.x*olcek())-sol,(int)Math.round(p.y*olcek())-ust);
    }
    private void arac(Graphics2D g,Point p,CanliAkis.Sefer t,int sol,int ust,Color renk){
        int x=p.x,y=p.y;
        if(x< -18 || x>getWidth()+18 || y< -18 || y>getHeight()+18) return;
        araclar.put(p,kim(t));
        var iz=izler.computeIfAbsent(t.k(), k -> new AracIzi());
        double aci=iz.ciz(g,akis.konum(t),akis.telefonKonumu(t)!=null,olcek(),sol,ust);
        g.setColor(new Color(15,37,60,54));g.fillOval(x-18,y-16,36,36);
        g.setColor(Color.WHITE);g.fillOval(x-16,y-16,32,32);
        g.setColor(renk);g.fillOval(x-14,y-14,28,28);
        var eski=g.getTransform();
        g.rotate(aci,x,y);
        g.setColor(Color.WHITE);g.fillRoundRect(x-9,y-6,11,9,3,3);g.fillRoundRect(x+3,y-3,6,6,2,2);
        g.fillOval(x-7,y+4,4,4);g.fillOval(x+4,y+4,4,4);
        g.setTransform(eski);
    }
    private void sube(Graphics2D g,Sube b,int sol,int ust){
        var nokta=new YolRotasi.Nokta(b.konum());
        int x=(int)Math.round(nokta.x()*olcek())-sol,y=(int)Math.round(nokta.y()*olcek())-ust;
        if(x<0 || x>getWidth() || y<0 || y>getHeight()) return;
        boolean il=z<10 && b.il().equals("Malatya");
        if(il && b!=Sube.MERKEZ) return;
        Color renk=!s.mesai().uygun(b)||s.raflar().adet(b)>=s.raflar().sinir(b)?TURUNCU:secili==b?MAVI:LACIVERT;
        g.setColor(Color.WHITE);g.fillOval(x-10,y-10,20,20);
        g.setColor(renk);g.fillOval(x-7,y-7,14,14);
        g.setColor(Color.WHITE);g.fillOval(x-3,y-3,6,6);
        g.setFont(ArayuzStili.yazi(13,Font.BOLD));
        String ad=il?"Malatya   "+(s.raflar().adet(b)+s.raflar().adet(Sube.YESILYURT)+s.raflar().adet(Sube.BATTALGAZI)):b+"   "+s.raflar().adet(b);
        int w=g.getFontMetrics().stringWidth(ad)+22;
        int l=Math.max(3,Math.min(getWidth()-w-3,x-w/2));
        int u=(b==Sube.ELAZIG || y>getHeight()-78)?y-38:y+12;
        g.setColor(renk);g.fillRoundRect(l,u,w,25,13,13);
        g.setColor(Color.WHITE);g.drawString(ad,l+11,u+17);
        etiketler.put(b,new Rectangle(l,u,w,25).union(new Rectangle(x-10,y-10,20,20)));
    }
    private void bilgi(Graphics2D g,String metin,int x,int y){
        int w=g.getFontMetrics().stringWidth(metin)+16;
        if(x<0)x=getWidth()-w-6;
        g.setColor(new Color(255,255,255,238));g.fillRoundRect(x,y,w,23,9,9);
        g.setColor(LACIVERT);g.drawString(metin,x+8,y+16);
    }
    private void isaret(Graphics2D g,double x,double y,String yazi,int sol,int ust,Color renk){
        int px=(int)Math.round(x*olcek())-sol,py=(int)Math.round(y*olcek())-ust;
        if(px<0 || py<0 || px>getWidth() || py>getHeight()) return;
        g.setColor(Color.WHITE);g.fillOval(px-10,py-10,20,20);
        g.setColor(renk);g.fillOval(px-7,py-7,14,14);
        g.setFont(ArayuzStili.yazi(12,Font.BOLD));
        int w=g.getFontMetrics().stringWidth(yazi)+20;
        int l=Math.max(3,Math.min(getWidth()-w-3,px-w/2));
        int u=py>getHeight()-67?py-43:py+16;
        g.fillRoundRect(l,u,w,25,13,13);
        g.setColor(Color.WHITE);g.drawString(yazi,l+10,u+17);
    }
    private void duraklar(Graphics2D g,int sol,int ust){
        if(kurye!=null){
            Point arac=null;
            if(!seferler.isEmpty()) arac=aracNoktasi(seferler.getFirst(),sol,ust);
            kurye.ciz(g,sol,ust,olcek(),getWidth(),getHeight(),arac);
            return;
        }
        if(takip==null){
            for(Sube b:Sube.values()) sube(g,b,sol,ust);
            return;
        }
        var t=seferler.isEmpty()?null:seferler.getFirst();
        if(t==null){
            var yol=s.getRota(takip);
            Konum hedef=takip.depoSubesi()!=null?takip.depoSubesi().konum():yol.get(takip.getKonumSirasi());
            var p=new YolRotasi.Nokta(hedef);
            isaret(g,p.x(),p.y(),hedef.getAd(),sol,ust,LACIVERT);
        }else if(t.k()==takip){
            var a=t.hat().bas();var b=t.hat().son();
            boolean iade=takip.iadedeMi();
            if(!takip.zimmetli()) isaret(g,a.x(),a.y(),iade?takip.varisSubesi().toString():
                takip.cikisSubesi()==takip.varisSubesi()?"Aktarma":takip.cikisSubesi().toString(),sol,ust,LACIVERT);
            String ad=takip.zimmetli()?"Teslimat noktası":(iade?takip.cikisSubesi():takip.varisSubesi()).toString();
            isaret(g,b.x(),b.y(),ad,sol,ust,YESIL);
        }
    }
    protected void paintComponent(Graphics grafik){
        super.paintComponent(grafik);
        if(getWidth()<1 || getHeight()<1 || zemin==null) return;
        var yollar=akis.yollar();
        if(otomatik && takip!=null && takip.zimmetli() && !seferler.isEmpty()){
            var t=seferler.getFirst();
            if(t.k()==takip && !t.bekliyor()){
                var gps=akis.telefonKonumu(t);
                boolean yakin=gps==null ? akis.oran(t)>.78 : Dagitim.km(gps,s.getRota(takip).getLast())<.3;
                if(yakin && z<17){tamRota=false;odak=takip;z=17;}
            }
        }
        if(odak!=null) for(var t:seferler) if(kim(t)==odak){
            var p=akis.konum(t);cx=p.x;cy=p.y;break;
        }
        int sol=(int)Math.round(cx*olcek()-getWidth()/2.),ust=(int)Math.round(cy*olcek()-getHeight()/2.);
        var g=(Graphics2D)grafik.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.clip(new RoundRectangle2D.Double(0,0,getWidth(),getHeight(),32,32));
        g.setColor(gece?LACIVERT:new Color(0xe6edf2));
        g.fillRect(0,0,getWidth(),getHeight());
        zemin.guncelle(z,sol,ust);
        boolean dolu=zemin.ciz(g,sol,ust);
        if(!gece){g.setColor(new Color(255,255,255,43));g.fillRect(0,0,getWidth(),getHeight());}
        etiketler.clear();araclar.clear();
        int eksik=0;
        boolean hata=false;
        var cizilen=new HashSet<YolRotasi.Hat>();
        var katman=(Graphics2D)g.create();
        katman.translate(-sol,-ust);
        for(var t:seferler){
            if(!gorunur(t)) continue;
            var r=yollar.bul(t.hat());
            if(r==null){eksik++;hata|=yollar.bekliyor(t.hat());continue;}
            if(takip!=null && takip!=t.k()) continue;
            if(cizilen.add(t.hat())) hat(katman,r,renk(t),t.aktif());
            if(kurye==null && t.k().zimmetli()){
                var son=r.konum(1);
                int x=(int)(son.x*olcek()),y=(int)(son.y*olcek());
                katman.setColor(Color.WHITE);katman.fillOval(x-7,y-7,14,14);
                katman.setColor(renk(t));katman.fillOval(x-5,y-5,10,10);
            }
        }
        katman.dispose();
        duraklar(g,sol,ust);
        for(var t:seferler) if(t.aktif() && gorunur(t)){
            Point nokta = aracNoktasi(t,sol,ust);
            boolean gps = akis.telefonKonumu(t) != null;
            arac(g,nokta,t,sol,ust,gps ? YESIL : yollar.bul(t.hat())==null?TURUNCU:renk(t));
            g.setFont(ArayuzStili.yazi(11,Font.BOLD));
            String kaynak = gps ? "GPS" : "Simülasyon";
            int genislik = g.getFontMetrics().stringWidth(kaynak) + 12;
            g.setColor(gps ? YESIL : LACIVERT);
            g.fillRoundRect(nokta.x-genislik/2,nokta.y-37,genislik,18,10,10);
            g.setColor(Color.WHITE);
            g.drawString(kaynak,nokta.x-genislik/2+6,nokta.y-24);
        }
        g.setFont(ArayuzStili.yazi(12,Font.BOLD));
        if(!dolu) bilgi(g,zemin.eksik()?"Bazı harita parçaları çevrimdışı":"Harita yükleniyor…",9,53);
        if(eksik>0) bilgi(g,hata?"Yol alınamadı · "+eksik:"Yol aranıyor · "+eksik,9,dolu?53:81);
        if(odak!=null && takip==null) bilgi(g,odak.getTakipNumarasi()+"  ·  Araç takibi",-1,getWidth()<590?54:14);
        int y=getHeight()-31;
        if(kurye!=null){
            String bilgi=seferler.isEmpty()?"Aktif teslimat yok":
                akis.durdu() || s.sim().ornekMi(seferler.getFirst().k()) && !akis.oynuyor()?"Duraklatıldı":
                seferler.getFirst().bekliyor()?"Araç beklemede":
                akis.oran(seferler.getFirst())>=1?"Teslim onayı bekleniyor":"Rota simülasyonu";
            bilgi(g,bilgi,8,y);
        }else if(takip==null && getWidth()>=530){
            g.setColor(new Color(255,255,255,238));g.fillRoundRect(6,y,282,24,9,9);
            int x=16;
            for(var renk:List.of(MAVI,YESIL,TURUNCU)){
                g.setColor(renk);g.fillOval(x,y+8,9,9);
                g.setColor(LACIVERT);g.drawString(renk==MAVI?"Transfer":renk==YESIL?"Dağıtım":"Beklemede",x+15,y+16);
                x+=86;
            }
        }else if(takip!=null && !seferler.isEmpty()){
            var t=seferler.getFirst();
            boolean duraklatildi=akis.durdu() || s.sim().ornekMi(t.k()) && !akis.oynuyor();
            bilgi(g,duraklatildi?"Duraklatıldı":t.bekliyor()?"Beklemede":t.k()!=takip?"Kurye önceki durakta":
                akis.oran(t)>=1?"Varış onayı bekleniyor":"Canlı simülasyon",8,y);
        }
        g.setFont(ArayuzStili.yazi(11,Font.PLAIN));
        bilgi(g,"© OpenStreetMap contributors · OSRM",-1,y);
        g.dispose();
    }
}
