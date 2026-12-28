public interface KargoKaydi {
    Fiyatlandirma fiyatlandirma();
    Kargo kayitAc(Gorevli gorevli, Gonderici gonderici, Alici alici, String icerik, double kg, Paket paket);
}
