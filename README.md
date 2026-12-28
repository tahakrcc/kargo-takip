# TK Mağaza ve Kargo Takip

Java 21 ile hazırlanan masaüstü ve konsol uygulamalarına Android ve iPhone için mobil istemciler eklendi. Görsel uygulamada mağaza, sepet, cüzdan, envanter, gönderiler, görevli paneli, gönderi haritası ve canlı operasyon ekranı bulunur. Konsol uygulamasında bu işlemlerin metin tabanlı karşılıkları ve çizgisel takip bulunur. Konsolda alışveriş ve gönderi işlemleri için hesap girişi gerekir; kargo takibi girişsiz açılır. Her sınıf ayrı Java dosyasındadır.

Bu proje Nesneye Yönelik Programlama Laboratuvarı için Taha Göktuğ Karaca ve Muhammed Faruk Çalışkan tarafından hazırlanmıştır. Ödevin istediği konsol tabanlı kargo takip ve yönetim sistemi ana uygulamadır. Swing arayüzü, mağaza ve harita gösterimi ek özelliklerdir.

[Yönetici paneli](docs/ekranlar/panel-yonetici.png) · [Görevli paneli](docs/ekranlar/panel-gorevli.png) · [Kargo takibi](docs/ekranlar/panel-takip.png) · [Kurye rotası](docs/ekranlar/panel-kurye.png)

## MongoDB Atlas ve Mac sunucusu

Bu Mac'te [Kargo.command](Kargo.command) Java sunucusunu, telefon bağlantısını ve masaüstünü açar. **Telefon bağla** ekranında telefon kameranız veya TK Kargo uygulaması için QR kodunu seçin. [Sunucuyu-Durdur.command](Sunucuyu-Durdur.command) hem API'yi hem internet bağlantısını kapatır. Yeni oturumda telefon adresi değişebilir. Mac uyurken veya kapalıyken hizmet verilemez.

Bu Mac'te Terminal'den herhangi bir klasörde `tkpanel` ile Atlas'a bağlı masaüstünü açabilirsiniz. `tkadmin` aynı bulut kaydına bağlı ayrı bir giriş penceresi açar. Yönetici kullanıcı adı hazır gelir, parola gerekir. Müşteri ve yönetici aynı anda çalışabilir. `tkios` ve `tkandroid` aynı eşleştirme penceresini açar. Telefonun kendi kamerası için ilk sekmeyi, TK Kargo uygulamasındaki tarayıcı için ikinci sekmeyi kullanın. QR kodunu ve eşleştirme kodunu paylaşmayın.

Sunumda **Yönetici · Bulut** panelinden **Otomatik ata** seçeneğini açın. Bu yönetici oturumu açıkken bekleyen ve yeni mağaza siparişleri otomatik onaylanır, varış deposuna ilerler ve Ece Kaya’ya atanır. Telefonda **Atanan** sekmesinden paketi açıp **Zimmete al** düğmesine dokunun. **Atamayı durdur** ile normal akışa dönebilirsiniz. Bu ayar oturum kapandığında sıfırlanır.

[Kurulum ve sorun giderme](bulut/README.md) · [Bulut sınıfları, UML 22–24](UML.pdf#page=22)

## Android ve iPhone

Masaüstünde **Telefon bağla** seçeneğini açın. Telefonda **QR kodu tara** ile eşleştirin veya bağlantı bilgilerini elle girin. Müşteri kargosunu, sırayı, süreyi ve bildirimleri görebilir. Kurye zimmet, sıralı rota, konum paylaşımı, teslimat ve yeniden dağıtım işlemlerini yapabilir. [Mobil rehber](mobil/README.md) aynı Wi-Fi ve özel ağ seçeneklerini anlatır.

**QR ile teslimat** için müşteri kargo takibini açar. Kurye paket etiketini tarayarak kendi görevini bulur. Alıcı paketi alırken teslimat QR kodunu gösterir. Kurye bu ikinci kodu okutup teslimatı onaylar. [Örnek ekranlar ve sunum adımları](mobil/README.md#iki-qr-ile-teslimat) iki cihazda nasıl deneyeceğinizi gösterir.

**Kayıt ve sunucu** için varsayılan seçenek yerel dosyadır. [PostgreSQL rehberi](docs/postgresql.md) mevcut kaydı taşıma ve bilgisayar kapalıyken bağımsız mobil servis çalıştırma adımlarını içerir.

## Masaüstü önizlemesi

Logonun yanındaki tema düğmesinden **Açık**, [Koyu](docs/ekranlar/koyu.png) veya **Otomatik** seçin. Otomatik tema cihaz saatine göre 19.00 ile 07.00 arasında koyu görünür. Şehir manzarası ise simülasyon saatini ve **Canlı harita → Koşullar** menüsündeki hava durumunu izler.

### Sunumda deneyin

1. **Canlı harita** ekranında bir araç seçin. [Araç ayrıntıları](docs/ekranlar/arac-detay.png), son dört hareket ve geciken gönderi sayısı görünür. Araç hareket ettikçe yönü değişir ve arkasındaki iz silinir. **Tam ekran** ile haritayı büyütün, **Esc** ile geri dönün.
2. **Şube ve depo** ekranında [raf planından](docs/ekranlar/depo.png) dolu bir raf seçin. Fare veya yön tuşlarıyla gezinin. **Kargo takibi** seçilen raftaki gönderiyi açar.
3. **Kargo takibi** ekranında alıcı kurye bilgisini, sırayı ve tahmini varışı görür. Araç yaklaşırken harita yakınlaşır. [3B paketi](docs/ekranlar/panel-takip.png) sürükleyerek döndürün veya **Etiketi aç** ile düz QR kodunu gösterin. Paket etiketi yalnızca gönderiyi bulur. Kurye teslimatı doğruladığında [kutu açılır](docs/ekranlar/paket-acildi.png). Kapakların altında bantlı bir iç paket görünür.
4. [Raporlar](docs/ekranlar/raporlar.png) ekranında günlük, haftalık veya aylık ciroyu önceki dönemle karşılaştırın. Yoğunluk haritası Malatya'daki açık gönderileri gösterir. Şube doluluğu kullanılan raf sayısına dayanır. Teslim başarısı, iptal dışındaki tüm kapanmış gönderiler içinde teslim edilenlerin oranıdır.

Başlık çizimleri [gorseller](gorseller) klasöründedir. Maven bu dosyaları uygulamaya ekler. Doğrudan `java -cp out Main --sunum` ile açarken komutu proje klasöründen çalıştırın.

![TK Kargo mağazası](docs/ekranlar/magaza.png)

[Giriş](docs/ekranlar/giris.png) · [Sepet](docs/ekranlar/sepet.png) · [Teslimat seçenekleri](docs/ekranlar/teslimat.png) · [Takip listesi](docs/ekranlar/takip-listesi.png) · [Kargo takibi](docs/ekranlar/panel-takip.png) · [Kullanıcılar](docs/ekranlar/kullanicilar.png) · [İşletme](docs/ekranlar/isletme.png) · [Raporlar](docs/ekranlar/raporlar.png)

[Şube ve depo ekranı](docs/ekranlar/depo.png) · [Kurye paneli](docs/ekranlar/kurye.png)

## Yeni akışları sınıfta gösterme

1. **Yönetici → 3D Operasyon → Sunumu başlat** ile ayrı bir örnek mağazada sipariş verilir. Paket depoya kabul edilir, aktarmaya çıkar, gerçek yol haritasında ilerler, kuryeye zimmetlenir ve teslim edilir. Hız seçimi, duraklatma, önceki ve sonraki aşama düğmeleri var. Geri sarma örnek veriyi yeniden kurar. Gerçek siparişler, stok ve uygulama saati değişmez.
2. **Telefondan QR bekle** seçilirse örnek teslimat durur. Bağlı telefonda kurye uygulamasından **Hesabım → Sunuma katıl → Örnek QR tara** ile ekrandaki kodu okutun. Mobil müşteri de sunuma katılarak uygulama içi uyarıyı görebilir. Ağ gecikmesinde tarama için QR ekranında bekleyin. Kamera kullanılmayacaksa kutunun işaretini kaldırın. Otomatik mod örnek QR değerini Java içinde doğrular.
3. **Canlı harita → Örnek akış → Kriz başlat** ile arıza, yol kapanması, kaza, dolu depo, vardiya sonu veya yanlış yükleme seçin. Etkilenen örnek gönderilerin tahmini varışı beklemeye alınır. Yönetici önerilen müsait araca veya şubeye devredebilir, bekletebilir veya olayı sonlandırabilir. Bu bölüm geçici simülasyon oturumudur. Tek seferde bir kriz yönetilir.
4. **Canlı harita → Sahadaki ekip → Rotayı karşılaştır** iki haritada eski sırayı ve aktif planı gösterir. [RotaPlani](src/RotaPlani.java) ilk durağı ve öncelik gruplarını korur, aynı şubedeki durakların bir bölümünü ters çevirmeyi dener. Yalnız mesafe kısalırsa değişiklik uygulanır. Yol çizimleri mevcut harita servisinden gelir. Karşılaştırma kuş uçuşu km, 20 km/sa ve durak başına 3 dakika ile hesaplanır. Yakıt için önce araç sayacı, yoksa 8 L/100 km kullanılır. Bu değerler canlı varış saati yerine geçmez.
5. **Görevlerim → 3D yük** veya **Canlı harita → 3D araç yükü** ile aracı sürükleyin ya da kutuya tıklayın. [YukPlani](src/YukPlani.java) durakları kapıdan içeri ikişerli raflara ayırır. Hassas paket üstte, ağır paket altta yer alır. Yerleşim şematiktir. Doluluk, kilogram ve desi kullanım oranlarının büyüğüdür. Kurye telefonunda paketin ayrıntısını açınca bölme masaüstünde de vurgulanır.
6. **Şube ve depo** sayfasında varış şubesini seçin. Alıcı, uygun gönderisine şube dolabı ayırabilir. Önceden seçilen paket varışta yerleşir. Dağıtımda seçilirse kurye paket etiketini tarar ve yerleştirmeyi onaylar. Şubede 4 küçük, 4 orta ve 4 büyük göz vardır. Küçük ve orta göz sınırları 3 ve 10 desidir. Dolapta bekleyen paketi alıcı dört haneli kodla alır. Tahsilatlı ve iade paketleri bu akışa alınmaz.
7. **3D Operasyon → Raf ısısı** ile görünür rafta sütun başına doluluk izlenir. Pakete tıklayınca raf kodu ve içerik açılır. Shift ile sürükleyerek kamerayı kaydırın, normal sürükleyerek döndürün ve tekerlekle yakınlaştırın.
8. **Raporlar** bölümündeki [KararDestegi](src/KararDestegi.java) açık adres teslimlerine son yedi gündeki ortalama yeni kayıtları ekler. Kurye başına 25 paket ve litre başına 2,65 kg CO₂ sunum varsayımlarıdır. Risk listesinde bekleyen veya tahmini varışı hedefi aşan paketler yer alır. Varış tahmini henüz yoksa bir saatlik eşik kullanılır. Yedi günlük kargo grafiği kabul tarihindeki ücretten kayıtlı gider ve tazminatları düşer.

## 3D Operasyon Merkezi

Yönetici hesabıyla **3D Operasyon → Örnek tur** seçin. [20 saniyelik videoda](docs/ekranlar/3d-tur.mp4) tur 2× hızda oynatılıyor. Bant, barkod tarayıcı, ayırma kolu ve forklift aynı paketi sırayla taşır. Kamyon depodan çıkınca rota açılır. Varış şubesinden sonra kurye paketi alıcıya götürür ve [kutu açılır](docs/ekranlar/operasyon-teslim.png).

![Depodaki ayrıştırma kolu ve seçilen paket](docs/ekranlar/operasyon-3d.png)

| Görünüm | Nasıl kullanılır? |
|---|---|
| Canlı | Seçilen kargonun son hareketini gösterir. Sunum modunda **TK-1002 → Ayrı aç** seçin. Ana pencerede Merkez şubesinde TK-1002 için **Sevk et** düğmesine basın. İkinci pencerede kamyon yüklenir ve çıkıştan sonra canlı harita görünür. |
| Yolculuk | Kayıtlı hareketleri baştan oynatır ve son kayıtta durur. Şubeden teslim, başarısız deneme, tekrar dağıtım ve iade de kayıtlara göre görünür. |
| Örnek tur | Teslim edilmemiş bir gönderide bile 10 adımın tamamını gösterir. Tur 1× hızda 39 saniye, 16× hızda yaklaşık 2,4 saniye sürer. |

**Önceki**, **Sonraki** veya ilerleme çubuğuyla istediğiniz aşamaya geçin. Fareyle sürükleyerek kamerayı döndürün, tekerlekle yakınlaşın. **Paketi izle** kamerayı gönderiye yöneltir. **Genel** ile depoya dönün. [Gece görünümü](docs/ekranlar/operasyon-gece.png) için **Gece** düğmesini kullanın. Paketlere tıklayarak gönderi bilgilerini açabilirsiniz.

Hız ayarı yalnızca animasyonu etkiler. Raf sayacı güncel şube stokunu gösterir. Sahne, seçilen paketin bulunduğu 24 gözlük raf grubunu açar. Depodaki hareketler ve QR kontrolü temsili çizimlerdir. Teslimatı kurye panelinde doğrulayın. Geçmiş ve örnek turdaki rota, şubeler arasındaki yol verisinden çizilir. İlk yüklemede harita için internet gerekebilir.

Sunumda [UML'nin 19–21. sayfaları](UML.pdf#page=19) üzerinden kodu anlatabilirsiniz. `PaketYolculugu` aşamaları sıralar, `Operasyon3D` oynatmayı yönetir, `DepoSahnesi` paket ve araçların konumunu hesaplar. Çizim için Java 21 ve Swing yeterlidir.

## Canlı operasyon haritası

Java 21 ile proje klasöründen çalıştırın.

```sh
javac -encoding UTF-8 -d out src/*.java
java -cp out Main --sunum
```

**admin** hesabıyla **admin123** parolasını kullanarak giriş yapın. **Canlı harita → Başlat** 12 örnek gönderi oluşturur. Altı saniyede bir simülasyon 15 dakika ilerler. **Örnek akış** aynı başlangıç durumunu duraklatılmış olarak açar. **+15 dk**, **+1 sa** ve **+6 sa** ile elle ilerlemek de mümkündür.

![Canlı operasyon haritası](docs/ekranlar/operasyon.png)

- Mavi araçlar transferi, yeşil araçlar dağıtımı gösterir. Turuncu simgeler bekleyen araçları veya kapalı ve dolu şubeleri belirtir. Şube yanındaki sayı stoktur. Şubeye tıklayınca ilgili hatlar ve raflar görünür. **Tüm hatlar** filtreyi kaldırır.
- **Malatya** yerel dağıtımı, **Türkiye** şehirler arası hatları gösterir. Haritayı sürükleyin, fare tekerleği veya **+ / −** ile yakınlaşın. Araç simgesine, kurye adına ya da sağdaki transfer numarasına tıklayarak aracı takip edin. Sürüklemek veya haritanın boş bir yerine tıklamak takibi bırakır.
- [OpenStreetMap](https://www.openstreetmap.org/copyright) üzerinde araçlar [OSRM](https://project-osrm.org/) sürüş rotalarını yol boyunca katettikleri mesafeye göre izler. Şubeler ve adresler örnek koordinatlar kullanır. Kurye aktif rotasında telefon konumunu paylaşırsa müşteri, kurye ve operasyon haritası aynı GPS ölçümünü kullanır. Güncel ölçüm yoksa simülasyon gösterilir. Harita ve mobil bağlantı kapalıyken simülasyon bekler.
- **Müşteri görünümü** için yönetici haritasında hareket eden bir araç seçin ve **Müşteri görünümü** düğmesine basın. Müşteri panelinde **Kargo takibi** üzerinden takip numarasını ve altı haneli doğrulama kodunu girin. **Rota** tüm etabı gösterir. **Aracı izle** hareket eden aracı ortalar. Aynı kuryenin başka paketleri varsa sıradaki müşteri yalnızca aracı görür. Önceki durakların adresleri ve diğer gönderilerin numaraları listelenmez.
- **Canlı teslimat sırası** adrese dağıtım başladığında müşteri ve girişsiz takip ekranlarında görünür. Kart saniyede bir güncellenir. Aynı kuryenin müşteriden önce tamamlaması gereken teslimatları sayar. [Önünüzdeki teslimatlar](docs/ekranlar/teslimat-sirasi.png) bitince [Sıradaki sizsiniz](docs/ekranlar/kurye-varis.png) görünür. Başarısız teslimatlar yeniden dağıtıma çıkana kadar sıraya girmez.
- **Kurye yaklaşınca** alıcıya [önünde üç teslimat kaldığında](docs/ekranlar/uc-teslimat.png) ve [sıra kendisine geldiğinde](docs/ekranlar/kurye-bildirimi.png) uygulama içi bildirim gider. Her uyarı aynı teslimat denemesinde bir kez gönderilir. Bekleyen duraklar varsa uyarı ertelenir. Müşteri masaüstündeki uyarıya tıklayarak **Bildirimler** sayfasını açabilir.
- **Tahmini varış** simülasyon dakikasıyla gösterilir. Elle yönetilen her durak 15 dakika kabul edilir ve aracın katettiği yol oranı düşülür. Örnek akışta hız, hava ve trafik koşulları ile önceki teslimatların onay adımları hesaba katılır. Randevu saati veya engelin kalkması bekleniyorsa süre yerine bekleme bilgisi gösterilir.
- Elle yönetilen gönderilerde transfer 120, dağıtım 75 saniyede canlandırılır. Araç varışta onay bekler. Kayıtlı kargonun teslim ve depo işlemleri görevli veya kurye tarafından yapılır. Yalnızca yönetici tarafından başlatılan geçici örnek akışın ürettiği kargolar otomatik aşama değiştirir. **Duraklat** aynı oturumdaki tüm haritaları durdurur.
- [On iki örnek yol](harita/README.md) projede bulunur. Harita zemininin ilk yüklemesi ve yeni rotalar internet gerektirir. Görüntülenen harita parçaları ve alınan yollar sistemin geçici klasöründe saklanır. Bağlantı kesilirse kayıtlı parçalar gösterilir. Güzergâhı bulunamayan aracın simgesi başlangıçta bekler. Simülasyon saati çalışmaya devam eder.
- Harita sunucusuna görünür harita kareleri, yol hizmetine başlangıç ve varış koordinatları gönderilir. Ad, açık adres, telefon ve takip numarası isteklere eklenmez. Eğitim amaçlı ortak sunucular yerine kendi XYZ ve OSRM servisleriniz için JVM seçenekleri olarak `-Dtk.harita=https://sunucu/tiles/` ve `-Dtk.rota=https://sunucu/route/v1/driving/` verilebilir.

[Aynı anda operasyon](docs/ekranlar/eslesen-operasyon.png) · [Müşteri takibi](docs/ekranlar/takip.png) · [Girişsiz takip](docs/ekranlar/misafir.png) · [Şehirler arası görünüm](docs/ekranlar/hatlar.png) · [Araç takibi](docs/ekranlar/arac-takip.png)

- **Koşullar** menüsünde hava, trafik, kampanya ve rastgele olaylar ayarlanır. Gece ve hafta sonu hareket yavaşlar. Kampanya yeni kargo sıklığını artırır. Rastgele olaylar açıksa iki simülasyon saatinde bir hava, trafik, arıza veya rapor durumu değişebilir. Arıza ve rapor kaldırılana kadar yük bekler veya başka bir kuryeye devredilir.
- Sunum oturumu geçicidir. Normal oturumda simülasyona geçiş onayından itibaren değişiklikler kaydedilmez. Kalıcı kayda dönmek için uygulamayı kapatıp `--sunum` olmadan yeniden açın. Dışa aktarılan belgeler diskte kalır.
- Konsolda `java -cp out KonsolMain --sunum` ile yönetici olarak **4 → 9 → 2** örnek akışı kurar. **9 → 3** zaman seçtirir. **9 → 1** metin tabanlı stok, araç ve hat özetini verir.

## Telefon bildirimleri

1. Telefona [ntfy uygulamasını](https://docs.ntfy.sh/subscribe/phone/) yükleyip bildirimlere izin verin.
2. Normal oturumda müşteri hesabıyla [Bildirimler → Telefonu bağla](docs/ekranlar/telefon-bagla.png) seçeneğini açın. Konsolda müşteri menüsünden **07 → B** ile aynı işlemi yapabilirsiniz.
3. Telefonda ntfy.sh sunucusunda ekrandaki `tk-` ile başlayan konuya abone olun. Konuyu gizli tutun. Konuyu bilenler mesajları okuyabilir veya bu konuya mesaj gönderebilir.
4. **Kodu gönder** düğmesine basıp telefona gelen altı haneli kodu 5 dakika içinde girin. **Bağlantıyı kes** ile gönderimi durdurabilirsiniz. Numara değişiminde veya yedek geri yüklendiğinde yeniden eşleştirme gerekir.

Müşteri oturum açmadan da kurye işlemi kaydedilince önünde 3 teslimat kalan alıcıya ve sıradaki alıcıya uyarı gider. [ntfy gönderim servisine](https://docs.ntfy.sh/publish/) rastgele konu adı, eşleştirme kodu veya genel sıra mesajı iletilir. Alıcı telefonu, takip numarası, adres ve teslim kodu iletilmez. Sunum modunda dışarı bildirim gitmez.

Kayıt tamamlandıktan sonra ayrı bir Java süreci, masaüstü veya konsol kapansa da bekleyen mesajları gönderir. Geçici ağ hatalarında 5 dakika içinde tekrar dener. Her denemede son kaydı okur ve artık geçerli olmayan uyarıları atlar. Servisin kabul ettiği mesajların kimlikleri `veri/telefon/` altında tutulur. Telefonun çevrimdışı olması veya bildirim izinleri teslimi geciktirebilir. Bilgisayar kapalıyken yerel süreç çalışamaz. Yeni durak bilgisi için kurye veya görevlinin işlemi sisteme kaydetmesi gerekir.

## Operasyon menüsü

Masaüstünde müşteri hesabıyla **Kargo işlemleri**, diğer rollerle **Operasyon** sayfasını açın. Konsolda müşteriler **14**, kuryeler **5**, görevliler ve yönetici **4** ile ulaşır. Yönetici ve görevli için **Şube ve depo**, kurye için **Görevlerim** temel kabul ve teslim yeri olmaya devam eder.

| İş | Uygulama |
|---|---|
| Araç ve yük | Yönetici **Filo → Araç ayarları** ile kg, desi, toplam km, tüketilen litre ve araç durumunu girer. Personel aynı çıkış şubesindeki kabul edilmiş paketleri virgülle yazarak topluca sevk eder. Yük sınırı aşılırsa sevk başlamaz. **Görev ve yük devri** uygun araca açık yük ve alım görevlerini aktarır. |
| Depo ve mesai | Raf kodları A-01 ile başlar. Sayım, okutulan numaraları stokla karşılaştırarak eksik, fazla ve tekrarları ayırır. Transferdeki gönderi başka şubeye yönlendirilebilir. Yönetici kapasite, günlük saatler, hafta sonu çalışma, tatil, kurye izni ve rapor tanımlar. Başlangıçta şubeler ve kuryeler her gün 0–24 çalışır. |
| Teslimat | Alıcı sevkten önce adresini değiştirebilir, talimat ve yetkili adı girebilir. Kurye ile mesajlaşma atamadan sonra açılır. Boş mesaj konuşmayı gösterir. Alıcı şube dolabından teslimi seçip paket ulaşınca dört haneli koduyla alabilir. Kurye **Rotam ve tahsilatım** üzerinden durak sırasını, talimatları ve tutarları görür. |
| İmza ve fotoğraf | Kurye aktif zimmette imzalayan adıyla birlikte isteğe bağlı PNG veya JPEG dosyaları ekler. Ardından aynı ad ve teslim koduyla teslimi tamamlar. Personel **Teslim belgesini çıkar** ile kaydı alır. Bu özellik imza görseli kaydeder, sertifikalı elektronik imza doğrulamaz. |
| Adresten alım | Müşteri **Teklif hesapla** ile ücret öğrenir. **Adresten alım iste** için alıcının kullanıcı adı ve iki tam adres gerekir. Sunumda ek alıcı olarak `deniz` kullanılabilir. Personel kurye görevlendirir. Kurye alımı tamamladığında her koliye ayrı takip numarası verilir ve çıkış deposuna kabul yapılır. |
| Fiyat ve sigorta | Teklifte her kolinin kg, desi, taşıma türü ve beyan değeri kullanılır. Ayrı şehirler arasındaki alımlarda tahmini hat saati başına 5 TL eklenir. Örnek sigorta primi beyanın yüzde birinin yukarı yuvarlanmasıyla hesaplanır. Kurumsal anlaşmalı alımlar borca yazılır. Diğer alımlarda ücret müşteri cüzdanından düşer. |
| Tutanak | Kayıp, hasar, adres hatası, yanlış teslim veya teslim reddi incelemesini personel açar. Kurye kendi açık görevlerinde tutanak açabilir. Yönetici tazminat, adres düzeltme, geri toplama, göndericiye dönüş veya inceleme sonu kararı verir. |
| Kapıda ödeme | Manuel kayıtta veya adresten alımda varıştan önce tutar belirlenir. Kurye veya şube personeli tutarı doğrular. Başarılı teslim kodundan sonra tahsilat işlenir. Yönetici **Kasa** menüsünde kasayı açar, kuryeden tam bakiyeyi teslim alır, göndericiye ödeme yapar ve sayım tutarıyla kapatır. Adresten alımda cüzdana aktarım, manuel kayıtta nakit ödeme kaydı yapılır. Tahsilatlı paket dolaba bırakılamaz. |
| Yönetim raporu | **Kasa → Gider ekle** ile maaş, prim, yakıt, bakım ve diğer giderler kaydedilir. **Rapor ve yedek** tüm dönemi şube, kurye, mahalle, borç, teslim süresi ve gecikme açısından özetler. Kabul edilmiş kargo ücretlerinden çıkış şubesinin paketlere eşit dağıtılan giderleri ve ilgili tazminatlar düşülür. Kapıda tahsil edilen ürün bedeli gelire dahil edilmez. |
| Dosyalar | Excel ve PDF raporu, örnek hizmet faturası ve teslim belgeleri `fisler/` altına yazılır. PDF sayfaları görsel olarak üretilir. Uygulama yerel bir eğitim simülasyonudur. Gerçek para transferi, sigorta poliçesi veya mali fatura üretmez. |
| Yedek | Kalıcı oturumda **Yerel yedeği güncelle** mevcut yedeği `veri/ortak.dat.yedek` ile değiştirir. **Yedeğe dön** için `GERİ YÜKLE` yazıldığında mevcut kayıt `veri/ortak.dat.onceki` olarak korunur ve yeniden giriş gerekir. Yalnız kendi oluşturduğunuz güvenilir yerel kayıtları kullanın. |

**Şehirler arası örnek** olarak `Çınar Mahallesi, Lale Sokak No 5 / Ankara` yazabilirsiniz. Şehirler arası tahmin kuş uçuşu yaklaşık mesafe ve 60 km/saat modelini kullanır. Tek kargo takip ekranında rota ölçeği şehirlere göre değişir.

## Şube, depo ve kurye zimmeti

Merkez, Yeşilyurt, Battalgazi, Elazığ, Ankara ve İstanbul şubelerinin stokları, toplam ağırlıkları, yoldaki paketleri ve kuryelerdeki gönderileri ayrı gösterilir. Kurye ataması stoktan düşmez. Paket ancak kurye zimmete aldığında depodan çıkar.

**Hızlı deneme** için yeni bir `--sunum` oturumu açın. Bu senaryoda gün ilerletmeyin.

| Adım | Masaüstü | Konsol |
|---|---|---|
| 1 | `admin` ile girip **Şube ve depo → Merkez** ekranında TK-1001 için **Depoya al** seçin. | **3 → 16 → 1 → 3** ile takip numarasını girin, **0** ile dönün. |
| 2 | Aynı pakette **Kurye ata** ile Ece Kaya'yı seçin. | **11** ile TK-1001'i seçip Ece Kaya'yı atayın. |
| 3 | Çıkış yapıp `ece` hesabıyla girin. **Görevlerim → Zimmete al** seçin. | Kurye menüsünde **1** ile TK-1001'i alın. |
| 4 | **Teslim et** ile `1234` kodunu ve teslim alan kişiyi girin. | **2** ile takip numarasını, kodu ve adı girin. |
| 5 | Yönetici olarak depo ekranında TK-1001 yazıp **Geçmiş** seçin. | **3 → 16 → 1 → 5** ile zimmet geçmişini okuyun. |

**Görevlerim → Dağıtım rotam** ekranında kurye kendi zimmetindeki paketleri görür. Yeşil **1** sıradaki teslimatı, mavi numaralar sonraki durakları gösterir. Bekleyen teslimatlar turuncudur. Teslim edilemeyen paketler yeniden dağıtıma çıkana kadar **!** işaretiyle sıra dışında kalır. Henüz zimmete alınmayan atamalar haritanın altında listelenir.

Haritada bir numaraya veya **Teslim sırası** listesindeki pakete tıklayın. Seçilen paketin alıcı, adres, tahsilat ve teslim işlemleri haritanın altında açılır. **Aracı izle** aracın konumuna odaklanır. **Tüm duraklar** rotayı ekrana sığdırır. Teslimat onaylandığında kalan duraklar son teslim noktasına göre güncellenir. Haritalar aynı araç konumunu paylaşır. Sıralamada randevular ve noktalar arası yaklaşık uzaklık kullanılır. Araç mevcut OSRM yol verisini izler.

![Kuryenin numaralı teslimat rotası](docs/ekranlar/kurye.png)

Örnek kurye kullanıcı adları `ece` ve `ali`, ikisinin de demo parolası `kurye123`. Yönetici **İşletme → Dağıtım ekibi** bölümünde kurye ekleyip **Hesap aç** ile kullanıcı adı, telefon ve parola tanımlar. Konsolda **3 → 13 → 5** ile ekip kaydı, **3 → 13 → 9** ile hesap oluşturulur. Açık görev varken ekip kaydı değiştirilemez. Kaldırılan kuryenin girişi kapanır.

- **Kabul ve sevk.** Elle oluşturulan kayıt **Kabul et** ile seçili şubeye girer. Mağaza siparişi Merkez'den çıkar. **Sevk et** paketi transfer listesine taşır. **Depoya al** yalnızca varış şubesinde çalışır. Takip numarası, `takip/TK-1001` bağlantısı veya klavye gibi çalışan barkod okuyucu kullanılabilir.
- **Adres ve rota.** Masaüstünde varış şubesini seçebilir veya otomatik bırakabilirsiniz. Konsolda tam adresin sonuna ` / Yeşilyurt / Malatya` gibi bir ilçe ekleyebilirsiniz. Otomatik seçim adres metnini ve örnek mahalleleri kullanır. Eşleşmeyen adresler Merkez'e gider. Haritada mahalle, sokak ve bina numarasından simülasyon koordinatı üretilir.
- **Dağıtım.** Kurye yalnızca kendisine atanan açık gönderileri görür. Zimmete alındıktan sonra paketin kuryesi doğrudan değiştirilemez. Dağıtımdayken teslimat koduyla kurye veya görevli teslimi tamamlayabilir. Şubeden alım için kurye gerekmez.
- **Başarısız teslim.** İlk denemede aynı kurye tekrar deneyebilir. Görevli paketi şubeye geri alıp başka bir kurye de atayabilir. İkinci başarısız denemeden sonra **Geri al** ile şube kabulü gerekir. Paket üç gün alıcıyı bekler. Başarısız mağaza iadelerinde ücret, mağazaya teslim doğrulanana kadar geri ödenmez.
- **Eski kayıtlar.** Zimmet bilgisi bulunmayan eski adrese dağıtım kayıtları varış deposunda teyit bekler. İki başarısız denemeyi doldurmuş olanlar şube teslimine geçer. Kayıtlı kullanıcı adı veya telefon varsa örnek kurye hesabı o kaydın üzerine yazılmaz.
- **Sunum.** Yönetici gün ilerlettiğinde uygulama depo girişini, kurye atamasını ve zimmet alımını canlandırır. Normal kullanımda kurye kendi panelinden teslim alır.

## Neler yapıldı?

- Gönderici ve alıcı bilgileriyle kargo oluşturma, benzersiz takip numarası, durum güncelleme ve saatli hareket geçmişi.
- Müşteri, görevli, kurye ve yönetici rolleri; takip ayrıntıları için ayrı doğrulama kodu ve girişsiz görünümde kişisel bilgileri maskeleme.
- Mağaza, sepet, ağırlığa göre kargo ücreti, sanal cüzdan, sipariş onayı, envanterden gönderi ve iade akışı.
- Şehir içi ve şehirler arası kargonun konsolda çizgisel, görsel uygulamada harita ve hareketli araçla gösterimi. Konumlar görevli işlemleriyle ilerler.
- Kargo fişi, bildirimler, teslimat tercihi, başarısız teslimat ve şubeden teslim alma.
- Her iki sürümde ortak kayıt, stok ve tarife yönetimi, kuponlar, randevu, kurye atama ve teslimat puanı.
- Adres defteri, favoriler, profil düzenleme, tekrar sipariş, müşteri desteği ve işlem günlüğü.
- Dönemsel ciro, en çok satılan ürünler, kurye performansı ve QR kodlu gönderi etiketi.

Kaynak kod `src/`, testler `test/`, UML diyagramları [PDF](UML.pdf), [Mermaid](UML.md), [SVG](UML.svg) ve [PNG](UML.png) biçimlerinde sunuluyor. Ödevin bilgilendirme ve grup formları kök dizindedir.

## Sunumda kodu nasıl anlatırız?

Örnek olarak TK-1001'i takip edin. Önce paketi kuryeye verin. Ardından bir kez yanlış kod girip kargonun neden hâlâ dağıtımda olduğunu gösterin.

| Adım | Kodda açılacak yer | Anlatılacak nokta |
|---|---|---|
| 1. Kurye giriş yapar | [KonsolUygulamasi](src/KonsolUygulamasi.java) → `kuryeMenusu` | Giriş yapan kişinin rolü hangi menünün açılacağını belirler. [KonsolOturumu](src/KonsolOturumu.java) giriş yapan hesabı tutar. |
| 2. Kurye paketi alır | [SahaIslemleri](src/SahaIslemleri.java) → `zimmetAl` | Sistem barkodu kuryenin görev listesinde arar. [Kargo](src/Kargo.java) içindeki `zimmetAl` paketin durumunu `VARIS_SUBESINDE` değerinden `DAGITIMDA` değerine geçirir ve zimmeti kaydeder. |
| 3. Kurye teslimatı dener | [SahaIslemleri](src/SahaIslemleri.java) → `kuryeTeslimEt` → [TeslimatIslemleri](src/TeslimatIslemleri.java) → `kargoIlerlet` | Sistem zimmeti kontrol eder. [Kargo](src/Kargo.java) içindeki `ilerlet`, kod ve teslim alan adı doğrulanmadan durumu değiştirmez. |
| 4. Doğru kod girilir | [KargoDurumu](src/KargoDurumu.java) → `sonraki` | Durum `TESLIM_EDILDI` olur. Kargo hareketi kaydedilir. [MagazaIslemleri](src/MagazaIslemleri.java) içindeki `teslimAlindi` sipariş ürünlerini müşterinin envanterine ekler. |
| 5. Sıradaki müşteri bilgilendirilir | [BildirimMerkezi](src/BildirimMerkezi.java) → `yaklasmalariKontrolEt` | Kurye rotası yeniden kontrol edilir. `Kargo.yaklasmaBildirimi` önde üç teslimat kaldığında ve sıra müşteriye geldiğinde bildirim oluşturur. |

**Masaüstünde aynı işlemi göstermek için** [SahaSayfalari](src/SahaSayfalari.java) içindeki `kuryeTeslimFormu` metodunu açın. Form da konsol da aynı `kuryeTeslimEt` metodunu çağırır. [KargoSistemi](src/KargoSistemi.java) saha işlemlerini [SahaIslemleri](src/SahaIslemleri.java) sınıfına, sipariş ve iadeleri [MagazaIslemleri](src/MagazaIslemleri.java) sınıfına yönlendirir. [VeriDeposu](src/VeriDeposu.java) sonucu dosyaya veya PostgreSQL’e kaydeder. Sunum modunda değişiklikler bellekte kalır.

**Nesneye yönelik programlama örnekleri**

- **Soyutlama** — [KargoKaydi](src/KargoKaydi.java) kayıt açmayı, [Fiyatlandirma](src/Fiyatlandirma.java) tarife ve kupon işlemlerini tanımlar. [KargoIslemleri](src/KargoIslemleri.java) kayıt arayüzünü genişletir. Konsol ve masaüstü aynı `kayitAc` metoduyla kaydı oluşturup taraflara bildirim gönderir.
- **Kapsülleme** — `Kargo.durum` özeldir. Kurye ekranı doğrudan bu alana değer yazamaz.
- **Kalıtım** — `Alici`, `Gonderici` ve `Gorevli` ortak ad ve telefon bilgilerini [Kullanici](src/Kullanici.java) sınıfından alır.
- **Çok biçimlilik** — [KargoTuru](src/KargoTuru.java) içindeki `varis` metodunu standart, ekspres ve aynı gün kargo sınıfları farklı şekilde uygular.

## Beş dakikalık sunum

Java 21 ile proje klasöründe çalıştırın.

```bash
javac -encoding UTF-8 -d out src/*.java
java -cp out KonsolMain --sunum
```

Masaüstünde aynı örnekleri açmak için `java -cp out Main --sunum` kullanın. Her açılışta üç örnek kargo hazırlanır. Bilgisayarın saati değişmez. Bu oturum `veri/ortak.dat` dosyasını kullanmaz. Prova bitince uygulamayı kapatıp aynı komutla tekrar başlayabilirsiniz.

Yönetici hesabıyla giriş yapın. Konsolda **3 → Görevli işlemleri** menüsünü açın. Masaüstünde **Görevli Paneli → Gün ilerlet** düğmesini kullanın.

| Adım | Konsolda yapılacak işlem | Beklenen sonuç |
|---|---|---|
| 1 | `15` seçip `1` gün ilerletin | TK-1001 dağıtıma çıkar. TK-1003 şubede alıcıyı bekler. |
| 2 | `2` ile TK-1001'i seçin. Teslimat kodunu ve teslim alan adı girin. | Örnek kod `1234` ile teslimat tamamlanır. Hatalı kodla teslimat yapılmaz. |
| 3 | TK-1003 için kod girmeden `15` ile `3` gün ilerletin | Şubeden alınmayan termos göndericiye geri gider. Gün sonu özetinde ara günleri de görebilirsiniz. |
| 4 | `15` ile `1` gün daha ilerletin | TK-1003 iadesi tamamlanır. Stok geri yüklenir ve 484 TL müşterinin cüzdanına döner. |
| 5 | Görevli hesabından çıkıp müşteri hesabında `7` ve `8` menülerine bakın | Bildirimler ve cüzdan hareketleri sunum tarihlerini gösterir. |

Adrese teslimatta dört haneli kod girilmezse kargo ertesi gün şubeye bırakılır. Şubede üç gün içinde doğru kodla alınabilir. Altı haneli takip doğrulama kodu yalnızca takip ekranını açar. Onay bekleyen talepleri gün atlama işlemi onaylamaz.

Normal açılışta yönetici de **Gün ilerlet** ile geçici sunuma geçebilir. Bu durumda o ana kadarki kayıtlar korunur. Gün ilerletildikten sonraki işlemler yalnızca uygulama kapanana kadar tutulur.

## Çalıştırma

Proje klasöründe derleyip masaüstü uygulamasını başlatın.

```bash
mkdir -p out
javac -encoding UTF-8 -d out src/*.java
java -cp out Main
```

Masaüstü uygulamasını kapattıktan sonra konsol sürümünü şu komutla açabilirsiniz.

```bash
java -cp out KonsolMain
```

JUnit testlerini çalıştırmak için Java 21 ve Maven gerekir. macOS'ta:

```bash
JAVA_HOME="$(/usr/libexec/java_home -v 21)" mvn test
```

Testler konsol girişini, yeni kargo formundaki telefon ve adres kontrolünü, takip kodunu, sipariş ve teslimatı, iade ve karşı ödemeyi, ayrıca kayıt dosyasının yeniden açılmasını kapsar. Kupon, stok, iptal, randevu, rol kontrolleri, profil ve raporlama da sınanır. Testler gerçek `veri/ortak.dat` dosyasını kullanmaz.

Konsol açılışında `1` hesap girişini, `2` girişsiz kargo takibini açar. Takip bağlantısı `takip/TK-1003` biçimindedir. Bağlantıyı açılış ekranına yazabilir veya doğrudan şu komutu çalıştırabilirsiniz:

```bash
java -cp out KonsolMain takip/TK-1003
```

Düz terminalde bağlantıya tıklama her cihazda desteklenmediği için bağlantı metni girilir veya komuta eklenir. Bu bağlantı bir internet adresi değildir. Doğru altı haneli doğrulama kodu girilmeden takip ayrıntıları gösterilmez. Üç yanlış denemeden sonra açılışa dönülür.

Başlangıç hesapları: yönetici `admin`, görevli `faruk`, müşteri `taha`. Giriş bilgileri uygulama ekranında gösterilmez. Yönetici panelinden yeni müşteri veya görevli hesabı oluşturulabilir. Müşteri görsel uygulamada ürün alır, kendi siparişlerini ve bildirimlerini görür; takip ekranında yalnızca kendisine ait kargoları açabilir. Görevli siparişleri kabul veya reddeder, kargo durumunu günceller. Yönetici bunlara ek olarak kullanıcı oluşturur.

Doğru girişten sonra yeşil başarı mesajı iki saniye gösterilir ve hesap rolüne uygun menü açılır.

Müşteri girişinde kargolar otomatik listelenmez. Müşteri menüsünde `1` mağaza, `2` sepet, `3` siparişler, `4` envanter, `5` kargo gönderme, `6` gönderiler, `7` bildirimler, `8` cüzdan, `9` iadeler, `10` kargo fişi, `11` teslimat tercihi, `12` hesap ve destek, `13` sipariş işlemleri bulunur. Sipariş, gönderi veya iade görevli tarafından kabul edilip kargo oluştuğunda bağlantı ve doğrulama kodu ilgili kayıtta ve bildirimde görünür. Bekleyen siparişte bağlantı yoktur. Görevlinin elle oluşturduğu kargoda bağlantı ile kod ekranda alıcıya iletilecek bilgi olarak gösterilir. Görevli panelinde `10` mağaza siparişlerini kabul veya reddetme işlemidir. Yönetici ayrıca kullanıcı oluşturabilir ve demo bakiye yükleyebilir. Gerçek terminalde parola yazılırken karakterler yıldız olarak görünür.

Girişsiz takipte gönderici, alıcı ve teslim alan kişinin adındaki her kelimenin yalnızca ilk iki harfi görünür. Telefonun ilk iki rakamı ve adresin ilk iki harfi dışında kişisel bilgiler yıldızlanır. Tam ürün, ödeme bilgileri, ayrıntılı fiş ve dört haneli teslimat kodu gösterilmez. Kargonun durumu, masaüstünde yol haritası, konsolda çizgisel rota, tahmini teslim ve saatli hareketler görünür. Girişsiz takip yalnızca görüntüleme içindir; teslimat tercihi müşteri hesabından değiştirilir.

Takip ayrıntısında tahmini teslim aralığı, saat ve konum içeren hareket geçmişi, başarısız teslimat denemesi ve teslim alan kişi görünür. Tahmini süre sipariş anında belirlenir. Randevu seçilirse geri sayım randevunun bitişini esas alır. Görevli dağıtımdayken teslim edilememe nedenini kaydedebilir. İlk denemeden sonra görevli `9` numaralı işlemden yeniden dağıtımı seçebilir. İkinci denemeden sonra görevli paketi şubeye geri alır. Teslimi tamamlarken teslimat kodu ve teslim alan kişinin adı sorulur. Durum değişiklikleri müşterinin Bildirimlerim bölümüne düşer; bildirimler tek tek veya topluca okundu işaretlenebilir. Görsel uygulamada aynı bilgiler takip ekranında, teslimat işlemleri görevli panelinde yer alır.

Müşteri takip doğrulama koduyla kargosunu açtıktan sonra, kargo dağıtım aşamasına gelmeden adrese teslim veya şubeden alma seçebilir. Şubeden alma seçilirse rota seçilen varış şubesinde biter. Kargo şubeye ulaştığında üç günlük bekleme süresi başlar; kalan gün ve son alım zamanı takip ekranında görünür. Şubeden teslimde de dört haneli teslimat kodu gerekir. Teslim edilen kargoda teslim zamanı, teslim alan kişi, teslimat türü ve deneme sayısı tek bir özet olarak gösterilir. Bu bilgiler kargo fişinde de yer alır.

Kargo fişi takip numarasını, gönderici ve alıcıyı, adresi, içeriği, ağırlığı, ücreti, ödeyen kişiyi, durumu, tahmini teslimi, teslim alanı ve hareketleri gösterir. Konsolda veya görsel takip ekranında `fisler/TK-....txt` dosyasına kaydedilebilir. Yanına aynı adla PNG etiketi yazılır. QR kod yerel takip bağlantısını, Code 39 barkodu takip numarasını taşır. Doğrulama ve teslimat kodları etikete eklenmez. Müşteri fişini görmek için kendi kargosunun takip doğrulama kodunu girmelidir.

**Evden iade** için teslimden itibaren 14 gün içinde masaüstünde **Envanterim → İade iste** veya telefonda **Kargolarım → İadelerim** ekranını açın. Siparişin tamamını ya da envanterde kalan ürünlerden birini ve adedini seçip nedenini girin. Ürünler talep sırasında ayrılır. Talep reddedilirse envantere döner.

1. Yönetici **İade talepleri → Kabul et** ile evden alımı Ece Kaya’ya atar. Şubeye doğrudan getirilen paketler için konsolda **Şubede teslim al** seçeneği de vardır.
2. Müşteri **İadelerim** ekranından iade QR kodunu açar. Ece **Görevler → Evden iade alımı** kartında kodu okutur ve teslim aldığını onaylar. Kod tek kullanımlıktır. Sistem ayrı takip numarası verir ve paketi Ece’nin zimmetine ekler.
3. Ece mağazaya teslimi onayladığında stok ve cüzdan güncellenir. Tam iadede ödenen toplam, kısmi iadede indirim ve ilk kargo dahil ürünün payı geri yatırılır. Dönüş ücreti mağazaya aittir.

Mağazada ürün adıyla arama yapılır, miktar seçilerek sepete eklenir. Sepet ürün tutarını, toplam ağırlığı, tek kargo ücretini ve genel toplamı gösterir. Sipariş onaylanınca tutar demo cüzdandan düşer. Yetersiz bakiye varsa sipariş oluşturulmaz. Görevli siparişi reddederse tutar iade edilir. Ürünler, kargo teslim edildiğinde müşterinin envanterine eklenir.

Envanterdeki ürün, kayıtlı başka bir müşteriye gönderilebilir. Gönderici veya alıcı ödeme seçilebilir. Her iki ödeme türünde de alıcı kendi hesabından teslimat adresini seçer ve özeti onaylar. Gönderici öderse ücret talep açılırken kesilir. Alıcı öderse ücret adres onayında kesilir. Yetersiz bakiyede gönderi onay beklemeye devam eder. Ardından görevli kargoyu kabul eder. Görevli veya alıcı reddederse ürün göndericinin envanterine döner ve tahsil edilmiş ücret iade edilir. Teslim edilen ürün alıcının envanterine geçer. Cüzdan ve ödemeler gerçek para içermez; tüm hareketler yerel demo kaydıdır.

Yeni kargo oluştururken adlar, telefonlar, adres, içerik ve ağırlık kontrol edilir. Telefon `05` ile başlayan 11 haneli cep numarası olmalıdır; `+90` biçimi de kabul edilir. Adres en az 20 harf içermelidir. Ağırlık 0 ile 30 kg arasında olmalıdır. Standart tarifenin başlangıç ücreti `50 TL + yukarı yuvarlanmış her kg için 15 TL` olarak hesaplanır. Örneğin 1,5 kg için 80 TL'dir. Kaydetmeden önce bilgiler ve ücret özetlenir; `E` kaydeder, `H` formu baştan açar, `0` iptal eder. Kayıt sonrasında alıcıya iletilmek üzere dört haneli teslimat kodu ve ayrı bir takip doğrulama kodu gösterilir.

## Yeni işlemler

| İşlem | Masaüstü | Konsol |
| --- | --- | --- |
| Profil, parola, adres ve favori | Hesabım | Müşteri → 12 |
| Teslimat seçimi ve kupon | Sepetim → Teslimat ve kupon | Müşteri → 2 → 1 |
| Siparişi tekrar sepete ekleme | Siparişlerim | Müşteri → 13 → 2 |
| İptal | Siparişlerim veya Gönderilerim | Müşteri → 13 → 1 |
| Randevu ve teslimat puanı | Kargo takibi → doğrulama | Müşteri → 13 → 3 veya 4 |
| Destek | Destek | Müşteri → 12 → 6 veya görevli paneli → 12 |
| Kurye ve araç atama | Görevli paneli → Takip → Kurye ata | Görevli paneli → 11 |
| Ürün, tarife, kupon ve filo | İşletme | Yönetici → 3 → 13 |
| Ciro, ürün ve kurye raporları | Raporlar | Yönetici → 3 → 13 → 7 |
| İşlem günlüğü | İşlem günlüğü | Yönetici → 3 → 13 → 8 |

Standart teslimat 48 saat, ekspres 24 saat sürer. Aynı gün teslimat için saat 20.00 öncesinde oluşturulan taleplerde hedef 22.00'dir. Varsayılan ek ücretler ekspres için 35 TL, aynı gün için 75 TL, kırılabilir paket için 20 TL'dir. Konsolda elle kargo oluştururken kayıt özetinde `S` ile seçenekleri açabilirsiniz.

Mağaza ve envanter gönderilerinde uygulama kutu ölçülerini ve kırılabilirlik bilgisini ürün kaydından alır. Müşteri uygun teslimat türlerinin ücretlerini karşılaştırır. Mağaza siparişinde hesabına uygun kuponları görür. İadede ilk paketin ölçüleri ve kırılabilir bilgisi korunur. Dönüş standart kargo ile yapılır. Yönetici ürün formunda kutu bilgilerini değiştirebilir. Örnek ölçüler kulaklık için 12 × 15 × 8 cm, sırt çantası için 30 × 40 × 6 cm ve termos için 10 × 10 × 30 cm olarak tanımlıdır. Termos kırılabilir kabul edilir.

Aynı üründen birden fazla alındığında uygulama kutuları en kısa kenar boyunca dizer. Farklı ürünleri geniş yüzleri üzerine üst üste yerleştirerek tek bir kutu tahmin eder. Sepette kırılabilir ürün varsa ek ücret paket başına bir kez uygulanır. Tek paket sınırı 30 desidir.

Görevlinin elle oluşturduğu kargolarda ölçüler santimetre cinsinden girilir. Desi `en × boy × yükseklik / 3000` ile hesaplanır. Kilogram ile desiden büyük olanı yukarı yuvarlanır. Örneğin 1 kg ağırlığında 30 × 20 × 20 cm boyutundaki kırılabilir ekspres paket 4 desi üzerinden 165 TL tutar. Ölçüler boş bırakılırsa ağırlık esas alınır. İndirim kuponu ürün tutarına uygulanır. Sonradan yapılan fiyat ve tarife değişiklikleri kayıtlı siparişin tutarını değiştirmez.

Sipariş onay beklerken veya kargo henüz transfere geçmemişken müşteri iptal edebilir. Mağaza stoğu ve cüzdan bakiyesi geri yüklenir. Envanterden gönderimde ürün göndericiye, ücret ödemeyi yapan kişiye döner. Elle oluşturulan kaydı görevli panelindeki 14 numaralı işlemle iptal edebilirsiniz.

Alıcı dağıtımdan önce adrese teslim için üç saatlik randevu seçebilir. Randevu bir teslimat hedefidir. Ödevde akışı gösterebilmek için görevli aşamaları beklemeden ilerletebilir. Takip kartında yol yüklendiğinde hareketli aracın bulunduğu etapta kalan yol uzunluğu gösterilir. Genel mesafe tahmini, kayıtlı noktalara göre hesaplanır. Gecikmeler açık masaüstü oturumunda 30 saniyede bir, konsolda menü ve bildirim işlemlerinde kontrol edilir. Teslimat sonrası tek değerlendirme yapılabilir.

Yönetici ürünü arşivleyerek satıştan kaldırabilir. Kayıtlı envanter ve geçmiş siparişler korunur. Kuponu kaldırmak için oranı sıfır yapın. Ciro grafiği son yedi gün, hafta veya ayı gösterir. Kabul edilen mağaza siparişleri indirim sonrası kargo dahil tutarla hesaplanır. İptal ve tamamlanan iadeler hariç tutulur. Kurye performansı tüm zamanları kapsar.

## Otomatik seçimler ve kontroller

- **Adresler** bölümünde varsayılan olarak seçtiğiniz adres sepete gelir. Tekrar siparişte önceki adres ve hâlâ geçerliyse önceki teslimat türü önerilir. Adresi ve teslimat türünü ödeme öncesi değiştirebilirsiniz.
- **Adres girişi** için mahalle, sokak veya cadde ve bina numarası gerekir. Daire numarası isteğe bağlıdır. Konsolda adres satırında Enter ile alanları tek tek açabilir veya `Fırat Mahallesi, Çınar Sokak No 11 Daire 5 / Malatya` gibi tam adres yazabilirsiniz. Kontrol adresin biçimini sınar.
- **Envanterden gönderirken** stok, 30 kg ve 30 desi sınırlarına göre gönderilebilecek adet gösterilir. Kullanıcı adıyla seçilen alıcının adı ve maskeli telefonu görünür. Alıcının adresi göndericinin fişinde maskelenir.
- **Ödeme öncesinde** işlemden sonra kalacak bakiye veya eksik tutar görünür. Yönetici kuponları tüm müşterilere veya tek bir kullanıcıya tanımlayabilir.
- **Bildirimler** bölümünde Takip düğmesi veya konsolda `K1` gibi bir seçim takip numarasını doldurur. Altı haneli kod yine elle girilir.
- **Randevu** seçenekleri önümüzdeki 14 günlük süre içinde henüz başlamamış aralıklarla sınırlıdır. Aynı gün teslimat saat 20.00'den itibaren seçeneklerden kalkar.
- **Destek** talebine kendi siparişinizi seçerek ürünleri, sipariş numarasını ve oluşmuşsa takip numarasını ekleyebilirsiniz. Genel talep de açabilirsiniz.
- **Görevli panelinde** yeni kargo için kayıtlı müşteri seçimi ad ve telefonu doldurur. Konsolda `@kullanıcıadı` yazabilirsiniz. Kurye atamasında açık kargo sayısı en düşük kurye önerilir. Atamayı görevli onaylar.
- **Konsolda** numaralı işlem listelerinde sıra numarası veya kayıt kodu yazabilirsiniz. Örneğin ilk sıradaki `S-101` siparişi için `1` de geçerlidir.

## Masaüstünde kargo takibi

Giriş ekranında **Kargo takibi** sekmesini açın. Takip numarasını veya `takip/TK-1001` biçimindeki bağlantıyı ve o gönderiye ait altı haneli kodu girin. Kod, müşteri hesabındaki **Kargo takibi → Kodu göster** düğmesinden veya bildirimlerden alınır. Üç hatalı denemede giriş ekranına dönülür.

Takip ekranındaki mavi çizgi tamamlanan yolu, kesikli çizgi kalan yolu gösterir. Gönderici ve alıcının bilgileri misafir görünümünde maskelenir. Dört haneli teslimat kodu, görevlinin paketi teslim ederken kullandığı ayrı bir koddur.

Görevli panelindeki **Yeni kargo** düğmesiyle mağaza siparişi olmadan da gönderi oluşturabilirsiniz. Gönderici, alıcı, adres, paket içeriği ve kilogram bilgisini girdikten sonra özet ve ücreti kontrol edin. Onaydan sonra takip bağlantısı, doğrulama kodu ve teslimat kodu görünür. Paneldeki filtreyle teslim edilemeyen gönderileri ayrıca listeleyebilirsiniz.

## Görsel uygulamayı deneme

1. `taha` hesabıyla giriş yapıp ürün adıyla arama yapın, sepete ürün ekleyin. Karttaki + ve − düğmeleriyle adedi değiştirin. Sepetim ekranında Malatya adresiyle sipariş verin. Ürün, kargo ve genel toplamı kontrol edin.
2. Çıkış yapıp `faruk` hesabıyla giriş yapın. Görevli panelinde siparişi kabul edin.
3. `taha` hesabına dönüp Siparişlerim bölümünde siparişi ve takip numarasını, Bildirimlerim bölümünde görevli onayını görün.
4. **Kargoyu takip et** düğmesine tıklayıp sipariş bildirimindeki takip doğrulama kodunu girin. Transfer veya dağıtım sırasında **Aracı izle** ile aracın yoldaki hareketini izleyin.
5. Görevliyle kargoyu sevk edip varış deposuna alın ve kurye atayın. Kurye hesabıyla zimmete alın. Teslimat kodu ve teslim alan kişinin adıyla tamamlayın. Ürün Taha'nın envanterine geçer.
6. Yönetici hesabıyla ikinci bir müşteri oluşturun. Taha envanterinden bu müşteriye bir ürün göndersin. Alıcı, Gönderilerim bölümünde adresini seçip ödemeyi kontrol ettikten sonra gönderiyi onaylasın.
7. Dağıtım başlamadan takip ekranında "Şubeden alacağım" seçin. Görevli kargoyu şubeye taşıyınca kalan süreyi takip ekranında görün ve teslimat koduyla şubeden teslimi tamamlayın.
8. Teslim edilmiş bir mağaza siparişi için İadelerim bölümünden talep açın. Görevli kabul edince dönüş kargosunu tamamlayın; iade tutarı cüzdanda görünür.

Hazır takip numaraları `TK-1001` ve `TK-1002`'dir. Örnek teslimat kodları sırasıyla `1234` ve `5678`'dir. Görevli kargoyu "Dağıtımda" durumundan "Teslim edildi" durumuna geçirmek için doğru kodu girmelidir. Mağaza siparişlerinde kod müşterinin bildiriminde görünür.

## Kapsam

- Sipariş ve gönderiler yalnızca demo cüzdandaki sanal TL ile ödenir; gerçek ödeme veya banka bağlantısı yoktur.
- Durumlar görevli ve kurye işlemleriyle değişir. Kurye konumunu paylaşmadığında araç hareketi simülasyondur.
- Takip veya operasyon haritası açıldığında yalnızca görünür OpenStreetMap kareleri yüklenir. İnternet yoksa önbellekteki görüntüler ve mevcut yol verileri kullanılır.
- Bulut ayarı bulunmayan yerel kurulumlarda konsol ve masaüstü aynı proje dizinindeki `veri/ortak.dat` dosyasını kullanır. Aynı anda tek süreç yazabilir. Bir sürümü kapatıp diğerini açarak devam edin.
- İlk açılışta önce `veri/kayit.dat`, o yoksa `veri/masaustu.dat` okunur. İki kayıt birleştirilmez. Eski dosyalara dokunulmaz. İkisi de yoksa örnek kayıtlar oluşturulur. Eski ürünler 50 adet başlangıç stoğundan mevcut siparişler düşülerek aktarılır.
- Parolalar, adresler ve fişler ödev verileridir. Gerçek hesap bilgileri kullanmayın. `veri/` ve `fisler/` klasörleri Git dışında tutulur.
- Harita görüntüsü için OpenStreetMap katkıcıları haritada belirtilir. Kullanım koşulları: https://operations.osmfoundation.org/policies/tiles/

[UML belgesinin](UML.pdf) ilk üç sayfasında arayüzler, roller ve kargo türleri yer alır. Konsol menülerini 4. sayfada, teslimat ve zimmeti 7–8. sayfalarda inceleyebilirsiniz.
