import java.awt.*;
import java.util.function.*;
import javax.swing.*;
import java.util.ArrayList;

final class OperasyonPaneli extends JPanel {
    private final Supplier<OperasyonMenu> kaynak;
    private final Consumer<UygulamaVerisi> bitir;
    private final JComboBox<String> grup;
    private final JComboBox<OperasyonMenu.Islem> islem=new JComboBox<>();
    private final JPanel form=new JPanel(new GridBagLayout());
    private final JTextArea sonuc=new JTextArea();
    private final ArrayList<Supplier<String>> deger=new ArrayList<>();
    private final ModernDugme uygula=new ModernDugme("Uygula",ArayuzStili.ANA,Color.WHITE);
    private final JPanel giris = bolum("İşlem bilgileri", "operasyon");
    private final JButton yenile = new ModernDugme("Yenile",Color.WHITE,ArayuzStili.ANA);
    private final JLabel baslik = new JLabel();
    private OperasyonMenu menu;
    private boolean yenileniyor;

    OperasyonPaneli(Supplier<OperasyonMenu> kaynak,Consumer<UygulamaVerisi> bitir){
        super(new BorderLayout(0,14));
        this.kaynak=kaynak; this.bitir=bitir;
        menu=kaynak.get();
        grup=new JComboBox<>(menu.gruplar().toArray(String[]::new));
        JPanel secim=new JPanel(new GridLayout(1,2,12,0));
        grup.setFont(ArayuzStili.yazi(16,Font.BOLD));islem.setFont(grup.getFont());
        secim.add(secici("İşlem grubu",grup));
        secim.add(secici("Yapılacak işlem",islem));
        add(secim,BorderLayout.NORTH);
        var ana = new JPanel(new BorderLayout(14,0));
        giris.setPreferredSize(new Dimension(400,0));
        var sag = new YuvarlakKart();
        sag.setLayout(new BorderLayout(0,12));
        var ust = new JPanel(new BorderLayout());
        ust.setOpaque(false);
        baslik.setFont(ArayuzStili.yazi(18,Font.BOLD));
        ust.add(baslik);
        yenile.addActionListener(e -> yenile(islem.getSelectedIndex()));
        ust.add(yenile,BorderLayout.EAST);
        sag.add(ust,BorderLayout.NORTH);
        form.setBackground(Color.WHITE);
        var kaydir=new JScrollPane(form);
        KaydirmaStili.uygula(kaydir);kaydir.setBorder(null);kaydir.getVerticalScrollBar().setUnitIncrement(16);
        giris.add(kaydir);giris.add(uygula,BorderLayout.SOUTH);ana.add(giris,BorderLayout.WEST);
        sonuc.setEditable(false);sonuc.setLineWrap(true);sonuc.setWrapStyleWord(true);
        sonuc.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1,0,0,0,ArayuzStili.CIZGI),
            BorderFactory.createEmptyBorder(16,0,10,0)));
        sonuc.setBackground(Color.WHITE);
        sonuc.setFont(ArayuzStili.yazi(14,Font.PLAIN));sonuc.setForeground(Tema.koyu?Tema.METIN:ArayuzStili.KOYU);
        sonuc.getAccessibleContext().setAccessibleName("İşlem sonucu");
        var cikti=new JScrollPane(sonuc);KaydirmaStili.uygula(cikti);cikti.setBorder(null);sag.add(cikti);ana.add(sag);add(ana);
        grup.addActionListener(e->yenile(0));
        islem.addActionListener(e->{if(!yenileniyor) alanlar();});
        uygula.addActionListener(e->calistir());
        yenile(0);
    }
    private JPanel secici(String ad,JComboBox<?> kutu) {
        var satir = new JPanel(new BorderLayout(0,6));
        var etiket = new JLabel(ad);
        etiket.setFont(ArayuzStili.yazi(13,Font.BOLD));
        etiket.setLabelFor(kutu);
        etiket.setForeground(ArayuzStili.SOLUK);
        kutu.setPreferredSize(new Dimension(180,42));
        satir.add(etiket,BorderLayout.NORTH);
        satir.add(kutu);
        return satir;
    }

    private JPanel bolum(String ad,String simge){
        var kart=new YuvarlakKart();
        kart.setLayout(new BorderLayout(0,16));
        var baslik=new JLabel(ad,new Simge(simge,21),SwingConstants.LEFT);
        baslik.setForeground(ArayuzStili.ANA);
        baslik.setIconTextGap(9);
        baslik.setFont(ArayuzStili.yazi(16,Font.BOLD));
        kart.add(baslik,BorderLayout.NORTH);
        return kart;
    }
    private void yenile(int index){
        yenileniyor=true;menu=kaynak.get();
        islem.setModel(new DefaultComboBoxModel<>(menu.islemler(grup.getSelectedItem().toString()).toArray(OperasyonMenu.Islem[]::new)));
        islem.setSelectedIndex(Math.min(index,islem.getItemCount()-1));
        yenileniyor=false;alanlar();
    }
    private OperasyonMenu.Islem secim(){return (OperasyonMenu.Islem)islem.getSelectedItem();}
    private void satir(Component c,int boy){
        var gc=new GridBagConstraints();
        gc.gridx=0;gc.gridy=form.getComponentCount();gc.weightx=1;gc.weighty=boy;
        gc.fill=GridBagConstraints.HORIZONTAL;gc.anchor=GridBagConstraints.NORTH;
        gc.insets=new Insets(1,3,7,3);form.add(c,gc);
    }
    private void alanlar(){
        form.removeAll();deger.clear();uygula.setEnabled(true);
        sonuc.setForeground(Tema.koyu?Tema.METIN:ArayuzStili.KOYU);
        var sec=secim();
        giris.setVisible(!sec.onizle());
        yenile.setVisible(sec.onizle());
        baslik.setText(sec.onizle() ? sec.ad() : "İşlem sonucu");
        for(var a:sec.alanlar()){
            satir(new JLabel(a.ad()),0);
            if(a.secenek()!=null){
                var kutu=new JComboBox<>(a.secenek().toArray(String[]::new));
                kutu.setPreferredSize(new Dimension(180,35));
                if(a.secenek().isEmpty()){kutu.addItem("Uygun kayıt yok");uygula.setEnabled(false);}
                satir(kutu,0);deger.add(()->kutu.getSelectedItem().toString());
            }else{
                var t=new JTextField();ArayuzStili.alan(t);deger.add(()->t.getText().strip());
                if(a.ad().startsWith("İmza görseli") || a.ad().startsWith("Fotoğraf")){
                    JPanel p=new JPanel(new BorderLayout(6,0));
                    var secici=new ModernDugme("Seç",ArayuzStili.ZEMIN,ArayuzStili.ANA);
                    secici.addActionListener(e->{
                        var f=new JFileChooser();
                        if(f.showOpenDialog(this)==JFileChooser.APPROVE_OPTION) t.setText(f.getSelectedFile().getPath());
                    });
                    p.add(t);p.add(secici,BorderLayout.EAST);satir(p,0);
                }else satir(t,0);
            }
        }
        if(!sec.onizle() && sec.alanlar().isEmpty()){
            var bilgi=new JLabel("Ek bilgi gerekmiyor.");
            bilgi.setForeground(ArayuzStili.SOLUK);
            satir(bilgi,0);
        }
        satir(Box.createVerticalGlue(),1);
        uygula.setText(sec.ad());
        uygula.renkleriAyarla(ModernDugme.kritik(sec.ad())?ArayuzStili.UYARI:ArayuzStili.ANA,Color.WHITE);
        String bilgi="İşlem sonucu burada görünecek.";
        if(sec.ad().contains("Adres") || sec.ad().contains("alım iste")) bilgi="Örnek adres\nFırat Mahallesi, Çınar Sokak No 5 / Malatya\n\nŞehirler arası gönderi için sonuna / Ankara, / Elazığ veya / İstanbul yazın.";
        if(grup.getSelectedItem().equals("Simülasyon")) bilgi="Zamanı ilerletmek ve örnek akışı başlatmak geçici oturum açar. Sonraki işlemler kaydedilmez.";
        if(sec.ad().equals("Göndericiye ödeme yap")) bilgi="Adresten alımda tutar gönderici cüzdanına geçer. Manuel gönderide nakit ödeme kaydedilir.";
        if(sec.ad().equals("Yedeğe dön")) bilgi="Tüm hesaplar ve gönderiler son yedekteki durumlarına döner. Mevcut kayıt .onceki dosyasında saklanır. Oturum kapanır.";
        if(!uygula.isEnabled()) bilgi="Bu işlem için uygun kayıt bulunmuyor.";
        sonuc.setText(bilgi);Tema.uygula(form);form.revalidate();form.repaint();
        if(sec.onizle()) goster(sec);
    }
    private void goster(OperasyonMenu.Islem sec){
        try {
            sonuc.setForeground(Tema.koyu?Tema.METIN:ArayuzStili.KOYU);
            sonuc.setText(sec.uygula());
            sonuc.setCaretPosition(0);
        }
        catch(java.io.IOException|IllegalArgumentException|IllegalStateException hata){hataGoster(hata);}
    }
    private void hataGoster(Exception hata) {
        baslik.setText("İşlem yapılamadı");
        sonuc.setForeground(Tema.koyu ? new Color(0xffabb0) : ArayuzStili.UYARI);
        sonuc.setText(hata.getMessage());
        sonuc.setCaretPosition(0);
    }
    private void calistir(){
        var sec=secim();
        if(!SunumSaati.aktif() && sec.gecici() &&
            !Pencere.onay(this,"Sonraki işlemler kaydedilmeyecek. Geçici oturuma geçilsin mi?","Simülasyon","Geçici oturuma geç")) return;
        try{
            String[] bilgiler=deger.stream().map(Supplier::get).toArray(String[]::new);
            String uyari=switch(sec.ad()){
                case "Yedeğe dön" -> "Tüm hesap ve gönderiler son yedeğe dönecek. Oturumunuz kapanacak.";
                case "Toplu sevk" -> "Seçili gönderiler kuryeye sevk edilecek.";
                case "Görev ve yük devri" -> "Kuryenin görevleri ve yükü diğer kuryeye aktarılacak.";
                case "Göndericiye ödeme yap" -> "Göndericiye yapılacak ödeme kayda geçecek.";
                case "Kapıda ödeme tanımla" -> "Kurye bu tutarı teslimat sırasında tahsil edecek.";
                case "Kasa aç / kapat" -> "Kasa durumu ve sayım tutarı kaydedilecek.";
                case "Gider ekle" -> "Tutar gider olarak kaydedilecek.";
                case "Kuryeden teslim al" -> "Tahsilat kasaya aktarılacak.";
                default -> null;
            };
            if(uyari!=null){
                var ozet=new IslemFormu();
                for(int i=0;i<bilgiler.length;i++) ozet.bilgi(sec.alanlar().get(i).ad(),bilgiler[i]);
                Object icerik=bilgiler.length==0 ? uyari : new Object[]{uyari,ozet};
                if(!Pencere.onay(this,icerik,sec.ad(),sec.ad())) return;
            }
            String metin=sec.uygula(bilgiler);
            var geri=menu.geri();
            bitir.accept(geri);
            if(geri==null){
                yenile(islem.getSelectedIndex());
                baslik.setText("İşlem tamamlandı");
                sonuc.setText(metin);sonuc.setCaretPosition(0);
            }
        }catch(java.io.IOException|IllegalArgumentException|IllegalStateException e){hataGoster(e);}
    }
}
