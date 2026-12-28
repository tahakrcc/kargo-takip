# TK Kargo mobil

Atlas modunda Mac’te [Kargo.command](../Kargo.command) açıkken **Telefon bağla** ekranını kullanın. İlk sekme telefon kamerasıyla tarayıcıyı açar. İkinci sekme güncel Android ve iOS istemcilerini eşleştirir. Mac’in internet bağlantısı gereklidir. [Sunucu kurulumu](../bulut/README.md)

Müşteri ve kurye aynı uygulamayı kullanır. Masaüstündeki kullanıcı adı ve parola hangi panelin açılacağını belirler. Yönetici ve görevli işlemleri masaüstünde kalır.

| Müşteri | Kurye | Teslimat rotası |
|---|---|---|
| <img alt="Mobil müşteri paneli" src="../docs/mobil/panel-musteri.png" width="245"> | <img alt="Mobil kurye paneli" src="../docs/mobil/panel-kurye.png" width="245"> | <img alt="Sıralı teslimat rotası" src="../docs/mobil/panel-rota.png" width="245"> |

[Giriş ekranı](../docs/mobil/panel-giris.png) · [Canlı takip ve paket etiketi](../docs/mobil/panel-takip.png)

Müşteri ekranında tahmini varışı en yakın kargo üstte görünür. Kargo kartındaki renkli çizgiler tamamlanan ve güncel aşamaları gösterir. Kurye panelindeki **Rota** düğmesi sıradaki teslimatı haritada açar. Önizlemelerde sunum verileri kullanılmıştır.

**Giriş** veya **Hesabım** ekranındaki tema simgesinden açık, koyu veya otomatik görünümü seçin. Seçim telefonda saklanır. Otomatik görünüm cihaz saatine göre 19.00 ile 07.00 arasında koyudur. [Müşteri ekranı](../docs/mobil/koyu.png) · [Kurye rotası](../docs/mobil/koyu-rota.png)

Takip ekranında [3B paketi](../docs/mobil/kutu-3b.png) parmağınızla döndürün. QR okunmazsa **Düz etiketi göster** seçeneğini kullanın. Kurye teslimatı onayladığında [paket açılır](../docs/mobil/paket-acildi.png) ve teslimat kodu ekrandan kalkar.

## Telefonu bağlama

1. Java 21 JDK ile masaüstünü başlatın. Telefon ve bilgisayarı aynı güvenilir ağa veya ortak özel ağa bağlayın.
2. Masaüstü giriş ekranında **Telefon bağla** düğmesine basın. Listeden telefonun erişebileceği IPv4 adresini seçin. Seçilen adrese göre QR kodu değişir.
3. Mobil uygulamada **QR kodu tara** seçeneğini açın. Kamera izni verip yalnızca kendi bilgisayarınızın kodunu okutun. Kamera kullanmadan bağlanmak için **Bağlantı bilgilerini elle gir** bölümüne IP adresini ve 24 karakterli kodu girin. iPhone sorarsa yerel ağ erişimine izin verin.
4. Müşteri veya kurye hesabıyla giriş yapın. Masaüstünde **Tamam** bağlantıyı açık tutar. **Telefon bağla → Bağlantıyı durdur** bağlantıyı keser. Servis yeniden başladığında kod değişir.
5. Bağlantı sorunu varsa bilgisayarın TCP 8787 portuna özel ağdan erişimi kontrol edin. Android emülatöründe `10.0.2.2`, iOS simülatöründe `127.0.0.1` kullanın.

Panel açıkken bilgiler 2,5 saniyede bir yenilenir. Bağlantı kesilirse son bilgiler ekranda kalır. Kurye işlemleri sunucu yanıtı gelmezse bekleme sırasına alınır. Harita zemini için internet gerekir. Uygulama kapalıyken uyarılar için [ntfy eşleştirmesi](../README.md#telefon-bildirimleri) kullanılır.

## Yeni mobil özellikler

**Çevrimdışı kurye işlemleri** için paket başına tek bekleyen işlem tutulur. Zimmet, teslimat, başarısız deneme, yeniden dağıtım ve dolaba bırakma işlemleri bağlantı dönünce tekrar doğrulanır. Görev değişmişse veya 30 dakika geçmişse kullanıcı kontrolü gerekir. Sunucu onayı gelmeden teslimat tamamlandı gösterilmez. Android ve tarayıcı kuyruğu açık oturum boyunca bellekte, iOS kuyruğu normal oturumda cihazın Keychain alanında tutulur. Sunum oturumunda kalıcı kuyruk yoktur.

**Araç ve dolap** için kurye görev detayında araçtaki rafı ve doluluğu görür. Bir kutuya basınca o görev açılır. Müşteri takip detayında **Şube dolabına bırak** seçebilir. Kurye yerleştirme için paket etiketini tarar veya takip numarasını girer. Alıcı teslim koduyla **Dolabı aç ve teslim al** işlemini tamamlar.

**iPhone** uygulamasında biyometrik giriş isteğe bağlıdır. İlk başarılı girişte seçilirse sunucu bağlantısı ve giriş bilgileri cihazın biyometrik doğrulamasına bağlı Keychain kaydına alınır. **Hesabım** ekranından silinebilir. Adres veya eşleştirme kodu değiştiğinde tekrar eşleştirin.

**Widget ve canlı etkinlik** için iOS 16.2 ve üzerindeki uygulama ile KargoWidget uzantısı aynı App Group kimliğini kullanır. Xcode'da iki hedef için de aynı imzalama ekibini ve `group.tk.kargo.mobil` grubunu ayarlayın. Farklı bir grup kullanılırsa `Takip.swift` ve `Kargo.entitlements` birlikte güncellenir. Müşterinin dağıtımdaki en yakın paketinin sırası ve tahmini gösterilir. Uygulama açıkken veriler yenilenir. Kilitli ekranda son güncelleme görünür. APNs üzerinden arka plan güncellemesi yapılandırılmadı. Mevcut ntfy uyarıları ayrı çalışır. Web sürümünde iOS uzantıları kullanılmaz.

**Sunuma katıl** seçeneği Hesabım ekranındadır. 3D sunumda örnek QR göründüğünde uygulama içinde bir uyarı çıkar. Tarama için kurye hesabı ve yerel mobil uygulama gerekir. Sunum QR kodu gerçek gönderileri teslim edemez.

## Farklı ağlardan bağlantı

- **Özel ağ** kullanıyorsanız telefon ve bilgisayarı aynı özel ağa alın. Masaüstünde sanal ağın IP adresini seçin. Özel IPv4 aralıkları ve `100.64.0.0/10` desteklenir. Telefon mobil veride olabilir.
- **SSH** için önceden tanımlı, anahtarı doğrulanmış ve yalnızca yetkili cihazlardan erişilen kendi sunucunuz gerekir. Örnekteki yer tutucuları değiştirin. `java -Dtk.ssh=tk-demo -Dtk.uzak=203.0.113.1 -cp out Main --sunum` komutuyla başlayın. **Telefon bağla** penceresinde uzak bağlantıya onay verin. Sunucuda ilgili hesap için ters port yönlendirmesi ve seçilen adrese bağlanma izni gerekir. TCP 8787 erişimini güvenlik duvarında sınırlayın. QR kodunun görünmesi tünelin erişilebilir olduğunu kanıtlamaz. Telefondan oturum açarak kontrol edin. Masaüstü kapandığında tünel kapanır.
- **Bilgisayar kapalıyken** kendi sunucunuzda [MobilMain ve PostgreSQL](../docs/postgresql.md) kullanabilirsiniz. Telefonda özel IP adresini ve sunucunun ürettiği kodu elle girin.

## Kurye GPS paylaşımı

Zimmetinde aktif teslimat olan kurye **Rotam → Konumumu paylaş** düğmesine basar ve hassas konum izni verir. **Paylaşımı durdur** ile kapatabilir. Uygulama arka plana geçince veya rota bitince paylaşım durur. Güncel ve en fazla 100 metre hata payı olan ölçüm bellekte tutulur. Ölçüm 25 saniye içinde yenilenmezse araç tekrar simülasyonla gösterilir.

**Telefon GPS** güncel telefon konumunu, **Simülasyon** örnek araç hareketini gösterir. GPS, kurye, müşteri ve operasyon ekranlarında aynı noktayı kullanır. Planlanan yol ile gerçek konum farklı olabilir. Teslimat adresleri örnek koordinatlardır. GPS açıkken ilk durağa kalan süre kuş uçuşu mesafe ve ortalama 20 km/sa üzerinden tahmin edilir. Sonraki duraklar için planlanan süre kullanılır. Trafik hesaba katılmaz.

## Evden iade

Müşteri **Kargolarım → İadelerim** ekranında teslimden sonraki 14 gün içinde siparişin tümünü veya ürün ve adedini seçer. Alım adresini ve tutarı kontrol edip neden girer. Yönetici onayından sonra aynı ekranda veya masaüstündeki **İadelerim** sayfasında tek kullanımlık QR kodunu açar.

Ece **Görevler → Evden iade alımı → İade QR’ını tara** ile paketi teslim alır. Kamera için tarayıcıda HTTPS bağlantısını kullanın ve kamera izni verin. Görüntüler cihazda okunur. **Zimmetimde** listesinden mağazaya teslimi onayladığında tutar müşterinin cüzdanına döner.

## İki QR ile teslimat

| Paket etiketi | Alıcının teslimat QR kodu | Kurye onayı |
|---|---|---|
| <img src="../docs/mobil/paket-etiketi.png" alt="Etiketli paket" width="240"> | <img src="../docs/mobil/teslimat-qr.png" alt="Örnek teslimat kodu" width="240"> | <img src="../docs/mobil/kurye-onay.png" alt="Teslim alan ve onay" width="240"> |

1. **Müşteri** masaüstü veya telefonda kargo takibini açar. Takip numarası ve altı haneli takip doğrulama koduyla paketi görüntüler.
2. **Kurye** telefonda **Görevler → QR tara** ile kutunun üzerindeki etiketi okutur. Alternatif olarak takip numarasını girip **Aç** seçer. Yalnızca kendi görevindeki paketin alıcısını, telefonunu, adresini ve tahsilat tutarını görebilir. Paket zimmet bekliyorsa önce **Zimmete al** seçer.
3. **Alıcı** paket eline ulaştığında telefonda **Teslimat kodu**, masaüstünde **Teslimat QR kodunu göster** düğmesine basar. Bu düğme yalnızca aktif adrese teslimatta alıcının hesabında görünür. Kurye **Teslimat QR kodunu tara** ile okutur veya dört haneli teslimat kodunu girer.
4. **Kurye** teslim alan kişinin adını ve tahsilatı kontrol edip **Teslimatı onayla** düğmesine basar. Paket görevden düşer. Teslimat QR kodu kapanır, müşteri ekranı ve kalan rota güncellenir.

**Masaüstü kurye panelinde** klavye gibi çalışan USB QR okuyucuyu **Takip no / QR** alanında kullanın. Etiket görevi açar. Teslimat QR kodunu formdaki doğrulama alanına okutun. Klavyeden takip numarası ve dört haneli kod da girilebilir. Bilgisayarın kamerası kullanılmaz.

**Kodların geçerliliği** paket etiketi yalnızca takip numarasını taşır. Teslimat QR kodu o kargo ve o dağıtım denemesi için üretilir. Adres, telefon ve dört haneli kod QR içine yazılmaz. Başarısız denemeden veya Java uygulaması yeniden açıldıktan sonra eski teslimat QR kodu kullanılamaz. Yukarıdaki görseller kapanmış bir örnek oturumdan alınmıştır.

## Sunumda deneme

Proje kökünde şu komutlarla örnek oturumu başlatın.

```sh
javac -encoding UTF-8 -d out src/*.java
java -cp out Main --sunum
```

- Masaüstünden **Telefon bağla** ile kod alın. Yöneticiyle giriş yapıp TK-1001'i varış deposuna alın ve Ece Kaya'ya atayın.
- Kurye hesabıyla telefonda **Atanan → TK-1001 → Zimmete al** seçin. **Rotam** ekranında sıralı durakları görün.
- Müşteri hesabıyla ikinci bir cihazda **Bildirimler** ekranından TK-1001 için altı haneli takip kodunu bulun. Kargoyu açıp kodu girin. Kalan durakları ve tahmini süreyi kontrol edin.
- Kurye ekranında **Teslimat QR kodunu tara** ile alıcının ekranındaki kodu okutun. İsterseniz dört haneli kodu elle girin. Teslim alan kişiyi kontrol edip **Teslimatı onayla** seçin. Örnek TK-1001'in teslimat kodu `1234`. Teslim tamamlanınca paketin görev listesinden kalktığını ve diğer ekranlarda teslim edildiğini gösterin.
- Müşteri dağıtım öncesinde teslimat tercihini değiştirebilir. Şube tercihi kurye atamasını kaldırabileceğinden bu örnekte adrese teslimi koruyun.

Sunum oturumunda veriler bellekte kalır ve dışarı telefon bildirimi gönderilmez. Yerel oturumda kayıtlar `veri/ortak.dat` dosyasına veya yapılandırılmış PostgreSQL veritabanına yazılır.

## Derleme

**Android** için Android Studio'da `mobil/android` klasörünü açın. JDK 21 ve Android SDK 36 kuruluysa terminalden de derlenebilir.

```sh
cd mobil/android
./gradlew :app:assembleDebug
```

Çıktı `app/build/outputs/apk/debug/app-debug.apk` dosyasıdır. Windows'ta `gradlew.bat` kullanın.

**iPhone** için Mac'te [TKKargo.xcodeproj](ios/TKKargo.xcodeproj) projesini Xcode ile açın. Bir simülatör seçip çalıştırın. Fiziksel telefona yüklemek için Signing & Capabilities altında kendi Apple geliştirme ekibinizi seçin.

## Kodun işleyişi

- [MobilSunucu](../src/MobilSunucu.java) yalnızca kullanıcı bağlantıyı açtığında HTTPS isteklerini dinler. Masaüstü her başlangıçta geçici bir sertifika oluşturur. Eşleştirme kodunun ilk bölümü sertifikayı eşleştirir, ikinci bölümü giriş isteğinde kontrol edilir.
- [MobilIslemler](../src/MobilIslemler.java) oturumu ve rolü kontrol eder. İşlemler Swing olay sırasına girer ve [KargoSistemi](../src/KargoSistemi.java) içindeki mevcut metotları çağırır. 30 dakika istek almayan oturum sonlanır.
- [MobilPanel](../src/MobilPanel.java) hesaba ait kargoları ve görevleri seçer. Teslimat kodu kurye paneline gönderilmez. [CanliAkis](../src/CanliAkis.java) mobil ve masaüstü ekranlarına aynı GPS ölçümünü veya simülasyon konumunu verir.
- [Ortak arayüz](ortak/app.js) Android WebView ve iOS WKWebView içinde cihazdan açılır. Android Java, iPhone Swift üzerinden masaüstüne bağlanır. Ayrı bir bulut hesabı gerekmez.

Bu sürüm ders ve sunum için hazırlandı. Örnek hesapları gerçek müşteri bilgileriyle kullanmayın. Bağlantı kodunu paylaşırken yalnızca güvendiğiniz cihazları seçin ve bağlantı noktasını internete açmayın.
