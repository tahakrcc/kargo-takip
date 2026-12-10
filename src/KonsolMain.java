public class KonsolMain {
    public static void main(String[] args) {
        VeriDeposu depo = new VeriDeposu(java.nio.file.Path.of("veri", "kayit.dat"));
        try {
            UygulamaVerisi veri = depo.yukle();
            depo.kaydet(veri);
            new KonsolUygulamasi(veri.getKargoSistemi(), veri.getHesapServisi(), depo, args).baslat();
        } catch (java.io.IOException hata) {
            System.err.println("Kayıt dosyası açılamadı: " + hata.getMessage());
        }
    }
}
