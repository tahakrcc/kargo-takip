import java.util.ArrayList;
import java.util.List;

final class SahaIslemleri {
    private final KargoSistemi sistem;

    SahaIslemleri(KargoSistemi sistem) {
        this.sistem = sistem;
    }

    Depo depo(Hesap personel, Sube sube) {
        Yonetim.personel(personel);
        return new Depo(sube,sistem.kargolariGetir());
    }

    void depoIslemi(Hesap personel, Sube sube, String barkod, DepoIslemi islem) {
        Yonetim.personel(personel);
        Kargo k = sistem.kargoBul(new TakipBaglantisi().numara(barkod));
        String no = k.getTakipNumarasi();
        sistem.olaylar().kontrol(k);
        if (islem == null || islem != DepoIslemi.beklenen(k))
            throw new IllegalStateException("Bu paket seçilen depo işlemine uygun değil.");
        if (k.getDurum() == KargoDurumu.HAZIRLANIYOR) {
            sistem.raflar().yerKontrol(sube);
            k.cikisSec(sube);
        }
        if ((k.getDurum().transferOncesi() ? k.cikisSubesi() : k.varisSubesi()) != sube)
            throw new IllegalArgumentException("Bu gönderi seçili şubeye ait değil.");
        if (k.teslimatBasarisizMi()) {
            sistem.raflar().yerKontrol(sube);
            k.depoyaDon(personel.getAd(),sistem.iadeKargosuMu(k));
            sistem.yonetim().kaydet(personel.getAd(),no + " · Şubeye geri alındı · " + sube);
            sistem.kargoBildir(k,sube + " şubesine döndü. " + k.getGorunenDurum() + " " + k.getSubeBeklemeBilgisi());
        } else if (k.getDurum().transferOncesi() || k.getDurum() == KargoDurumu.TRANSFERDE) {
            sistem.kargoIlerlet(new Gorevli(personel.getAd(),personel.getTelefon()),no);
        } else throw new IllegalStateException("Bu paket için depo hareketi beklenmiyor.");
    }

    private Kurye ekipUyesi(Hesap h) {
        if (h == null || h.getRol() != HesapRolu.KURYE || h.getKurye() == null || !sistem.yonetim().ekipte(h.getKurye()))
            throw new IllegalArgumentException("Aktif kurye hesabı gerekli.");
        return h.getKurye();
    }

    List<Kargo> gorevler(Hesap hesap) {
        Kurye kurye = ekipUyesi(hesap);
        List<Kargo> liste = new ArrayList<>();
        for (Kargo kargo : sistem.kargolariGetir()) {
            if (kurye.equals(kargo.getKurye()) && !kargo.kapandiMi()) {
                liste.add(kargo);
            }
        }
        return List.copyOf(liste);
    }

    Kargo gorevBul(Hesap hesap, String barkod) {
        String no = new TakipBaglantisi().numara(barkod);
        for (Kargo kargo : gorevler(hesap)) {
            if (kargo.getTakipNumarasi().equals(no)) return kargo;
        }
        throw new IllegalArgumentException("Bu gönderi görev listenizde yok.");
    }

    private void zimmeteVer(Kargo k, Kurye kurye, String yapan) {
        sistem.olaylar().kontrol(k);
        sistem.filo().kontrol(kurye,List.of(k));
        sistem.mesai().kontrol(k.varisSubesi());
        boolean yeniTur = sistem.dagitim().rota(kurye).isEmpty();
        k.zimmetAl(kurye,yapan);
        if (yeniTur) sistem.sim().yeniTur(kurye);
        sistem.yonetim().kaydet(yapan,k.getTakipNumarasi() + " · Zimmete alındı · " + kurye);
        sistem.kargoBildir(k,"Kurye paketi teslim aldı. Dağıtımda.");
    }

    void zimmetAl(Hesap h, String barkod) {
        zimmeteVer(gorevBul(h, barkod),h.getKurye(),h.getAd());
    }

    private Kargo zimmetKontrol(Hesap h, String no) {
        Kargo k = gorevBul(h, no);
        if (!k.zimmetli()) throw new IllegalStateException("Önce depodan zimmete alın.");
        return k;
    }

    void kuryeTeslimEt(Hesap h, String no, String kod, String alan) {
        Kargo k = zimmetKontrol(h,no);
        String dogrulama = k.kuryeKodu(kod);
        sistem.kargoIlerlet(new Gorevli(h.getAd(),h.getTelefon()),k.getTakipNumarasi(),
            sistem.iadeKargosuMu(k) ? null : dogrulama, alan == null ? "" : alan);
    }

    void kuryeTeslimEdemedi(Hesap h, String no, String neden) {
        Kargo k = zimmetKontrol(h,no);
        if(sistem.dagitim().dolapta(k)) throw new IllegalStateException("Dolap teslimini kullanın.");
        sistem.teslimEdilemedi(new Gorevli(h.getAd(),h.getTelefon()),k.getTakipNumarasi(),neden);
    }

    void kuryeYenidenDene(Hesap h, String no) {
        Kargo k = zimmetKontrol(h,no);
        sistem.yenidenDagitimaCikar(new Gorevli(h.getAd(),h.getTelefon()),k.getTakipNumarasi());
    }

    void kuryeAta(Hesap h, String no, Kurye kurye) {
        if (kurye == null || !sistem.yonetim().ekip(h).contains(kurye)) throw new IllegalArgumentException("Kayıtlı bir kurye seçin.");
        Kargo k = sistem.kargoBul(no);
        sistem.olaylar().kontrol(k);
        sistem.filo().kontrol(kurye,List.of());
        k.kuryeAta(kurye);
        k.zimmetKaydet("Kurye atandı",h.getAd());
        sistem.yonetim().kaydet(h.getAd(), no + " · " + kurye);
        sistem.kargoBildir(k, "Kurye atandı · " + kurye);
    }

    Kurye kuryeOner(Hesap personel) {
        Kurye onerilen = null;
        int enAz = Integer.MAX_VALUE;
        List<Kargo> kargolar = sistem.kargolariGetir();
        for (Kurye kurye : sistem.yonetim().ekip(personel)) {
            if (!sistem.filo().uygun(kurye)) continue;
            int adet = 0;
            for (Kargo kargo : kargolar) {
                if (!kargo.kapandiMi() && kurye.equals(kargo.getKurye())) adet++;
            }
            if (adet < enAz) {
                enAz = adet;
                onerilen = kurye;
            }
        }
        return onerilen;
    }

    List<String> gunIlerlet(Hesap yonetici, int gun) {
        Yonetim.yetki(yonetici);
        if (gun < 1 || gun > 30) throw new IllegalArgumentException("1 ile 30 arasında gün seçin.");
        Gorevli gorevli = new Gorevli(yonetici.getAd(), yonetici.getTelefon());
        List<String> sonuc = new ArrayList<>();
        for (int i = 0; i < gun; i++) {
            SunumSaati.ileri();
            for (Kargo kargo : sistem.kargolariGetir()) {
                if (kargo.kapandiMi()) continue;
                String degisim = gunuIsle(kargo, gorevli, yonetici);
                if (degisim != null) {
                    String tarih = SunumSaati.tarih().substring(0, 5);
                    sonuc.add(tarih + "  " + kargo.getTakipNumarasi() + "  ·  " + degisim);
                }
            }
        }
        sistem.yonetim().kaydet(yonetici.getAd(), "Sunum " + gun + " gün ilerletildi.");
        if (sonuc.isEmpty()) sonuc.add("Bu sürede değişen kargo yok.");
        return List.copyOf(sonuc);
    }

    private String gunuIsle(Kargo kargo, Gorevli gorevli, Hesap yonetici) {
        try {
            sistem.olaylar().kontrol(kargo);
            if (kargo.subeSuresiDoldu() || kargo.getDurum() == KargoDurumu.IADE_YOLUNDA) {
                return sistem.geriGonder(kargo, gorevli);
            }
            if (kargo.getDurum() == KargoDurumu.DAGITIMDA) {
                return dagitimiKapat(kargo, gorevli);
            }
            return dagitimaHazirla(kargo, gorevli, yonetici);
        } catch (IllegalStateException hata) {
            return "Bekliyor · " + hata.getMessage();
        }
    }

    private String dagitimiKapat(Kargo kargo, Gorevli gorevli) {
        String no = kargo.getTakipNumarasi();
        sistem.filo().hareket(kargo);
        if (sistem.iadeKargosuMu(kargo)) {
            if (kargo.teslimatBasarisizMi() || kargo.magazaTeslimiBekliyor()) return kargo.getTahminiTeslimat();
            sistem.kargoIlerlet(gorevli, no);
            return "Mağazaya ulaştı. Ücret iade edildi.";
        }
        if (kargo.getTeslimatTercihi() == TeslimatTercihi.SUBEDEN) return kargo.getSubeBeklemeBilgisi();
        sistem.raflar().yerKontrol(kargo.varisSubesi());
        kargo.zimmetKaydet("Şubeye geri alındı", "Sunum · " + gorevli.getAd());
        sistem.temizle(kargo);
        kargo.subeyeBirak(kargo.varisSubesi().konum().getAd());
        String mesaj = "Teslimat doğrulanmadı. Şubede 3 gün bekleyecek.";
        sistem.kargoBildir(kargo, mesaj + " " + kargo.getSubeBeklemeBilgisi());
        sistem.yonetim().kaydet(gorevli.getAd(), no + " · " + mesaj);
        return mesaj;
    }

    private String dagitimaHazirla(Kargo kargo, Gorevli gorevli, Hesap yonetici) {
        String no = kargo.getTakipNumarasi();
        if (kargo.getDurum() == KargoDurumu.HAZIRLANIYOR) sistem.kargoIlerlet(gorevli, no);
        boolean hazir = kargo.getDurum() == KargoDurumu.TRANSFERDE || kargo.getDurum() == KargoDurumu.VARIS_SUBESINDE;
        if (!hazir) sistem.kargoIlerlet(gorevli, no);
        if (kargo.randevuBekliyor()) return "Randevu bekleniyor  ·  " + kargo.getTahminiTeslimat();
        if (!hazir && SunumSaati.simdi().isBefore(kargo.sonSaat())) return kargo.getGorunenDurum();
        if (kargo.getDurum() == KargoDurumu.TRANSFERDE) sistem.kargoIlerlet(gorevli, no);
        if (kargo.getDurum() == KargoDurumu.VARIS_SUBESINDE) {
            if (kargo.getKurye() == null) {
                Kurye secim = sistem.dagitim().oner(yonetici, kargo);
                if (secim == null) return "Kurye bekleniyor";
                kuryeAta(yonetici, no,secim);
            }
            zimmeteVer(kargo, kargo.getKurye(),"Sunum · " + yonetici.getAd());
        }
        if (kargo.getDurum() != KargoDurumu.DAGITIMDA) return kargo.getGorunenDurum();
        if (sistem.iadeKargosuMu(kargo)) return "İade mağazaya gidiyor.";
        if (kargo.getTeslimatTercihi() == TeslimatTercihi.SUBEDEN) return "Şubede  ·  " + kargo.getSubeBeklemeBilgisi();
        return "Dağıtımda  ·  4 haneli teslimat kodu bekleniyor.";
    }
}
