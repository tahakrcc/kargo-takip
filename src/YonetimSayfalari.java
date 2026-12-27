import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

final class YonetimSayfalari extends Sayfa {
    YonetimSayfalari(UygulamaPenceresi pencere) {
        super(pencere);
    }

    private int donem;
    private void kuryeHesabiAc(Kurye k) {
        IslemFormu form = new IslemFormu();
        var ad = form.metin("Kullanıcı adı","");
        var tel = form.metin("Telefon","");
        JPasswordField parola = new JPasswordField(18);
        form.ekle("Parola",parola);
        if (form.onay(pencere,k.ad() + "  ·  Kurye hesabı"))
            hesapServisi.kuryeHesabiAc(aktifHesap,sistem,k,ad.getText(),new String(parola.getPassword()),tel.getText());
    }

    JPanel kullanicilarSayfasi() {
        JPanel sayfa = sayfaIskeleti("Kullanıcılar", "Müşteri ve görevli hesaplarını yönetin.");
        JPanel liste = dikeyAlan();
        JButton yeni = dugme("Yeni kullanıcı oluştur", true);
        yeni.setMaximumSize(new Dimension(240, 43));
        yeni.addActionListener(olay -> kullaniciFormu());
        liste.add(yeni);
        liste.add(Box.createVerticalStrut(20));
        for (Hesap hesap : hesapServisi.hesaplariGetir(aktifHesap)) {
            JPanel kart = kart();
            kart.setLayout(new BorderLayout());
            kart.add(yazi(hesap.getAd() + "  ·  @" + hesap.getKullaniciAdi(),
                15, Font.BOLD, LACIVERT), BorderLayout.WEST);
            if (hesap.getRol() == HesapRolu.MUSTERI) {
                JButton yukle = dugme("Bakiye yükle", false);
                yukle.addActionListener(olay -> {
                    String metin = JOptionPane.showInputDialog(pencere,
                        hesap.getAd() + " için yüklenecek demo tutar (TL):", "500");
                    if (metin == null) return;
                    try {
                        hesapServisi.bakiyeYukle(aktifHesap, hesap.getKullaniciAdi(), Integer.parseInt(metin.trim()));
                        sistem.yonetim().kaydet(aktifHesap.getAd(),hesap.getKullaniciAdi() + " hesabına " + metin.trim() + " TL yüklendi");
                        sayfaAc("kullanicilar");
                    } catch (IllegalArgumentException | IllegalStateException hata) { hataGoster(hata); }
                });
                kart.add(yukle, BorderLayout.EAST);
            } else {
                kart.add(yazi(hesap.getRol().getBaslik(), 12, Font.PLAIN, SOLUK), BorderLayout.EAST);
            }
            kart.setMaximumSize(new Dimension(1500, 82));
            liste.add(kart);
            liste.add(Box.createVerticalStrut(10));
        }
        sayfa.add(kaydir(liste), BorderLayout.CENTER);
        return sayfa;
    }

    private void kullaniciFormu() {
        JTextField ad = new JTextField(20);
        JTextField kullaniciAdi = new JTextField(20);
        JTextField telefon = new JTextField(20);
        JPasswordField parola = new JPasswordField(20);
        JComboBox<String> rol = new JComboBox<>(new String[]{"Müşteri", "Görevli"});
        JPanel form = new JPanel(new GridLayout(10, 1, 0, 4));
        form.add(new JLabel("Ad soyad"));
        form.add(ad);
        form.add(new JLabel("Kullanıcı adı"));
        form.add(kullaniciAdi);
        form.add(new JLabel("Telefon (05xxxxxxxxx)"));
        form.add(telefon);
        form.add(new JLabel("Parola (en az 4 karakter)"));
        form.add(parola);
        form.add(new JLabel("Rol"));
        form.add(rol);
        int secim = JOptionPane.showConfirmDialog(pencere, form, "Yeni kullanıcı",
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (secim != JOptionPane.OK_OPTION) return;
        try {
            HesapRolu secilenRol = rol.getSelectedIndex() == 0 ? HesapRolu.MUSTERI : HesapRolu.GOREVLI;
            hesapServisi.kullaniciOlustur(aktifHesap, kullaniciAdi.getText(),
                new String(parola.getPassword()), ad.getText(), telefon.getText(), secilenRol);
            sistem.yonetim().kaydet(aktifHesap.getAd(),kullaniciAdi.getText().strip() + " hesabı oluşturuldu");
            sayfaAc("kullanicilar");
        } catch (IllegalArgumentException hata) {
            hataGoster(hata);
        }
    }

    JPanel isletmeSayfasi() {
        Hesap h = aktifHesap;
        Yonetim y = sistem.yonetim();
        JPanel sayfa = sayfaIskeleti("İşletme","Mağaza, teslimat ücretleri ve dağıtım ekibi");
        JPanel liste = dikeyAlan();
        Tarife t = sistem.tarife();
        simgeliSatir(liste,"cuzdan","Kargo tarifesi",t.taban()+" TL taban  ·  "+t.birim()+" TL/kg veya desi  ·  Ekspres +"+t.ekspres()
            +" TL  ·  Aynı gün +"+t.ayniGun()+" TL  ·  Kırılabilir +"+t.hassas()+" TL",islem("Ücretleri düzenle","isletme",() -> {
                IslemFormu f = new IslemFormu();
                var a = f.sayi("Taban (TL)",t.taban(),1,10000);
                var b = f.sayi("Kg / desi",t.birim(),1,10000);
                var c = f.sayi("Ekspres farkı",t.ekspres(),1,10000);
                var d = f.sayi("Aynı gün farkı",t.ayniGun(),1,10000);
                var e = f.sayi("Kırılabilir farkı",t.hassas(),1,10000);
                if (f.onay(pencere,"Yeni tarife")) y.tarifeDegistir(h,new Tarife((int)a.getValue(),(int)b.getValue(),
                    (int)c.getValue(),(int)d.getValue(),(int)e.getValue()));
            }));
        String kuponlar = y.kuponlar(h).entrySet().stream().map(e -> e.getKey() + "  %" + e.getValue() + "  ·  " + y.kuponHedefi(h,e.getKey()))
            .collect(java.util.stream.Collectors.joining("     ·     "));
        simgeliSatir(liste,"kupon","İndirim kuponları",kuponlar.isEmpty() ? "Aktif kupon yok" : kuponlar,islem("Kupon yönet","isletme",() -> {
            IslemFormu f = new IslemFormu();
            var kod = f.metin("Kupon kodu","");
            var oran = f.sayi("İndirim % (0 kaldırır)",10,0,100);
            JComboBox<String> hedef = new JComboBox<>();
            hedef.addItem("Herkes");
            hesapServisi.musteriler(h).forEach(hedef::addItem);
            f.ekle("Kullanabilecek müşteri",hedef);
            if (f.onay(pencere,"Kupon ekle veya güncelle")) y.kuponAyarla(h,kod.getText(),(int)oran.getValue(),
                hedef.getSelectedIndex() == 0 ? null : hesapServisi.musteriBul((String)hedef.getSelectedItem()));
        }));
        baslikEkle(liste,"Ürünler",islem("+  Ürün ekle","isletme",() -> urunFormu(null)));
        for (Urun u : sistem.katalog(h)) simgeliSatir(liste,"envanter",u.getAd(),para(u.getFiyat())+"    ·    Stok "+u.getStok()+"    ·    "
            + (u.aktifMi() ? "Satışta" : "Arşiv"),islem("Düzenle","isletme",() -> urunFormu(u)));
        baslikEkle(liste,"Dağıtım ekibi",islem("+  Kurye ekle","isletme",() -> kuryeFormu(null)));
        for (Kurye k : y.ekip(h)) {
            Hesap hesap = hesapServisi.kuryeHesabi(k);
            JButton duzenle = islem("Düzenle","isletme",() -> kuryeFormu(k));
            JButton kaldir = islem("Kaldır","isletme",() -> {
                if (JOptionPane.showConfirmDialog(pencere,"Kurye ve araç ekipten çıkarılsın mı?","Dağıtım ekibi",
                    JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION) hesapServisi.ekipDuzenle(h,sistem,k,null);
            });
            String alt = k.arac() + "   ·   " + k.plaka();
            if (hesap == null) simgeliSatir(liste,"kurye",k.ad(),alt,islem("Hesap aç","isletme",()->kuryeHesabiAc(k)),duzenle,kaldir);
            else simgeliSatir(liste,"kurye",k.ad(),alt + "   ·   @" + hesap.getKullaniciAdi(),duzenle,kaldir);
        }
        sayfa.add(kaydir(liste));
        return sayfa;
    }

    private void urunFormu(Urun u) {
        IslemFormu f = new IslemFormu();
        var ad = f.metin("Ürün adı",u == null ? "" : u.getAd());
        var metin = f.metin("Açıklama",u == null ? "" : u.getAciklama());
        var kg = f.metin("Ağırlık (kg)",u == null ? "" : u.getAgirlikKg());
        kg.setEditable(u == null);
        var fiyat = f.sayi("Fiyat (TL)",u == null ? 1 : u.getFiyat(),1,100000);
        var stok = f.sayi("Stok",u == null ? 1 : u.getStok(),0,1000000);
        Kutu kutu = u == null ? Kutu.varsayilan(0) : u.getKutu();
        var en = f.sayi("Kutu eni (cm)",kutu.en(),1,500);
        var boy = f.sayi("Kutu boyu (cm)",kutu.boy(),1,500);
        var yukseklik = f.sayi("Kutu yüksekliği (cm)",kutu.yukseklik(),1,500);
        var hassas = new javax.swing.JCheckBox("Kırılabilir",kutu.hassas());
        f.ekle("Paketleme",hassas);
        var aktif = new javax.swing.JCheckBox("Satışa açık",u == null || u.aktifMi());
        if (u != null) f.ekle("Mağaza",aktif);
        if (!f.onay(pencere,"Ürün bilgileri")) return;
        Kutu yeniKutu = new Kutu((int)en.getValue(),(int)boy.getValue(),(int)yukseklik.getValue(),hassas.isSelected());
        if (u == null) sistem.urunEkle(aktifHesap,ad.getText(),metin.getText(),Double.parseDouble(kg.getText().replace(',','.')),
            (int)fiyat.getValue(),(int)stok.getValue(),yeniKutu);
        else sistem.urunDuzenle(aktifHesap,u,ad.getText(),metin.getText(),(int)fiyat.getValue(),(int)stok.getValue(),aktif.isSelected(),yeniKutu);
    }

    private void kuryeFormu(Kurye k) {
        IslemFormu f = new IslemFormu();
        var ad = f.metin("Ad soyad",k == null ? "" : k.ad());
        var arac = f.metin("Araç modeli",k == null ? "" : k.arac());
        var plaka = f.metin("Plaka",k == null ? "" : k.plaka());
        if (f.onay(pencere,"Dağıtım ekibi")) hesapServisi.ekipDuzenle(aktifHesap,sistem,k,new Kurye(ad.getText(),arac.getText(),plaka.getText()));
    }

    JPanel gunlukSayfasi() {
        JPanel sayfa = sayfaIskeleti("İşlem günlüğü","En yeni işlemler önce gösterilir.");
        JPanel liste = dikeyAlan();
        for (String satir : sistem.yonetim().gunluk(aktifHesap)) satirEkle(liste,satir,"");
        if (liste.getComponentCount()==0) satirEkle(liste,"Henüz işlem kaydı yok","");
        sayfa.add(kaydir(liste));
        return sayfa;
    }

    JPanel raporSayfasi() {
        JPanel sayfa = sayfaIskeleti("Raporlar","Onaylanan siparişler · İptaller ve tamamlanan iadeler hariç");
        JPanel liste = dikeyAlan();
        SatisRaporu rapor = new SatisRaporu(sistem,aktifHesap,donem);
        JButton[] tuslar = new JButton[3];
        String[] donemler = {"Günlük","Haftalık","Aylık"};
        for (int i=0; i<tuslar.length; i++) {
            int sira = i;
            tuslar[i] = dugme(donemler[i],donem == i);
            tuslar[i].addActionListener(e -> { donem = sira; sayfaAc("raporlar"); });
        }
        baslikEkle(liste,"Mağaza cirosu",tuslar);
        liste.add(new GelirGrafigi(rapor.gelir()));
        baslikEkle(liste,"Çok satanlar");
        if (rapor.urunler().isEmpty()) satirEkle(liste,"Bu dönemde onaylanmış satış yok","");
        for (String urun : rapor.urunler()) simgeliSatir(liste,"magaza",urun,"");
        baslikEkle(liste,"Kurye performansı  ·  Tüm zamanlar");
        for (String kurye : rapor.kuryeler()) simgeliSatir(liste,"kurye",kurye,"");
        sayfa.add(kaydir(liste));
        return sayfa;
    }

}
