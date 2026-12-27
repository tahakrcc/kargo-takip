import javax.swing.*;
import java.awt.Component;
import java.awt.Color;

final class PaketSecimi {
    private final IslemFormu form = new IslemFormu();
    private final java.util.List<KargoTuru> turler = KargoTuru.uygunTurler();
    private KargoTuru secim = turler.getFirst();
    private final Kutu kutu;
    private JSpinner en, boy, yukseklik;
    private final JCheckBox hassas = new JCheckBox();
    private final JComboBox<String> kupon = new JComboBox<>();
    private final JLabel bakiye = new JLabel();
    private final JPanel fiyatlar = new JPanel(new java.awt.GridLayout(1,0,10,0));
    private final Hesap odeyen;
    private final JLabel ozet = new JLabel();
    private final JLabel tutar = new JLabel();
    private final KargoSistemi sistem;
    private final double kg;
    private final int urunler;

    PaketSecimi(KargoSistemi sistem, double kg, int urunler) {
        this(sistem, kg, urunler, null, null);
    }

    PaketSecimi(KargoSistemi sistem, double kg, int urunler, Kutu kutu, Hesap odeyen) {
        fiyatlar.setBorder(BorderFactory.createEmptyBorder(2,2,12,2));
        this.odeyen = odeyen;
        this.kutu = kutu;
        this.sistem = sistem;
        this.kg = kg;
        this.urunler = urunler;
        for (KargoTuru tur : turler) {
            if (urunler > 0 && tur.getClass() == odeyen.sepetTuru().getClass()) secim = tur;
            ModernDugme fiyat = new ModernDugme("",ArayuzStili.ZEMIN,ArayuzStili.KOYU);
            fiyat.setFont(ArayuzStili.yazi(13,java.awt.Font.BOLD));
            fiyat.addActionListener(e -> {
                secim = tur;
                yenile();
            });
            fiyatlar.add(fiyat);
        }
        if (kutu == null) {
            en = form.sayi("En (cm) · isteğe bağlı", 0, 0, 500);
            boy = form.sayi("Boy (cm)", 0, 0, 500);
            yukseklik = form.sayi("Yükseklik (cm)", 0, 0, 500);
            hassas.setText("+" + sistem.tarife().hassas() + " TL");
            form.ekle("Kırılabilir", hassas);
            for (JSpinner alan : new JSpinner[]{en,boy,yukseklik}) alan.addChangeListener(e -> yenile());
            hassas.addActionListener(e -> yenile());
        } else {
            form.ekle("Tahmini kutu ölçüsü", new JLabel(kutu.toString()));
            String koruma = kutu.hassas() ? "Kırılabilir  ·  +" + sistem.tarife().hassas() + " TL" : "Standart";
            form.ekle("Paketleme", new JLabel(koruma));
        }
        kupon.addItem("Kupon kullanma");
        if (urunler > 0) {
            sistem.yonetim().uygunKuponlar(odeyen).forEach((kod, yuzde) -> kupon.addItem(kod + "  ·  %" + yuzde));
            if (kupon.getItemCount() > 1) form.ekle("İndirim kuponu", kupon);
            else form.ekle("İndirim kuponu", new JLabel("Uygun kupon yok"));
        }
        form.ekle("Kargo ücreti", ozet);
        form.ekle("Ödenecek tutar", tutar);
        tutar.setForeground(ArayuzStili.ANA);
        tutar.setFont(ArayuzStili.yazi(16, java.awt.Font.BOLD));
        if (odeyen != null) form.ekle("Cüzdan", bakiye);
        kupon.addActionListener(e -> yenile());
        yenile();
    }

    String kod() { return kupon.getSelectedIndex() <= 0 ? "" : kupon.getSelectedItem().toString().split(" ")[0]; }

    private Paket paket() {
        if (kutu != null) return kutu.paket(secim);
        return new Paket(secim, (int) en.getValue(), (int) boy.getValue(),
            (int) yukseklik.getValue(), hassas.isSelected());
    }

    private void yenile() {
        try {
            Paket paket = paket();
            for (int i=0; i<turler.size(); i++) {
                KargoTuru hizmet = turler.get(i);
                ModernDugme fiyat = (ModernDugme) fiyatlar.getComponent(i);
                int tl = sistem.tarife().hesapla(kg,paket.turDegistir(hizmet));
                boolean aktif = hizmet == secim;
                fiyat.renkleriAyarla(aktif ? ArayuzStili.ANA : ArayuzStili.ACIK, aktif ? Color.WHITE : ArayuzStili.KOYU);
                fiyat.setText("<html><center>" + hizmet + "<br>" + (aktif ? "✓  " : "") + tl + " TL</center></html>");
            }
            int ucret = sistem.tarife().hesapla(kg, paket);
            ozet.setText(String.format("%.2f desi  ·  %d TL", paket.desi(), ucret));
            int indirim = sistem.yonetim().indirim(odeyen, kod(), urunler);
            if (odeyen != null) {
                int toplam = urunler + ucret - indirim;
                bakiye.setText(odeyen.bakiyeOzeti(toplam));
                bakiye.setForeground(toplam > odeyen.getBakiye() ? new java.awt.Color(0xb73545) : ArayuzStili.KOYU);
            }
            tutar.setText((urunler + ucret - indirim) + " TL" + (indirim == 0 ? "" : "  (−" + indirim + " TL)"));
        } catch (IllegalArgumentException hata) {
            for (int i=0; i<turler.size(); i++) ((ModernDugme) fiyatlar.getComponent(i)).setText(turler.get(i).toString());
            bakiye.setText("");
            ozet.setText("—");
            tutar.setText(hata.getMessage().startsWith("Kupon") ? "Kupon geçersiz" : "Ölçüleri kontrol edin");
        }
    }

    Paket sec(Component ust) {
        while (JOptionPane.showConfirmDialog(ust, new Object[]{fiyatlar,form},
                String.format("Teslimat seçenekleri  ·  %.2f kg",kg), JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                Paket secilen = paket();
                secilen.zamanKontrol();
                int toplam = urunler + sistem.tarife().hesapla(kg, secilen) - sistem.yonetim().indirim(odeyen,kod(),urunler);
                if (odeyen != null && toplam > odeyen.getBakiye()) throw new IllegalArgumentException(odeyen.bakiyeOzeti(toplam));
                return secilen;
            } catch (IllegalArgumentException hata) {
                JOptionPane.showMessageDialog(ust, hata.getMessage());
            }
        }
        return null;
    }
}
