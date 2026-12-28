package tk.kargo;

import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.security.cert.*;
import javax.net.ssl.*;
import static java.nio.charset.StandardCharsets.UTF_8;

final class Baglanti {
    // Masaüstünün gösterdiği sertifika izi yalnızca bu bağlantı için geçerlidir.
    static String gonder(String ip, String iz, String form) throws Exception {
        boolean bulut = ip.matches("[a-z0-9-]{1,63}\\.trycloudflare\\.com");
        if (!bulut && (!ip.matches("[0-9.]{7,15}") || !iz.matches("[0-9a-f]{16}"))) throw new IOException();
        var url = new URL("https://" + ip + (bulut ? "/mobil" : ":8787/mobil"));
        HttpsURLConnection bag = (HttpsURLConnection)url.openConnection(Proxy.NO_PROXY);
        if (!bulut) {
            var tls = SSLContext.getInstance("TLS");
            tls.init(null, new TrustManager[]{new Kimlik(iz)}, null);
            bag.setSSLSocketFactory(tls.getSocketFactory());
            bag.setHostnameVerifier((host, oturum) -> host.equals(ip) && oturum.isValid());
        }
        bag.setInstanceFollowRedirects(false);
        bag.setConnectTimeout(5000);
        bag.setReadTimeout(bulut ? 90000 : 8000);
        bag.setRequestMethod("POST");
        bag.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
        bag.setDoOutput(true);
        byte[] govde = form.getBytes(UTF_8);
        bag.setFixedLengthStreamingMode(govde.length);
        try {
            try (var cikis = bag.getOutputStream()) { cikis.write(govde); }
            try (var giris = new BufferedReader(new InputStreamReader(bag.getInputStream(), UTF_8))) {
                return giris.readLine();
            }
        } finally {
            bag.disconnect();
        }
    }

    private static class Kimlik implements X509TrustManager {
        final String iz;
        Kimlik(String iz) { this.iz = iz; }
        public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
        public void checkClientTrusted(X509Certificate[] zincir, String tur) throws CertificateException {
            throw new CertificateException();
        }
        public void checkServerTrusted(X509Certificate[] zincir, String tur) throws CertificateException {
            try {
                zincir[0].checkValidity();
                byte[] ozet = MessageDigest.getInstance("SHA-256").digest(zincir[0].getEncoded());
                StringBuilder kimlik = new StringBuilder();
                for (int i = 0; i < 8; i++) kimlik.append(String.format("%02x", ozet[i]));
                if (!iz.equals(kimlik.toString())) throw new CertificateException();
            } catch (Exception hata) {
                throw new CertificateException("Masaüstü kimliği eşleşmedi.", hata);
            }
        }
    }
}
