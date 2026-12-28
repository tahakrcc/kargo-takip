import java.util.List;

final class KargoRotasi {
    private KargoRotasi() {}

    static List<Konum> dagitim(Kargo kargo, List<Konum> rota) {
        Sube cikis = kargo.cikisSubesi();
        Sube varis = kargo.varisSubesi();
        Konum ilk = cikis == Sube.MERKEZ ? rota.getFirst() : cikis.konum();
        Konum son = kargo.dolapGoz()>0 || kargo.getTeslimatTercihi() == TeslimatTercihi.SUBEDEN
            ? adlandir("Şubeden teslim", varis.konum())
            : varis.teslimNoktasi(kargo.getAlici().getAdres());
        return List.of(ilk, cikis.konum(), cikis.aktarma(varis, rota.get(2)), varis.konum(), son);
    }

    static List<Konum> gondericiyeDonus(Kargo kargo, List<Konum> rota) {
        Sube cikis = kargo.cikisSubesi();
        Sube varis = kargo.varisSubesi();
        return List.of(varis.konum(), adlandir("İade kabul", varis.konum()),
            cikis.aktarma(varis, rota.get(2)), cikis.konum(), adlandir("Gönderici", cikis.konum()));
    }

    static List<Konum> magazaIadesi(Kargo kargo, List<Konum> rota, String adres) {
        Sube cikis = kargo.cikisSubesi();
        Konum ilk = adlandir("İade noktası", cikis.teslimNoktasi(adres));
        Konum son = kargo.magazaTeslimiBekliyor() ? Sube.MERKEZ.konum() : rota.getLast();
        return List.of(ilk, cikis.konum(), cikis.aktarma(kargo.varisSubesi(), rota.get(2)), Sube.MERKEZ.konum(), son);
    }

    private static Konum adlandir(String ad, Konum yer) {
        return new Konum(ad, yer.getEnlem(), yer.getBoylam());
    }

    static String mesafe(Kargo k, List<Konum> yol) {
        if (k.kapandiMi()) return k.getGorunenDurum();
        double km = 0;
        for (int i = k.getKonumSirasi()+1; i < yol.size(); i++) {
            Konum a = yol.get(i-1), b = yol.get(i);
            km += Math.hypot((a.getEnlem()-b.getEnlem()) * 111.2,
                (a.getBoylam()-b.getBoylam()) * 111.2 * Math.cos(Math.toRadians(a.getEnlem())));
        }
        return String.format("≈ %.1f km", km);
    }
}
