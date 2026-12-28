import java.awt.image.BufferedImage;
import java.net.*;
import java.util.*;
import javax.swing.*;

final class TelefonBaglantisi {
    static BufferedImage kare(String adres, String kod) {
        return new TakipKaresi("TK1|" + adres + "|" + kod, true).resim();
    }

    static boolean ozelAg(InetAddress ip) {
        if (!(ip instanceof Inet4Address)) return false;
        byte[] b = ip.getAddress();
        // Özel sanal ağlarda kullanılan 100.64.0.0/10 adresleri.
        return ip.isSiteLocalAddress() || b[0] == 100 && (b[1] & 192) == 64;
    }

    static int goster(JFrame pencere, String kod, String uzak) throws SocketException {
        var adresler = new JComboBox<String>();
        if (uzak != null) adresler.addItem(uzak);
        for (var ag : Collections.list(NetworkInterface.getNetworkInterfaces())) {
            if (!ag.isUp()) continue;
            for (var ip : Collections.list(ag.getInetAddresses())) {
                if (ozelAg(ip)) adresler.addItem(ip.getHostAddress());
            }
        }
        adresler.addItem("10.0.2.2");
        adresler.addItem("127.0.0.1");
        var qr = new JLabel("", SwingConstants.CENTER);
        JLabel tur = new JLabel();
        adresler.setSelectedIndex(-1);
        adresler.addActionListener(e -> {
            String ip = (String) adresler.getSelectedItem();
            qr.setIcon(new ImageIcon(kare(ip, kod)));
            if (ip.equals(uzak)) tur.setText("Uzak SSH adresi · erişimi telefondan kontrol edin");
            else if (ip.equals("10.0.2.2")) tur.setText("Android emülatörü");
            else if (ip.equals("127.0.0.1")) tur.setText("iPhone simülatörü");
            else tur.setText("Yerel veya özel ağ adresi");
        });
        adresler.setSelectedIndex(0);
        var alan = new JTextField(kod);
        alan.setEditable(false);
        Object[] bilgi = {"Telefonda “QR kodu tara” seçeneğini açın.", adresler, tur, qr,
            "Elle eşleştirme kodu", alan, "Kodu yalnızca güvendiğiniz cihazlarda kullanın."};
        return Pencere.secenek(pencere,bilgi,"Mobil bağlantı açık",new String[]{"Tamam", "Bağlantıyı durdur"},"Tamam");
    }
}
