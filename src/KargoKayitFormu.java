import javax.swing.*;
import java.awt.*;

final class KargoKayitFormu extends YuvarlakKart {
    private final JComboBox<Object> sube = AdresFormu.subeSecimi();
    private final JTextField gonderici = new JTextField();
    private final JTextField gonderenTel = new JTextField();
    private final JTextField alici = new JTextField();
    private final JTextField alanTel = new JTextField();
    private final JTextField mahalle = new JTextField(), sokak = new JTextField();
    private final JTextField bina = new JTextField(), daire = new JTextField();
    private final JTextField icerik = new JTextField();
    private final JTextField agirlik = new JTextField();
    private final JLabel uyari = new JLabel(" ");

    KargoKayitFormu(HesapServisi servis, Hesap personel) {
        setLayout(new BoxLayout(this,BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(13,18,17,18));
        add(satir(kisi("Gönderici", servis, personel, gonderici, gonderenTel),
            kisi("Alıcı", servis, personel, alici, alanTel)));
        add(satir(alan("Gönderici adı",gonderici), alan("Gönderici telefonu",gonderenTel)));
        add(satir(alan("Alıcı adı",alici), alan("Alıcı telefonu",alanTel)));
        add(satir(Sayfa.yazi("Varış şubesi",13,Font.BOLD,ArayuzStili.SOLUK),sube));
        add(satir(alan("Mahalle",mahalle), alan("Sokak veya cadde",sokak)));
        add(satir(alan("Bina adı veya no",bina), alan("Daire (varsa)",daire)));
        add(satir(alan("Paket içeriği",icerik),alan("Ağırlık (kg)  ·  En fazla 30 kg",agirlik)));
        uyari.setForeground(ArayuzStili.UYARI);
        uyari.setAlignmentX(LEFT_ALIGNMENT);
        uyari.setFont(ArayuzStili.yazi(13,Font.PLAIN));
        add(uyari);
    }

    private JComboBox<String> kisi(String baslik, HesapServisi servis, Hesap h, JTextField ad, JTextField tel) {
        JComboBox<String> liste = new JComboBox<>();
        liste.addItem(baslik + "  ·  Elle gir");
        var isimler = servis.musteriler(h);
        for (String isim : isimler) liste.addItem(baslik + "  ·  @" + isim);
        liste.addActionListener(e -> {
            boolean elle = liste.getSelectedIndex() == 0;
            Hesap kisi = elle ? null : servis.musteriBul(isimler.get(liste.getSelectedIndex()-1));
            ad.setText(elle ? "" : kisi.getAd());
            tel.setText(elle ? "" : kisi.getTelefon());
            ad.setEditable(elle);
            tel.setEditable(elle);
        });
        return liste;
    }

    private JPanel satir(JComponent sol, JComponent sag) {
        JPanel satir = new JPanel(new GridLayout(1,2,12,0));
        satir.setOpaque(false);
        satir.setAlignmentX(LEFT_ALIGNMENT);
        satir.setBorder(BorderFactory.createEmptyBorder(0,0,10,0));
        satir.add(sol);
        satir.add(sag);
        return satir;
    }

    private JPanel alan(String ad, JTextField giris) {
        JPanel alan = new JPanel(new BorderLayout(0,6));
        alan.setOpaque(false);
        JLabel etiket = new JLabel(ad);
        etiket.setFont(ArayuzStili.yazi(13,Font.BOLD));
        etiket.setForeground(ArayuzStili.SOLUK);
        etiket.setLabelFor(giris);
        alan.add(etiket,BorderLayout.NORTH);
        giris.setColumns(17);
        ArayuzStili.alan(giris);
        alan.add(giris,BorderLayout.CENTER);
        return alan;
    }

    private String ad(JTextField alan) {
        String ad = alan.getText().strip();
        if (ad.codePoints().filter(Character::isLetter).count()<2 || !ad.matches("[\\p{L} -]+"))
            throw new IllegalArgumentException("Ad en az iki harf içermeli ve rakam içermemeli.");
        return ad;
    }

    private String telefon(JTextField alan) {
        String no = alan.getText().replaceAll("[\\s()-]", "");
        if (no.matches("\\+905[0-9]{9}")) no = "0" + no.substring(3);
        if (!no.matches("05[0-9]{9}")) throw new IllegalArgumentException("Telefon 05 ile başlamalı ve 11 haneli olmalı.");
        return no;
    }

    Kargo goster(JFrame pencere, KargoKaydi kayit, Gorevli gorevli) {
        Fiyatlandirma ucretler = kayit.fiyatlandirma();
        while (Pencere.onay(pencere,this,"Yeni kargo","Paket seçimine geç")) {
            try {
                Gonderici kimden = new Gonderici(ad(gonderici),telefon(gonderenTel));
                String yer = new Adres(mahalle.getText(),sokak.getText(),bina.getText(),daire.getText()).subeIle(AdresFormu.secilen(sube));
                Alici kime = new Alici(ad(alici),telefon(alanTel),yer);
                String paket = icerik.getText().strip();
                if (paket.length()<3 || paket.codePoints().noneMatch(Character::isLetterOrDigit))
                    throw new IllegalArgumentException("Paket içeriğini en az 3 karakterle yazın.");
                double kg = Double.parseDouble(agirlik.getText().trim().replace(',','.'));
                ucretler.tarife().hesapla(kg, Paket.standart());
                Paket secim = new PaketSecimi(ucretler, kg, 0).sec(pencere);
                if (secim == null) continue;
                int fiyat = ucretler.tarife().hesapla(kg, secim);
                var ozet = new IslemFormu();
                ozet.bilgi("Gönderici",kimden.getAd()+"  ·  "+kimden.getTelefon());
                ozet.bilgi("Alıcı",kime.getAd()+"  ·  "+kime.getTelefon());
                ozet.bilgi("Adres",yer);
                ozet.bilgi("İçerik",paket+"  ·  "+kg+" kg");
                ozet.bilgi("Hizmet",secim.toString());
                ozet.ekle("Kargo ücreti",Sayfa.yazi(fiyat+" TL",20,Font.BOLD,ArayuzStili.ANA));
                uyari.setText(" ");
                if (!Pencere.onay(pencere,ozet,"Gönderiyi kontrol edin","Kargoyu oluştur")) continue;
                Kargo kargo = kayit.kayitAc(gorevli, kimden, kime, paket, kg, secim);
                var sonuc = new IslemFormu();
                sonuc.bilgi("Takip bağlantısı","takip/"+kargo.getTakipNumarasi());
                sonuc.bilgi("Takip doğrulama kodu",kargo.getTakipKodu());
                sonuc.bilgi("Teslimat kodu",kargo.getTeslimKodu());
                Pencere.bilgi(pencere,sonuc,"Kargo oluşturuldu",JOptionPane.PLAIN_MESSAGE);
                return kargo;
            } catch (NumberFormatException hata) {
                uyari.setText("Ağırlığı kilogram olarak yazın. Örneğin 1,5.");
            } catch (IllegalArgumentException hata) { uyari.setText(hata.getMessage()); }
        }
        return null;
    }
}
