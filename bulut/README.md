# TK Kargo sunucusu

Bu kurulumda kalıcı veriler MongoDB Atlas'tadır. Java 21 uygulaması Mac'te çalışır. Telefon paneli Cloudflare Quick Tunnel üzerinden HTTPS ile Java'ya ulaşır. Mac açık, uyanık ve internete bağlı olmalıdır. Tünel geçici olduğundan yeniden başlatınca adres değişebilir.

## Günlük kullanım

1. Projenin ana klasöründeki **Kargo.command** dosyasını açın. İlk açılışta bağlantının hazırlanmasını bekleyin. Menüdeki **Telefon bağla** düğmesine basın.
2. Telefonun kendi kamerasıyla ilk sekmedeki QR kodu okutun. Tarayıcıda eşleştirme kodu otomatik doldurulur. Android ve iOS için bu sürümden derlenmiş uygulamada ikinci sekmenin kodunu okutun. Müşteri ve kurye kendi kullanıcı adıyla giriş yapar.
3. QR olmadan bağlanmak için aynı penceredeki HTTPS adresini ve 24 karakterli eşleştirme kodunu kullanın. Kod, giriş erişimi sağlar. Ekran görüntüsünü paylaşmayın.
4. Masaüstü penceresi kapansa bile Java ve tünel macOS oturumu boyunca çalışabilir. İkisini kapatmak için **Sunucuyu-Durdur.command** dosyasını açın. Tekrar **Kargo.command** ile yeni adres alın. Mac'e otomatik giriş öğesi eklenmez.

Yeni bir adresin DNS kayıtlarının yayılması birkaç dakika sürebilir. Bir bağlantı hatasında masaüstü eski yerel kayıtla otomatik olarak devam etmez. İnternetsiz sunum için `java -cp out Main --sunum` komutunu kullanın.

## Çalışma şekli

- `bulut/mac.sh` Java'yı ve Cloudflare istemcisini çalıştırır. `bulut/mac.sh durdur` ikisini de durdurur. Yeni sunucu kodunu devreye almak için iki komutu sırasıyla durdurup başlatacak şekilde çalıştırın.
- `127.0.0.1:19170` mobil paneli ve `/mobil` isteklerini karşılar. `/saglik` servisin başladığını bildirir. Tam kayda yalnızca Mac üzerindeki `127.0.0.1:19171/kayit` yolundan ayrı bir anahtarla erişilebilir. Bu port tünele açılmaz.
- `AtlasDeposu`, `tk_kargo.uygulama` içindeki tam Java kaydını ve yedi sorgu koleksiyonunu aynı MongoDB işlemiyle günceller. Kullanıcı, kargo, sipariş, ürün, şube, kurye ve bildirim koleksiyonları raporlama içindir. Uygulamanın okuduğu tam kayıt nesneler arasındaki ilişkileri korur ve 8 MiB ile sınırlıdır. Koleksiyonları elle düzenlemeyin.
- Her kayıt sürüm taşır. Sunucu eski sürümle yazma isteğini reddeder. Masaüstü yaklaşık 3,5 saniyede bir güncellemeleri kontrol eder. Düzenleme sırasında yenileme ertelenebilir. Çakışma uyarısında güncel kaydı açıp son işlemi tekrarlayın. Konsol menüye döndükçe değişiklikleri alır.
- Kurye GPS bilgisi bellekte tutulur. Şifreler ilk aktarımda rastgele tuzla PBKDF2 özetlerine dönüştürülür. Eski yerel yedekte düz metin bulunabileceğinden yedekleri gizli tutun.
- `--sunum` geçici örnek kayıtları açar. `--yerel` eski dosya veya yapılandırılmış PostgreSQL modunu seçer. Bu modlarda yapılan işlemler Atlas'a aktarılmaz. `--bulut` için sunucu çalışmalıdır. Bulut ayarı bulunan Mac'te normal açılış bulutu kullanır.

## Başka bir Mac'te kurulum

Java 21 JDK, Maven ve [cloudflared](https://developers.cloudflare.com/cloudflare-one/networks/connectors/cloudflare-tunnel/downloads/) gerekir. Atlas'ta yalnızca `tk_kargo` için okuma ve yazma izni verin. [Atlas IP erişim listesine](https://www.mongodb.com/docs/atlas/security/ip-access-list/) sadece bu bilgisayarın çıkış IP adresini ekleyin. Ağ değiştiğinde bu adresi tekrar kontrol edin.

Bağlantı adresini `~/.config/tk-kargo/atlas.uri` içinde tek satır olarak saklayın. Dizin izni 700, dosya izni 600 olmalıdır. Parola ve kullanıcı adı URL kodlu olmalıdır. URI içinde `authSource=admin` belirtin. Git'e hiçbir bağlantı anahtarı eklemeyin. Sunucu günlükleri aynı dizindeki `api.log` ve `tunel.log` içindedir.

**Yalnızca ilk aktarımda** masaüstünü ve konsolu kapatın. `veri/ortak.dat` dosyasını yedekleyin. Boş bir hedef için proje kökünde aşağıdakileri çalıştırın.

```sh
mvn -f bulut/pom.xml package
java -cp bulut/target/sunucu-1.0.jar AtlasAktar
```

Araç mevcut tam kaydın üzerine yazmayı reddeder. İlk aktarımdan sonra aynı veritabanı için bu adımı atlayın. Aynı Atlas kaydı üzerinde tek Java sunucusu çalıştırın. Geçici tünelin kullanım sınırları için [Quick Tunnels belgesine](https://developers.cloudflare.com/cloudflare-one/networks/connectors/cloudflare-tunnel/do-more-with-tunnels/trycloudflare/) bakın.
