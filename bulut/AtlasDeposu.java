import com.mongodb.client.*;
import com.mongodb.client.model.*;
import org.bson.Document;
import org.bson.types.Binary;
import java.util.*;
import static com.mongodb.client.model.Filters.*;

// Tek sürüm numarası hem tam kaydı hem de sorgulanabilir koleksiyonları korur.
final class AtlasDeposu implements AutoCloseable {
    record Kayit(long surum, byte[] icerik) {}
    private final MongoClient istemci;
    private final MongoDatabase db;
    private final MongoCollection<Document> kayitlar;

    AtlasDeposu(String adres) {
        istemci = MongoClients.create(adres);
        db = istemci.getDatabase("tk_kargo");
        kayitlar = db.getCollection("uygulama");
        var varOlan = db.listCollectionNames().into(new HashSet<>());
        for (var isim : List.of("uygulama","kullanicilar","kargolar","siparisler","subeler",
                "kuryeler","bildirimler","urunler","gonderilen"))
            if (!varOlan.contains(isim)) db.createCollection(isim);
    }

    Kayit oku() {
        var doc = kayitlar.find(eq("_id", "ana")).first();
        if (doc == null) return new Kayit(0, null);
        return new Kayit(doc.getLong("surum"), doc.get("icerik", Binary.class).getData());
    }

    long kaydet(long surum, byte[] icerik, UygulamaVerisi veri) {
        var yeni = new Document("_id","ana").append("surum",surum+1)
                .append("tarih",new Date()).append("icerik",new Binary(icerik));
        var tablolari = tablolar(veri);
        try (var oturum = istemci.startSession()) {
            return oturum.withTransaction(() -> {
                if (surum == 0) kayitlar.insertOne(oturum, yeni);
                else if (kayitlar.replaceOne(oturum, and(eq("_id","ana"),eq("surum",surum)), yeni)
                        .getMatchedCount() != 1) throw new ConcurrentModificationException();
                tablolari.forEach((isim, satirlar) -> {
                    var tablo = db.getCollection(isim);
                    var isler = new ArrayList<WriteModel<Document>>();
                    var kalan = new ArrayList<Object>();
                    for (var satir : satirlar) {
                        var id = satir.get("_id");
                        kalan.add(id);
                        isler.add(new ReplaceOneModel<>(eq("_id",id), satir, new ReplaceOptions().upsert(true)));
                    }
                    isler.add(new DeleteManyModel<>(nin("_id",kalan)));
                    tablo.bulkWrite(oturum,isler);
                });
                return surum+1;
            });
        }
    }

    private static Map<String,List<Document>> tablolar(UygulamaVerisi veri) {
        var s = veri.getKargoSistemi();
        var hesaplar = veri.getHesapServisi().tumHesaplar();
        var sonuc = new LinkedHashMap<String,List<Document>>();
        sonuc.put("kullanicilar", hesaplar.stream().map(h -> new Document("_id",h.getKullaniciAdi())
            .append("rol",h.getRol().name()).append("bakiye",h.getBakiye())).toList());
        sonuc.put("kargolar", s.kargolariGetir().stream().map(k -> new Document("_id",k.getTakipNumarasi())
            .append("durum",k.getDurum().name()).append("kg",k.getAgirlikKg())
            .append("dolapGoz",k.dolapGoz())
            .append("cikis",k.cikisSubesi().name()).append("varis",k.varisSubesi().name())
            .append("kurye",k.getKurye()==null ? null : k.getKurye().plaka())
            .append("hareketler",k.getHareketler().stream().map(h -> new Document("durum",h.getDurum().name())
                .append("zaman",h.getZaman()).append("konum",h.getKonum())).toList())).toList());
        sonuc.put("siparisler", s.getSiparisler().stream().map(o -> new Document("_id",o.getNumara())
            .append("takip",o.getTakipNumarasi()).append("durum",o.getDurum().name())
            .append("tutar",o.getGenelToplam())).toList());
        sonuc.put("subeler", Arrays.stream(Sube.values()).map(b -> new Document("_id",b.name())
            .append("kapasite",s.raflar().sinir(b)).append("stok",new Depo(b,s.kargolariGetir()).stok().stream()
                .map(Kargo::getTakipNumarasi).toList())).toList());
        sonuc.put("kuryeler",s.yonetim().kayitliEkip().stream().map(k -> new Document("_id",k.plaka())
            .append("arac",k.arac())).toList());
        var bildirimler = new ArrayList<Document>();
        for (var b : s.tumBildirimler()) bildirimler.add(new Document("_id",bildirimler.size())
            .append("zaman",b.getZaman()).append("okundu",b.okunduMu()));
        sonuc.put("bildirimler",bildirimler);
        sonuc.put("urunler",s.tumUrunler().stream().map(u -> new Document("_id",u.getId())
            .append("ad",u.getAd()).append("fiyat",u.getFiyat()).append("stok",u.getStok())).toList());
        return sonuc;
    }

    boolean gonderildi(String id) { return db.getCollection("gonderilen").find(eq("_id",id)).first()!=null; }
    void isaretle(String id) { db.getCollection("gonderilen").insertOne(new Document("_id",id)); }
    public void close() { istemci.close(); }
}
