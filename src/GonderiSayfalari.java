import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;
import java.util.Map;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

final class GonderiSayfalari extends Sayfa {
    GonderiSayfalari(UygulamaPenceresi pencere) {
        super(pencere);
    }

    JPanel envanterSayfasi() {
        JPanel sayfa = sayfaIskeleti("Envanterim", "Ürün gönderin veya teslimden itibaren 14 gün içinde iade isteyin.");
        JPanel liste = dikeyAlan();
        Map<Urun, Integer> urunler = aktifHesap.getEnvanterUrunleri();
        var iadeler = sistem.getSiparisler(aktifHesap).reversed().stream()
            .flatMap(s -> IadeSecimi.liste(sistem,s).stream()).filter(o -> o.kalemler().size()==1).toList();
        if (urunler.isEmpty()) liste.add(bosDurum("envanter","Envanteriniz boş","Teslim aldığınız ürünler burada görünecek.",git("Siparişlerim","siparisler",true)));
        for (Map.Entry<Urun, Integer> kayit : urunler.entrySet()) {
            JPanel satir = kart();
            satir.setLayout(new BorderLayout());
            Urun urun = kayit.getKey();
            satir.add(yazi(urun.getAd() + "  ·  " + kayit.getValue() + " adet  ·  "
                + urun.getAgirlikKg() + " kg/adet", 15, Font.BOLD, LACIVERT), BorderLayout.CENTER);
            JButton gonder = dugme("Kargo gönder", true);
            gonder.addActionListener(olay -> gonderiFormu(urun));
            var uygun = iadeler.stream().filter(o -> o.kalemler().getFirst().getUrun()==urun).toList();
            var iade = dugme("İade iste",false);
            iade.addActionListener(e -> pencere.iadeFormu(uygun));
            satir.add(uygun.isEmpty() ? gonder : islemler(iade,gonder), BorderLayout.EAST);
            satir.setMaximumSize(new Dimension(1500, 86));
            liste.add(satir);
            liste.add(Box.createVerticalStrut(10));
        }
        sayfa.add(kaydir(liste), BorderLayout.CENTER);
        return sayfa;
    }

    private void gonderiFormu(Urun urun) {
        int sinir = aktifHesap.gonderilebilirAdet(urun);
        if (sinir == 0) {
            Pencere.uyari(pencere,"Ürün paket sınırını aşıyor.");
            return;
        }
        IslemFormu form = new IslemFormu();
        var adet = form.sayi("Adet  ·  En fazla " + sinir,1,1,sinir);
        JTextField ad = form.metin("Alıcının kullanıcı adı","");
        JComboBox<String> odeme = new JComboBox<>(new String[]{"Ben ödeyeceğim","Alıcı ödeyecek"});
        form.ekle("Kargo ücreti",odeme);
        while (form.onay(pencere,urun.getAd() + "  ·  Adresi alıcı seçecek","Alıcıyı kontrol et")) {
            try {
                Hesap alici = hesapServisi.musteriBul(ad.getText());
                if (alici == aktifHesap) throw new IllegalArgumentException("Kendinize kargo gönderemezsiniz.");
                if (!Pencere.onay(pencere,alici.iletisimOzeti(),"Alıcı doğru mu?","Alıcıyı doğrula")) continue;
                int miktar = (int) adet.getValue();
                boolean ben = odeme.getSelectedIndex() == 0;
                OdemeTipi tip = ben ? OdemeTipi.GONDERICI : OdemeTipi.ALICI;
                double kg = urun.getAgirlikKg() * miktar;
                Kutu kutu = urun.getKutu().cogalt(miktar);
                Paket paket = new PaketSecimi(sistem.fiyatlandirma(),kg,0,kutu,ben ? aktifHesap : null).sec(pencere);
                if (paket == null) continue;
                int ucret = sistem.tarife().hesapla(kg,paket);
                String ozet = urun.getAd() + " × " + miktar + " → " + alici.iletisimOzeti()
                    + "\nAdresi alıcı onaylayacak.\n" + paket + "\nKargo ücreti  " + ucret + " TL  ·  " + tip.getBaslik()
                    + (ben ? "\n" + aktifHesap.bakiyeOzeti(ucret) : "");
                if (!Pencere.onay(pencere,ozet,"Gönderiyi onayla","Gönderiyi onayla")) return;
                sistem.gonderiTalebiOlustur(aktifHesap,alici,urun,miktar,"",tip,paket);
                sayfaAc("gonderiler");
                return;
            } catch (IllegalArgumentException | IllegalStateException hata) { hataGoster(hata); }
        }
    }

    JPanel gonderilerSayfasi() {
        JPanel sayfa = sayfaIskeleti("Gönderilerim", "Gönderilen ve gelen kargolar, alıcı onayı.");
        JPanel liste = dikeyAlan();
        List<GonderiTalebi> gonderiler = sistem.getGonderiler(aktifHesap);
        if (gonderiler.isEmpty()) liste.add(bosDurum("gonderiler","Henüz gönderiniz yok","Envanterden bir ürün seçerek kargo gönderebilirsiniz.",git("Envanterim","envanter",true)));
        for (GonderiTalebi talep : gonderiler) {
            JPanel satir = kart();
            satir.setLayout(new BorderLayout(12, 0));
            JPanel bilgi = dikeyAlan();
            String yon = talep.getGonderici() == aktifHesap ? "Gönderilen" : "Gelen";
            bilgi.add(yazi(talep.getNumara() + "  ·  " + yon + "  ·  " + talep.getUrunAdi()
                + " x" + talep.getAdet(), 15, Font.BOLD, LACIVERT));
            bilgi.add(Box.createVerticalStrut(5));
            bilgi.add(yazi(talep.getDurum().getBaslik() + "  ·  " + talep.getOdemeTipi().getBaslik()
                + "  ·  " + talep.getUcret() + " TL", 12, Font.PLAIN, SOLUK));
            if (talep.getAlici() == aktifHesap && !talep.getAdres().isBlank())
                bilgi.add(yazi(talep.getAdres(),12,Font.PLAIN,SOLUK));
            if (talep.getTakipNumarasi() != null) {
                bilgi.add(yazi("Takip no: " + talep.getTakipNumarasi(), 12, Font.PLAIN, ANA));
                JButton takip = dugme("Kargoyu takip et",true);
                takip.addActionListener(e -> {
                    pencere.takipAc(talep.getTakipNumarasi());
                });
                satir.add(islemler(takip),BorderLayout.EAST);
            }
            satir.add(bilgi, BorderLayout.CENTER);
            if (talep.getAlici() == aktifHesap && talep.getDurum() == GonderiDurumu.ALICI_ONAYI) {
                JPanel islemler = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
                islemler.setOpaque(false);
                JButton reddet = dugme("Reddet", false);
                reddet.addActionListener(olay -> {
                    try {
                        if (!Pencere.onay(pencere,talep.getNumara() + " numaralı gönderiyi reddetmek istiyor musunuz?","Gönderi reddi","Gönderiyi reddet")) return;
                        sistem.aliciReddet(aktifHesap, talep.getNumara());
                        sayfaAc("gonderiler");
                    } catch (IllegalArgumentException | IllegalStateException hata) { hataGoster(hata); }
                });
                JButton onayla = dugme("Adres seç ve incele", true);
                onayla.addActionListener(olay -> {
                    try {
                        String yer = AdresFormu.sec(pencere,aktifHesap,aktifHesap.varsayilanAdres());
                        if (yer == null) return;
                        if (talep.getOdemeTipi() == OdemeTipi.ALICI && talep.getUcret() > aktifHesap.getBakiye()) {
                            Pencere.bilgi(pencere,talep.onayOzeti(yer),"Yetersiz bakiye",JOptionPane.WARNING_MESSAGE);
                            return;
                        }
                        String soru = talep.getOdemeTipi() == OdemeTipi.ALICI ? "Onaylayıp ödemek istiyor musunuz?" : "Gönderiyi onaylıyor musunuz?";
                        if (!Pencere.onay(pencere,talep.onayOzeti(yer),soru,talep.getOdemeTipi() == OdemeTipi.ALICI ? "Onayla ve öde" : "Gönderiyi onayla")) return;
                        sistem.aliciOnayla(aktifHesap,talep.getNumara(),yer);
                        sayfaAc("gonderiler");
                    } catch (IllegalArgumentException | IllegalStateException hata) { hataGoster(hata); }
                });
                islemler.add(reddet);
                islemler.add(onayla);
                satir.add(islemler, BorderLayout.EAST);
            }
            bilgi.add(yazi(talep.getPaket().toString(),12,Font.PLAIN,SOLUK));
            if (talep.getGonderici() == aktifHesap && talep.getDurum() != GonderiDurumu.REDDEDILDI
                    && talep.getDurum() != GonderiDurumu.IPTAL && sistem.iptalOlur(talep.getTakipNumarasi()))
                satir.add(islemler(iptal(talep.getNumara(),"gonderiler")),BorderLayout.SOUTH);
            satir.setMaximumSize(new Dimension(1500, 170));
            liste.add(satir);
            liste.add(Box.createVerticalStrut(10));
        }
        sayfa.add(kaydir(liste), BorderLayout.CENTER);
        return sayfa;
    }

}
