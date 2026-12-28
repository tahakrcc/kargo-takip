import java.util.HashMap;
import java.util.Map;

// Sadece son ölçüm bellekte kalır. Bu sınıf kayıt dosyasına yazılmaz.
final class KuryeKonumlari {
    private record Olcum(Object oturum, Konum konum, long zaman) {}
    private final Map<Kurye, Olcum> son = new HashMap<>();
    private static final long GECERLILIK = 25_000;

    void guncelle(Kurye kurye, Object oturum, Map<String, String> form, long simdi) {
        try {
            double enlem = Double.parseDouble(form.getOrDefault("enlem", ""));
            double boylam = Double.parseDouble(form.getOrDefault("boylam", ""));
            double hata = Double.parseDouble(form.getOrDefault("dogruluk", ""));
            long zaman = Long.parseLong(form.getOrDefault("zaman", ""));
            if (!(hata >= 0 && hata <= 100) || zaman < simdi - GECERLILIK || zaman > simdi + 5000)
                throw new IllegalArgumentException("Güncel ve hassas konum bekleniyor.");
            var nokta = new YolRotasi.Nokta(enlem, boylam);
            Olcum onceki = son.get(kurye);
            if (onceki != null && onceki.zaman() >= zaman) return;
            var yer = new Konum("Kurye GPS", nokta.enlem(), nokta.boylam());
            son.put(kurye, new Olcum(oturum, yer, zaman));
        } catch (NumberFormatException hata) {
            throw new IllegalArgumentException("Konum bilgisi okunamadı.");
        }
    }

    Konum bul(Kurye kurye, long simdi) {
        Olcum olcum = son.get(kurye);
        if (olcum == null) return null;
        if (simdi - olcum.zaman() <= GECERLILIK) return olcum.konum();
        son.remove(kurye);
        return null;
    }

    void durdur(Object oturum) {
        son.values().removeIf(o -> o.oturum() == oturum);
    }

    void ayikla(java.util.Set<Kurye> aktif, long simdi) {
        son.entrySet().removeIf(kayit -> !aktif.contains(kayit.getKey())
            || simdi - kayit.getValue().zaman() > GECERLILIK);
    }

    void devir(KuryeKonumlari eski) { son.putAll(eski.son); }

    String aktar() {
        var satirlar = new StringBuilder();
        son.forEach((kurye, o) -> satirlar.append(kurye.plaka()).append(',')
            .append(o.konum().getEnlem()).append(',').append(o.konum().getBoylam())
            .append(',').append(o.zaman()).append(';'));
        return satirlar.toString();
    }

    void al(java.util.List<Kurye> ekip, String veri) {
        temizle();
        for (String satir : veri.split(";")) {
            String[] a = satir.split(",");
            if (a.length != 4) continue;
            for (Kurye k : ekip) if (k.plaka().equals(a[0])) {
                var yer = new Konum("Kurye GPS", Double.parseDouble(a[1]), Double.parseDouble(a[2]));
                son.put(k, new Olcum(this, yer, Long.parseLong(a[3])));
            }
        }
    }

    void temizle() { son.clear(); }
}
