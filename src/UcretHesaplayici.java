public class UcretHesaplayici {
    public int hesapla(double agirlikKg) {
        return Tarife.standart().hesapla(agirlikKg, Paket.standart());
    }
}
