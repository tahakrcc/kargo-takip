public class KonsolMain {
    public static void main(String[] args) {
        try {
            boolean sunum = java.util.Arrays.asList(args).contains("--sunum");
            VeriDeposu depo = sunum ? null : VeriDeposu.sec(args);
            UygulamaVerisi veri = sunum ? SunumSaati.ornekler() : depo.yukle();
            if (!sunum) depo.kaydet(veri);
            new KonsolUygulamasi(veri.getKargoSistemi(), veri.getHesapServisi(), depo, args).baslat();
        } catch (java.io.IOException hata) {
            System.err.println("Kayıt dosyası açılamadı: " + hata.getMessage());
        }
    }
}
