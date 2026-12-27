import javax.swing.JComponent;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;

public final class ArayuzStili {
    public static final Color ZEMIN = new Color(0xf4f7f7);
    public static final Color KOYU = new Color(0x102e38);
    public static final Color METIN = new Color(0x223f48);
    public static final Color MAVI = new Color(0x295ad0);
    public static final Color YESIL = new Color(14, 122, 93);
    public static final Color SOLUK = new Color(0x526871);
    public static final Color CIZGI = new Color(0xdce5e7);

    public static final Color ALTIN = new Color(0xffbc72);
    public static final Color MENU = new Color(0xd5e6e9);

    public static final Color ANA = new Color(0x006c63);
    public static final Color ACIK = new Color(0xe1f2ef);
    public static final Color SECILI = new Color(0xbaf2dc);
    public static final Color KENAR = new Color(0xbdcfd2);

    private ArayuzStili() { }

    public static Font yazi(int boyut, int stil) {
        return new Font("Helvetica Neue", stil, boyut);
    }

    public static void alan(JComponent alan) {
        alan.setFont(yazi(14, Font.PLAIN));
        alan.setForeground(METIN);
        alan.setBackground(Color.WHITE);
        alan.setBorder(new AlanKenari());
    }

    public static void varsayilanlar() {
        AlanKenari alanKenari = new AlanKenari();
        UIManager.put("OptionPane.okButtonText", "Tamam");
        UIManager.put("OptionPane.cancelButtonText", "Vazgeç");
        UIManager.put("OptionPane.yesButtonText", "Evet");
        UIManager.put("OptionPane.noButtonText", "Hayır");
        UIManager.put("OptionPane.background", ZEMIN);
        UIManager.put("Panel.background", ZEMIN);
        UIManager.put("OptionPane.messageForeground", METIN);
        UIManager.put("OptionPane.messageFont", yazi(14, Font.PLAIN));
        UIManager.put("TextField.caretForeground", ANA);
        UIManager.put("TextField.selectionBackground", SECILI);
        UIManager.put("TextField.selectionForeground", KOYU);
        UIManager.put("Label.foreground", METIN);
        UIManager.put("Button.font", yazi(13, Font.BOLD));
        UIManager.put("Label.font", yazi(13, Font.PLAIN));
        UIManager.put("TextField.font", yazi(14, Font.PLAIN));
        UIManager.put("TextField.border", alanKenari);
        UIManager.put("PasswordField.border", alanKenari);
        UIManager.put("ComboBox.font", yazi(14, Font.PLAIN));
        UIManager.put("ComboBoxUI", SecimStili.class.getName());
        UIManager.put("ComboBox.background", Color.WHITE);
        UIManager.put("ComboBox.foreground", METIN);
    }
}
