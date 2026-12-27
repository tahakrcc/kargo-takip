import java.util.List;

public final class Depo {
    private final Sube sube;
    private final List<Kargo> stok;
    private final List<Kargo> gelen;
    private final List<Kargo> sahada;

    Depo(Sube sube, List<Kargo> kargolar) {
        this.sube = java.util.Objects.requireNonNull(sube);
        stok = kargolar.stream().filter(k -> k.depoSubesi() == sube).toList();
        gelen = kargolar.stream().filter(k -> k.varisSubesi() == sube
            && k.getDurum() == KargoDurumu.TRANSFERDE).toList();
        sahada = kargolar.stream().filter(k -> k.varisSubesi() == sube && k.zimmetli()).toList();
    }

    public Sube sube() { return sube; }
    public List<Kargo> stok() { return stok; }
    public List<Kargo> gelen() { return gelen; }
    public List<Kargo> sahada() { return sahada; }
    public double agirlik() { return stok.stream().mapToDouble(Kargo::getAgirlikKg).sum(); }
}
