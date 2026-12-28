import javax.swing.JComponent;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;

public final class ArayuzStili {
    public static final Color ZEMIN = new Color(0xf3f5f8);
    public static final Color KOYU = new Color(0x112638);
    public static final Color METIN = new Color(0x203549);
    public static final Color MAVI = new Color(0x305e9b);
    public static final Color YESIL = new Color(14, 122, 93);
    public static final Color SOLUK = new Color(0x54677a);
    public static final Color CIZGI = new Color(0xdce3e9);

    public static final Color ALTIN = new Color(0xffb679);
    public static final Color MENU = new Color(0xd8e6f2);

    public static final Color ANA = new Color(0x006f66);
    public static final Color ACIK = new Color(0xe4f3f1);
    public static final Color SECILI = new Color(0xffac68);
    public static final Color KENAR = new Color(0xbfccd6);

    public static final Color UYARI = new Color(0xb43239);
    public static final Color AKTIF = new Color(0x18494f);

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
        UIManager.put("Panel.background", ZEMIN);
        UIManager.put("TextField.caretForeground", ANA);
        UIManager.put("TextField.selectionBackground", new Color(0xb7e8e2));
        UIManager.put("TextField.selectionForeground", KOYU);
        UIManager.put("CheckBox.font", yazi(13, Font.PLAIN));
        UIManager.put("CheckBox.foreground", METIN);
        UIManager.put("TabbedPane.font", yazi(13, Font.BOLD));
        UIManager.put("TextArea.font", yazi(14, Font.PLAIN));
        UIManager.put("ProgressBar.foreground", ANA);
        UIManager.put("ProgressBar.background", CIZGI);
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
