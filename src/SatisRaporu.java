import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

public final class SatisRaporu {
    private final Map<String, Long> gelir = new LinkedHashMap<>();
    private final Map<String, Integer> adet = new LinkedHashMap<>();
    private final List<String> performans = new ArrayList<>();

    public SatisRaporu(KargoSistemi sistem, Hesap h, int donem) {
        Yonetim.yetki(h);
        ChronoUnit birim = List.of(ChronoUnit.DAYS, ChronoUnit.WEEKS, ChronoUnit.MONTHS).get(donem);
        LocalDate son = SunumSaati.simdi().toLocalDate();
        if (donem == 1) son = son.minusDays(son.getDayOfWeek().getValue()-1);
        if (donem == 2) son = son.withDayOfMonth(1);
        DateTimeFormatter bicim = DateTimeFormatter.ofPattern(donem == 2 ? "MM/yy" : "dd.MM");
        Map<Siparis,List<IadeTalebi>> iadeler = new HashMap<>();
        for (IadeTalebi i : sistem.getIadeler()) {
            if (i.getDurum() == IadeDurumu.TAMAMLANDI) iadeler.computeIfAbsent(i.getSiparis(), k -> new ArrayList<>()).add(i);
        }
        for (int i = 6; i >= 0; i--) {
            LocalDateTime bas = son.minus(i, birim).atStartOfDay();
            long toplam = 0;
            for (Siparis s : sistem.getSiparisler()) {
                if (s.getDurum() != SiparisDurumu.KABUL_EDILDI) continue;
                LocalDateTime tarih = s.getTarih();
                if (tarih == null) tarih = sistem.kargoBul(s.getTakipNumarasi()).getHareketler().getFirst().getZamanDegeri();
                if (tarih.isBefore(bas) || !tarih.isBefore(bas.plus(1, birim))) continue;
                toplam += s.getGenelToplam();
                for (SepetKalemi k : s.getKalemler()) adet.merge(k.getUrun().getAd(), k.getAdet(), Integer::sum);
                for (var iade : iadeler.getOrDefault(s,List.of())) {
                    toplam -= iade.getIadeTutari();
                    for (var k : iade.kalemler()) adet.merge(k.getUrun().getAd(), -k.getAdet(), Integer::sum);
                }
            }
            gelir.put(bas.format(bicim), toplam);
        }
        Set<Kurye> ekip = new LinkedHashSet<>(sistem.yonetim().ekip(h));
        for (Kargo k : sistem.kargolariGetir()) if (k.getKurye() != null) ekip.add(k.getKurye());
        var teslimler = new HashMap<Kurye,Integer>();
        for (Kargo k : sistem.kargolariGetir())
            if(k.getKurye()!=null && k.getDurum()==KargoDurumu.TESLIM_EDILDI)
                teslimler.merge(k.getKurye(),1,Integer::sum);
        var sirali = ekip.stream().sorted(Comparator.comparingInt((Kurye k) -> teslimler.getOrDefault(k,0)).reversed()).toList();
        for (Kurye kurye : sirali) {
            var liste = sistem.kargolariGetir().stream().filter(k -> kurye.equals(k.getKurye())).toList();
            int teslim = teslimler.getOrDefault(kurye,0);
            long aktif = liste.stream().filter(k -> !k.kapandiMi()).count();
            double puan = liste.stream().mapToInt(Kargo::getPuan).filter(p -> p > 0).average().orElse(0);
            performans.add(kurye.ad() + "  ·  " + teslim + " teslim  ·  " + aktif + " aktif  ·  "
                + (puan == 0 ? "Puan yok" : String.format("%.1f / 5", puan)));
        }
    }

    public Map<String, Long> gelir() { return Collections.unmodifiableMap(gelir); }
    public List<String> kuryeler() { return List.copyOf(performans); }
    public List<String> urunler() {
        return adet.entrySet().stream().filter(e -> e.getValue()>0).sorted(Map.Entry.<String,Integer>comparingByValue().reversed())
            .map(e -> e.getKey() + "  ·  " + e.getValue() + " adet").toList();
    }
}
