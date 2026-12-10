import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Set;

public class VeriDeposu {
    private final Path dosya;

    public VeriDeposu(Path dosya) {
        this.dosya = dosya;
    }

    public UygulamaVerisi yukle() throws IOException {
        if (!Files.exists(dosya)) return new UygulamaVerisi(new KargoSistemi(), new HesapServisi());
        try (ObjectInputStream giris = new ObjectInputStream(Files.newInputStream(dosya))) {
            Object kayit = giris.readObject();
            if (kayit instanceof UygulamaVerisi veri) return veri;
            throw new IOException("Kayıt dosyasının biçimi geçersiz.");
        } catch (ClassNotFoundException hata) {
            throw new IOException("Kayıt dosyası bu sürümle açılamıyor.", hata);
        }
    }

    public void kaydet(UygulamaVerisi veri) throws IOException {
        Path klasor = dosya.toAbsolutePath().getParent();
        Files.createDirectories(klasor);
        Path gecici = Files.createTempFile(klasor, "tk-kayit-", ".tmp");
        try {
            try {
                Files.setPosixFilePermissions(gecici,
                    Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE));
            } catch (UnsupportedOperationException hata) {
                gecici.toFile().setReadable(false, false);
                gecici.toFile().setReadable(true, true);
                gecici.toFile().setWritable(false, false);
                gecici.toFile().setWritable(true, true);
            }
            try (ObjectOutputStream cikis = new ObjectOutputStream(Files.newOutputStream(gecici))) {
                cikis.writeObject(veri);
            }
            try {
                Files.move(gecici, dosya, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException hata) {
                Files.move(gecici, dosya, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(gecici);
        }
    }
}
