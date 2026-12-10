public class Gorevli extends Kullanici {
    public Gorevli(String ad, String telefon) {
        super(ad, telefon);
    }

    @Override
    public String getRol() {
        return "Kargo görevlisi";
    }
}
