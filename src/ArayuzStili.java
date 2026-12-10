import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;

public final class ArayuzStili {
    public static final Color ZEMIN = new Color(246, 248, 251);
    public static final Color KOYU = new Color(18, 38, 60);
    public static final Color METIN = new Color(29, 48, 68);
    public static final Color MAVI = new Color(38, 105, 223);
    public static final Color YESIL = new Color(21, 142, 107);
    public static final Color SOLUK = new Color(105, 121, 139);
    public static final Color CIZGI = new Color(224, 231, 239);

    private ArayuzStili() { }

    public static Font yazi(int boyut, int stil) {
        return new Font("Helvetica Neue", stil, boyut);
    }

    public static void alan(JComponent alan) {
        alan.setFont(yazi(14, Font.PLAIN));
        alan.setForeground(METIN);
        alan.setBackground(Color.WHITE);
        alan.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(CIZGI),
            BorderFactory.createEmptyBorder(10, 13, 10, 13)));
    }

    public static void varsayilanlar() {
        javax.swing.border.Border alanKenari = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(CIZGI),
            BorderFactory.createEmptyBorder(9, 12, 9, 12));
        UIManager.put("OptionPane.background", ZEMIN);
        UIManager.put("Panel.background", ZEMIN);
        UIManager.put("OptionPane.messageForeground", METIN);
        UIManager.put("OptionPane.messageFont", yazi(14, Font.PLAIN));
        UIManager.put("Button.font", yazi(13, Font.BOLD));
        UIManager.put("Label.font", yazi(13, Font.PLAIN));
        UIManager.put("TextField.font", yazi(14, Font.PLAIN));
        UIManager.put("TextField.border", alanKenari);
        UIManager.put("PasswordField.border", alanKenari);
        UIManager.put("ComboBox.background", Color.WHITE);
        UIManager.put("ComboBox.foreground", METIN);
    }
}
