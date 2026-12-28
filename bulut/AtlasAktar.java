import java.io.ByteArrayInputStream;
import java.nio.file.*;
import java.util.Arrays;

public final class AtlasAktar {
    public static void main(String[] args) throws Exception {
        Path kaynak = VeriDeposu.kilitle().resolve("ortak.dat");
        if (!Files.isRegularFile(kaynak)) throw new IllegalStateException("Ortak kayıt bulunamadı.");
        var veri = new VeriDeposu(kaynak).yukle();
        byte[] ham = BulutKaydi.yaz(veri);
        String adres = System.getenv("MONGODB_URI");
        if (adres==null) adres = Files.readString(Path.of(System.getProperty("user.home"),".config/tk-kargo/atlas.uri")).strip();
        if (!adres.startsWith("mongodb+srv://") && !adres.startsWith("mongodb://127.0.0.1:"))
            throw new IllegalStateException("Geçersiz veritabanı adresi.");
        try (var depo = new AtlasDeposu(adres)) {
            var ilk = depo.oku();
            if (ilk.surum()!=0) throw new IllegalStateException("Mevcut bulut kaydının üzerine yazılamaz.");
            depo.kaydet(0,ham,veri);
            var son = depo.oku();
            if (!Arrays.equals(ham,son.icerik())) throw new IllegalStateException("Kayıt doğrulanamadı.");
            var okunan = VeriDeposu.oku(new ByteArrayInputStream(son.icerik()));
            var s = okunan.getKargoSistemi();
            System.out.printf("Doğrulandı. %d hesap, %d kargo, %d sipariş, %d ürün, %d bildirim.%n",
                okunan.getHesapServisi().tumHesaplar().size(),s.kargolariGetir().size(),
                s.getSiparisler().size(),s.tumUrunler().size(),s.tumBildirimler().size());
        }
    }
}
