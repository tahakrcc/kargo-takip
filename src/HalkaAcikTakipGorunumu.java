import java.util.List;

public class HalkaAcikTakipGorunumu {
    private final KisiselBilgiMaskeleyici maskeleyici = new KisiselBilgiMaskeleyici();

    public void goster(Kargo kargo, List<Konum> rota) {
        TerminalGorunumu.bolum("KARGO TAKİP");
        System.out.println("  " + kargo.getTakipNumarasi() + "  ·  " + kargo.getGorunenDurum());
        System.out.println("  Gönderici      " + maskeleyici.ad(kargo.getGonderici().getAd()));
        System.out.println("  Alıcı          " + maskeleyici.ad(kargo.getAlici().getAd()));
        System.out.println("  Telefon        " + maskeleyici.telefon(kargo.getAlici().getTelefon()));
        System.out.println("  Adres          " + maskeleyici.adres(kargo.getAlici().getAdres()));
        System.out.println("  Teslimat türü  " + kargo.getTeslimatTercihi().getBaslik());
        System.out.println("  Tahmini varış  " + kargo.getTahminiTeslimat());
        if (!kargo.getSubeBeklemeBilgisi().isEmpty()) {
            System.out.println("  Şube süresi    " + kargo.getSubeBeklemeBilgisi());
        }
        if (!kargo.kapandiMi()) System.out.println("  Kalan          " + KargoSistemi.mesafe(kargo,rota) + " · " + kargo.kalanSure());
        if (kargo.getKurye() != null) System.out.println("  Kurye          " + maskeleyici.ad(kargo.getKurye().ad()) + " · " + kargo.getKurye().arac());
        int tamamlanan = kargo.getKonumSirasi() * 5;
        System.out.println("  İlerleme       [" + "━".repeat(tamamlanan)
            + "┄".repeat(20 - tamamlanan) + "]  %" + (kargo.getKonumSirasi() * 25));
        TerminalGorunumu.bolum("KARGO NEREDE?");
        for (int i = 0; i < rota.size(); i++) {
            String isaret = i < kargo.getKonumSirasi() ? "●" : i == kargo.getKonumSirasi() ? "◆" : "○";
            System.out.println("  " + isaret + "  " + rota.get(i).getAd()
                + (i == kargo.getKonumSirasi() ? "  ← KARGO BURADA" : ""));
            if (i < rota.size() - 1) System.out.println(i < kargo.getKonumSirasi() ? "  ┃" : "  ┊");
        }
        TerminalGorunumu.bolum("HAREKETLER");
        for (KargoHareketi hareket : kargo.getHareketler()) {
            System.out.println("  " + hareket.getZaman() + "  " + hareket.getKonum()
                + "  " + guvenliAciklama(hareket));
        }
        if (kargo.getDurum() == KargoDurumu.TESLIM_EDILDI) {
            TerminalGorunumu.bolum("TESLİMAT ÖZETİ");
            System.out.println("  Zaman          " + kargo.getTeslimZamani());
            System.out.println("  Teslim alan    " + maskeleyici.ad(kargo.getTeslimAlan()));
            System.out.println("  Teslimat türü  " + kargo.getTeslimatTercihi().getBaslik());
            System.out.println("  Deneme sayısı  " + (kargo.getTeslimatDenemesi() + 1));
        }
    }

    static String guvenliAciklama(KargoHareketi hareket) {
        String aciklama = hareket.getAciklama();
        if (aciklama.startsWith("Teslim alan:")) return "Teslim tamamlandı.";
        if (aciklama.startsWith("Teslim edilemedi:")) return "Teslim edilemedi.";
        if (aciklama.startsWith("Teslimat tercihi:")) return "Teslimat tercihi değiştirildi.";
        if (hareket.getDurum() == KargoDurumu.IADE_YOLUNDA || hareket.getDurum() == KargoDurumu.IADE_EDILDI
                || aciklama.equals("Teslimat doğrulanmadı. Kargo üç gün şubede bekleyecek.")) return aciklama;
        if (aciklama.equals("Yeniden dağıtıma çıkarıldı.")) return aciklama;
        if (aciklama.equals("Konuma ulaştı.") || aciklama.equals("Kargo kaydı oluşturuldu.")
                || aciklama.equals("Şubeye ulaştı. Üç gün içinde teslim alınabilir.")) return aciklama;
        return hareket.getDurum().getBaslik();
    }
}
