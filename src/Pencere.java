import java.awt.*;
import javax.swing.*;

final class Pencere {
    private Pencere() {}

    static void uyari(Component ust, Object icerik) {
        bilgi(ust,icerik,"İşlem yapılamadı",JOptionPane.WARNING_MESSAGE);
    }

    static void bilgi(Component ust, Object icerik, String baslik, int tur) {
        boolean hata = tur == JOptionPane.ERROR_MESSAGE || tur == JOptionPane.WARNING_MESSAGE;
        goster(ust,icerik,baslik,new String[]{"Kapat"},"Kapat",hata);
    }

    static boolean onay(Component ust, Object icerik, String baslik, String islem) {
        return secenek(ust,icerik,baslik,new String[]{islem,"Vazgeç"},ModernDugme.kritik(islem) ? "Vazgeç" : islem)==0;
    }

    static String sor(Component ust, String soru, String baslik, String ilk, String islem) {
        var alan = new JTextField(ilk);
        ArayuzStili.alan(alan);
        alan.getAccessibleContext().setAccessibleName(soru);
        alan.selectAll();
        return onay(ust,new Object[]{soru,alan},baslik,islem) ? alan.getText() : null;
    }

    static Object sec(Component ust, String soru, String baslik, Object[] liste, Object ilk, String islem) {
        var alan = new JComboBox<>(liste);
        alan.getAccessibleContext().setAccessibleName(soru);
        alan.setSelectedItem(ilk);
        return onay(ust,new Object[]{soru,alan},baslik,islem) ? alan.getSelectedItem() : null;
    }

    static int secenek(Component ust, Object icerik, String baslik, String[] adlar, String ilk) {
        return goster(ust,icerik,baslik,adlar,ilk,false);
    }

    static JTextArea metin(String yazi, int genislik) {
        var alan = new JTextArea(yazi);
        alan.setEditable(false);
        alan.setOpaque(false);
        alan.setRequestFocusEnabled(false);
        alan.setCaretPosition(0);
        alan.setLineWrap(true);
        alan.setWrapStyleWord(true);
        alan.setFont(ArayuzStili.yazi(14,Font.PLAIN));
        alan.setForeground(ArayuzStili.METIN);
        alan.setSize(genislik,Short.MAX_VALUE);
        alan.setPreferredSize(new Dimension(genislik,alan.getPreferredSize().height));
        return alan;
    }

    private static JPanel govde(Object icerik) {
        var panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(0,22,20,22));
        var satir = new GridBagConstraints();
        satir.gridx=0;
        satir.weightx=1;
        satir.fill=GridBagConstraints.HORIZONTAL;
        Object[] ogeler = icerik instanceof Object[] d ? d : new Object[]{icerik};
        for (Object oge : ogeler) {
            Component c = oge instanceof Component parca ? parca : metin(String.valueOf(oge),420);
            if (c instanceof JPanel p && ArayuzStili.ZEMIN.equals(p.getBackground())) p.setOpaque(false);
            panel.add(c,satir);
            satir.insets=new Insets(9,0,0,0);
        }
        return panel;
    }

    private static int goster(Component ust, Object icerik, String baslik, String[] adlar, String ilk, boolean hata) {
        Window sahibi = ust instanceof Window w ? w : ust == null ? null : SwingUtilities.getWindowAncestor(ust);
        var dialog = new JDialog(sahibi,baslik,Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        var panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        boolean kritik = ModernDugme.kritik(adlar[0]);
        var bas = new JPanel(new BorderLayout(12,0));
        bas.setOpaque(false);
        bas.setBorder(BorderFactory.createEmptyBorder(20,22,16,22));
        bas.add(hata || kritik ? new Rozet("uyari",ArayuzStili.UYARI) :
            new Rozet(adlar.length>1 ? "islem" : "bilgi",ArayuzStili.ANA),BorderLayout.WEST);
        var ad = new JLabel(baslik);
        ad.putClientProperty("html.disable",true);
        ad.setFont(ArayuzStili.yazi(19,Font.BOLD));
        ad.setForeground(ArayuzStili.KOYU);
        bas.add(ad);
        panel.add(bas,BorderLayout.NORTH);

        var kaydir = new JScrollPane(govde(icerik));
        kaydir.setBorder(null);
        kaydir.getViewport().setBackground(Color.WHITE);
        KaydirmaStili.uygula(kaydir);
        kaydir.getVerticalScrollBar().setUnitIncrement(18);
        panel.add(kaydir);

        int[] secilen = {-1};
        var alt = new JPanel(new FlowLayout(FlowLayout.RIGHT,9,0));
        alt.setBackground(ArayuzStili.ZEMIN);
        alt.setBorder(BorderFactory.createEmptyBorder(14,13,14,13));
        for(int i=adlar.length-1;i>=0;i--) {
            int sira=i;
            String isim=adlar[i];
            boolean sil=ModernDugme.kritik(isim);
            Color renk=sil ? ArayuzStili.UYARI : ArayuzStili.ANA;
            var tus=new ModernDugme(isim,i==0 ? renk : Color.WHITE,
                i==0 ? Color.WHITE : sil ? renk : ArayuzStili.KOYU);
            tus.addActionListener(e->{secilen[0]=sira;dialog.dispose();});
            if(isim.equals(ilk)) dialog.getRootPane().setDefaultButton(tus);
            alt.add(tus);
        }
        panel.add(alt,BorderLayout.SOUTH);
        panel.registerKeyboardAction(e->dialog.dispose(),KeyStroke.getKeyStroke("ESCAPE"),JComponent.WHEN_IN_FOCUSED_WINDOW);
        Tema.uygula(panel);
        dialog.setContentPane(panel);
        dialog.pack();
        Rectangle ekran=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int pay=dialog.getHeight()>ekran.height-24 ? 18 : 0;
        dialog.setSize(Math.min(ekran.width-24,Math.max(464,dialog.getWidth()+pay)),
            Math.min(ekran.height-24,dialog.getHeight()));
        dialog.setLocationRelativeTo(ust);
        SwingUtilities.invokeLater(()->kaydir.getViewport().setViewPosition(new Point()));
        dialog.setVisible(true);
        return secilen[0];
    }
}
