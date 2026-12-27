import java.awt.Component;
import javax.swing.*;

final class AdresFormu {
    private final JComboBox<Object> sube = subeSecimi();

    static JComboBox<Object> subeSecimi() {
        var secim = new JComboBox<Object>();
        secim.addItem("Otomatik");
        for (Sube s : Sube.values()) secim.addItem(s);
        return secim;
    }

    static Sube secilen(JComboBox<Object> kutu) {
        return kutu.getSelectedItem() instanceof Sube secim ? secim : null;
    }

    private final IslemFormu form = new IslemFormu();
    private final JTextField mahalle, sokak, bina, daire;

    private AdresFormu(String eski) {
        Adres a = Adres.gecerli(eski) ? Adres.ayir(eski) : null;
        if (a != null) sube.setSelectedItem(Sube.adresten(eski));
        form.ekle("Varış şubesi",sube);
        mahalle = form.metin("Mahalle", a == null ? "" : a.mahalle());
        sokak = form.metin("Sokak veya cadde", a == null ? "" : a.sokak());
        bina = form.metin("Bina numarası", a == null ? "" : a.bina());
        daire = form.metin("Daire (varsa)", a == null ? "" : a.daire());
    }

    static String sor(Component ust, String eski) {
        AdresFormu adres = new AdresFormu(eski);
        while (adres.form.onay(ust, "Teslimat adresi")) {
            try {
                return new Adres(adres.mahalle.getText(), adres.sokak.getText(),
                    adres.bina.getText(), adres.daire.getText()).subeIle(secilen(adres.sube));
            } catch (IllegalArgumentException hata) {
                JOptionPane.showMessageDialog(ust, hata.getMessage());
            }
        }
        return null;
    }

    static String sec(Component ust, Hesap h, String onerilen) {
        var adresler = new java.util.LinkedHashSet<String>();
        if (Adres.gecerli(onerilen)) adresler.add(onerilen);
        h.getAdresler().stream().filter(Adres::gecerli).forEach(adresler::add);
        if (!adresler.isEmpty()) {
            adresler.add("+ Yeni adres");
            Object secim = JOptionPane.showInputDialog(ust, "Teslimat adresinizi seçin", "Adreslerim",
                JOptionPane.PLAIN_MESSAGE, null, adresler.toArray(), adresler.getFirst());
            if (secim == null) return null;
            if (!secim.equals("+ Yeni adres")) return secim.toString();
        }
        String yeni = sor(ust, "");
        if (yeni != null && JOptionPane.showConfirmDialog(ust, "Bu adresi adres defterinize ekleyelim mi?",
                "Adreslerim", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) h.adresEkle(yeni);
        return yeni;
    }
}
