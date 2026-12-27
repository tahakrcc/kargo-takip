import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;

final class HesapSayfalari extends Sayfa {
    HesapSayfalari(UygulamaPenceresi pencere) {
        super(pencere);
    }

    private boolean kodGonderiliyor;

    private void telefonAyari(JButton dugme) {
        if (aktifHesap.telefonBagli()) {
            if (JOptionPane.showConfirmDialog(pencere, "Telefonunuza kurye uyarıları gönderilmesini durdurmak istiyor musunuz?",
                    "Telefon bağlantısı", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                aktifHesap.telefonAyir();
                sayfaAc("bildirimler");
            }
            return;
        }
        if (kodGonderiliyor) return;
        var esleme = new TelefonBildirimi.Eslestirme(aktifHesap);
        var konu = new JTextField(esleme.konu());
        konu.setEditable(false);
        konu.setFont(new Font(Font.MONOSPACED, Font.BOLD, 17));
        konu.setForeground(ANA);
        var aciklama = new Object[]{
            "1. Telefonunuza ntfy uygulamasını yükleyin ve bildirimlere izin verin.",
            "2. ntfy.sh üzerinde aşağıdaki konuya abone olun. Konuyu gizli tutun.",
            konu,
            "3. Kodu gönderin ve telefonunuza gelen altı haneyi girin.",
            "ntfy.sh yalnızca bu konuyu, eşleştirme kodunu ve sıra mesajlarını alır."
        };
        if (JOptionPane.showOptionDialog(pencere, aciklama, "Telefonu bağla", JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE, null, new String[]{"Kodu gönder", "Vazgeç"}, "Kodu gönder") != 0) return;
        kodGonderiliyor = true;
        dugme.setEnabled(false);
        dugme.setText("Kod gönderiliyor…");
        new javax.swing.SwingWorker<Void, Void>() {
            protected Void doInBackground() throws Exception {
                esleme.kodGonder(new TelefonBildirimi.Ntfy());
                return null;
            }
            protected void done() {
                kodGonderiliyor = false;
                if (!pencere.isShowing()) return;
                try {
                    get();
                    for (int i = 3; i > 0; i--) {
                        String kod = JOptionPane.showInputDialog(pencere,
                            i == 3 ? "ntfy bildirimindeki 6 haneli kodu girin. Kod 5 dakika geçerli."
                                : "Kod eşleşmedi. Kalan deneme hakkı " + i, "Telefonu doğrula", JOptionPane.PLAIN_MESSAGE);
                        if (kod == null) return;
                        if (esleme.dogrula(kod)) return;
                    }
                    JOptionPane.showMessageDialog(pencere, "Kod doğrulanamadı. Yeniden eşleştirin.");
                } catch (java.util.concurrent.ExecutionException hata) {
                    JOptionPane.showMessageDialog(pencere,
                        "Kod gönderilemedi. İnternet bağlantınızı kontrol edip yeniden deneyin.");
                } catch (InterruptedException hata) {
                    Thread.currentThread().interrupt();
                } finally {
                    if ("bildirimler".equals(pencere.acikSayfa())) sayfaAc("bildirimler");
                    else pencere.kaydet();
                }
            }
        }.execute();
    }

    JPanel bildirimlerSayfasi() {
        JPanel sayfa = sayfaIskeleti("Bildirimlerim", sistem.okunmamisBildirimSayisi(aktifHesap) + " okunmamış bildirim");
        JPanel liste = dikeyAlan();
        boolean bagli = aktifHesap.telefonBagli();
        boolean sunum = SunumSaati.aktif() || pencere.geciciOturum();
        JButton telefon = dugme(kodGonderiliyor ? "Kod gönderiliyor…" : bagli ? "Bağlantıyı kes" : "Telefonu bağla", !bagli);
        telefon.setEnabled(!sunum && !kodGonderiliyor);
        telefon.addActionListener(e -> telefonAyari(telefon));
        liste.add(bosDurum("bildirimler", bagli ? "Telefon bildirimleri açık" : "Telefon bildirimleri",
            sunum ? "Telefon eşleştirmek için normal oturum açın."
                : "Önünüzde 3 teslimat kaldığında ve sıra size geldiğinde ntfy ile haber alın.", telefon));
        liste.add(Box.createVerticalStrut(14));
        JButton tumu = dugme("Tümünü okundu işaretle", false);
        tumu.setEnabled(sistem.okunmamisBildirimSayisi(aktifHesap)>0);
        tumu.addActionListener(olay -> { sistem.tumBildirimleriOku(aktifHesap); sayfaAc("bildirimler"); });
        liste.add(tumu);
        liste.add(Box.createVerticalStrut(15));
        List<Bildirim> bildirimler = sistem.bildirimleriGetir(aktifHesap);
        if (bildirimler.isEmpty()) {
            liste.add(bosDurum("bildirimler","Henüz bildirim yok","Sipariş ve teslimat güncellemeleri burada görünecek.",null));
        }
        for (int i = bildirimler.size() - 1; i >= 0; i--) {
            Bildirim bildirim = bildirimler.get(i);
            JPanel kart = kart();
            kart.setLayout(new BorderLayout(10,0));
            if (bildirim.oncekiTeslimat() != null) {
                kart.add(new Rozet("kurye",bildirim.okunduMu() ? SOLUK : ANA),BorderLayout.WEST);
            }
            JTextArea mesaj = new JTextArea((bildirim.okunduMu() ? "" : "●  ") + bildirim.getMesaj());
            mesaj.setEditable(false);
            mesaj.setOpaque(false);
            mesaj.setLineWrap(true);
            mesaj.setWrapStyleWord(true);
            mesaj.setFont(ArayuzStili.yazi(14,bildirim.okunduMu() ? Font.PLAIN : Font.BOLD));
            mesaj.setForeground(bildirim.oncekiTeslimat() != null && !bildirim.okunduMu()
                ? ArayuzStili.YESIL : LACIVERT);
            int metinEni = bildirim.oncekiTeslimat() == null ? 470 : 400;
            mesaj.setSize(metinEni,Short.MAX_VALUE);
            mesaj.setPreferredSize(new Dimension(metinEni,Math.max(40,mesaj.getPreferredSize().height)));
            kart.add(mesaj,BorderLayout.CENTER);
            JPanel sag = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
            sag.setOpaque(false);
            sag.add(yazi(bildirim.getZaman(), 11, Font.PLAIN, SOLUK));
            String no = sistem.bildirimTakipNo(aktifHesap,bildirim);
            if (no != null) {
                JButton takip = dugme("Takip",false);
                takip.addActionListener(e -> {
                    pencere.takipAc(no);
                });
                sag.add(takip);
            }
            if (!bildirim.okunduMu()) {
                JButton oku = dugme("Okundu", false);
                int sira = i + 1;
                oku.addActionListener(olay -> { sistem.bildirimiOku(aktifHesap, sira); sayfaAc("bildirimler"); });
                sag.add(oku);
            }
            kart.add(sag, BorderLayout.EAST);

            liste.add(kart);
            liste.add(Box.createVerticalStrut(8));
        }
        sayfa.add(kaydir(liste), BorderLayout.CENTER);
        return sayfa;
    }

    JPanel cuzdanSayfasi() {
        JPanel sayfa = sayfaIskeleti("Cüzdanım", "Demo bakiye ve para hareketleri.");
        JPanel liste = dikeyAlan();
        JPanel bakiye = kart();
        bakiye.setBackground(LACIVERT);
        bakiye.setLayout(new BorderLayout(10,10));
        bakiye.add(yazi("KULLANILABİLİR BAKİYE",12,Font.BOLD,ArayuzStili.MENU),BorderLayout.NORTH);
        bakiye.add(yazi(para(aktifHesap.getBakiye()),30,Font.BOLD,Color.WHITE),BorderLayout.CENTER);
        bakiye.add(git("Mağazaya git","magaza",true),BorderLayout.EAST);
        liste.add(bakiye);
        liste.add(Box.createVerticalStrut(20));
        liste.add(yazi("Hareketler", 18, Font.BOLD, LACIVERT));
        liste.add(Box.createVerticalStrut(12));
        for (ParaHareketi hareket : aktifHesap.getParaHareketleri().reversed()) {
            JPanel satir = kart();
            satir.setLayout(new BorderLayout());
            satir.add(yazi(hareket.getAciklama() + "  ·  " + hareket.getZaman(), 13, Font.PLAIN, LACIVERT), BorderLayout.CENTER);
            satir.add(yazi((hareket.getTutar() > 0 ? "+" : "") + para(hareket.getTutar()),
                14, Font.BOLD, hareket.getTutar() > 0 ? new Color(26, 138, 91) : LACIVERT), BorderLayout.EAST);
            satir.setMaximumSize(new Dimension(1500, 70));
            liste.add(satir);
            liste.add(Box.createVerticalStrut(8));
        }
        sayfa.add(kaydir(liste), BorderLayout.CENTER);
        return sayfa;
    }

    JPanel profilSayfasi() {
        JPanel sayfa = sayfaIskeleti("Hesabım","İletişim bilgileri ve kayıtlı teslimat adresleri");
        JPanel liste = dikeyAlan();
        Hesap h = aktifHesap;
        simgeliSatir(liste,"profil",h.getAd(),"@" + h.getKullaniciAdi() + "   ·   " + h.getTelefon(),
            islem("Profili düzenle","profil",() -> {
                IslemFormu form = new IslemFormu();
                var ad = form.metin("Ad soyad",h.getAd());
                var tel = form.metin("Telefon",h.getTelefon());
                JPasswordField eski = new JPasswordField(), yeni = new JPasswordField();
                form.ekle("Mevcut parola",eski);
                form.ekle("Yeni parola (isteğe bağlı)",yeni);
                if (form.onay(pencere,"Profili düzenle")) hesapServisi.profilGuncelle(h,new String(eski.getPassword()),
                    ad.getText(),tel.getText(),new String(yeni.getPassword()),sistem);
            }));
        baslikEkle(liste,"Adreslerim",islem("+  Adres ekle","profil",() -> {
            String adres = AdresFormu.sor(pencere,"");
            if (adres != null) h.adresEkle(adres);
        }));
        int sira = 1;
        for (String adres : h.getAdresler()) simgeliSatir(liste,"takip",Sube.adresten(adres).il()+"  /  " + sira++
                + (adres.equals(h.varsayilanAdres()) ? "  ·  Varsayılan" : ""),adres,
            islem("Varsayılan yap","profil",() -> { h.varsayilanSec(adres); pencere.adresGuncelle(null, ""); }),
            islem("Düzenle","profil",() -> {
                String yeni = AdresFormu.sor(pencere,adres);
                if (yeni != null && !adres.equals(yeni.strip())) {
                    boolean secili = adres.equals(h.varsayilanAdres());
                    h.adresEkle(yeni);
                    if (secili) h.varsayilanSec(yeni);
                    pencere.adresGuncelle(adres, yeni);
                    h.adresSil(adres);
                }
            }),islem("Sil","profil",() -> {
                if (JOptionPane.showConfirmDialog(pencere,"Adres silinsin mi?","Adreslerim",JOptionPane.YES_NO_OPTION)
                        == JOptionPane.YES_OPTION) {
                    h.adresSil(adres);
                    pencere.adresGuncelle(adres, "");
                }
            }));
        if (h.getAdresler().isEmpty()) satirEkle(liste,"Henüz kayıtlı adres yok","Eklediğiniz adresleri sepetinizden seçebilirsiniz.");
        baslikEkle(liste,"Favorilerim",git("Mağazaya git","magaza",false));
        if(h.getFavoriler().isEmpty()) liste.add(bosDurum("magaza","Henüz favori ürün yok",
            "Mağazada yıldızla işaretlediğiniz ürünler burada görünür.",null));
        for (Urun u : h.getFavoriler()) simgeliSatir(liste,"envanter",u.getAd(),u.aktifMi() ? para(u.getFiyat()) : "Satışa kapalı",
            islem("Kaldır","profil",() -> h.favoriDegistir(u)),islem("Sepete ekle","sepet",() -> h.sepeteEkle(u,1)));
        sayfa.add(kaydir(liste));
        return sayfa;
    }

    JPanel destekSayfasi() {
        boolean musteri = aktifHesap.getRol() == HesapRolu.MUSTERI;
        JPanel sayfa = sayfaIskeleti("Destek merkezi",musteri ? "Yanıtlar bildirimlerinize de gelir." : "Müşteri mesajları ve yanıtları");
        JPanel liste = dikeyAlan();
        Yonetim y = sistem.yonetim();
        if (musteri) baslikEkle(liste,"Taleplerim",islem("+  Talep oluştur","destek",() -> {
            IslemFormu form = new IslemFormu();
            JComboBox<Object> siparisler = new JComboBox<>();
            siparisler.addItem("Genel destek");
            sistem.getSiparisler(aktifHesap).reversed().forEach(siparisler::addItem);
            siparisler.setPreferredSize(new Dimension(300,32));
            form.ekle("İlgili sipariş",siparisler);
            var mesaj = form.metin("Mesajınız","");
            if (form.onay(pencere,"Yeni talep")) y.talepAc(aktifHesap,
                siparisler.getSelectedItem() instanceof Siparis s ? s : null,mesaj.getText());
        }));
        var talepler = y.talepler(aktifHesap);
        if (talepler.isEmpty()) satirEkle(liste,"Henüz bir talep yok","");
        for (DestekTalebi t : talepler) {
            if (musteri || !t.acikMi()) simgeliSatir(liste,"destek",t.acikMi() ? "Yanıt bekleniyor" : "Yanıtlandı",t.toString());
            else simgeliSatir(liste,"destek","Yeni talep",t.toString(),islem("Yanıtla","destek",() -> {
                String mesaj = JOptionPane.showInputDialog(pencere,"Müşteriye yanıtınız");
                if (mesaj != null) sistem.yanitla(aktifHesap,t,mesaj);
            }));
        }
        sayfa.add(kaydir(liste));
        return sayfa;
    }

}
