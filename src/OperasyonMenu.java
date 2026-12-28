import java.io.IOException;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

final class OperasyonMenu {
    interface Eylem {String calistir(String[] v)throws IOException;}
    record Alan(String ad,List<String> secenek){
        Alan(String ad){this(ad,null);}
        static Alan sec(String ad,List<?> liste){return new Alan(ad,liste.stream().map(Object::toString).toList());}
    }
    record Islem(String ad,Eylem eylem,List<Alan> alanlar,boolean onizle,boolean gecici){
        public String toString(){return ad;}
        String uygula(String... v)throws IOException{
            if(v.length!=alanlar.size()) throw new IllegalArgumentException("Alanları doldurun.");
            try{return eylem.calistir(v);}
            catch(NumberFormatException e){throw new IllegalArgumentException("Sayı alanlarını kontrol edin.");}
            catch(java.time.DateTimeException e){throw new IllegalArgumentException("Tarihi yıl-ay-gün olarak girin.");}
        }
    }
    private final KargoSistemi s;
    private final HesapServisi hs;
    private final Hesap h;
    private final VeriDeposu depo;
    private final UygulamaVerisi veri;
    private UygulamaVerisi geri;
    private final Map<String,List<Islem>> menu=new LinkedHashMap<>();
    private final Alan no,kurye,sube,tl=new Alan("Tutar · TL");
    private final Alan evet=Alan.sec("Hafta sonu",List.of("Açık","Kapalı"));
    OperasyonMenu(UygulamaVerisi v,Hesap hesap,VeriDeposu d){
        veri=v; s=v.getKargoSistemi(); hs=v.getHesapServisi(); h=hesap; depo=d;
        no=Alan.sec("Takip no",s.kargolariGetir(h).stream().map(Kargo::getTakipNumarasi).toList());
        kurye=Alan.sec("Kurye",s.yonetim().kayitliEkip());
        sube=Alan.sec("Şube",List.of(Sube.values()));
        if(h.getRol()==HesapRolu.MUSTERI) musteri();
        else if(h.getRol()==HesapRolu.KURYE) kurye();
        else personel();
        if(h.getRol()==HesapRolu.YONETICI) yonetim();
    }
    List<String> gruplar(){return List.copyOf(menu.keySet());}
    List<Islem> islemler(String grup){return List.copyOf(menu.get(grup));}
    UygulamaVerisi geri(){return geri;}
    private void ekle(String grup,String ad,Eylem e,Object... alanlar){
        ekle(grup,ad,e,false,false,alanlar);
    }
    private void oku(String grup,String ad,Eylem e){
        ekle(grup,ad,e,true,false,new Object[0]);
    }
    private void gecici(String grup,String ad,Eylem e,Object... alanlar){
        ekle(grup,ad,e,false,true,alanlar);
    }
    private void ekle(String grup,String ad,Eylem e,boolean onizle,boolean gecici,Object[] alanlar){
        var liste=Arrays.stream(alanlar).map(x->x instanceof Alan a?a:new Alan(x.toString())).toList();
        menu.computeIfAbsent(grup,k->new ArrayList<>()).add(new Islem(ad,e,liste,onizle,gecici));
    }
    private int say(String t){return Integer.parseInt(t);}
    private Kurye kurye(String ad){return s.yonetim().kayitliEkip().stream().filter(k->k.toString().equals(ad)).findFirst()
        .orElseThrow(()->new IllegalArgumentException("Kurye seçin."));}
    private Sube sube(String ad){return Arrays.stream(Sube.values()).filter(b->b.toString().equals(ad)).findFirst()
        .orElseThrow(()->new IllegalArgumentException("Şube seçin."));}
    private String yaz(Collection<?> liste){
        return liste.isEmpty()?"Kayıt yok.":liste.stream().map(Object::toString).collect(Collectors.joining("\n"));
    }
    private List<String> kodlar(String metin){return metin.isBlank()?List.of():List.of(metin.toUpperCase(Locale.ROOT).split("[,\\s]+"));}
    private Alan talep(){return Alan.sec("Alım no",s.alim().liste(h).stream().filter(t->t.takip().isEmpty()).map(AlimServisi.Talep::no).toList());}
    private AlimServisi.Teklif teklif(String[] v){
        return new AlimServisi.Teklif(Double.parseDouble(v[0].replace(',','.')),say(v[1]),say(v[2]),v[3],say(v[4]));
    }
    private void musteri(){
        var d=s.dagitim();var a=s.alim();
        var tur=Alan.sec("Koli türü",AlimServisi.TUR);
        String grup="Gönderi ve alım";
        ekle(grup,"Teklif hesapla",v->{
            var t=teklif(v);
            int tl=a.teklif(h,t,sube(v[5]),sube(v[6]));
            return "Koli başına "+tl+" TL · Toplam "+tl*t.koli()+" TL";
        },"Koli ağırlığı · kg","Koli sayısı","Koli başına desi",tur,"Sigorta değeri · TL / koli",Alan.sec("Çıkış",List.of(Sube.values())),Alan.sec("Varış",List.of(Sube.values())));
        ekle(grup,"Adresten alım iste",v->a.iste(h,hs.musteriBul(v[5]),v[6],v[7],v[8],teklif(v))+" talebi oluşturuldu.\n"+yaz(a.liste(h)),
            "Koli ağırlığı · kg","Koli sayısı","Koli başına desi",tur,"Sigorta değeri · TL / koli","Alıcı kullanıcı adı","Alım adresi","Teslimat adresi","İçerik");
        oku(grup,"Alımlarım ve borcum",v->"Kurumsal borç "+a.bakiye(h)+" TL\n"+yaz(a.liste(h)));
        ekle(grup,"Kurumsal borç öde",v->{a.ode(h,say(v[0]));return "Kalan borç "+a.bakiye(h)+" TL";},tl);
        ekle("Teslimat","Adres değiştir",v->{d.adres(h,v[0],v[1]);return "Adres güncellendi.";},no,"Yeni adres");
        ekle("Teslimat","Teslimat talimatı",v->{d.tercih(h,v[0],v[1],v[2]);return "Talimat kaydedildi.";},no,"Talimat · komşu, güvenlik…","Yetkili adı · isteğe bağlı");
        ekle("Teslimat","Şube dolabına bırak",v->{d.dolap(h,v[0]);return "Dolaptan alım seçildi.";},no);
        ekle("Teslimat","Dolaptan teslim al",v->{d.dolaptanAl(h,v[0],v[1]);return "Teslim alındı.";},no,"Teslim kodu");
        sohbet();
    }
    private void sohbet(){
        ekle("Teslimat","Mesajlar",v->yaz(s.dagitim().mesaj(h,v[0],v[1])),no,"Mesaj · okumak için boş bırakın");
    }
    private String rota(Kurye k){
        StringBuilder b=new StringBuilder(k+"\n"+s.filo().arac(k)+"\n");
        b.append(RotaPlani.ozet(s,k)).append(" (tahmini)\n");
        int i=0;
        for(Kargo t:s.sim().duraklar(k)){
            b.append(++i+". "+t.getTakipNumarasi()+" · "+t.getAlici().getAdres()+" · "+s.dagitim().sira(t)+"\n");
            b.append("Tahsilat "+s.kasa().tutar(t)+" TL · "+s.dagitim().bilgi(t)+"\n");
        }
        return b.toString();
    }
    private void kurye(){
        ekle("Teslimat","Dolaba yerleştir",v->{s.dagitim().birak(h,v[0],v[1]);return "Paket dolaba yerleştirildi.";},no,"Paket etiketi");
        oku("Teslimat","Rotam ve tahsilatım",v->rota(h.getKurye())+"\nKasaya teslim edilecek "+s.kasa().borc(h.getKurye())+" TL");
        sohbet();
        ekle("Teslimat","İmza ve fotoğraf ekle",v->{s.belge().ekle(h,v[0],v[1],v[2],v[3]);return "Belge eklendi. Görevlerim ekranından kodla teslimi tamamlayın.";},
            no,"İmzalayanın adı","İmza görseli · isteğe bağlı","Fotoğraf · isteğe bağlı");
        ortak();
        ekle("Adresten alım","Alımı tamamla",v->yaz(s.alim().topla(h,v[0])),talep());
    }
    private void ortak(){
        ekle("Teslimat","Tahsilatı doğrula",v->{s.kasa().dogrula(h,v[0],say(v[1]));return "Teslim kodu doğrulanınca tahsilat kayda geçecek.";},no,tl);
        ekle("Tutanaklar","Tutanak aç",v->{s.olaylar().ac(h,v[0],v[1],v[2]);return "İnceleme başladı.";},no,Alan.sec("Olay",Olaylar.TIP),"Açıklama");
        oku("Adresten alım","Alım talepleri",v->yaz(s.alim().liste(h)));
    }
    private void personel(){
        var f=s.filo();var r=s.raflar();
        oku("Filo","Araçlar ve yük",v->filo());
        ekle("Filo","Toplu sevk",v->{f.sevk(h,kurye(v[0]),kodlar(v[1]));return filo();},kurye,"Takip numaraları · virgülle");
        ekle("Filo","Görev ve yük devri",v->{f.dagit(h,kurye(v[0]),kurye(v[1]));return filo();},kurye,Alan.sec("Devralan",s.yonetim().kayitliEkip()));
        ekle("Filo","Mahalle sorumlusu",v->{s.dagitim().bolge(h,v[0],kurye(v[1]));return "Bölge kaydedildi.";}, "Mahalle",kurye);
        ekle("Filo","Dağıtım sırası",v->rota(kurye(v[0])),kurye);
        oku("Depo","Şube stokları",v->stok());
        ekle("Depo","Raf değiştir",v->{r.tasi(h,v[0],v[1].toUpperCase(Locale.ROOT));return stok();},no,"Raf · A-01");
        ekle("Depo","Sayım yap",v->r.say(h,sube(v[0]),kodlar(v[1])),sube,"Okutulan numaralar · virgülle");
        oku("Depo","Sayım geçmişi",v->yaz(r.gecmis()));
        ekle("Depo","Transferi yönlendir",v->{r.yonlendir(h,v[0],sube(v[1]));return "Varış şubesi güncellendi.";},no,sube);
        ortak();
        ekle("Adresten alım","Kurye görevlendir",v->{s.alim().ata(h,v[0],kurye(v[1]));return yaz(s.alim().liste(h));},talep(),kurye);
        ekle("Teslimat","Kapıda ödeme tanımla",v->{s.kasa().belirle(h,v[0],say(v[1]));return "Tutar kaydedildi.";},no,tl);
        ekle("Teslimat","Teslim belgesini çıkar",v->s.belge().aktar(h,v[0]),no);
        ekle("Teslimat","Hizmet faturası · PDF",v->{
            Kargo k=s.kargoBul(h,v[0]);
            String fis=new KargoFisi().olustur(k,"Teslimde tahsilat "+s.kasa().tutar(k)+" TL");
            return Belge.yaz("Fatura-"+k.getTakipNumarasi(),"Örnek hizmet faturası · Mali belge değildir\n"+fis,false).toString();
        },no);
        oku("Tutanaklar","Dosyaları görüntüle",v->yaz(s.olaylar().liste(h)));
    }
    String stok(){
        StringBuilder z=new StringBuilder();
        for(Sube b:Sube.values()){
            z.append(b+" · "+s.raflar().adet(b)+"/"+s.raflar().sinir(b)+" · "+s.mesai().plan(b)+"\n");
            for(Kargo k:s.depo(h,b).stok()) z.append("    "+s.raflar().raf(k)+" · "+k.depoOzeti()+"\n");
        }
        return z.toString();
    }
    String filo(){
        StringBuilder z=new StringBuilder();
        for(Kurye k:s.yonetim().ekip(h)){
            if (!z.isEmpty()) z.append("\n");
            z.append(k+"\n"+s.mesai().plan(k)+" · "+s.filo().arac(k)+"\n");
            for(Kargo t:s.filo().yuk(k)) z.append("    "+t.depoOzeti()+"\n");
        }
        return z.toString();
    }
    private void yonetim(){
        var b=s.kasa();var m=s.mesai();var sim=s.sim();
        ekle("Filo","Araç ayarları",v->{s.filo().ayarla(h,kurye(v[0]),new Filo.Arac(say(v[1]),say(v[2]),say(v[3]),say(v[4]),v[5]));return filo();},
            kurye,"Kapasite · kg","Kapasite · desi","Toplam km","Toplam yakıt · litre",Alan.sec("Durum",List.of("Hazır","Arıza","Bakım")));
        ekle("Depo","Depo kapasitesi",v->{s.raflar().ayarla(h,sube(v[0]),say(v[1]));return stok();},sube,"Paket sınırı · 1–260");
        ekle("Tutanaklar","Karar ver",v->{s.olaylar().kapat(h,v[0],v[1],v[2],say(v[3]));return yaz(s.olaylar().liste(h));},
            no,Alan.sec("Karar",List.of("İncelemeyi bitir","Tazmin et","Göndericiye döndür","Adres düzelt","Geri topla")),"Gerekçe veya yeni adres","Tazminat · yoksa 0");
        oku("Mesai","Planları görüntüle",v->"Tatiller "+m.tatiller()+"\n"+filo()+stok());
        ekle("Mesai","Kurye vardiyası",v->{m.ayarla(h,kurye(v[0]),plan(v));return filo();},
            kurye,"Başlangıç saati","Bitiş saati",evet,Alan.sec("Durum",List.of("Aktif","İzinli","Raporlu")));
        ekle("Mesai","Şube saatleri",v->{m.ayarla(h,sube(v[0]),plan(v));return stok();},
            sube,"Başlangıç saati","Bitiş saati",evet,Alan.sec("Durum",List.of("Aktif","Kapalı")));
        ekle("Mesai","Tatil takvimi",v->{m.tatil(h,LocalDate.parse(v[0]),v[1].equals("Tatil"));return "Tatiller "+m.tatiller();},
            "Tarih · yyyy-AA-gg",Alan.sec("Gün",List.of("Tatil","İş günü")));
        oku("Kasa","Kasa defteri",v->b.ozet(h));
        ekle("Kasa","Kasa aç / kapat",v->{b.say(h,v[0].equals("Aç"),say(v[1]));return b.ozet(h);},Alan.sec("İşlem",List.of("Aç","Kapat")),tl);
        ekle("Kasa","Kuryeden teslim al",v->{b.teslim(h,kurye(v[0]),say(v[1]));return b.ozet(h);},kurye,tl);
        ekle("Kasa","Göndericiye ödeme yap",v->{b.aktar(h,v[0]);return b.ozet(h);},no);
        ekle("Kasa","Kurumsal anlaşma",v->{s.alim().anlas(h,hs.musteriBul(v[0]),say(v[1]));return "Anlaşma güncellendi.";},
            "Müşteri kullanıcı adı","İndirim % · 0 ile sonlandır");
        ekle("Kasa","Gider ekle",v->{s.finans().gider(h,sube(v[0]),v[1],say(v[2]),v[3]);return s.finans().rapor(h,hs);},
            sube,Alan.sec("Gider türü",Finans.TUR),tl,"Personel, plaka veya açıklama");
        oku("Rapor ve yedek","İşletme raporu",v->s.finans().rapor(h,hs));
        ekle("Rapor ve yedek","Raporu dışa aktar",v->Belge.yaz("Operasyon",s.finans().rapor(h,hs),v[0].equals("Excel")).toString(),
            Alan.sec("Biçim",List.of("Excel","PDF")));
        if(depo!=null && !SunumSaati.aktif()){
            ekle("Rapor ve yedek","Yerel yedeği güncelle",v->depo.yedekle(h,veri).toString());
            ekle("Rapor ve yedek","Yedeğe dön",v->{
                if(!v[0].equals("GERİ YÜKLE")) throw new IllegalArgumentException("Onay metni eşleşmedi.");
                geri=depo.geriYukle(h,veri);
                return "Mevcut kayıt .onceki dosyasına taşındı. Yedek yüklendi. Yeniden giriş yapın.";
            },"Onay için GERİ YÜKLE yazın");
        }
        oku("Simülasyon","Operasyon görünümü",v->SunumSaati.tarih()+" · "+sim.hava()+" · "+sim.trafik()+"\n"+filo()+stok()+
            "\nTransferler\n"+yaz(s.kargolariGetir().stream().filter(t->t.getDurum()==KargoDurumu.TRANSFERDE).map(Kargo::depoOzeti).toList()));
        gecici("Simülasyon","Örnek akışı başlat",v->sim.baslat(h,hs));
        gecici("Simülasyon","Zamanı ilerlet",v->sim.ileri(h,hs,say(v[0]))+" · "+SunumSaati.tarih(),Alan.sec("Dakika",List.of(15,60,360)));
        ekle("Simülasyon","Koşulları değiştir",v->{sim.ayarla(h,v[0],v[1],v[2].equals("Evet"),v[3].equals("Evet"));return "Koşullar güncellendi.";},
            Alan.sec("Hava",Simulasyon.HAVA),Alan.sec("Trafik",Simulasyon.TRAFIK),Alan.sec("Kampanya",List.of("Hayır","Evet")),Alan.sec("Rastgele olaylar",List.of("Hayır","Evet")));
    }
    private Mesai.Plan plan(String[] v){return new Mesai.Plan(say(v[1]),say(v[2]),v[3].equals("Açık"),v[4]);}
}
