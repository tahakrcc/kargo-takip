import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

final class MagazaSayfalari extends Sayfa {
    MagazaSayfalari(UygulamaPenceresi pencere) {
        super(pencere);
    }

    private String magazaAramasi = "";
    private boolean favoriler;
    private String teslimAdresi = "";

    void sepetSeciminiAl(MagazaSayfalari onceki) {
        if (!aktifHesap.sepetBosMu()) teslimAdresi = onceki.teslimAdresi;
    }

    void adresGuncelle(String eski, String yeni) {
        if (eski == null || teslimAdresi.equals(eski)) teslimAdresi = yeni;
    }
    JPanel magazaSayfasi() {
        JButton takip = dugme("Kargo takibi",true);
        takip.addActionListener(e -> pencere.takipAc(""));
        takip.setIcon(new Simge("ok",16));
        takip.setHorizontalTextPosition(SwingConstants.LEFT);
        JPanel sayfa = sayfaIskeleti("Kargom nerede?", "Gönderinizin konumunu ve teslimat sırasını görün.", takip);
        JPanel alan = dikeyAlan();
        JPanel araclar = yatay(10);
        JLabel baslik = yazi("",20,Font.BOLD,LACIVERT);
        araclar.add(baslik,BorderLayout.CENTER);
        JTextField arama = new JTextField(magazaAramasi,15) {
            protected void paintComponent(java.awt.Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty() && !isFocusOwner()) {
                    g.setColor(SOLUK);
                    g.drawString("Ürün ara",14,getHeight()/2+5);
                }
            }
        };
        ArayuzStili.alan(arama);
        arama.getAccessibleContext().setAccessibleName("Ürün ara");
        arama.setToolTipText("Ürün adına göre ara");
        JButton ara = dugme("Ara",false);
        ara.setIcon(new Simge("ara",17));
        ara.addActionListener(e -> {
            magazaAramasi = arama.getText().trim();
            sayfaAc("magaza");
        });
        arama.addActionListener(e -> ara.doClick());
        String sepetBasligi = !aktifHesap.sepetBosMu() && aktifHesap.getSepetKutusu().siniriAsiyor()
            ? "Sepeti düzenle" : "Sepetim   ·   " + para(sistem.sepetToplam(aktifHesap));
        JButton sepet = git(sepetBasligi,"sepet",true);
        sepet.setIcon(new Simge("sepet",17));
        JButton filtre = dugme(favoriler ? "Tümü" : "Favoriler",false);
        filtre.setIcon(new Simge(favoriler ? "favori" : "yildiz",16));
        filtre.addActionListener(e -> { favoriler = !favoriler; sayfaAc("magaza"); });
        araclar.add(islemler(arama,ara,filtre,sepet),BorderLayout.EAST);
        alan.add(araclar);
        alan.add(Box.createVerticalStrut(15));
        List<Urun> bulunanlar = sistem.urunAra(magazaAramasi);
        if (favoriler) bulunanlar = bulunanlar.stream().filter(aktifHesap.getFavoriler()::contains).toList();
        baslik.setText(favoriler ? "Favorilerim" : magazaAramasi.isEmpty() ? "Tüm ürünler" : "Arama sonuçları (" + bulunanlar.size() + ")");
        if (!magazaAramasi.isEmpty()) {
            JButton temizle = dugme("Aramayı temizle",false);
            temizle.addActionListener(e -> { magazaAramasi = ""; sayfaAc("magaza"); });
            alan.add(temizle);
            alan.add(Box.createVerticalStrut(10));
        }
        if (bulunanlar.isEmpty()) {
            alan.add(bosDurum("ara","Ürün bulunamadı",favoriler ? "Mağazada yıldızla işaretlediğiniz ürünler burada görünür." : "Ürün adını kısaltarak tekrar deneyin.",null));
        } else {
            JPanel urunler = new JPanel(new GridLayout(0,3,16,16));
            urunler.setAlignmentX(Component.LEFT_ALIGNMENT);
            urunler.setOpaque(false);
            for (Urun urun : bulunanlar) urunler.add(urunKarti(urun));
            while (urunler.getComponentCount()%3 != 0) urunler.add(Box.createGlue());
            alan.add(urunler);
        }
        sayfa.add(kaydir(alan),BorderLayout.CENTER);
        return sayfa;
    }

    private JPanel urunKarti(Urun urun) {
        JPanel panel = kart();
        panel.setBorder(BorderFactory.createEmptyBorder(13,13,19,15));
        panel.setLayout(new BoxLayout(panel,BoxLayout.Y_AXIS));
        UrunGorseli resim = new UrunGorseli(urun.getId());
        resim.setPreferredSize(new Dimension(190,152));
        resim.setMaximumSize(new Dimension(Integer.MAX_VALUE,152));
        resim.setLayout(new FlowLayout(FlowLayout.RIGHT,9,9));
        boolean secili = aktifHesap.getFavoriler().contains(urun);
        JButton favori = new ModernDugme("",Color.WHITE,secili ? new Color(0xb54c0a) : LACIVERT);
        favori.setIcon(new Simge(secili ? "favori" : "yildiz",18));
        favori.setBorder(BorderFactory.createEmptyBorder(8,8,8,8));
        String ipucu = secili ? "Favorilerden çıkar" : "Favorilere ekle";
        favori.getAccessibleContext().setAccessibleName(urun.getAd() + " · " + ipucu);
        favori.setToolTipText(ipucu);
        favori.addActionListener(e -> { aktifHesap.favoriDegistir(urun); sayfaAc("magaza"); });
        resim.add(favori);
        resim.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(resim);
        panel.add(Box.createVerticalStrut(12));
        JPanel ad = yatay(4);
        ad.add(yazi(urun.getAd(),18,Font.BOLD,LACIVERT),BorderLayout.CENTER);
        ad.add(yazi(para(urun.getFiyat()),17,Font.BOLD,ANA),BorderLayout.EAST);
        panel.add(ad);
        panel.add(Box.createVerticalStrut(7));
        panel.add(yazi(urun.getAciklama(),14,Font.PLAIN,SOLUK));
        panel.add(Box.createVerticalStrut(12));
        JPanel stok = yatay(6);
        boolean var = urun.getStok()>0;
        stok.add(new Rozet(var ? urun.getStok() + " adet" : "Tükendi",var ? ArayuzStili.YESIL : SOLUK,
            var ? ArayuzStili.ACIK : ZEMIN,22),BorderLayout.WEST);
        String kargo = para(sistem.tarife().hesapla(urun.getAgirlikKg(), urun.getKutu().paket(new StandartKargo())));
        var bilgi = yazi(agirlik(urun.getAgirlikKg()) + "   ·   Kargo " + kargo,13,Font.PLAIN,SOLUK);
        bilgi.setToolTipText(bilgi.getText());
        bilgi.setHorizontalAlignment(SwingConstants.RIGHT);
        stok.add(bilgi,BorderLayout.CENTER);
        panel.add(stok);
        panel.add(Box.createVerticalStrut(14));
        int adet = aktifHesap.getSepetKalemleri().stream().filter(k -> k.getUrun()==urun)
            .mapToInt(SepetKalemi::getAdet).sum();
        if (adet == 0) {
            JButton ekle = dugme(urun.getStok() == 0 ? "Tükendi" : "Sepete ekle",true);
            ekle.setEnabled(urun.getStok() > 0);
            ekle.setIcon(new Simge("sepet",17));
            ekle.setMaximumSize(new Dimension(Integer.MAX_VALUE,40));
            ekle.addActionListener(e -> {
                try {
                    aktifHesap.sepetAdediAyarla(urun,1);
                    pencere.sepeteUcur(ekle,urun);
                    sayfaAc("magaza");
                } catch (IllegalArgumentException | IllegalStateException hata) { hataGoster(hata); }
            });
            panel.add(ekle);
        } else panel.add(adetSecici(urun,adet,"magaza"));
        return panel;
    }

    private JPanel adetSecici(Urun urun, int adet, String sayfa) {
        JPanel satir = yatay(6);
        JButton azalt = dugme("−",false);
        JButton artir = dugme("+",false);
        azalt.setToolTipText(adet==1 ? "Sepetten çıkar" : "Bir azalt");
        artir.setToolTipText("Bir artır");
        azalt.addActionListener(e -> adetDegistir(urun,adet-1,sayfa));
        artir.addActionListener(e -> adetDegistir(urun,adet+1,sayfa));
        artir.setEnabled(urun.aktifMi() && adet < Math.min(20,urun.getStok()));
        satir.add(azalt,BorderLayout.WEST);
        JLabel miktar = yazi(adet + " adet",14,Font.BOLD,ANA);
        miktar.setHorizontalAlignment(SwingConstants.CENTER);
        satir.add(miktar,BorderLayout.CENTER);
        satir.add(artir,BorderLayout.EAST);
        satir.setPreferredSize(new Dimension(168,40));
        satir.setMaximumSize(new Dimension(Integer.MAX_VALUE,40));
        return satir;
    }

    private void adetDegistir(Urun urun, int adet, String sayfa) {
        try {
            aktifHesap.sepetAdediAyarla(urun,adet);
            sayfaAc(sayfa);
        } catch (IllegalArgumentException | IllegalStateException hata) { hataGoster(hata); }
    }

    JPanel sepetSayfasi() {
        JPanel sayfa = sayfaIskeleti("Sepetim","Miktarları düzenleyin ve teslimat adresinizi girin.");
        if (aktifHesap.sepetBosMu()) {
            teslimAdresi = "";
            sayfa.add(kaydir(bosDurum("sepet","Sepetiniz boş","Mağazadan ürün ekleyerek başlayın.",
                git("Mağazaya git","magaza",true))),BorderLayout.CENTER);
            return sayfa;
        }
        JPanel alan = yatay(16);
        JPanel liste = dikeyAlan();
        for (SepetKalemi kalem : aktifHesap.getSepetKalemleri()) {
            JPanel satir = kart();
            satir.setLayout(new BorderLayout(12,0));
            Urun urun = kalem.getUrun();
            UrunGorseli resim = new UrunGorseli(urun.getId());
            resim.setPreferredSize(new Dimension(78,82));
            satir.add(resim,BorderLayout.WEST);
            JPanel bilgi = dikeyAlan();
            bilgi.add(yazi(urun.getAd(),17,Font.BOLD,LACIVERT));
            bilgi.add(Box.createVerticalStrut(6));
            bilgi.add(yazi(para(urun.getFiyat()) + " / adet",13,Font.PLAIN,SOLUK));
            bilgi.add(Box.createVerticalStrut(7));
            bilgi.add(yazi(para(kalem.getTutar()),15,Font.BOLD,ANA));
            satir.add(bilgi,BorderLayout.CENTER);
            JPanel eylem = dikeyAlan();
            eylem.add(adetSecici(urun,kalem.getAdet(),"sepet"));
            JButton kaldir = dugme("Sepetten çıkar",false);
            kaldir.setMaximumSize(new Dimension(168,36));
            kaldir.addActionListener(e -> adetDegistir(urun,0,"sepet"));
            eylem.add(Box.createVerticalStrut(6));
            eylem.add(kaldir);
            satir.add(eylem,BorderLayout.EAST);
            liste.add(satir);
            liste.add(Box.createVerticalStrut(10));
        }
        liste.add(git("Alışverişe devam et","magaza",false));
        JPanel kalemler = yatay(0);
        kalemler.add(liste,BorderLayout.NORTH);
        alan.add(kalemler,BorderLayout.CENTER);
        JPanel ozet = kart();
        ozet.setLayout(new BoxLayout(ozet,BoxLayout.Y_AXIS));
        ozet.add(yazi("Sipariş özeti",20,Font.BOLD,LACIVERT));
        ozet.add(Box.createVerticalStrut(21));
        ozetSatiri(ozet,"Ürünler",para(aktifHesap.getSepetUrunTutari()));
        Kutu kutu = aktifHesap.getSepetKutusu();
        if (kutu.siniriAsiyor()) {
            ozet.add(yazi("30 desi aşıldı. Adedi azaltın.",13,Font.BOLD,new Color(0xb73545)));
            ozet.add(Box.createVerticalStrut(10));
        } else {
            ozetSatiri(ozet,"Kutu",kutu.toString());
            ozetSatiri(ozet,"Kargo  ·  "+agirlik(aktifHesap.getSepetAgirligi()),para(sistem.sepetKargo(aktifHesap)));
            ozetSatiri(ozet,"Tahmini toplam",para(sistem.sepetToplam(aktifHesap)));
        }
        ozetSatiri(ozet,"Cüzdan bakiyesi",para(aktifHesap.getBakiye()));
        ozet.add(Box.createVerticalStrut(13));
        ozet.add(yazi("Teslimat adresi",14,Font.BOLD,LACIVERT));
        ozet.add(Box.createVerticalStrut(9));
        String gecerli = teslimAdresi.isBlank() ? aktifHesap.sepetAdresi() : teslimAdresi;
        JTextArea adres = new JTextArea(gecerli.isBlank() ? "Adres seçilmedi" : gecerli,3,18);
        adres.setLineWrap(true);
        adres.setWrapStyleWord(true);
        adres.setEditable(false);
        adres.setOpaque(false);
        adres.setForeground(SOLUK);
        adres.setFont(ArayuzStili.yazi(13,Font.PLAIN));
        adres.setAlignmentX(Component.LEFT_ALIGNMENT);
        adres.setMaximumSize(new Dimension(280,110));
        ozet.add(adres);
        JButton sec = dugme(gecerli.isBlank() ? "+  Adres ekle" : "Adres değiştir",false);
        sec.addActionListener(e -> {
            String yer = AdresFormu.sec(pencere,aktifHesap,gecerli);
            if (yer != null) {
                teslimAdresi = yer;
                sayfaAc("sepet");
            }
        });
        ozet.add(sec);
        ozet.add(Box.createVerticalStrut(16));
        JButton tamamla = dugme("Teslimat ve kupon  →",true);
        tamamla.setEnabled(!kutu.siniriAsiyor());
        tamamla.setMaximumSize(new Dimension(Integer.MAX_VALUE,43));
        tamamla.addActionListener(e -> sepettenSiparisVer());
        ozet.add(tamamla);
        JPanel yan = yatay(0);
        yan.add(ozet,BorderLayout.NORTH);
        yan.setPreferredSize(new Dimension(310,ozet.getPreferredSize().height));
        alan.add(yan,BorderLayout.EAST);
        sayfa.add(kaydir(alan),BorderLayout.CENTER);
        return sayfa;
    }

    private void ozetSatiri(JPanel panel,String ad,String deger) {
        JPanel satir = yatay(10);
        satir.add(yazi(ad,14,Font.PLAIN,SOLUK),BorderLayout.WEST);
        satir.add(yazi(deger,15,Font.BOLD,LACIVERT),BorderLayout.EAST);
        panel.add(satir);
        panel.add(Box.createVerticalStrut(12));
    }

    private void sepettenSiparisVer() {
        if (teslimAdresi.isBlank()) teslimAdresi = aktifHesap.sepetAdresi();
        if (teslimAdresi.isBlank()) {
            String yer = AdresFormu.sec(pencere,aktifHesap,"");
            if (yer == null) return;
            teslimAdresi = yer;
            sayfaAc("sepet");
        }
        PaketSecimi form = new PaketSecimi(sistem.fiyatlandirma(), aktifHesap.getSepetAgirligi(), aktifHesap.getSepetUrunTutari(),
            aktifHesap.getSepetKutusu(), aktifHesap);
        Paket paket = form.sec(pencere);
        if (paket == null) return;
        int indirim = sistem.yonetim().indirim(aktifHesap,form.kod(),aktifHesap.getSepetUrunTutari());
        int ucret = sistem.tarife().hesapla(aktifHesap.getSepetAgirligi(),paket);
        int toplam = aktifHesap.getSepetUrunTutari() + ucret - indirim;
        var ozet = new IslemFormu();
        ozet.bilgi("Alıcı",aktifHesap.getAd() + "  ·  " + aktifHesap.getTelefon());
        ozet.bilgi("Teslimat adresi",teslimAdresi);
        ozet.bilgi("Paket",paket.toString());
        ozet.bilgi("Ürünler",para(aktifHesap.getSepetUrunTutari()));
        ozet.bilgi("Kargo",para(ucret));
        ozet.bilgi("İndirim",para(indirim));
        ozet.ekle("Toplam",yazi(para(toplam),20,Font.BOLD,ANA));
        ozet.bilgi("Cüzdan",aktifHesap.bakiyeOzeti(toplam));
        if (!ozet.onay(pencere,"Sipariş özeti",para(toplam)+" öde ve sipariş ver")) return;
        try {
            sistem.sepettenSiparisOlustur(aktifHesap,teslimAdresi,paket,form.kod());
            teslimAdresi="";
            sayfaAc("siparisler");
        } catch (IllegalArgumentException | IllegalStateException hata) { hataGoster(hata); }
    }

    JPanel siparislerSayfasi() {
        JPanel sayfa = sayfaIskeleti("Siparişlerim", "Sipariş durumu ve uygulama içi bildirimler.");
        JPanel liste = dikeyAlan();

        boolean var = false;
        for (Siparis siparis : sistem.getSiparisler(aktifHesap).reversed()) {
            var = true;
            JPanel kart = kart();
            kart.setLayout(new BorderLayout(15, 0));
            JPanel bilgi = dikeyAlan();
            bilgi.add(yazi(siparis.getOzet() + "  ·  " + siparis.getNumara(), 17, Font.BOLD, LACIVERT));
            bilgi.add(Box.createVerticalStrut(7));
            bilgi.add(yazi(siparis.getDurum().getBaslik() + "  ·  " + siparis.getGenelToplam()
                + " TL", 13, Font.PLAIN, SOLUK));
            if (siparis.getTakipNumarasi() != null) {
                bilgi.add(Box.createVerticalStrut(5));
                bilgi.add(yazi("Takip no: " + siparis.getTakipNumarasi(), 13, Font.BOLD, ANA));
                JButton takip = dugme("Kargoyu takip et", true);
                takip.addActionListener(olay -> {
                    pencere.takipAc(siparis.getTakipNumarasi());
                });
                kart.add(islemler(takip), BorderLayout.EAST);
            }
            kart.add(bilgi, BorderLayout.CENTER);
            JButton tekrar = islem("Tekrar sepete ekle", "sepet", () -> { sistem.tekrarSepeteEkle(aktifHesap, siparis.getNumara()); teslimAdresi = ""; });
            JPanel eylem = islemler(tekrar);
            if ((siparis.getDurum() == SiparisDurumu.BEKLIYOR || siparis.getDurum() == SiparisDurumu.KABUL_EDILDI)
                    && sistem.iptalOlur(siparis.getTakipNumarasi())) eylem.add(iptal(siparis.getNumara(),"siparisler"));
            bilgi.add(yazi(siparis.getPaket() + "  ·  İndirim " + para(siparis.getIndirim()),13,Font.PLAIN,SOLUK));
            kart.add(eylem,BorderLayout.SOUTH);
            kart.setMaximumSize(new Dimension(1500, 185));
            liste.add(kart);
            liste.add(Box.createVerticalStrut(12));
        }
        if (!var) {
            liste.add(bosDurum("siparisler","Henüz siparişiniz yok","İlk siparişinizi mağazadan verebilirsiniz.",git("Mağazaya git","magaza",true)));
        }
        liste.add(Box.createVerticalStrut(24));
        int yeni = sistem.okunmamisBildirimSayisi(aktifHesap);
        if (yeni > 0) liste.add(git("Bildirimleri aç  (" + yeni + ")", "bildirimler", false));
        sayfa.add(kaydir(liste), BorderLayout.CENTER);
        return sayfa;
    }

    JPanel iadelerSayfasi() {
        JPanel sayfa = sayfaIskeleti("İadelerim", "Teslim edilen mağaza siparişleri için iade talebi.");
        JPanel liste = dikeyAlan();
        liste.add(yazi("İade talepleri", 19, Font.BOLD, LACIVERT));
        liste.add(Box.createVerticalStrut(12));
        List<IadeTalebi> iadeler = sistem.getIadeler(aktifHesap);
        if (iadeler.isEmpty()) liste.add(bosDurum("iadeler","Henüz iade talebiniz yok","Teslim aldığınız siparişlerin iadesini buradan başlatabilirsiniz.",null));
        for (var i : iadeler.reversed()) {
            String qr = i.alimQr(aktifHesap);
            String detay = i.getDurum().getBaslik() + " · " + para(i.getIadeTutari());
            var tuslar = new java.util.ArrayList<JButton>();
            if (qr != null) {
                detay += " · " + i.kurye().ad() + "\n" + sistem.iadeAdresi(i.getSiparis());
                var goster = dugme("İade QR’ını göster",true);
                goster.addActionListener(e -> Pencere.bilgi(pencere,new Object[]{
                    i.ozet(), new javax.swing.JLabel(new javax.swing.ImageIcon(new TakipKaresi(qr,true).resim())),
                    "Paketi verirken yalnızca " + i.kurye().ad() + " ile paylaşın."},
                    i.getNumara()+" · Evden alım",javax.swing.JOptionPane.PLAIN_MESSAGE));
                tuslar.add(goster);
            } else if (i.getTakipNumarasi()!=null) {
                var takip=dugme("Dönüşü takip et",false);
                takip.addActionListener(e -> pencere.takipAc(i.getTakipNumarasi()));
                tuslar.add(takip);
            }
            simgeliSatir(liste,"iadeler",i.getNumara()+" · "+i.ozet(),detay,tuslar.toArray(JButton[]::new));
        }
        baslikEkle(liste,"Teslim edilmiş siparişler");
        for (var s : sistem.getSiparisler(aktifHesap).reversed()) {
            if (s.getTakipNumarasi()==null || sistem.kargoBul(s.getTakipNumarasi()).getDurum()!=KargoDurumu.TESLIM_EDILDI) continue;
            var secimler = IadeSecimi.liste(sistem,s);
            String baslik = s.getNumara()+" · "+s.getOzet();
            if (secimler.isEmpty()) satirEkle(liste,baslik,"İadeye uygun ürün yok.");
            else {
                var iste = dugme("İade iste",true);
                iste.addActionListener(e -> iadeFormu(secimler));
                satirEkle(liste,baslik,"Son iade tarihi · "+secimler.getFirst().tarih(),iste);
            }
        }
        sayfa.add(kaydir(liste), BorderLayout.CENTER);
        return sayfa;
    }

    void iadeFormu(List<IadeSecimi> secimler) {
        var secim = secimler.size()==1 ? secimler.getFirst() : (IadeSecimi) Pencere.sec(pencere,
            "Sipariş, ürün ve adet seçin","İade edilecek ürün",secimler.toArray(),secimler.getFirst(),"Devam et");
        if (secim == null) return;
        var siparis = secim.siparis();
        JComboBox<String> neden = new JComboBox<>(new String[]{
            "Hasarlı ürün", "Yanlış ürün", "Beklentiyi karşılamadı", "Diğer"
        });
        var form = new IslemFormu();
        form.bilgi("İade edilecek",secim.ozet());
        form.bilgi("Alım adresi",sistem.iadeAdresi(siparis));
        form.bilgi("Son iade tarihi",secim.tarih());
        form.ekle("İade nedeni",neden);
        form.bilgi("İade tamamlandığında",para(secim.tutar()) + " cüzdanınıza yatırılacak.");
        if (!form.onay(pencere,"İade talebi","Talep oluştur")) return;
        String secilenNeden = (String) neden.getSelectedItem();
        if (neden.getSelectedIndex() == 3) {
            secilenNeden = Pencere.sor(pencere,"İade nedenini yazın:","İade talebi","","Talep oluştur");
            if (secilenNeden == null) return;
        }
        try {
            IadeTalebi talep = sistem.iadeTalebiOlustur(aktifHesap, siparis.getNumara(), secim.kod(), secilenNeden);
            Pencere.bilgi(pencere,talep.getNumara() + " oluşturuldu. Görevli onayı bekleniyor.","İade talebi oluşturuldu",javax.swing.JOptionPane.INFORMATION_MESSAGE);
            sayfaAc("iadeler");
        } catch (IllegalArgumentException | IllegalStateException hata) { hataGoster(hata); }
    }

}
