import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class KargoFisi {
    public String olustur(Kargo kargo, String odemeBilgisi) {
        return olustur(kargo, odemeBilgisi, false);
    }

    String olustur(Kargo kargo, String odemeBilgisi, boolean gizle) {
        String adres = kargo.getAlici().getAdres();
        if (gizle) adres = new KisiselBilgiMaskeleyici().adres(adres);
        StringBuilder fis = new StringBuilder();
        fis.append("==================================================\n");
        fis.append("                 TK KARGO FİŞİ                    \n");
        fis.append("==================================================\n");
        fis.append("Takip numarası : ").append(kargo.getTakipNumarasi()).append('\n');
        fis.append("Kayıt zamanı   : ").append(kargo.getHareketler().get(0).getZaman()).append('\n');
        fis.append("Gönderici      : ").append(kargo.getGonderici().getAd()).append('\n');
        fis.append("Alıcı          : ").append(kargo.getAlici().getAd()).append('\n');
        fis.append("Teslim noktası : ").append(kargo.getTeslimatTercihi() == TeslimatTercihi.SUBEDEN
            ? kargo.varisSubesi().konum().getAd() : adres).append('\n');
        fis.append("İçerik         : ").append(kargo.getIcerik()).append('\n');
        fis.append("Ağırlık        : ").append(kargo.getAgirlikKg()).append(" kg\n");
        fis.append("Hizmet         : ").append(kargo.getPaket()).append('\n');
        if (kargo.getKurye() != null) fis.append("Kurye          : ").append(kargo.getKurye()).append('\n');
        fis.append("Kargo ücreti   : ").append(kargo.getUcret()).append(" TL\n");
        fis.append("Ödeme          : ").append(odemeBilgisi).append('\n');
        fis.append("Güncel durum   : ").append(kargo.getGorunenDurum()).append('\n');
        fis.append("Teslimat türü  : ").append(kargo.getTeslimatTercihi().getBaslik()).append('\n');
        fis.append("Tahmini teslim : ").append(kargo.getTahminiTeslimat()).append('\n');
        if (!kargo.getSubeBeklemeBilgisi().isEmpty()) {
            fis.append("Şube bekleme   : ").append(kargo.getSubeBeklemeBilgisi()).append('\n');
        }
        if (kargo.getTeslimAlan() != null) {
            fis.append("Teslim zamanı  : ").append(kargo.getTeslimZamani()).append('\n');
            fis.append("Teslim alan    : ").append(kargo.getTeslimAlan()).append('\n');
            fis.append("Deneme sayısı  : ").append(kargo.getTeslimatDenemesi() + 1).append('\n');
        }
        fis.append("--------------------------------------------------\n");
        fis.append("HAREKETLER\n");
        for (KargoHareketi hareket : kargo.getHareketler()) {
            fis.append(hareket.getZaman()).append("  ").append(hareket.getKonum()).append("  ").append(hareket.getDurum().getBaslik())
                .append("  ").append(hareket.getAciklama()).append('\n');
        }
        fis.append("==================================================\n");
        return fis.toString();
    }

    public Path kaydet(String takipNumarasi, String metin) throws IOException {
        if (takipNumarasi == null || !takipNumarasi.matches("TK-[0-9]+")) {
            throw new IllegalArgumentException("Geçerli takip numarası gerekli.");
        }
        Path klasor = Path.of("fisler");
        Files.createDirectories(klasor);
        Path dosya = klasor.resolve(takipNumarasi + ".txt");
        javax.imageio.ImageIO.write(KargoEtiketi.olustur(takipNumarasi), "png", klasor.resolve(takipNumarasi + ".png").toFile());
        Files.writeString(dosya, metin, StandardCharsets.UTF_8);
        return dosya.toAbsolutePath();
    }
}
