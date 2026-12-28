final class TeslimatIslemleri {
    private final KargoSistemi sistem;
    private final MagazaIslemleri magaza;

    TeslimatIslemleri(KargoSistemi sistem, MagazaIslemleri magaza) {
        this.sistem = sistem;
        this.magaza = magaza;
    }

    private Kargo hareketIcinBul(Gorevli gorevli, String takipNumarasi) {
        if (gorevli == null) throw new IllegalArgumentException("Görevli gerekli.");
        Kargo kargo = sistem.kargoBul(takipNumarasi);
        sistem.olaylar().kontrol(kargo);
        if(sistem.sim().kriz.bekliyor(kargo)) throw new IllegalStateException("Önce simülasyondaki krizi çözün.");
        return kargo;
    }

    void kargoIlerlet(Gorevli gorevli, String takipNumarasi, String teslimKodu, String teslimAlan) {
        Kargo kargo = hareketIcinBul(gorevli, takipNumarasi);
        if (kargo.subeSuresiDoldu() || kargo.getDurum() == KargoDurumu.IADE_YOLUNDA) {
            if (teslimKodu != null) throw new IllegalStateException("Teslim alma süresi doldu. Kargo iade edilmeli.");
            geriGonder(kargo, gorevli);
            return;
        }
        IadeTalebi iade = sistem.iadeBulKargodan(kargo);
        if (iade != null && kargo.getDurum() == KargoDurumu.DAGITIMDA && teslimKodu == null) {
            teslimKodu = kargo.getTeslimKodu();
        }

        String alan = teslimAlan == null ? kargo.getAlici().getAd() : teslimAlan;
        hareketiKontrolEt(kargo, teslimAlan);
        if (kargo.getDurum() == KargoDurumu.DAGITIMDA) sistem.belge().kontrol(kargo, alan);
        if(kargo.zimmetli() && sistem.dagitim().dolapta(kargo)) throw new IllegalStateException("Önce dolaba bırakın.");
        kargo.ilerlet(sistem.getRota(kargo), teslimKodu, alan);
        if(sistem.dagitim().hazir(kargo)) sistem.dagitim().yerlesti(kargo);
        if(kargo.dolapGoz()>0 && kargo.kapandiMi()) kargo.kapakAc();
        hareketiKaydet(kargo, gorevli, takipNumarasi);
        if (kargo.getDurum() == KargoDurumu.TESLIM_EDILDI) {
            teslimatiTamamla(kargo, iade);
        }
        durumuBildir(kargo);
    }

    private void hareketiKontrolEt(Kargo kargo, String teslimAlan) {
        switch (kargo.getDurum()) {
            case HAZIRLANIYOR -> sistem.raflar().yerKontrol(kargo.cikisSubesi());
            case KABUL_EDILDI -> sistem.mesai().kontrol(kargo.cikisSubesi());
            case TRANSFERDE -> sistem.raflar().yerKontrol(kargo.varisSubesi());
            case DAGITIMDA -> {
                if (teslimAlan != null) sistem.dagitim().kontrol(kargo, teslimAlan);
                if (!kargo.zimmetli() && !sistem.dagitim().dolapta(kargo)) {
                    sistem.mesai().kontrol(kargo.varisSubesi());
                }
            }
            default -> {}
        }
        sistem.filo().hareket(kargo);
        sistem.kasa().kontrol(kargo);
    }

    private void hareketiKaydet(Kargo kargo, Gorevli gorevli, String takipNumarasi) {
        if (kargo.getDurum() != KargoDurumu.TRANSFERDE) sistem.filo().indir(kargo);
        kargo.zimmetKaydet(kargo.getGorunenDurum(), gorevli.getAd());
        sistem.yonetim().kaydet(gorevli.getAd(), takipNumarasi + " · " + kargo.getGorunenDurum());
    }

    private void teslimatiTamamla(Kargo kargo, IadeTalebi iade) {
        sistem.simulasyonaBildir(kargo);
        sistem.kasa().tamamla(kargo);
        magaza.teslimAlindi(kargo, iade);
    }

    private void durumuBildir(Kargo kargo) {
        String mesaj = kargo.getGorunenDurum();
        if (!kargo.getSubeBeklemeBilgisi().isEmpty())
            mesaj += ". " + kargo.varisSubesi().konum().getAd() + " · " + kargo.getSubeBeklemeBilgisi();
        sistem.kargoBildir(kargo, mesaj);
        if (kargo.getDurum() == KargoDurumu.TESLIM_EDILDI) sistem.yaklasmalariKontrolEt(kargo.getKurye());
    }

    void teslimEdilemedi(Gorevli gorevli, String takipNumarasi, String neden) {
        Kargo kargo = hareketIcinBul(gorevli, takipNumarasi);
        sistem.filo().hareket(kargo);
        kargo.teslimEdilemedi(neden, sistem.getRota(kargo).get(kargo.getKonumSirasi()).getAd());
        sistem.temizle(kargo);
        kargo.zimmetKaydet("Teslim edilemedi", gorevli.getAd());
        sistem.yonetim().kaydet(gorevli.getAd(), takipNumarasi + " · " + kargo.getGorunenDurum());
        sistem.kargoBildir(kargo, "Teslim edilemedi. Neden: " + neden.trim() + " · " + kargo.getTahminiTeslimat()
            + " " + kargo.getSubeBeklemeBilgisi());
        sistem.yaklasmalariKontrolEt(kargo.getKurye());
    }

    void yenidenDagitimaCikar(Gorevli gorevli, String takipNumarasi) {
        Kargo kargo = hareketIcinBul(gorevli, takipNumarasi);
        sistem.filo().hareket(kargo);
        kargo.yenidenDagitimaCikar(sistem.getRota(kargo).get(kargo.getKonumSirasi()).getAd());
        sistem.yonetim().kaydet(gorevli.getAd(), takipNumarasi + " · " + kargo.getGorunenDurum());
        kargo.zimmetKaydet("Yeniden dağıtım", gorevli.getAd());
        sistem.kargoBildir(kargo, "Yeniden dağıtıma çıkarıldı");
        sistem.yaklasmalariKontrolEt(kargo.getKurye());
    }

    String geriGonder(Kargo k, Gorevli gorevli) {
        String no = k.getTakipNumarasi();
        boolean basliyor = k.subeSuresiDoldu();
        sistem.mesai().kontrol(basliyor ? k.varisSubesi() : k.cikisSubesi());
        String sonuc = basliyor ? "Şubeden alınmadı. İade yolunda." : "Göndericiye iade edildi.";
        sonuc += magaza.geriGonder(no, basliyor);
        if (basliyor) k.iadeBaslat(k.varisSubesi().konum().getAd());
        else k.iadeTamamla("Gönderici");
        k.zimmetKaydet(k.getGorunenDurum(), gorevli.getAd());
        sistem.yonetim().kaydet(gorevli.getAd(), no + " · " + sonuc);
        sistem.kargoBildir(k, sonuc);
        return sonuc;
    }
}
