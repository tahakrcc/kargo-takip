import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

final class GorevliSayfasi extends Sayfa {
    private final Gorevli gorevli;

    GorevliSayfasi(UygulamaPenceresi pencere) {
        super(pencere);
        gorevli = new Gorevli(aktifHesap.getAd(), aktifHesap.getTelefon());
    }

    private int kargoFiltresi;
    String atamaUyarisi = "";

    private void sunumGunuSec() {
        IslemFormu form = new IslemFormu();
        var gun = form.sayi("İlerlenecek gün", 1, 1, 30);
        String aciklama =
                "Teslimat kodu girilmezse ertesi gün kargo şubeye geçer.\n"
                        + "Üç gün alınmazsa iadeye çıkar, ertesi gün göndericiye döner.\n\n"
                        + "Sunumda yapılan değişiklikler uygulama kapanınca silinir.";
        if (!Pencere.onay(pencere,new Object[] {aciklama, form},"Gün ilerlet  ·  " + SunumSaati.tarih(),"Günü ilerlet")) return;
        try {
            gun.commitEdit();
            var sonuc = sistem.gunIlerlet(aktifHesap, (int) gun.getValue());
            kargoFiltresi = 0;
            sayfaAc("gorevli");
            JTextArea metin =
                    new JTextArea(String.join("\n\n", sonuc), Math.min(15, sonuc.size() * 2), 50);
            metin.setEditable(false);
            metin.setLineWrap(true);
            metin.setWrapStyleWord(true);
            metin.setFont(ArayuzStili.yazi(14, Font.PLAIN));
            metin.setForeground(LACIVERT);
            metin.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
            metin.setCaretPosition(0);
            Pencere.bilgi(pencere,new JScrollPane(metin),"Gün sonu  ·  " + SunumSaati.tarih(),JOptionPane.PLAIN_MESSAGE);
        } catch (java.text.ParseException hata) {
            Pencere.uyari(pencere,"1 ile 30 arasında gün seçin.");
        } catch (IllegalArgumentException | IllegalStateException hata) {
            hataGoster(hata);
        }
    }

    JPanel gorevliSayfasi() {
        boolean yonetici = aktifHesap.getRol() == HesapRolu.YONETICI;
        JPanel sayfa = sayfaIskeleti(yonetici ? "Yönetici paneli" : "Görevli paneli",
                "Siparişleri onaylayın ve gönderileri yönetin.");
        JPanel liste = dikeyAlan();
        long siparisSayisi =
                sistem.getSiparisler().stream()
                        .filter(s -> s.getDurum() == SiparisDurumu.BEKLIYOR)
                        .count();
        long gonderiSayisi =
                sistem.getGonderiler().stream()
                        .filter(g -> g.getDurum() == GonderiDurumu.GOREVLI_ONAYI)
                        .count();
        long iadeSayisi =
                sistem.getIadeler().stream()
                        .filter(i -> i.getDurum() == IadeDurumu.BEKLIYOR)
                        .count();
        long teslim =
                sistem.kargolariGetir().stream()
                        .filter(k -> k.getDurum() == KargoDurumu.TESLIM_EDILDI)
                        .count();
        ozetEkle(liste, siparisSayisi + gonderiSayisi + iadeSayisi, teslim);
        if (yonetici) sunumEkle(liste);
        if (pencere.bulutYoneticisi()) otomatikAtamaEkle(liste);
        siparisleriEkle(liste, siparisSayisi);
        gonderileriEkle(liste, gonderiSayisi);
        iadeleriEkle(liste, iadeSayisi);
        kargolariEkle(liste);
        sayfa.add(kaydir(liste), BorderLayout.CENTER);
        return sayfa;
    }

    private void ozetEkle(JPanel liste, long bekleyen, long teslim) {
        JPanel ozet = new JPanel(new GridLayout(1, 3, 12, 0));
        ozet.setOpaque(false);
        ozet.setAlignmentX(Component.LEFT_ALIGNMENT);
        ozet.add(istatistik("Onay bekleyen", bekleyen, "siparisler", new Color(0xa65b14)));
        ozet.add(
                istatistik(
                        "Yoldaki kargolar",
                        sistem.kargolariGetir().stream().filter(k -> !k.kapandiMi()).count(),
                        "takip",
                        ArayuzStili.MAVI));
        ozet.add(istatistik("Teslim edilen", teslim, "envanter", ArayuzStili.YESIL));
        liste.add(ozet);
        liste.add(Box.createVerticalStrut(14));
    }

    private void otomatikAtamaEkle(JPanel liste) {
        boolean acik = pencere.eceyeOtomatikAta();
        var satir = kart();
        satir.setLayout(new BorderLayout(12,0));
        satir.setBorder(BorderFactory.createEmptyBorder(12,16,12,16));
        var bilgi = dikeyAlan();
        bilgi.add(yazi("Ece Kaya  ·  " + (acik ? "Otomatik atama açık" : "Otomatik atama kapalı"),
            15, Font.BOLD, acik ? ANA : LACIVERT));
        bilgi.add(Box.createVerticalStrut(4));
        boolean hata = acik && !atamaUyarisi.isBlank();
        bilgi.add(yazi(hata ? atamaUyarisi : "Siparişler onaylanır ve Ece’ye atanır. Zimmeti Ece alır.",
            13, Font.PLAIN, hata ? ArayuzStili.UYARI : SOLUK));
        satir.add(bilgi);
        var sec = dugme(acik ? "Atamayı durdur" : "Otomatik ata", !acik);
        sec.addActionListener(e -> {
            if (!acik && !Pencere.onay(pencere,
                "Bekleyen ve yeni mağaza siparişleri bu oturumda otomatik onaylanıp varış deposuna alınacak ve Ece’ye atanacak.",
                "Otomatik atama", "Etkinleştir")) return;
            pencere.otomatikAtamaSec(!acik);
            sayfaAc("gorevli");
        });
        satir.add(sec, BorderLayout.EAST);
        liste.add(Box.createVerticalStrut(10));
        liste.add(satir);
    }

    private void sunumEkle(JPanel liste) {
        var satir = kart();
        satir.setLayout(new BorderLayout(12,0));
        satir.setBorder(BorderFactory.createEmptyBorder(12,16,12,10));
        var bilgi = dikeyAlan();
        bilgi.add(yazi("Sunum  ·  " + SunumSaati.tarih(),15,Font.BOLD,LACIVERT));
        bilgi.add(Box.createVerticalStrut(4));
        bilgi.add(yazi(SunumSaati.aktif() ? "Geçici oturumda değişiklikler kaydedilmez."
            : "Gün ilerletmek geçici oturum başlatır.",13,Font.PLAIN,SOLUK));
        satir.add(bilgi);
        var ileri = dugme("Gün ilerlet", false);
        ileri.addActionListener(e -> sunumGunuSec());
        var harita = git("Canlı harita", "canli", false);
        harita.setIcon(new Simge("canli",18));
        satir.add(islemler(harita, ileri), BorderLayout.EAST);
        liste.add(satir);
    }

    private JPanel onayDugmeleri(String kayit, Runnable kabul, Runnable ret) {
        return islemler(islem("Reddet", "gorevli", () -> {
            if (Pencere.onay(pencere,kayit,"Talep reddedilsin mi?","Reddet")) ret.run();
        }), anaIslem("Kabul et", "gorevli", () -> {
            if (Pencere.onay(pencere,kayit,"Talep kabul edilsin mi?","Kabul et")) kabul.run();
        }));
    }

    private void siparisleriEkle(JPanel liste, long siparisSayisi) {
        if (siparisSayisi > 0) liste.add(yazi("Onay bekleyen siparişler", 20, Font.BOLD, LACIVERT));
        liste.add(Box.createVerticalStrut(14));

        for (Siparis siparis : sistem.getSiparisler()) {
            if (siparis.getDurum() != SiparisDurumu.BEKLIYOR) {
                continue;
            }

            JPanel kart = kart();
            kart.setLayout(new BorderLayout(15, 0));
            JPanel bilgi = dikeyAlan();
            bilgi.add(
                    yazi(
                            siparis.getNumara() + "  ·  " + siparis.getOzet(),
                            16,
                            Font.BOLD,
                            LACIVERT));
            bilgi.add(Box.createVerticalStrut(5));
            bilgi.add(
                    yazi(
                            siparis.getPaket() + "  ·  " + para(siparis.getKargoUcreti()),
                            12,
                            Font.BOLD,
                            ANA));
            bilgi.add(
                    yazi(
                            siparis.getAlici().getAd() + "  ·  " + siparis.getAlici().getAdres(),
                            12,
                            Font.PLAIN,
                            SOLUK));
            kart.add(bilgi, BorderLayout.CENTER);
            kart.add(
                    onayDugmeleri(siparis.getNumara()+"  ·  "+siparis.getOzet()+"\n"+siparis.getAlici().getAd()+"  ·  "+para(siparis.getGenelToplam()),
                            () -> sistem.siparisKabulEt(gorevli, siparis.getNumara()),
                            () -> sistem.siparisReddet(gorevli, siparis.getNumara())),
                    BorderLayout.EAST);
            kart.setMaximumSize(new Dimension(1500, 105));
            liste.add(kart);
            liste.add(Box.createVerticalStrut(10));
        }
    }

    private void gonderileriEkle(JPanel liste, long gonderiSayisi) {
        if (gonderiSayisi > 0) {
            liste.add(yazi("Müşteri gönderi talepleri", 20, Font.BOLD, LACIVERT));
            liste.add(Box.createVerticalStrut(14));
        }
        for (GonderiTalebi talep : sistem.getGonderiler()) {
            if (talep.getDurum() != GonderiDurumu.GOREVLI_ONAYI) continue;

            JPanel satir = kart();
            satir.setLayout(new BorderLayout(12, 0));
            JPanel bilgiler = dikeyAlan();
            bilgiler.add(
                    yazi(
                            talep.getNumara()
                                    + "  ·  "
                                    + talep.getGonderici().getAd()
                                    + " → "
                                    + talep.getAlici().getAd()
                                    + "  ·  "
                                    + talep.getUrunAdi()
                                    + " x"
                                    + talep.getAdet(),
                            13,
                            Font.BOLD,
                            LACIVERT));
            bilgiler.add(yazi(talep.getAdres(), 12, Font.PLAIN, SOLUK));
            satir.add(bilgiler, BorderLayout.CENTER);
            satir.add(
                    yazi(talep.getPaket() + "  ·  " + para(talep.getUcret()), 12, Font.BOLD, ANA),
                    BorderLayout.SOUTH);
            satir.add(
                    onayDugmeleri(talep.getNumara()+"  ·  "+talep.getUrunAdi()+"\n"+talep.getAlici().getAd()+"  ·  "+para(talep.getUcret()),
                            () -> sistem.gonderiKabulEt(gorevli, talep.getNumara()),
                            () -> sistem.gonderiReddet(gorevli, talep.getNumara())),
                    BorderLayout.EAST);
            satir.setMaximumSize(new Dimension(1500, 112));
            liste.add(satir);
            liste.add(Box.createVerticalStrut(9));
        }
    }

    private void iadeleriEkle(JPanel liste, long iadeSayisi) {
        if (iadeSayisi > 0) {
            liste.add(yazi("İade talepleri", 20, Font.BOLD, LACIVERT));
            liste.add(Box.createVerticalStrut(14));
        }
        for (IadeTalebi iade : sistem.getIadeler()) {
            if (iade.getDurum() != IadeDurumu.BEKLIYOR) continue;

            JPanel satir = kart();
            satir.setLayout(new BorderLayout(12, 0));
            satir.add(
                    yazi(
                            iade.getNumara()
                                    + "  ·  "
                                    + iade.getSiparis().getHesap().getAd()
                                    + "  ·  "
                                    + iade.ozet()
                                    + "  ·  "
                                    + iade.getNeden(),
                            13,
                            Font.BOLD,
                            LACIVERT),
                    BorderLayout.CENTER);
            satir.add(
                    onayDugmeleri(iade.getNumara()+"  ·  "+iade.ozet()+"  ·  "+para(iade.getIadeTutari())+"\n"+iade.getNeden()+"\nEvden alım · "+Kurye.ECE.ad()+"\n"+sistem.iadeAdresi(iade.getSiparis()),
                            () -> sistem.evdenIadeOnayla(aktifHesap, iade.getNumara()),
                            () -> sistem.iadeReddet(gorevli, iade.getNumara())),
                    BorderLayout.EAST);
            satir.setMaximumSize(new Dimension(1500, 85));
            liste.add(satir);
            liste.add(Box.createVerticalStrut(9));
        }
    }

    private void kargolariEkle(JPanel liste) {
        JPanel baslik = yatay(8);
        baslik.add(yazi("Kargolar", 21, Font.BOLD, LACIVERT), BorderLayout.WEST);
        JButton yeni = dugme("+  Yeni kargo", true);
        yeni.addActionListener(
                e -> {
                    if (new KargoKayitFormu(hesapServisi, aktifHesap)
                                    .goster(pencere, sistem, gorevli)
                            != null) {
                        kargoFiltresi = 0;
                        sayfaAc("gorevli");
                    }
                });
        JComboBox<String> filtre =
                new JComboBox<>(
                        new String[] {
                            "Tümü",
                            "Devam edenler",
                            "Teslim edilenler",
                            "Teslim edilemeyenler",
                            "İptal edilenler"
                        });
        filtre.setSelectedIndex(kargoFiltresi);
        filtre.addActionListener(
                e -> {
                    kargoFiltresi = filtre.getSelectedIndex();
                    sayfaAc("gorevli");
                });
        baslik.add(islemler(filtre, yeni), BorderLayout.EAST);
        liste.add(baslik);
        liste.add(Box.createVerticalStrut(14));
        int gosterilen = 0;
        for (Kargo kargo : sistem.kargolariGetir().reversed()) {
            if (!filtreyeUyuyor(kargo)) continue;
            kargoKartiEkle(liste, kargo);
            gosterilen++;
        }
        if (gosterilen == 0)
            liste.add(
                    bosDurum(
                            "takip",
                            "Bu filtrede kargo yok",
                            "Diğer gönderiler için Tümü seçeneğini kullanın.",
                            null));
    }

    private boolean filtreyeUyuyor(Kargo kargo) {
        return switch (kargoFiltresi) {
            case 1 -> !kargo.kapandiMi();
            case 2 -> kargo.getDurum() == KargoDurumu.TESLIM_EDILDI;
            case 3 -> kargo.teslimatBasarisizMi();
            case 4 -> kargo.getDurum() == KargoDurumu.IPTAL;
            default -> true;
        };
    }

    private String islemAdi(Kargo kargo) {
        if (kargo.teslimatBasarisizMi()) return "Yeniden dağıt";
        if (kargo.magazaTeslimiBekliyor()) return "Mağazaya teslim et";
        if (kargo.subeSuresiDoldu()) return "İadeyi başlat";
        if (kargo.getDurum() == KargoDurumu.IADE_YOLUNDA) return "İadeyi tamamla";
        if (kargo.getDurum() != KargoDurumu.DAGITIMDA) return DepoIslemi.beklenen(kargo).toString();
        if (kargo.getTeslimatTercihi() == TeslimatTercihi.SUBEDEN) return "Şubeden teslim et";
        return "Teslimatı tamamla";
    }

    private void ilerlet(Kargo kargo) {
        try {
            if (kargo.teslimatBasarisizMi()) {
                sistem.yenidenDagitimaCikar(gorevli, kargo.getTakipNumarasi());
            } else if (kargo.getDurum() == KargoDurumu.DAGITIMDA && !kargo.subeSuresiDoldu()) {
                var form = new IslemFormu();
                var kod = new javax.swing.JPasswordField(16);
                boolean iade = sistem.iadeKargosuMu(kargo);
                form.bilgi("Takip numarası",kargo.getTakipNumarasi());
                if (!iade) {
                    ArayuzStili.alan(kod);
                    boolean sube = kargo.getTeslimatTercihi() == TeslimatTercihi.SUBEDEN;
                    form.ekle(sube ? "Şubeden alım kodu (4 hane)" : "Teslimat kodu (4 hane)",kod);
                }
                var teslimAlan = form.metin("Teslim alan kişi",iade ? "TK Mağaza İade Birimi" : kargo.getAlici().getAd());
                if (!form.onay(pencere,"Teslimat bilgileri","Teslimatı tamamla")) return;
                sistem.kargoIlerlet(
                        gorevli,
                        kargo.getTakipNumarasi(),
                        iade ? null : new String(kod.getPassword()).trim(),
                        teslimAlan.getText().trim());
            } else {
                sistem.kargoIlerlet(gorevli, kargo.getTakipNumarasi());
            }
            sayfaAc("gorevli");
        } catch (IllegalArgumentException | IllegalStateException hata) {
            hataGoster(hata);
        }
    }

    private void kargoKartiEkle(JPanel liste, Kargo kargo) {
        boolean tamam = kargo.getDurum() == KargoDurumu.TESLIM_EDILDI;
        JPanel kart = kart();
        kart.setLayout(new BorderLayout(15, 0));
        JPanel bilgi = dikeyAlan();
        Color durumRengi =
                kargo.teslimatBasarisizMi()
                        ? new Color(0xa54a1a)
                        : tamam ? ArayuzStili.YESIL : kargo.kapandiMi() ? SOLUK : ArayuzStili.MAVI;
        String simge =
                kargo.zimmetli()
                        ? "kurye"
                        : kargo.getDurum() == KargoDurumu.TRANSFERDE ? "gonderiler" : "envanter";
        kart.add(islemler(new Rozet(simge, durumRengi)), BorderLayout.WEST);
        bilgi.add(
                yazi(
                        kargo.getTakipNumarasi() + "  ·  " + kargo.getAlici().getAd(),
                        15,
                        Font.BOLD,
                        LACIVERT));
        bilgi.add(Box.createVerticalStrut(5));
        bilgi.add(
                yazi(
                        kargo.getGorunenDurum()
                                + "  ·  "
                                + sistem.getRota(kargo).get(kargo.getKonumSirasi()).getAd(),
                        12,
                        Font.PLAIN,
                        SOLUK));
        if (!kargo.getSubeBeklemeBilgisi().isEmpty())
            bilgi.add(yazi(kargo.getSubeBeklemeBilgisi(), 12, Font.BOLD, ANA));
        else if (!kargo.kapandiMi())
            bilgi.add(
                    yazi(
                            kargo.getTahminiTeslimat() + "  ·  " + kargo.sorumlu(),
                            12,
                            Font.BOLD,
                            ANA));
        kart.add(bilgi, BorderLayout.CENTER);
        JButton izle = dugme("Takip", false);
        izle.addActionListener(
                e -> {
                    pencere.takipAc(kargo.getTakipNumarasi());
                });
        if (kargo.getDurum() == KargoDurumu.VARIS_SUBESINDE
                || kargo.teslimatBasarisizMi() && kargo.getTeslimatDenemesi() >= 2) {
            JButton depo = dugme("Depoya git", true);
            depo.addActionListener(e -> pencere.depoAc(kargo.varisSubesi()));
            kart.add(islemler(izle, depo), BorderLayout.EAST);
        } else if (!kargo.kapandiMi()) {
            JButton ilerlet = dugme(islemAdi(kargo), true);
            ilerlet.addActionListener(olay -> ilerlet(kargo));
            JPanel islemler = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
            islemler.setOpaque(false);
            if (kargo.getDurum() == KargoDurumu.DAGITIMDA
                    && !kargo.teslimatBasarisizMi()
                    && kargo.getTeslimatTercihi() == TeslimatTercihi.ADRESE) {
                JButton basarisiz = dugme("Teslim edilemedi", false);
                basarisiz.addActionListener(
                        olay -> {
                            String neden =
                                    Pencere.sor(pencere,"Teslim edilememe nedeni:","Teslimat sorunu","","Sorunu bildir");
                            if (neden == null) return;
                            try {
                                sistem.teslimEdilemedi(gorevli, kargo.getTakipNumarasi(), neden);
                                sayfaAc("gorevli");
                            } catch (IllegalArgumentException | IllegalStateException hata) {
                                hataGoster(hata);
                            }
                        });
                islemler.add(basarisiz);
            }
            islemler.add(izle);
            islemler.add(ilerlet);
            kart.add(islemler, BorderLayout.EAST);
        } else kart.add(izle, BorderLayout.EAST);
        kart.setMaximumSize(new Dimension(1500, 99));
        liste.add(kart);
        liste.add(Box.createVerticalStrut(10));
    }
}
