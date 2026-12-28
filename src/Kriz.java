import java.util.*;
import javax.swing.*;

final class Kriz {
    static final String[] TUR={"Araç arızası","Yol kapandı","Trafik kazası","Depo dolu","Vardiya bitti","Yanlış araca yüklendi"};
    private final KargoSistemi s;
    private Kargo hedef;
    private int tur;
    private List<Kargo> etkilenen=List.of();
    private Kurye yedek;
    private Sube sube;

    Kriz(KargoSistemi s){this.s=s;}
    boolean bekliyor(Kargo k){return etkilenen.contains(k);}
    String durum(){return hedef==null?"":TUR[tur]+" · "+hedef.getTakipNumarasi();}
    private boolean uygun(Kargo k,int tip){
        return s.sim().ornekMi(k) && (tip==3?k.getDurum()==KargoDurumu.TRANSFERDE:k.zimmetli() && !k.teslimatBasarisizMi());
    }
    void baslat(Hesap h,int tip,Kargo k){
        Yonetim.yetki(h);
        if(hedef!=null || tip<0 || tip>=TUR.length || !uygun(k,tip)) throw new IllegalStateException("Uygun örnek gönderi seçin.");
        hedef=k;
        tur=tip;
        etkilenen=s.kargolariGetir().stream().filter(t->uygun(t,tip) && switch(tip){
            case 3 -> t.varisSubesi()==k.varisSubesi();
            case 1,5 -> t==k;
            default -> k.getKurye().equals(t.getKurye());
        }).toList();
        bildir("Beklemede · "+TUR[tip]);
        s.akis().yenile();
    }

    private void bildir(String metin){
        for(var k:etkilenen){
            k.notEkle(metin);
            s.kargoBildir(k,metin);
        }
    }

    String oner(){
        if(tur==3){
            sube=Arrays.stream(Sube.values()).filter(b->b!=hedef.varisSubesi() && s.mesai().uygun(b)
                && s.raflar().sinir(b)-s.raflar().adet(b)>=etkilenen.size())
                .min(Comparator.comparingDouble(b->Dagitim.km(hedef.varisSubesi().konum(),b.konum()))).orElse(null);
            return sube==null?"":sube+" şubesine yönlendir";
        }
        var ekip=new ArrayList<>(s.yonetim().kayitliEkip());
        ekip.sort(Comparator.comparingInt(k->s.filo().yuk(k).size()));
        for(var k:ekip) if(!k.equals(hedef.getKurye())){
            try {s.filo().kontrol(k,etkilenen);}
            catch(IllegalStateException hata){continue;}
            yedek=k;
            return k.ad()+" · "+k.plaka()+" aracına devret";
        }
        return "";
    }
    void bitir(Hesap h,boolean devret){
        Yonetim.yetki(h);
        if(hedef==null) return;
        if(devret){
            if(oner().isEmpty()) throw new IllegalStateException("Uygun şube veya araç yok.");
            for(var k:etkilenen){
                s.olaylar().kontrol(k);
                if(!uygun(k,tur) || (tur!=3 && !k.getKurye().equals(hedef.getKurye())))
                    throw new IllegalStateException("Görev değişti. Krizi sonlandırın.");
            }
            for(var k:etkilenen){
                if(tur==3) s.raflar().yonlendir(h,k.getTakipNumarasi(),sube);
                else {s.temizle(k);k.devir(yedek,h.getAd());}
                s.sim().etabiSifirla(k);
            }
        }
        String sonuc=devret?(tur==3?"Yeni şube · "+sube:"Yeni kurye · "+yedek.ad()):"Kriz sona erdi";
        s.yonetim().kaydet(h.getAd(),durum()+" · "+sonuc);
        hedef=null;
        bildir(sonuc);
        etkilenen=List.of();
        s.akis().yenile();
        s.bildirimleriKontrolEt(SunumSaati.simdi());
    }
    void ac(JPanel ekran,Hesap h){
        Yonetim.yetki(h);
        if(hedef==null){
            var tip=new JComboBox<>(TUR);
            var liste=new JComboBox<String>();
            tip.addActionListener(e->{
                liste.removeAllItems();
                for(var k:s.kargolariGetir()) if(uygun(k,tip.getSelectedIndex()))
                    liste.addItem(k.getTakipNumarasi()+" · "+(tip.getSelectedIndex()==3?k.varisSubesi():k.getKurye().ad()));
            });
            tip.setSelectedIndex(0);
            if(!Pencere.onay(ekran,new Object[]{"Örnek akış · Olay",tip,"Etkilenen gönderi",liste},"Kriz başlat","Krizi başlat"))return;
            if(liste.getSelectedItem()==null) throw new IllegalStateException("Bu olay için uygun örnek gönderi yok.");
            baslat(h,tip.getSelectedIndex(),s.kargoBul(liste.getSelectedItem().toString().split(" ")[0]));
        }
        String cozum=oner();
        var secenekler=new String[]{"Beklet","Olayı sonlandır",cozum};
        int sec=Pencere.secenek(ekran,durum()+" · "+etkilenen.size()+" paket bekliyor","Kriz yönetimi",Arrays.copyOf(secenekler,cozum.isEmpty()?2:3),secenekler[0]);
        if(sec>0) bitir(h,sec==2);
    }
}
