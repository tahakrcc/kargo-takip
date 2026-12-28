import javax.swing.*;
import java.awt.*;

final class IslemFormu extends YuvarlakKart {
    IslemFormu() {
        setLayout(new GridBagLayout());
        setBorder(BorderFactory.createEmptyBorder(11, 16, 11, 16));
    }

    void ekle(String baslik, JComponent alan) {
        JLabel etiket = new JLabel(baslik);
        etiket.setForeground(ArayuzStili.SOLUK);
        etiket.setFont(ArayuzStili.yazi(13,Font.BOLD));
        etiket.setLabelFor(alan);
        var hucre = new GridBagConstraints();
        hucre.gridy = getComponentCount()/2;
        hucre.anchor = GridBagConstraints.WEST;
        hucre.insets = new Insets(6,0,6,16);
        add(etiket,hucre);
        hucre.insets.right = 0;
        hucre.weightx = 1;
        hucre.fill = GridBagConstraints.HORIZONTAL;
        add(alan,hucre);
    }

    void bilgi(String baslik, String deger) {
        ekle(baslik,Pencere.metin(deger,300));
    }

    JTextField metin(String baslik, Object deger) {
        JTextField alan = new JTextField(deger.toString(), 18);
        ArayuzStili.alan(alan);
        ekle(baslik, alan);
        return alan;
    }

    JSpinner sayi(String baslik, int deger, int min, int max) {
        JSpinner alan = new JSpinner(new SpinnerNumberModel(deger, min, max, 1));
        alan.setUI(new javax.swing.plaf.basic.BasicSpinnerUI() {
            protected Component createNextButton() {return null;}
            protected Component createPreviousButton() {return null;}
        });
        alan.setBorder(null);
        var metin = ((JSpinner.DefaultEditor)alan.getEditor()).getTextField();
        ArayuzStili.alan(metin);
        metin.setHorizontalAlignment(JTextField.CENTER);
        metin.getAccessibleContext().setAccessibleName(baslik);
        var satir = new JPanel(new BorderLayout(6,0));
        satir.setOpaque(false);
        satir.add(adim(baslik,alan,false),BorderLayout.WEST);
        satir.add(alan);
        satir.add(adim(baslik,alan,true),BorderLayout.EAST);
        ekle(baslik, satir);
        return alan;
    }

    private JButton adim(String baslik,JSpinner alan,boolean artir) {
        var tus = new ModernDugme(artir ? "+" : "−",Color.WHITE,ArayuzStili.ANA);
        tus.setPreferredSize(new Dimension(38,36));
        tus.setBorder(null);
        tus.setFont(ArayuzStili.yazi(17,Font.PLAIN));
        tus.getAccessibleContext().setAccessibleName(baslik + (artir ? " artır" : " azalt"));
        tus.addActionListener(e -> {
            Object yeni = artir ? alan.getNextValue() : alan.getPreviousValue();
            if(yeni!=null) alan.setValue(yeni);
        });
        return tus;
    }

    boolean onay(Component ust, String baslik) {
        return onay(ust,baslik,"Kaydet");
    }

    boolean onay(Component ust, String baslik, String islem) {
        return Pencere.onay(ust,this,baslik,islem);
    }
}
