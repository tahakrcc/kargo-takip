import java.io.*;
import java.security.*;
import java.util.HexFormat;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import static java.nio.charset.StandardCharsets.UTF_8;

// Masaüstü ve sunucunun paylaştığı kayıt biçimi.
final class BulutKaydi {
    static final int SINIR = 8 * 1024 * 1024;

    static byte[] yaz(UygulamaVerisi veri) throws IOException {
        veri.getHesapServisi().tumHesaplar().forEach(Hesap::parolayiKoru);
        veri.kuyruguGuncelle();
        var tampon = new ByteArrayOutputStream();
        try (var cikis = new ObjectOutputStream(tampon)) { cikis.writeObject(veri); }
        if (tampon.size() > SINIR) throw new IOException("Bulut kayıt sınırı aşıldı.");
        return tampon.toByteArray();
    }

    static String ozet(String anahtar) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(anahtar.getBytes(UTF_8)));
        } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    static byte[] parola(String parola, byte[] tuz) {
        var ayar = new PBEKeySpec(parola.toCharArray(), tuz, 600_000, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(ayar).getEncoded();
        } catch (GeneralSecurityException e) { throw new IllegalStateException(e); }
        finally { ayar.clearPassword(); }
    }
}
