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
    private final JButton uygula=new ModernDugme("Uygula",ArayuzStili.ANA,Color.WHITE);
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
        var ana=new JPanel(new GridLayout(1,2,14,0));
        var sol=bolum("İşlem","operasyon");
        var sag=bolum("Sonuç","gunluk");
        form.setBackground(Color.WHITE);
        var kaydir=new JScrollPane(form);
        KaydirmaStili.uygula(kaydir);kaydir.setBorder(null);kaydir.getVerticalScrollBar().setUnitIncrement(16);
        sol.add(kaydir);sol.add(uygula,BorderLayout.SOUTH);ana.add(sol);
        sonuc.setEditable(false);sonuc.setLineWrap(true);sonuc.setWrapStyleWord(true);
        sonuc.setBorder(BorderFactory.createEmptyBorder(14,14,14,14));
        sonuc.setBackground(ArayuzStili.ZEMIN);
        sonuc.setFont(ArayuzStili.yazi(14,Font.PLAIN));sonuc.setForeground(ArayuzStili.KOYU);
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
        sonuc.setForeground(ArayuzStili.KOYU);
        var sec=secim();
        var baslik=new JLabel(sec.ad());baslik.setFont(ArayuzStili.yazi(18,Font.BOLD));baslik.setForeground(ArayuzStili.KOYU);
        baslik.setBorder(BorderFactory.createEmptyBorder(0,0,10,0));satir(baslik,0);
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
        if(sec.alanlar().isEmpty()){
            var bilgi=new JLabel(sec.onizle()?"Güncel kayıtlar sağda gösteriliyor.":"Ek bilgi gerekmiyor.");
            bilgi.setForeground(ArayuzStili.SOLUK);
            satir(bilgi,0);
        }
        satir(Box.createVerticalGlue(),1);
        uygula.setText(sec.onizle() && sec.alanlar().isEmpty()?"Yenile":sec.ad());
        String bilgi="İşlem sonucu burada görünecek.";
        if(sec.ad().contains("Adres") || sec.ad().contains("alım iste")) bilgi="Örnek adres\nFırat Mahallesi, Çınar Sokak No 5 / Malatya\n\nŞehirler arası gönderi için sonuna / Ankara, / Elazığ veya / İstanbul yazın.";
        if(grup.getSelectedItem().equals("Simülasyon")) bilgi="Zamanı ilerletmek ve örnek akışı başlatmak geçici oturum açar. Sonraki işlemler kaydedilmez.";
        if(sec.ad().equals("Göndericiye ödeme yap")) bilgi="Adresten alımda tutar gönderici cüzdanına geçer. Manuel gönderide nakit ödeme kaydedilir.";
        if(sec.ad().equals("Yedeğe dön")) bilgi="Tüm hesaplar ve gönderiler son yedekteki durumlarına döner. Mevcut kayıt .onceki dosyasında saklanır. Oturum kapanır.";
        if(!uygula.isEnabled()) bilgi="Bu işlem için uygun kayıt bulunmuyor.";
        sonuc.setText(bilgi);form.revalidate();form.repaint();
        if(sec.onizle()) goster(sec);
    }
    private void goster(OperasyonMenu.Islem sec){
        try{sonuc.setText(sec.uygula());sonuc.setCaretPosition(0);}
        catch(java.io.IOException|IllegalArgumentException|IllegalStateException hata){hataGoster(hata);}
    }
    private void hataGoster(Exception hata) {
        sonuc.setForeground(new Color(0xa3331b));
        sonuc.setText(hata.getMessage());
        sonuc.setCaretPosition(0);
    }
    private void calistir(){
        var sec=secim();
        if(!SunumSaati.aktif() && sec.gecici() &&
            JOptionPane.showConfirmDialog(this,"Sonraki işlemler kaydedilmeyecek. Geçici oturuma geçilsin mi?",
                "Simülasyon",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION) return;
        try{
            String metin=sec.uygula(deger.stream().map(Supplier::get).toArray(String[]::new));
            var geri=menu.geri();
            bitir.accept(geri);
            if(geri==null){
                yenile(islem.getSelectedIndex());
                sonuc.setText(metin);sonuc.setCaretPosition(0);
            }
        }catch(java.io.IOException|IllegalArgumentException|IllegalStateException e){hataGoster(e);}
    }
}
