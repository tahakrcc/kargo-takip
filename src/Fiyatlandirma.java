import java.util.Map;

public interface Fiyatlandirma {
    Tarife tarife();
    Map<String, Integer> uygunKuponlar(Hesap hesap);
    int indirim(Hesap hesap, String kod, int tutar);
}
