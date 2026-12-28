public class UygulamaVerisi implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private final KargoSistemi kargoSistemi;
    private final HesapServisi hesapServisi;
    private java.util.List<TelefonBildirimi> telefonKuyrugu;

    void kuyruguGuncelle() {
        telefonKuyrugu = kargoSistemi.telefonBildirimleri(hesapServisi);
    }

    java.util.List<TelefonBildirimi> telefonKuyrugu() {
        return telefonKuyrugu == null ? java.util.List.of() : telefonKuyrugu;
    }

    public UygulamaVerisi(KargoSistemi kargoSistemi, HesapServisi hesapServisi) {
        this.kargoSistemi = kargoSistemi;
        this.hesapServisi = hesapServisi;
    }

    public KargoSistemi getKargoSistemi() {
        return kargoSistemi;
    }

    public HesapServisi getHesapServisi() {
        return hesapServisi;
    }

    String eceyeHazirla(Hesap yonetici) {
        Yonetim.yetki(yonetici);
        var sistem = getKargoSistemi();
        var gorevli = new Gorevli(yonetici.getAd(), yonetici.getTelefon());
        if (hesapServisi.kuryeHesabi(Kurye.ECE) == null || !sistem.filo().uygun(Kurye.ECE))
            return "Ece veya aracı müsait değil.";

        String uyari = "";
        for (var siparis : sistem.getSiparisler(yonetici)) {
            if (siparis.getDurum() != SiparisDurumu.BEKLIYOR) continue;
            try {
                var varis = Sube.adresten(siparis.getAlici().getAdres());
                sistem.raflar().yerKontrol(varis);
                var kargo = sistem.siparisKabulEt(gorevli, siparis.getNumara());
                String no = kargo.getTakipNumarasi();
                sistem.depoIslemi(yonetici, kargo.cikisSubesi(), no, DepoIslemi.SEVK);
                sistem.depoIslemi(yonetici, varis, no, DepoIslemi.VARIS);
                sistem.kuryeAta(yonetici, no, Kurye.ECE);
                sistem.yonetim().kaydet(yonetici.getAd(), siparis.getNumara() + " · Otomatik atama · " + no);
            } catch (IllegalStateException | IllegalArgumentException hata) {
                uyari = siparis.getNumara() + " · " + hata.getMessage();
            }
        }
        return uyari;
    }
}
