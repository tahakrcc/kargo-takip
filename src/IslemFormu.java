import javax.swing.*;
import java.awt.*;

final class IslemFormu extends YuvarlakKart {
    IslemFormu() {
        setLayout(new GridLayout(0, 2, 14, 8));
        setBorder(BorderFactory.createEmptyBorder(16, 18, 22, 18));
    }

    void ekle(String baslik, JComponent alan) {
        JLabel etiket = new JLabel(baslik);
        etiket.setForeground(ArayuzStili.SOLUK);
        etiket.setFont(ArayuzStili.yazi(13,Font.BOLD));
        etiket.setLabelFor(alan);
        add(etiket);
        add(alan);
    }

    JTextField metin(String baslik, Object deger) {
        JTextField alan = new JTextField(deger.toString(), 18);
        ArayuzStili.alan(alan);
        ekle(baslik, alan);
        return alan;
    }

    JSpinner sayi(String baslik, int deger, int min, int max) {
        JSpinner alan = new JSpinner(new SpinnerNumberModel(deger, min, max, 1));
        ekle(baslik, alan);
        return alan;
    }

    boolean onay(Component ust, String baslik) {
        return JOptionPane.showConfirmDialog(ust, this, baslik, JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }
}
