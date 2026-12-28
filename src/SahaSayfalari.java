import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

final class SahaSayfalari extends Sayfa {
    SahaSayfalari(UygulamaPenceresi pencere) {
        super(pencere);
    }

    private Sube seciliSube = Sube.MERKEZ;

    Sube sube(){return seciliSube;}
    void subeSec(Sube sube) { seciliSube = sube; }

    private DepoIslemi depoIslemi = DepoIslemi.VARIS;

    private JPanel sayilar(String a, long x, String b, long y, String c, long z) {
        JPanel ozet = new JPanel(new GridLayout(1,3,12,0));
        ozet.setOpaque(false);
        ozet.setAlignmentX(Component.LEFT_ALIGNMENT);
        ozet.add(istatistik(a,x,"envanter",ArayuzStili.MAVI));
        ozet.add(istatistik(b,y,"takip",ArayuzStili.YESIL));
        ozet.add(istatistik(c,z,"gonderiler",new Color(0xa65b14)));
        return ozet;
    }

    JPanel depoSayfasi() {
        Depo depo = sistem.depo(aktifHesap,seciliSube);
        JPanel sayfa = sayfaIskeleti("Şube ve depo",seciliSube.il()+"   /   " + seciliSube + " şubesi   ·   "
            + String.format("%.2f kg",depo.agirlik()) + " depoda");
        JPanel liste = dikeyAlan();
        liste.add(sayilar("Depodaki paketler",depo.stok().size(),"Yoldaki paketler",depo.gelen().size(),
            "Kurye zimmetinde",depo.sahada().size()));
        liste.add(Box.createVerticalStrut(18));
        JPanel araclar = islemler();
        JComboBox<Sube> subeler = new JComboBox<>(Sube.values());
        subeler.setSelectedItem(seciliSube);
        subeler.addActionListener(e -> {
            seciliSube = (Sube) subeler.getSelectedItem();
            sayfaAc("depo");
        });
        JComboBox<DepoIslemi> tur = new JComboBox<>(DepoIslemi.values());
        tur.setSelectedItem(depoIslemi);
        tur.addActionListener(e -> depoIslemi = (DepoIslemi) tur.getSelectedItem());
        JTextField no = new JTextField(12);
        ArayuzStili.alan(no);
        JButton uygula = anaIslem("Uygula","depo",() -> sistem.depoIslemi(aktifHesap,seciliSube,no.getText(),depoIslemi));
        no.addActionListener(e -> uygula.doClick());
        araclar.add(subeler);
        araclar.add(tur);
        araclar.add(yazi("Takip no / barkod",13,Font.BOLD,SOLUK));
        araclar.add(no);
        araclar.add(uygula);
        araclar.add(islem("Geçmiş","depo",() -> zimmetGoster(sistem.kargoBul(new TakipBaglantisi().numara(no.getText())))));
        JPanel tarama = kart();
        tarama.setLayout(new BorderLayout());
        tarama.setBorder(BorderFactory.createEmptyBorder(12,9,17,9));
        tarama.add(araclar);
        liste.add(tarama);
        liste.add(Box.createVerticalStrut(12));
        liste.add(new DolapEkrani(sistem,seciliSube));
        liste.add(Box.createVerticalStrut(12));
        liste.add(new DepoPlani(sistem.raflar(),depo,pencere::takipAc));
        if (depo.stok().isEmpty() && depo.gelen().isEmpty() && depo.sahada().isEmpty()) {
            liste.add(Box.createVerticalStrut(18));
            liste.add(bosDurum("depo","Şubede aktif paket yok","Başka bir şube seçebilir veya yeni bir kargo kabul edebilirsiniz.",null));
        }
        depoGrubu(liste,"Şubeye gelenler",depo.gelen());
        depoGrubu(liste,"Depodaki paketler",depo.stok());
        depoGrubu(liste,"Kurye zimmetinde",depo.sahada());
        depoGrubu(liste,"Kabul bekleyen kayıtlar",sistem.kargolariGetir().stream()
            .filter(k -> k.getDurum() == KargoDurumu.HAZIRLANIYOR).toList());
        sayfa.add(kaydir(liste));
        return sayfa;
    }

    private void depoGrubu(JPanel liste, String baslik, List<Kargo> kargolar) {
        if (kargolar.isEmpty()) return;
        baslikEkle(liste,baslik + "   ·   " + kargolar.size());
        for (Kargo k : kargolar) {
            String no = k.getTakipNumarasi();
            var tuslar = new java.util.ArrayList<JButton>();
            DepoIslemi beklenen = DepoIslemi.beklenen(k);
            if (beklenen != null) tuslar.add(anaIslem(beklenen.toString(),"depo",() ->
                sistem.depoIslemi(aktifHesap,seciliSube,no,beklenen)));
            if (k.getTeslimatTercihi() == TeslimatTercihi.SUBEDEN && k.getDurum() == KargoDurumu.DAGITIMDA)
                tuslar.add(git("Görevli paneli","gorevli",false));
            if (k.getDurum() == KargoDurumu.VARIS_SUBESINDE)
                tuslar.add(islem(k.getKurye() == null ? "Kurye ata" : "Değiştir","depo",() -> kuryeSec(k)));
            tuslar.add(islem("Geçmiş","depo",() -> zimmetGoster(k)));
            simgeliSatir(liste,"depo",no + "   ·   " + k.getGorunenDurum(),k.cikisSubesi() + " → " + k.varisSubesi()
                + "    ·    " + k.getAgirlikKg() + " kg" + (k.getKurye() == null ? "" : "    ·    " + k.getKurye()),
                tuslar.toArray(JButton[]::new));
        }
    }

    private void zimmetGoster(Kargo k) {
        JTextArea alan = new JTextArea(13,54);
        alan.setEditable(false);
        alan.setLineWrap(true);
        alan.setWrapStyleWord(true);
        if (k.zimmetler().isEmpty()) alan.setText("Zimmet hareketi yok.");
        for (Zimmet z : k.zimmetler().reversed()) alan.append(z + "\n\n");
        alan.setCaretPosition(0);
        Pencere.bilgi(pencere,new JScrollPane(alan),k.getTakipNumarasi()+"  ·  Zimmet geçmişi",JOptionPane.PLAIN_MESSAGE);
    }

    JPanel kuryeSayfasi() {
        Kurye kurye = aktifHesap.getKurye();
        var rota = KuryeRotasi.olustur(sistem,aktifHesap);
        String bilgi = kurye.arac() + "    ·    " + kurye.plaka();
        if (!rota.duraklar().isEmpty()) {
            var ilk = rota.duraklar().getFirst();
            if (ilk.sira() == 1) bilgi += "    ·    " + ilk.durum() + "   " + ilk.kargo().getTakipNumarasi();
        }
        JPanel sayfa = sayfaIskeleti("Görevlerim",bilgi);
        JPanel liste = dikeyAlan();
        int sahada=rota.duraklar().size();
        long basarisiz=rota.duraklar().stream().filter(d->d.sira()==0).count();
        liste.add(sayilar("Atanan paketler",sahada+rota.atananlar().size(),"Zimmetimde",sahada,"Teslim edilemedi",basarisiz));
        liste.add(Box.createVerticalStrut(10));
        for (var i : sistem.iadeAlimlari(aktifHesap)) {
            var al = anaIslem("İade QR’ını okut","kurye",() -> {
                String qr = Pencere.sor(pencere,"Müşterinin iade QR kodunu okutun.",i.getNumara()+" · Evden alım","","Paketi teslim al");
                if (qr!=null) sistem.evdenIadeAl(aktifHesap,i.getNumara(),qr.strip());
            });
            simgeliSatir(liste,"iadeler","Evden alım · "+i.getNumara()+" · "+i.ozet(),
                i.getSiparis().getHesap().getAd()+"\n"+sistem.iadeAdresi(i.getSiparis()),al);
        }
        var tarama=yatay(12);
        var baslik=yazi("Rotam",19,Font.BOLD,LACIVERT);
        baslik.setIcon(new Simge("canli",21));
        baslik.setIconTextGap(9);
        tarama.add(baslik,BorderLayout.WEST);
        JTextField no=new JTextField(13);
        ArayuzStili.alan(no);
        var etiket=yazi("Takip no / QR",13,Font.BOLD,SOLUK);
        etiket.setLabelFor(no);
        JButton al=islem("Zimmete al","kurye",()->zimmetAl(no.getText()));
        JButton bul = anaIslem("Paketi aç", "kurye", () -> paketAc(no.getText().strip()));
        no.setToolTipText("Takip numarası girin veya USB QR okuyucuyla okutun.");
        no.addActionListener(e -> bul.doClick());
        tarama.add(islemler(etiket,no,bul,al),BorderLayout.EAST);
        if(sahada>0) tarama.add(islemler(islem("Plan","kurye",()->RotaPlani.goster(pencere,sistem,kurye)),
            islem("3D yük","kurye",()->YukEkrani.ac(pencere,sistem,kurye))));
        liste.add(tarama);
        liste.add(Box.createVerticalStrut(12));

        var detay=dikeyAlan();
        var alan=yatay(12);
        alan.setPreferredSize(new Dimension(740,310));
        sayfa.addComponentListener(new java.awt.event.ComponentAdapter() {
            public void componentResized(java.awt.event.ComponentEvent olay) {
                int yukseklik = Math.clamp(sayfa.getHeight()-438,250,440);
                alan.setPreferredSize(new Dimension(740,yukseklik));
                alan.setMaximumSize(new Dimension(Integer.MAX_VALUE,yukseklik));
                alan.revalidate();
            }
        });
        var isaretler=new KuryeIsaretleri(rota);
        var asamalar=rota.atananlar().stream().map(Kargo::getDurum).toList();
        var harita=new HaritaPaneli(sistem,isaretler,()->{
            if(rota.equals(KuryeRotasi.olustur(sistem,aktifHesap)) &&
                asamalar.equals(rota.atananlar().stream().map(Kargo::getDurum).toList())) return;
            SwingUtilities.invokeLater(()->{
                if(alan.isShowing()) sayfaAc("kurye");
            });
        });
        var duraklar=new KuryeDurakListesi(rota,harita);
        isaretler.secildiginde(d->{
            duraklar.sec(d);
            detay.removeAll();
            kuryePaketi(detay,d.kargo(),d.sira()==0?"":d.sira()+". durak    ·    ");
            Tema.uygula(detay);
            detay.revalidate();
            detay.repaint();
        });
        alan.add(harita);
        alan.add(duraklar,BorderLayout.EAST);
        liste.add(alan);
        liste.add(Box.createVerticalStrut(12));
        liste.add(detay);
        if(sahada>0) isaretler.sec(rota.duraklar().getFirst());
        if(!rota.atananlar().isEmpty()) {
            baslikEkle(liste,"Zimmet bekleyenler   ·   "+rota.atananlar().size());
            for(var k:rota.atananlar()) kuryePaketi(liste,k,k.varisSubesi()+" şubesi   ·   ");
        }
        sayfa.add(kaydir(liste));
        return sayfa;
    }

    private void kuryePaketi(JPanel liste,Kargo k,String baslik) {
        String takip = k.getTakipNumarasi();
        var tuslar = new java.util.ArrayList<JButton>();
        if (k.getDurum() == KargoDurumu.VARIS_SUBESINDE) {
            tuslar.add(anaIslem("Zimmete al","kurye",() -> zimmetAl(takip)));
        } else if (k.teslimatBasarisizMi() && k.getTeslimatDenemesi() < 2) {
            tuslar.add(islem("Yeniden dağıt","kurye",() -> sistem.kuryeYenidenDene(aktifHesap,takip)));
        } else if (k.zimmetli() && sistem.dagitim().dolapta(k)) {
            tuslar.add(anaIslem("Dolaba bırak","kurye",()->paketAc(takip)));
        } else if (k.zimmetli() && !k.teslimatBasarisizMi()) {
            tuslar.add(islem("Teslim edilemedi","kurye",() -> {
                String neden = Pencere.sor(pencere,"Teslim edilememe nedeni","Teslimat sorunu","","Sorunu bildir");
                if (neden != null) sistem.kuryeTeslimEdemedi(aktifHesap,takip,neden);
            }));
            JButton teslim = anaIslem("Teslim et","kurye",() -> kuryeTeslimFormu(k, ""));
            teslim.setIcon(new Simge("envanter",17));
            tuslar.add(teslim);
        }
        String sira = sistem.dagitim().sira(k).replace("Önünüzde 0 teslimat · ", "");
        int tutar = sistem.kasa().tutar(k);
        String tahsilat = tutar > 0 ? "Tahsilat " + para(tutar) : "Tahsilat yok";
        String bilgi = sistem.dagitim().bilgi(k);
        if (!bilgi.isBlank()) sira += " · " + bilgi;
        simgeliSatir(liste,"kurye",baslik + takip + "   ·   " + k.kuryeDurumu(),
            k.getAlici().getAd() + "   ·   " + k.getAlici().getTelefon() + "   ·   " + k.getAgirlikKg()
            + " kg\n" + k.getAlici().getAdres() + "\n" + sira + " · " + tahsilat,tuslar.toArray(JButton[]::new));
    }

    private void paketAc(String giris) {
        String[] parca = giris.split("/", 3);
        if (parca.length==3 && parca[0].equals("iade")) {
            if (Pencere.onay(pencere,parca[1]+" · Paket zimmetinize alınacak.","Evden iade","Paketi teslim al"))
                sistem.evdenIadeAl(aktifHesap,parca[1],giris);
            return;
        }
        boolean teslim = parca.length == 3 && parca[0].equals("teslim");
        Kargo k = sistem.gorevBul(aktifHesap, teslim ? parca[1] : giris);
        if(k.zimmetli() && sistem.dagitim().dolapta(k)){
            String etiket=Pencere.sor(pencere,k.varisSubesi()+" · Göz "+k.dolapGoz()+" · Paket etiketini okutun","Dolaba teslim",giris,"Dolaba bırak");
            if(etiket!=null) sistem.dagitim().birak(aktifHesap,k.getTakipNumarasi(),etiket);
            return;
        }
        if (teslim) k.kuryeKodu(giris);
        if (k.zimmetli() && !k.teslimatBasarisizMi()) {
            kuryeTeslimFormu(k, teslim ? giris : "");
            return;
        }
        String mesaj = k.getAlici().getAd() + "  ·  " + k.getAlici().getTelefon() + "\n"
            + k.getAlici().getAdres() + "\nTahsilat  ·  " + para(sistem.kasa().tutar(k)) + "\n" + k.kuryeDurumu();
        Pencere.bilgi(pencere,mesaj,k.getTakipNumarasi(),JOptionPane.PLAIN_MESSAGE);
    }

    private void zimmetAl(String barkod) {
        var k = sistem.gorevBul(aktifHesap,barkod);
        var ozet = new IslemFormu();
        ozet.bilgi("Takip numarası",k.getTakipNumarasi());
        ozet.bilgi("Alıcı",k.getAlici().getAd());
        ozet.bilgi("Adres",k.getAlici().getAdres());
        ozet.bilgi("Tahsilat",para(sistem.kasa().tutar(k)));
        if (ozet.onay(pencere,"Paket teslim alma","Zimmete al")) {
            sistem.zimmetAl(aktifHesap,barkod);
            Hareket.basari(pencere,"Paket zimmetinize alındı");
        }
    }

    private void kuryeTeslimFormu(Kargo k, String tarama) {
        IslemFormu form = new IslemFormu();
        form.ekle("Telefon", new javax.swing.JLabel(k.getAlici().getTelefon()));
        form.bilgi("Adres",k.getAlici().getAdres());
        form.ekle("Tahsilat", new javax.swing.JLabel(para(sistem.kasa().tutar(k))));
        JTextField ad = form.metin("Teslim alan kişi", k.getAlici().getAd());
        javax.swing.JPasswordField kod = null;
        if (!sistem.iadeKargosuMu(k)) {
            kod = new javax.swing.JPasswordField(tarama, 18);
            ArayuzStili.alan(kod);
            form.ekle("Teslimat QR veya 4 haneli kod", kod);
            kod.addActionListener(e -> ad.requestFocusInWindow());
            SwingUtilities.invokeLater(kod::requestFocusInWindow);
        }
        int yanit = Pencere.secenek(pencere,form,k.getTakipNumarasi() + "  ·  Teslimat",new String[]{"Teslimatı onayla", "Vazgeç"},"Vazgeç");
        if (yanit == 0) {
            sistem.kuryeTeslimEt(aktifHesap, k.getTakipNumarasi(), kod == null ? null : new String(kod.getPassword()).strip(), ad.getText());
            Hareket.basari(pencere,"Teslimat tamamlandı");
        }
    }
}
