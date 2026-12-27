# TK Kargo mobil

Müşteri ve kurye aynı uygulamayı kullanır. Masaüstündeki kullanıcı adı ve parola hangi panelin açılacağını belirler. Yönetici ve görevli işlemleri masaüstünde kalır.

| Müşteri | Kurye |
|---|---|
| <img alt="iPhone müşteri takip ekranı" src="../docs/mobil/iphone-takip.png" width="260"> | <img alt="Android kurye görev ekranı" src="../docs/mobil/android-kurye.png" width="260"> |

## Telefonu bağlama

1. Bilgisayarı ve telefonu aynı güvenilir Wi-Fi ağına bağlayın. Masaüstü uygulamasını Java 21 JDK ile açın. Gerçek kayıtlarla çalışacaksanız `--sunum` seçeneğini kullanmayın.
2. Masaüstünde giriş ekranındaki **Telefon bağla** düğmesine basın. Giriş yaptıysanız önce çıkış yapın. Açılan pencerede bilgisayarın yerel adresi ve 24 karakterlik eşleştirme kodu görünür. Birden fazla adres varsa Wi-Fi bağdaştırıcısının adresini seçin.
3. Mobil uygulamaya adresi (örneğin `192.168.1.10`) ve kodu girin. **Tamam** düğmesi bağlantıyı açık tutar. iPhone sorarsa yerel ağ erişimine izin verin.
4. Müşteri veya kurye hesabıyla giriş yapın. Bilgisayarda TK Kargo açık kalsın. Bağlantıyı kapatmak için masaüstü giriş ekranında **Telefon bağla → Bağlantıyı durdur** seçin. Yeniden başlatınca kod değişir.
5. Bağlanamıyorsanız iki cihazın birbirini görebildiğini ve bilgisayarın güvenlik duvarının yerel ağdan Java uygulamasına TCP 8787 üzerinden bağlantıya izin verdiğini kontrol edin. Android emülatöründe bilgisayar adresi `10.0.2.2`, iOS simülatöründe `127.0.0.1` olur.

Uygulama açıkken panel 2,5 saniyede bir yenilenir. Bağlantı kesilirse ekranda son bilgiler kalır. Bağlantı geri geldiğinde işlem durumunu kontrol edin. Mobil istemci çevrimdışı işlem biriktirmez. Telefonun kendi GPS konumu paylaşılmaz. Araç işareti ve varış süresi masaüstündeki ortak yol simülasyonundan gelir. Harita zemini için internet gerekir. Uygulama kapalıyken uyarılar için mevcut [ntfy eşleştirmesi](../README.md#telefon-bildirimleri) kullanılır.

## Sunumda deneme

Proje kökünde şu komutlarla örnek oturumu başlatın.

```sh
javac -encoding UTF-8 -d out src/*.java
java -cp out Main --sunum
```

- Masaüstünden **Telefon bağla** ile kod alın. Yöneticiyle giriş yapıp TK-1001'i varış deposuna alın ve Ece Kaya'ya atayın.
- Kurye hesabıyla telefonda **Atanan görevler → TK-1001 → Zimmete al** seçin. **Rotam** ekranında sıralı durakları görün.
- Müşteri hesabıyla ikinci bir cihazda **Bildirimler** ekranından TK-1001 için altı haneli takip kodunu bulun. Kargoyu açıp kodu girin. Kalan durakları ve tahmini süreyi kontrol edin.
- Kurye ekranında **Teslim et** için dört haneli teslimat kodunu ve teslim alan kişiyi girin. Örnek TK-1001'in teslimat kodu `1234`. Teslim tamamlanınca paketin görev listesinden kalktığını ve diğer ekranlarda teslim edildiğini gösterin.
- Müşteri dağıtım öncesinde teslimat tercihini değiştirebilir. Şube tercihi kurye atamasını kaldırabileceğinden bu örnekte adrese teslimi koruyun.

Sunum oturumunda veriler bellekte kalır ve dışarı telefon bildirimi gönderilmez. Normal oturumda değişiklikleri masaüstü `veri/ortak.dat` dosyasına yazar.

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
- [MobilPanel](../src/MobilPanel.java) hesaba ait kargoları ve görevleri seçer. Teslimat kodu kurye paneline gönderilmez. [CanliAkis](../src/CanliAkis.java) mobil ve masaüstü konumlarını aynı saatten hesaplar.
- [Ortak arayüz](ortak/app.js) Android WebView ve iOS WKWebView içinde cihazdan açılır. Android Java, iPhone Swift üzerinden masaüstüne bağlanır. Ayrı bir bulut hesabı gerekmez.

Bu sürüm yerel ağda ders ve sunum için hazırlandı. Örnek hesapları gerçek müşteri bilgileriyle kullanmayın. Bağlantı kodunu paylaşırken yalnızca güvendiğiniz cihazları seçin ve bağlantı noktasını internete açmayın.
