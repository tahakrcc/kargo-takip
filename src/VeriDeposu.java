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
    private TelefonServisi telefonServisi;
    private static java.nio.channels.FileLock kilit;

    public static synchronized VeriDeposu ortak() throws IOException {
        Path klasor = Files.createDirectories(Path.of("veri"));
        if (kilit == null) {
            var kanal = java.nio.channels.FileChannel.open(klasor.resolve("ortak.lock"),
                java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.WRITE);
            kilit = kanal.tryLock();
            if (kilit == null) kanal.close();
        } else {
            throw new IOException("Kayıt zaten açık.");
        }
        if (kilit == null) throw new IOException("Önce açık olan TK Kargo penceresini veya konsolunu kapatın.");
        VeriDeposu ortak = new VeriDeposu(klasor.resolve("ortak.dat"));
        if (!Files.exists(ortak.dosya)) {
            Path eski = klasor.resolve("kayit.dat");
            if (!Files.exists(eski)) eski = klasor.resolve("masaustu.dat");
            ortak.kaydet(new VeriDeposu(eski).yukle());
        }
        ortak.telefonServisi = new TelefonServisi();
        return ortak;
    }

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
        if (SunumSaati.aktif()) return;
        veri.kuyruguGuncelle();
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
        if (telefonServisi != null) {
            try {
                telefonServisi.uyandir(dosya, veri.telefonKuyrugu());
            } catch (IOException hata) {
                System.err.println("Telefon bildirim servisi başlatılamadı. Sonraki kayıtta tekrar denenecek.");
            }
        }
    }
    private Path kopya(String ek){return dosya.resolveSibling(dosya.getFileName()+ek);}
    private void normal(Hesap a){
        Yonetim.yetki(a);
        if(SunumSaati.aktif()) throw new IllegalStateException("Yedekleme için normal oturum açın.");
    }
    Path yedekle(Hesap h,UygulamaVerisi veri)throws IOException{
        normal(h);
        Path yol=kopya(".yedek");
        new VeriDeposu(yol).kaydet(veri);
        return yol.toAbsolutePath();
    }
    UygulamaVerisi geriYukle(Hesap a,UygulamaVerisi guncel)throws IOException{
        normal(a);
        Path yol=kopya(".yedek");
        if(!Files.isRegularFile(yol)) throw new IOException("Yerel yedek bulunamadı.");
        var onceki=new VeriDeposu(yol).yukle();
        if(onceki.getHesapServisi()==null || onceki.getKargoSistemi()==null) throw new IOException("Eksik yedek.");
        new VeriDeposu(kopya(".onceki")).kaydet(guncel);
        // Yedek, sonradan iptal edilmiş bir telefon bağlantısını yeniden etkinleştirmesin.
        onceki.getHesapServisi().bagliTelefonlar().values().forEach(Hesap::telefonAyir);
        kaydet(onceki);
        return onceki;
    }

}
