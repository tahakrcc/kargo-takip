public class Gonderici extends Kullanici {
    public Gonderici(String ad, String telefon) {
        super(ad, telefon);
    }

    @Override
    public String getRol() {
        return "Gönderici";
    }
}
