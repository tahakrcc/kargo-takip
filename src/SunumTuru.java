// Her tur kendi mağazasını kullanır. Kaydedilen uygulamanın stokları ve saati değişmez.
final class SunumTuru {
    final KargoSistemi sistem=new KargoSistemi();
    private final HesapServisi hesaplar=new HesapServisi();
    private final Hesap musteri=hesaplar.musteriBul("taha");
    private final Hesap kurye=hesaplar.kuryeHesabi(Kurye.ECE);
    private final Gorevli gorevli=new Gorevli("Sunum","0000000000");
    final Siparis siparis;
    final Kargo kargo;
    String qr="";
    int adim=-1;

    SunumTuru(){
        var adres=new Adres("Çamlık","Lale","11","5").subeIle(Sube.YESILYURT);
        musteri.adresEkle(adres);
        musteri.sepeteEkle(sistem.getUrunler().get(2),1);
        siparis=sistem.sepettenSiparisOlustur(musteri,adres);
        kargo=sistem.siparisKabulEt(gorevli,siparis.getNumara());
    }

    void ilerle(int hedef){
        String no=kargo.getTakipNumarasi();
        while(adim<hedef){
            switch(++adim){
                case 4,7 -> sistem.kargoIlerlet(gorevli,no);
                case 8 -> {
                    var yonetici=hesaplar.tumHesaplar().stream().filter(h->h.getRol()==HesapRolu.YONETICI).findFirst().orElseThrow();
                    sistem.kuryeAta(yonetici,no,kurye.getKurye());
                    sistem.zimmetAl(kurye,no);
                    sistem.yaklasmalariKontrolEt(kurye.getKurye());
                    qr=sistem.teslimQr(musteri,kargo);
                }
            }
        }
    }

    void teslim(String kod){
        if(adim!=9 || qr.isEmpty() || !qr.equals(kod)) throw new IllegalArgumentException("Örnek teslim QR kodunu kontrol edin.");
        sistem.kuryeTeslimEt(kurye,kargo.getTakipNumarasi(),kod,musteri.getAd());
        qr="";
    }

    String aciklama(){
        if(kargo.kapandiMi()) return "Teslim edildi   ·   "+kargo.zimmetler().size()+" zimmet hareketi   ·   "+siparis.getKargoUcreti()+" TL kargo";
        if(adim>=8) return "Ece Kaya   ·   Sıra sizde   ·   Örnek QR doğrulaması";
        if(adim>=4) return kargo.cikisSubesi()+" → "+kargo.varisSubesi()+"   ·   "+kargo.getGorunenDurum();
        return siparis.getNumara()+"   ·   "+siparis.getOzet()+"   ·   "+siparis.getGenelToplam()+" TL";
    }
}
