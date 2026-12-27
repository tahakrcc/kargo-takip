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
        setLayout(new GridLayout(0,1,0,6));
        setBorder(BorderFactory.createEmptyBorder(13,18,17,18));
        add(satir(kisi("Gönderici", servis, personel, gonderici, gonderenTel),
            kisi("Alıcı", servis, personel, alici, alanTel)));
        add(satir(alan("Gönderici adı",gonderici), alan("Gönderici telefonu",gonderenTel)));
        add(satir(alan("Alıcı adı",alici), alan("Alıcı telefonu",alanTel)));
        add(satir(new JLabel("Varış şubesi"),sube));
        add(satir(alan("Mahalle",mahalle), alan("Sokak veya cadde",sokak)));
        add(satir(alan("Bina numarası",bina), alan("Daire (varsa)",daire)));
        add(satir(alan("Paket içeriği",icerik),alan("Ağırlık (kg)  ·  En fazla 30 kg",agirlik)));
        uyari.setForeground(new Color(0xb73545));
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

    Kargo goster(JFrame pencere, KargoSistemi sistem, Gorevli gorevli) {
        while (JOptionPane.showConfirmDialog(pencere,this,"Yeni kargo",
                JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)==JOptionPane.OK_OPTION) {
            try {
                Gonderici kimden = new Gonderici(ad(gonderici),telefon(gonderenTel));
                String yer = new Adres(mahalle.getText(),sokak.getText(),bina.getText(),daire.getText()).subeIle(AdresFormu.secilen(sube));
                Alici kime = new Alici(ad(alici),telefon(alanTel),yer);
                String paket = icerik.getText().strip();
                if (paket.length()<3 || paket.codePoints().noneMatch(Character::isLetterOrDigit))
                    throw new IllegalArgumentException("Paket içeriğini en az 3 karakterle yazın.");
                double kg = Double.parseDouble(agirlik.getText().trim().replace(',','.'));
                sistem.tarife().hesapla(kg, Paket.standart());
                Paket secim = new PaketSecimi(sistem, kg, 0).sec(pencere);
                if (secim == null) continue;
                int fiyat = sistem.tarife().hesapla(kg, secim);
                String ozet = kimden.getAd()+"   ·   "+kimden.getTelefon()+"\n"+kime.getAd()+"   ·   "+kime.getTelefon()
                    +"\n"+yer+"\n\n"+paket+"   ·   "+kg+" kg   ·   "+fiyat+" TL\n"+secim+"\n\nBilgiler doğru mu?";
                uyari.setText(" ");
                if (JOptionPane.showConfirmDialog(pencere,ozet,"Gönderiyi kontrol edin",
                        JOptionPane.YES_NO_OPTION,JOptionPane.PLAIN_MESSAGE)!=JOptionPane.YES_OPTION) continue;
                Kargo kargo=sistem.kargoOlustur(gorevli,kimden,kime,paket,kg,secim);
                sistem.kargoKaydiBildir(kargo);
                JOptionPane.showMessageDialog(pencere,"takip/"+kargo.getTakipNumarasi()
                    +"\nTakip doğrulama kodu    "+kargo.getTakipKodu()+"\nTeslimat kodu    "+kargo.getTeslimKodu(),
                    "Kargo oluşturuldu",JOptionPane.PLAIN_MESSAGE);
                return kargo;
            } catch (NumberFormatException hata) {
                uyari.setText("Ağırlığı kilogram olarak yazın. Örneğin 1,5.");
            } catch (IllegalArgumentException hata) { uyari.setText(hata.getMessage()); }
        }
        return null;
    }
}
