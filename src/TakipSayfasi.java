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
        JOptionPane.showMessageDialog(pencere, fis, "Kargo fişi", JOptionPane.PLAIN_MESSAGE);
    }

    private void fisKaydet(Kargo kargo) {
        try {
            String metin = sistem.fisMetni(aktifHesap, kargo.getTakipNumarasi(), pencere.takipKodu());
            String yol = new KargoFisi().kaydet(kargo.getTakipNumarasi(), metin).toString();
            JOptionPane.showMessageDialog(pencere, "Fiş ve QR kodlu barkod etiketi kaydedildi (TXT ve PNG)\n" + yol);
        } catch (IOException | IllegalArgumentException hata) { hataGoster(hata); }
    }

    JPanel takipSayfasi() {
        JPanel sayfa = sayfaIskeleti("Kargo takibi", "Takip numaranızı veya takip bağlantınızı girin.");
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
        alan.add(arama);
        alan.add(Box.createVerticalStrut(14));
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
        if (bulunan == null) {
            alan.add(Box.createVerticalStrut(18));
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
                bilgi.add(yazi(new TakipBaglantisi().olustur(kayit.getTakipNumarasi()),14,Font.PLAIN,SOLUK));
                satir.add(bilgi,BorderLayout.CENTER);
                JButton sec = dugme(musteri ? "Seç" : "İncele",true);
                sec.addActionListener(e -> {
                    pencere.takipAc(kayit.getTakipNumarasi());
                });
                JButton goster = dugme("Kodu göster",false);
                goster.addActionListener(e -> JOptionPane.showMessageDialog(pencere,
                    sistem.takipBilgisi(aktifHesap,kayit.getTakipNumarasi()),"Takip bilgileri",JOptionPane.PLAIN_MESSAGE));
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
        harita.setAlignmentX(Component.LEFT_ALIGNMENT);
        Runnable boyutlandir=()->{
            int uygun=pencere.getContentPane().getHeight()-386-ozet.ekYukseklik();
            int yukseklik=Math.clamp(uygun,240,ozet.ekYukseklik()>0?332:370);
            if(harita.isPreferredSizeSet() && harita.getPreferredSize().height==yukseklik) return;
            harita.setPreferredSize(new Dimension(680,yukseklik));
            harita.setMaximumSize(new Dimension(Integer.MAX_VALUE,yukseklik));
            alan.revalidate();
        };
        boyutlandir.run();
        alan.addHierarchyBoundsListener(new java.awt.event.HierarchyBoundsAdapter(){
            public void ancestorResized(java.awt.event.HierarchyEvent e){boyutlandir.run();}
        });
        alan.add(harita);
        alan.add(Box.createVerticalStrut(12));
        JButton fis = dugme("Fişi göster",false);
        fis.addActionListener(e -> fisGoster(kargo));
        JButton kaydet = dugme("Fişi kaydet",false);
        kaydet.addActionListener(e -> fisKaydet(kargo));
        JButton diger = dugme("Kargo listesi",true);
        diger.addActionListener(e -> pencere.takipAc(""));
        JPanel tuslar = islemler(diger,fis,kaydet);
        String no = kargo.getTakipNumarasi();
        if (!kargo.kapandiMi() && aktifHesap.getRol() != HesapRolu.MUSTERI) {
            if (sistem.elleKayit(kargo) && sistem.iptalOlur(no)) {
                tuslar.add(islem("İptal et","takip",() -> {
                    if (JOptionPane.showConfirmDialog(pencere,no + " iptal edilsin mi?","Kargo iptali",
                            JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION) sistem.kayitIptal(aktifHesap,no);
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
        for (KargoHareketi h : kargo.getHareketler().reversed()) {
            alan.add(Box.createVerticalStrut(9));
            JPanel satir = kart();
            satir.setLayout(new BorderLayout(12,8));
            satir.add(yazi(h.getKonum() + "   ·   " + h.getDurum().getBaslik(),14,Font.BOLD,LACIVERT),BorderLayout.CENTER);
            satir.add(yazi(h.getZaman(),13,Font.PLAIN,SOLUK),BorderLayout.EAST);
            satir.add(yazi(h.getAciklama(),13,Font.PLAIN,SOLUK),BorderLayout.SOUTH);
            alan.add(satir);
        }
    }

}
