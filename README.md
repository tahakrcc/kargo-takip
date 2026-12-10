# TK Mağaza ve Kargo Takip

Java 21 ile hazırlanmış iki çalışma biçimi vardır. Görsel uygulamada mağaza, sepet, cüzdan, envanter, gönderiler, görevli paneli ve Malatya haritası bulunur. Konsol uygulamasında bu işlemlerin metin tabanlı karşılıkları ve çizgisel takip bulunur. Konsolda alışveriş ve gönderi işlemleri için hesap girişi gerekir; kargo takibi girişsiz açılır. Her sınıf ayrı Java dosyasındadır.

Bu proje Nesneye Yönelik Programlama Laboratuvarı için Taha Göktuğ Karaca ve Muhammed Faruk Çalışkan tarafından hazırlanmıştır. Ödevin istediği konsol tabanlı kargo takip ve yönetim sistemi ana uygulamadır. Swing arayüzü, mağaza ve harita gösterimi ek özelliklerdir.

## Neler yapıldı?

- Gönderici ve alıcı bilgileriyle kargo oluşturma, benzersiz takip numarası, durum güncelleme ve saatli hareket geçmişi.
- Müşteri, görevli ve yönetici rolleri; takip ayrıntıları için ayrı doğrulama kodu ve girişsiz görünümde kişisel bilgileri maskeleme.
- Mağaza, sepet, ağırlığa göre kargo ücreti, sanal cüzdan, sipariş onayı, envanterden gönderi ve iade akışı.
- Malatya içi kargonun konsolda çizgisel, görsel uygulamada harita ve hareketli araçla gösterimi. Konumlar görevli işlemleriyle ilerler.
- Kargo fişi, bildirimler, teslimat tercihi, başarısız teslimat ve şubeden teslim alma.
- Yerel kayıt dosyasıyla konsol verilerinin korunması ve önemli akışlar için JUnit testleri.

Kaynak kod `src/`, testler `test/`, UML diyagramları `UML.md`, `UML.svg` ve `UML.png` içindedir. Ödevin bilgilendirme ve grup formları kök dizindedir.

## Çalıştırma

Proje klasöründe:

```bash
mkdir -p out
javac -encoding UTF-8 -d out src/*.java
java -cp out Main
```

Konsol sürümü için:

```bash
java -cp out KonsolMain
```

JUnit testlerini çalıştırmak için Java 21 ve Maven gerekir. macOS'ta:

```bash
JAVA_HOME="$(/usr/libexec/java_home -v 21)" mvn test
```

Testler konsol girişini, yeni kargo formundaki telefon ve adres kontrolünü, takip kodunu, sipariş ve teslimatı, iade ve karşı ödemeyi, ayrıca kayıt dosyasının yeniden açılmasını kapsar. Testler gerçek `veri/kayit.dat` dosyasını kullanmaz.

Konsol açılışında `1` hesap girişini, `2` girişsiz kargo takibini açar. Takip bağlantısı `takip/TK-1003` biçimindedir. Bağlantıyı açılış ekranına yazabilir veya doğrudan şu komutu çalıştırabilirsiniz:

```bash
java -cp out KonsolMain takip/TK-1003
```

Düz terminalde bağlantıya tıklama her cihazda desteklenmediği için bağlantı metni girilir veya komuta eklenir. Bu bağlantı bir internet adresi değildir. Doğru altı haneli doğrulama kodu girilmeden takip ayrıntıları gösterilmez. Üç yanlış denemeden sonra açılışa dönülür.

Başlangıç hesapları: yönetici `admin`, görevli `faruk`, müşteri `taha`. Giriş bilgileri uygulama ekranında gösterilmez. Yönetici panelinden yeni müşteri veya görevli hesabı oluşturulabilir. Müşteri görsel uygulamada ürün alır, kendi siparişlerini ve bildirimlerini görür; takip ekranında yalnızca kendisine ait kargoları açabilir. Görevli siparişleri kabul veya reddeder, kargo durumunu günceller. Yönetici bunlara ek olarak kullanıcı oluşturur.

Doğru girişten sonra yeşil başarı mesajı iki saniye gösterilir ve hesap rolüne uygun menü açılır.

Müşteri girişinde kargolar otomatik listelenmez. Müşteri menüsünde `1` mağaza, `2` sepet, `3` siparişler, `4` envanter, `5` kargo gönderme, `6` gönderiler, `7` bildirimler, `8` cüzdan, `9` iadeler, `10` kargo fişi ve `11` teslimat tercihi bulunur. Sipariş, gönderi veya iade görevli tarafından kabul edilip kargo oluştuğunda bağlantı ve doğrulama kodu ilgili kayıtta ve bildirimde görünür. Bekleyen siparişte bağlantı yoktur. Görevlinin elle oluşturduğu kargoda bağlantı ile kod ekranda alıcıya iletilecek bilgi olarak gösterilir. Görevli panelinde `10` mağaza siparişlerini kabul veya reddetme işlemidir. Yönetici ayrıca kullanıcı oluşturabilir ve demo bakiye yükleyebilir. Gerçek terminalde parola yazılırken karakterler yıldız olarak görünür.

Girişsiz takipte gönderici, alıcı ve teslim alan kişinin adındaki her kelimenin yalnızca ilk iki harfi görünür. Telefonun ilk iki rakamı ve adresin ilk iki harfi dışında kişisel bilgiler yıldızlanır. Tam ürün, ödeme bilgileri, ayrıntılı fiş ve dört haneli teslimat kodu gösterilmez. Kargonun durumu, çizgisel Malatya rotası, bulunduğu nokta, tahmini teslim ve saatli hareketleri görünür. Girişsiz takip yalnızca görüntüleme içindir; teslimat tercihi müşteri hesabından değiştirilir.

Takip ayrıntısında tahmini teslim aralığı, saat ve konum içeren hareket geçmişi, başarısız teslimat denemesi ve teslim alan kişi görünür. Tahmin, kayıtlı aşamaya göre hesaplanan demo aralığıdır. Görevli dağıtımdayken teslim edilememe nedenini kaydedebilir. Bu durumda doğrudan teslim tamamlanamaz; önce `9` numaralı işlemden yeniden dağıtıma çıkarılması gerekir. Teslimi tamamlarken teslimat kodu ve teslim alan kişinin adı sorulur. Durum değişiklikleri müşterinin Bildirimlerim bölümüne düşer; bildirimler tek tek veya topluca okundu işaretlenebilir. Görsel uygulamada aynı bilgiler takip ekranında, teslimat işlemleri görevli panelinde yer alır.

Müşteri takip doğrulama koduyla kargosunu açtıktan sonra, kargo dağıtım aşamasına gelmeden adrese teslim veya şubeden alma seçebilir. Şubeden alma seçilirse rota Malatya teslim şubesinde biter. Kargo şubeye ulaştığında üç günlük bekleme süresi başlar; kalan gün ve son alım zamanı takip ekranında görünür. Şubeden teslimde de dört haneli teslimat kodu gerekir. Teslim edilen kargoda teslim zamanı, teslim alan kişi, teslimat türü ve deneme sayısı tek bir özet olarak gösterilir. Bu bilgiler kargo fişinde de yer alır.

Kargo fişi takip numarasını, gönderici ve alıcıyı, adresi, içeriği, ağırlığı, ücreti, ödeyen kişiyi, durumu, tahmini teslimi, teslim alanı ve hareketleri gösterir. Konsolda veya görsel takip ekranında `fisler/TK-....txt` dosyasına kaydedilebilir. Müşteri fişini görmek için kendi kargosunun takip doğrulama kodunu girmelidir.

Teslim edilmiş mağaza siparişi için müşteri iade nedeni seçerek talep açabilir. Talep açıldığında ürünler geçici olarak envanterden ayrılır. Görevli reddederse ürünler geri gelir. Kabul ederse müşteri noktasından mağazaya dönen ayrı takip numaralı kargo oluşur. İade kargosu tamamlandığında siparişin ürün ve ilk kargo tutarı demo cüzdana geri yüklenir. Aynı sipariş için ikinci iade talebi açılamaz. Dönüş kargosunun ücretini mağaza karşılar; müşterinin cüzdanından yeni ücret alınmaz.

Mağazada ürün adıyla arama yapılır, miktar seçilerek sepete eklenir. Sepet ürün tutarını, toplam ağırlığı, tek kargo ücretini ve genel toplamı gösterir. Sipariş onaylanınca tutar demo cüzdandan düşer. Yetersiz bakiye varsa sipariş oluşturulmaz. Görevli siparişi reddederse tutar iade edilir. Ürünler, kargo teslim edildiğinde müşterinin envanterine eklenir.

Envanterdeki ürün, kayıtlı başka bir müşteriye gönderilebilir. Gönderici veya alıcı ödeme seçilebilir. Alıcı ödeyecekse önce kendi hesabından gönderiyi onaylar; yeterli bakiyesi yoksa onaylayamaz. Ardından görevli kargoyu kabul eder. Görevli veya alıcı reddederse ürün göndericinin envanterine döner ve tahsil edilmiş ücret iade edilir. Teslim edilen ürün alıcının envanterine geçer. Cüzdan ve ödemeler gerçek para içermez; tüm hareketler yerel demo kaydıdır.

Yeni kargo oluştururken adlar, telefonlar, adres, içerik ve ağırlık kontrol edilir. Telefon `05` ile başlayan 11 haneli cep numarası olmalıdır; `+90` biçimi de kabul edilir. Adres en az 20 harf içermelidir. Ağırlık 0 ile 30 kg arasında olmalıdır. Kargo ücreti `50 TL + yukarı yuvarlanmış her kg için 15 TL` olarak hesaplanır. Örneğin 1,5 kg için 80 TL'dir. Kaydetmeden önce bilgiler ve ücret özetlenir; `E` kaydeder, `H` formu baştan açar, `0` iptal eder. Kayıt sonrasında alıcıya iletilmek üzere dört haneli teslimat kodu ve ayrı bir takip doğrulama kodu gösterilir.

## Görsel uygulamayı deneme

1. `taha` hesabıyla giriş yapıp ürün adıyla arama yapın, sepete ürün ekleyin ve Malatya adresiyle sipariş verin. Ürün, kargo ve genel toplamı kontrol edin.
2. Çıkış yapıp `faruk` hesabıyla giriş yapın. Görevli panelinde siparişi kabul edin.
3. `taha` hesabına dönüp Siparişlerim bölümünde siparişi ve takip numarasını, Bildirimlerim bölümünde görevli onayını görün.
4. Takip numarasına tıklayıp sipariş bildirimindeki takip doğrulama kodunu girin. Haritada araba, kayıtlı son aşamaya kadar hareket eder.
5. Görevli hesabında kargoyu teslimat kodu ve teslim alan kişinin adıyla tamamlayın. Ürün Taha'nın envanterine geçer.
6. Yönetici hesabıyla ikinci bir müşteri oluşturun. Taha envanterindeki ürünü bu müşteriye gönderebilir; karşı ödeme seçilirse alıcı önce kendi hesabında onay verir.
7. Dağıtım başlamadan takip ekranında "Şubeden alacağım" seçin. Görevli kargoyu şubeye taşıyınca kalan süreyi takip ekranında görün ve teslimat koduyla şubeden teslimi tamamlayın.
8. Teslim edilmiş bir mağaza siparişi için İadelerim bölümünden talep açın. Görevli kabul edince dönüş kargosunu tamamlayın; iade tutarı cüzdanda görünür.

Hazır takip numaraları `TK-1001` ve `TK-1002`'dir. Örnek teslimat kodları sırasıyla `1234` ve `5678`'dir. Görevli kargoyu "Dağıtımda" durumundan "Teslim edildi" durumuna geçirmek için doğru kodu girmelidir. Mağaza siparişlerinde kod müşterinin bildiriminde görünür.

## Kapsam

- Sipariş ve gönderiler yalnızca demo cüzdandaki sanal TL ile ödenir; gerçek ödeme veya banka bağlantısı yoktur.
- Durumlar görevli tarafından değiştirilir. Haritadaki araba bu durumları canlandırır; GPS verisi değildir.
- Harita, OpenStreetMap görüntülerini yalnızca takip ekranı açıldığında yükler. İnternet yoksa rota ve araba basit zemin üzerinde görünür.
- Konsol sürümü hesapları, siparişleri, cüzdanı, envanteri ve kargoları `veri/kayit.dat` dosyasında saklar. Program yeniden açıldığında takip bağlantısı ve kodu çalışır. Bu dosya silinirse örnek veriler yeniden oluşturulur. Görsel sürüm ayrı örnek veriyle başlar ve bellekte çalışır. Deneme parolaları yalnızca bu yerel ödev için basit tutulmuştur.
- Harita görüntüsü için OpenStreetMap katkıcıları haritada belirtilir. Kullanım koşulları: https://operations.osmfoundation.org/policies/tiles/

Temel kargo sınıflarının görsel diyagramı [UML.png](UML.png) dosyasındadır. Giriş, roller ve ücret hesaplama dahil güncel diyagram [UML.md](UML.md) dosyasındadır.
