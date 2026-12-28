import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

final class KargoMetni {
    private static final DateTimeFormatter TARIH = DateTimeFormatter.ofPattern("dd.MM HH:mm");
    private static final DateTimeFormatter SAAT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter SON_ALIM = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private KargoMetni() {}

    static String kuryeDurumu(Kargo kargo) {
        if (kargo.teslimatBasarisizMi()) {
            return kargo.getTeslimatDenemesi() >= 2 ? "Şubeye geri götür" : "Teslim edilemedi";
        }
        if (kargo.zimmetli()) return "Zimmetimde";
        if (kargo.getDurum() == KargoDurumu.VARIS_SUBESINDE) return "Teslim almaya hazır";
        return kargo.getGorunenDurum();
    }

    static String sorumlu(Kargo kargo) {
        if (kargo.kapandiMi()) return kargo.getGorunenDurum();
        if (kargo.iadedeMi()) return "Göndericiye dönüyor";
        if (kargo.getTeslimatTercihi() == TeslimatTercihi.SUBEDEN) return kargo.varisSubesi().konum().getAd();
        if (kargo.getKurye() == null) return "Kurye bekliyor";
        return kargo.getKurye().ad() + (kargo.zimmetli() ? " · Zimmetli" : " · Atandı");
    }

    static String depoOzeti(Kargo kargo) {
        String rota = kargo.cikisSubesi() + " → " + kargo.varisSubesi();
        String kurye = kargo.getKurye() == null ? "" : "  ·  " + kargo.getKurye().ad();
        return kargo.getTakipNumarasi() + "  ·  " + kargo.getGorunenDurum() + "  ·  " + rota + kurye;
    }

    static String kalanSure(LocalDateTime son) {
        long saniye = Duration.between(SunumSaati.simdi(), son).getSeconds();
        if (saniye < 0) return "Teslimat gecikti";
        return String.format("%02d:%02d:%02d kaldı", saniye / 3600, saniye / 60 % 60, saniye % 60);
    }

    static String subeBekleme(LocalDateTime son) {
        Duration kalan = Duration.between(SunumSaati.simdi(), son);
        if (kalan.isNegative() || kalan.isZero()) return "Bekleme süresi doldu";
        long gun = Math.max(1, (kalan.toSeconds() + 86399) / 86400);
        return gun + " gün kaldı · Son alım: " + son.format(SON_ALIM);
    }

    static String teslimatSaati(LocalDateTime randevu, LocalDateTime son) {
        if (randevu == null) return son.format(TARIH);
        return randevu.format(TARIH) + " – " + son.format(SAAT);
    }
}
