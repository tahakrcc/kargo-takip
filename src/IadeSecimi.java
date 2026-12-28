import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

record IadeSecimi(Siparis siparis, String kod, List<SepetKalemi> kalemler, int tutar, LocalDateTime son) {
    static List<IadeSecimi> liste(KargoSistemi sistem, Siparis s) {
        if (s.getTakipNumarasi() == null) return List.of();
        var teslim = sistem.kargoBul(s.getTakipNumarasi());
        if (teslim.getDurum() != KargoDurumu.TESLIM_EDILDI) return List.of();
        var zaman = teslim.getHareketler().stream().filter(h -> h.getDurum() == KargoDurumu.TESLIM_EDILDI)
            .findFirst().map(KargoHareketi::getZamanDegeri).orElse(null);
        var simdi = SunumSaati.simdi();
        if (zaman == null || simdi.isBefore(zaman) || simdi.isAfter(zaman.plusDays(14))) return List.of();
        var son = zaman.plusDays(14);
        var iadeler = sistem.getIadeler().stream().filter(i -> i.getSiparis() == s &&
            i.getDurum() != IadeDurumu.REDDEDILDI).toList();
        var liste = new ArrayList<IadeSecimi>();
        if (iadeler.isEmpty() && s.getKalemler().stream().allMatch(k -> s.getHesap().getEnvanterAdet(k.getUrun()) >= k.getAdet()))
            liste.add(new IadeSecimi(s,"hepsi",s.getKalemler(),s.getGenelToplam(),son));

        // İndirim ve kargo dahil ödenen tutarı paylaştır. Yuvarlama farkı son üründe kapanır.
        int bas = 0;
        for (var k : s.getKalemler()) {
            var urun = k.getUrun();
            int donen = 0;
            boolean acik = false;
            for (var i : iadeler) {
                for (var parca : i.kalemler()) if (parca.getUrun() == urun) {
                    donen += parca.getAdet();
                    if (i.getDurum() != IadeDurumu.TAMAMLANDI) acik = true;
                }
            }
            int sinir = Math.min(k.getAdet() - donen, s.getHesap().getEnvanterAdet(urun));
            int fiyat = k.getTutar() / k.getAdet();
            int ilk = bas + donen * fiyat;
            for (int adet = 1; !acik && adet <= sinir; adet++) {
                if (s.getKalemler().size() == 1 && adet == k.getAdet()) continue;
                int tutar = pay(s, ilk + adet * fiyat) - pay(s, ilk);
                liste.add(new IadeSecimi(s,urun.getId()+"-"+adet,List.of(new SepetKalemi(k,adet)),tutar,son));
            }
            bas += k.getTutar();
        }
        return liste;
    }

    private static int pay(Siparis s, int fiyat) {
        return (int)((long) fiyat * s.getGenelToplam() / s.getUrunTutari());
    }

    String tarih() { return son.format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")); }
    String ozet() { return hepsi() ? "Tüm sipariş · " + siparis.getOzet() : kalemler.getFirst().getUrunAdi()+" × "+kalemler.getFirst().getAdet(); }
    boolean hepsi() { return kod.equals("hepsi"); }
    public String toString() { return siparis.getNumara() + " · " + ozet() + " · " + tutar + " TL"; }
}
