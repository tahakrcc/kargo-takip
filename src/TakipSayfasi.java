import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.io.IOException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

final class TakipSayfasi extends Sayfa {
    TakipSayfasi(UygulamaPenceresi pencere) {
        super(pencere);
    }

    private void fisGoster(Kargo kargo) {
        String metin = sistem.fisMetni(aktifHesap, kargo.getTakipNumarasi(), pencere.takipKodu());
        JTextArea alan = new JTextArea(metin, 22, 58);
        alan.setEditable(false);
        alan.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JPanel fis = new JPanel(new BorderLayout(0,8));
        fis.add(new JLabel(new javax.swing.ImageIcon(KargoEtiketi.olustur(kargo.getTakipNumarasi()))),BorderLayout.NORTH);
        fis.add(new JScrollPane(alan));
        Pencere.bilgi(pencere,fis,"Kargo fişi",JOptionPane.PLAIN_MESSAGE);
    }

    private void fisKaydet(Kargo kargo) {
        try {
            String metin = sistem.fisMetni(aktifHesap, kargo.getTakipNumarasi(), pencere.takipKodu());
            String yol = new KargoFisi().kaydet(kargo.getTakipNumarasi(), metin).toString();
            Pencere.bilgi(pencere,"Fiş ve QR kodlu barkod etiketi kaydedildi (TXT ve PNG)\n" + yol,"Fiş kaydedildi",javax.swing.JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException | IllegalArgumentException hata) { hataGoster(hata); }
    }

    JPanel takipSayfasi() {
        JPanel alan = dikeyAlan();
        boolean musteri = aktifHesap.getRol() == HesapRolu.MUSTERI;
        JPanel arama = kart();
        arama.setLayout(new BorderLayout(12,0));
        JTextField numara = new JTextField(pencere.takipNo());
        JPasswordField kod = new JPasswordField(pencere.takipKodu(),7);
        kod.setEchoChar('*');
        ArayuzStili.alan(numara);
        ArayuzStili.alan(kod);
        arama.add(yazi("Takip numarası",14,Font.BOLD,LACIVERT),BorderLayout.WEST);
        arama.add(numara,BorderLayout.CENTER);
        JButton ara = dugme("Kargoyu göster",true);
        arama.add(musteri ? islemler(yazi("Doğrulama kodu",13,Font.BOLD,LACIVERT),kod,ara) : ara, BorderLayout.EAST);
        ara.addActionListener(e -> {
            pencere.takipSec(numara.getText().trim(), new String(kod.getPassword()).trim());
            if (pencere.takipNo().isBlank()) {
                numara.requestFocusInWindow();
                numara.setBorder(BorderFactory.createLineBorder(new Color(0xbf3e38),2));
                return;
            }
            sayfaAc("takip");
        });
        numara.addActionListener(e -> {
            if (musteri && kod.getPassword().length==0) kod.requestFocusInWindow();
            else ara.doClick();
        });
        kod.addActionListener(e -> ara.doClick());
        Kargo bulunan = null;
        if (!pencere.takipNo().isBlank()) {
            try {
                String no = new TakipBaglantisi().numara(pencere.takipNo());
                if (musteri && pencere.takipKodu().isBlank()) {
                    alan.add(yazi("Gönderinizin 6 haneli doğrulama kodunu girin.",14,Font.BOLD,ANA));
                    SwingUtilities.invokeLater(kod::requestFocusInWindow);
                } else bulunan = sistem.kargoBul(aktifHesap,no,pencere.takipKodu());
            } catch (IllegalArgumentException hata) {
                alan.add(yazi(hata.getMessage() + " Tekrar deneyin.",14,Font.BOLD,new Color(0xb73545)));
                kod.setText("");
                SwingUtilities.invokeLater(() -> (musteri ? kod : numara).requestFocusInWindow());
            }
        }
        String aciklama = bulunan == null ? "Takip numaranızı veya takip bağlantınızı girin."
            : bulunan.getIcerik() + "   ·   " + agirlik(bulunan.getAgirlikKg());
        JPanel sayfa = sayfaIskeleti("Kargo takibi", aciklama);
        if (bulunan == null) {
            alan.add(arama, 0);
            alan.add(Box.createVerticalStrut(16));
            alan.add(yazi(musteri ? "Kargolarım" : "Kayıtlı kargolar",19,Font.BOLD,LACIVERT));
            alan.add(Box.createVerticalStrut(12));
            List<Kargo> kayitlar = sistem.kargolariGetir(aktifHesap);
            if (kayitlar.isEmpty()) alan.add(bosDurum("takip","Henüz kargonuz yok",
                "Görevli siparişinizi kabul ettiğinde burada görünecek.",null));
            for (Kargo kayit : kayitlar.reversed()) {
                JPanel satir = kart();
                satir.setLayout(new BorderLayout(13,0));
                satir.add(new Rozet("envanter",ANA),BorderLayout.WEST);
                JPanel bilgi = dikeyAlan();
                bilgi.add(yazi(kayit.getIcerik(),16,Font.BOLD,LACIVERT));
                bilgi.add(Box.createVerticalStrut(7));
                bilgi.add(yazi(kayit.getTakipNumarasi() + "   ·   " + kayit.varisSubesi() + " şubesi",14,Font.PLAIN,SOLUK));
                satir.add(bilgi,BorderLayout.CENTER);
                JButton sec = dugme(musteri ? "Seç" : "İncele",true);
                sec.addActionListener(e -> {
                    pencere.takipAc(kayit.getTakipNumarasi());
                });
                JButton goster = dugme("Kodu göster",false);
                goster.addActionListener(e -> Pencere.bilgi(pencere,sistem.takipBilgisi(aktifHesap,kayit.getTakipNumarasi()),"Takip bilgileri",JOptionPane.PLAIN_MESSAGE));
                var durum = new Rozet(kayit.getGorunenDurum(),kayit.kapandiMi()?SOLUK:ArayuzStili.YESIL,
                    kayit.kapandiMi()?ZEMIN:new Color(0xe3f8ef),24);
                satir.add(musteri ? islemler(durum,goster,sec) : islemler(durum,sec), BorderLayout.EAST);
                alan.add(satir);
                alan.add(Box.createVerticalStrut(9));
            }
        } else {
            takipDetayi(alan,bulunan);
        }
        sayfa.add(kaydir(alan),BorderLayout.CENTER);
        return sayfa;
    }

    private JPanel qrKart(Kargo kargo) {
        String teslim = sistem.teslimQr(aktifHesap, kargo);
        String no=kargo.getTakipNumarasi();
        var gorunum=new java.awt.CardLayout();
        JPanel resimler=new JPanel(gorunum);
        resimler.setOpaque(false);
        resimler.add(new PaketModeli(kargo),"kutu");
        resimler.add(new JLabel(new javax.swing.ImageIcon(KargoEtiketi.paket(no))),"etiket");
        var ust=yatay(4);
        var baslik=yazi("3B paket  ·  "+no,15,Font.BOLD,LACIVERT);
        var degistir=dugme("Etiketi aç",false);
        degistir.setBorder(BorderFactory.createEmptyBorder(6,10,6,10));
        degistir.addActionListener(e->{
            boolean etiket=!degistir.isSelected();
            degistir.setSelected(etiket);
            degistir.setText(etiket?"3B paket":"Etiketi aç");
            baslik.setText(etiket?"Paket etiketi":"3B paket  ·  "+no);
            gorunum.show(resimler,etiket?"etiket":"kutu");
        });
        ust.add(baslik);
        ust.add(degistir,BorderLayout.EAST);
        JPanel panel=kart();
        panel.setLayout(new BorderLayout(0,4));
        panel.setPreferredSize(new Dimension(340,340));
        panel.setBorder(BorderFactory.createEmptyBorder(12,10,12,10));
        panel.add(ust,BorderLayout.NORTH);
        panel.add(resimler);
        if(teslim!=null){
            resimler.add(new JLabel(new javax.swing.ImageIcon(new TakipKaresi(teslim,true).resim())),"teslim");
            var tus=dugme("Teslimat QR kodunu göster",true);
            tus.addActionListener(e->{
                boolean goster=!tus.isSelected();
                tus.setSelected(goster);
                degistir.setVisible(!goster);
                degistir.setSelected(false);
                degistir.setText("Etiketi aç");
                gorunum.show(resimler,goster?"teslim":"kutu");
                baslik.setText(goster?"Teslimat kodu  ·  "+kargo.getTeslimKodu():"3B paket  ·  "+no);
                tus.setText(goster?"Pakete dön":"Teslimat QR kodunu göster");
            });
            tus.setToolTipText("Yalnızca paketi teslim alırken gösterin.");
            panel.add(tus,BorderLayout.SOUTH);
        }else{
            var not=yazi("Döndürmek için kutuyu sürükleyin",13,Font.PLAIN,SOLUK);
            not.setHorizontalAlignment(JLabel.CENTER);
            panel.add(not,BorderLayout.SOUTH);
        }
        return panel;
    }

    private void takipDetayi(JPanel alan, Kargo kargo) {
        var ozet=new TakipOzeti(sistem,kargo);
        alan.add(ozet);
        alan.add(Box.createVerticalStrut(12));
        var asama=kargo.getGorunenDurum();
        HaritaPaneli harita = new HaritaPaneli(sistem,kargo,null,()->{
            ozet.guncelle();
            if(!asama.equals(kargo.getGorunenDurum())) SwingUtilities.invokeLater(()->{
                if(alan.isShowing()) sayfaAc("takip");
            });
        });
        JPanel takip = yatay(14);
        takip.add(harita);
        if (aktifHesap.getRol() == HesapRolu.MUSTERI)
            takip.add(qrKart(kargo), BorderLayout.EAST);
        takip.setPreferredSize(new Dimension(740,350));
        takip.setMaximumSize(new Dimension(Integer.MAX_VALUE,350));
        alan.add(takip);
        alan.add(Box.createVerticalStrut(12));
        JButton fis = dugme("Fişi göster",false);
        fis.addActionListener(e -> fisGoster(kargo));
        JButton kaydet = dugme("Fişi kaydet",false);
        kaydet.addActionListener(e -> fisKaydet(kargo));
        JButton diger = dugme("Kargo listesi",false);
        diger.addActionListener(e -> pencere.takipAc(""));
        JPanel tuslar = islemler(diger,fis,kaydet);
        String no = kargo.getTakipNumarasi();
        if (!kargo.kapandiMi() && aktifHesap.getRol() != HesapRolu.MUSTERI) {
            if (sistem.elleKayit(kargo) && sistem.iptalOlur(no)) {
                tuslar.add(islem("İptal et","takip",() -> {
                    if (Pencere.onay(pencere,no + " iptal edilsin mi?","Kargo iptali","Kargoyu iptal et")) sistem.kayitIptal(aktifHesap,no);
                }));
            }
            if (kargo.atanabilir()) tuslar.add(islem("Kurye ata","takip",() -> kuryeSec(kargo)));
        }
        if (aktifHesap.getRol() == HesapRolu.MUSTERI && aktifHesap.getTelefon().equals(kargo.getAlici().getTelefon())) {
            if (kargo.getDurum() == KargoDurumu.TESLIM_EDILDI && kargo.getPuan() == 0)
                tuslar.add(islem("Puan ver","takip",() -> {
                    IslemFormu form = new IslemFormu();
                    var puan = form.sayi("Teslimat puanı",5,1,5);
                    var yorum = form.metin("Yorum","");
                    if (form.onay(pencere,"Teslimatı değerlendir")) sistem.puanla(aktifHesap,no,(int)puan.getValue(),yorum.getText());
                }));
            if (kargo.getDurum().dagitimOncesi() && kargo.getTeslimatTercihi() == TeslimatTercihi.ADRESE)
                tuslar.add(islem("Randevu","takip",() -> randevu(no)));
        }
        alan.add(tuslar);
        alan.add(Box.createVerticalStrut(18));
        JPanel detay = kart();
        detay.setLayout(new BoxLayout(detay,BoxLayout.Y_AXIS));
        detay.add(yazi(kargo.getIcerik() + "   ·   " + agirlik(kargo.getAgirlikKg()) + "   ·   " + para(kargo.getUcret()),17,Font.BOLD,LACIVERT));
        detay.add(Box.createVerticalStrut(9));
        detay.add(yazi(kargo.getPaket().toString(),14,Font.BOLD,ANA));
        if (kargo.getKurye() != null) detay.add(yazi("Kurye   " + kargo.getKurye(),14,Font.PLAIN,LACIVERT));
        if(sistem.kasa().tutar(kargo)>0) detay.add(yazi("Teslimde ödeme · "+sistem.kasa().tutar(kargo)+" TL",14,Font.BOLD,ANA));
        if (kargo.getPuan() > 0) detay.add(yazi("★".repeat(kargo.getPuan()) + "    " + kargo.getYorum(),14,Font.BOLD,ArayuzStili.YESIL));
        detay.add(yazi("Teslimat tercihi   " + kargo.getTeslimatTercihi().getBaslik() + "    " + kargo.getSubeBeklemeBilgisi(),14,Font.PLAIN,SOLUK));
        if (kargo.getTeslimAlan()!=null) {
            detay.add(Box.createVerticalStrut(7));
            detay.add(yazi("Teslim alan   " + kargo.getTeslimAlan() + "    ·    Deneme sayısı   " + (kargo.getTeslimatDenemesi()+1),14,Font.PLAIN,SOLUK));
        }
        if (aktifHesap.getRol()==HesapRolu.MUSTERI && kargo.getAlici().getTelefon().equals(aktifHesap.getTelefon())
                && !sistem.iadeKargosuMu(kargo) && kargo.getDurum().dagitimOncesi()) {
            JPanel secenekler = islemler();
            for (TeslimatTercihi tercih : TeslimatTercihi.values()) {
                JButton sec = dugme(tercih.getBaslik(), kargo.getTeslimatTercihi()==tercih);
                sec.addActionListener(e -> {
                    try {
                        sistem.teslimatTercihiDegistir(aktifHesap,kargo.getTakipNumarasi(),pencere.takipKodu(),tercih);
                        sayfaAc("takip");
                    } catch (IllegalArgumentException | IllegalStateException hata) { hataGoster(hata); }
                });
                secenekler.add(sec);
            }
            detay.add(Box.createVerticalStrut(14));
            detay.add(secenekler);
        }
        alan.add(detay);
        alan.add(Box.createVerticalStrut(18));
        alan.add(yazi("Hareket geçmişi",19,Font.BOLD,LACIVERT));
        var gecmis = listeKarti();
        alan.add(Box.createVerticalStrut(10));
        alan.add(gecmis);
        for (KargoHareketi h : kargo.getHareketler().reversed()) {
            JPanel satir = listeSatiri(gecmis);
            satir.add(yazi(h.getKonum() + "   ·   " + h.getDurum().getBaslik(),14,Font.BOLD,LACIVERT),BorderLayout.CENTER);
            satir.add(yazi(h.getZaman(),13,Font.PLAIN,SOLUK),BorderLayout.EAST);
            satir.add(yazi(h.getAciklama(),13,Font.PLAIN,SOLUK),BorderLayout.SOUTH);
        }
    }

}
