# PostgreSQL ile TK Kargo

Normal açılışta uygulama `veri/ortak.dat` kullanır. PostgreSQL isteğe bağlıdır. Sunum modu her iki kayıttan da bağımsızdır.

| Amaç | Çalışacak uygulama |
|---|---|
| Yönetici ve telefonlar aynı anda çalışsın | Bilgisayarda `Main` açın ve **Telefon bağla** seçin. Farklı ağlar için [özel ağ bağlantısını](../mobil/README.md#farklı-ağlardan-bağlantı) kullanın. |
| Bilgisayar kapalıyken müşteriler ve kuryeler bağlansın | Sürekli açık kendi sunucunuzda `MobilMain` çalıştırın. |
| Konsoldan aynı kayda devam edilsin | Önce çalışan uygulamayı kapatın, ardından aynı veritabanı ayarlarıyla `KonsolMain` açın. |

Telefonlar HTTPS ile Java uygulamasına bağlanır. PostgreSQL parolası telefona gitmez. Birden fazla telefon aynı anda bağlanabilir. Aynı kayda yalnızca bir Java uygulaması yazabilir. Masaüstü ile bağımsız sunucu arasında geçerken ilk uygulamayı kapatın ve telefonu yeni kodla eşleştirin. Otomatik geçiş yoktur.

## 1. Bağlantı

Java 21 JDK ve size ait bir PostgreSQL veritabanı gerekir. Aşağıdaki komutları macOS veya Linux'ta proje klasöründe çalıştırın. PostgreSQL kullanıcısı ilk kurulumda tablo oluşturabilmelidir. Doğrudan veya oturum bazlı bağlantı kullanın. İşlem bazlı bağlantı havuzu oturum kilidini korumaz.

```sh
javac -encoding UTF-8 -d out src/*.java
mkdir -p target
curl -fSL https://repo.maven.apache.org/maven2/org/postgresql/postgresql/42.7.15/postgresql-42.7.15.jar -o target/postgresql.jar
export TK_DB_HOST=127.0.0.1
export TK_DB_PORT=5432
export TK_DB_NAME=kargo
export TK_DB_USER=kargo
export TK_DB_PASSWORD="$(python3 -c 'import getpass; print(getpass.getpass("PostgreSQL parolası "))')"
```

Değerleri kendi sunucunuza göre değiştirin. Uzak bağlantıda sunucunun sertifikasındaki alan adını kullanın. Sürücü uzak adreslerde sertifikayı ve alan adını doğrular. Güvenilir sağlayıcınızın kök sertifikasını gerektiğinde `~/.postgresql/root.crt` yoluna yerleştirin. Sadece aynı makinedeki `127.0.0.1` ve `localhost` bağlantıları TLS olmadan çalışır. Veritabanına erişimi uygulamanın çalıştığı makineyle sınırlayın. Örnek hesaplar ders içindir. Gerçek kişi bilgilerini kullanmayın.

## 2. İlk kayıt

Masaüstü, konsol ve mobil servisi kapatın. Kendi yerel kaydınızı yedekleyin. **Yalnızca bir komut** seçin.

```sh
# Mevcut veri/ortak.dat dosyasını bir kez aktarır.
java -cp "out:target/postgresql.jar" Veritabani aktar

# Alternatif olarak örnek hesaplar ve kargolarla başlar.
java -cp "out:target/postgresql.jar" Veritabani yeni
```

İki komut da dolu kaydı değiştirmez. Aktarım yerel dosyayı silmez. Sonraki değişiklikler yalnızca seçtiğiniz depoya yazılır. Veritabanı kullanırken yönetici yedeği yerel `veri/postgres.dat.yedek` dosyasında tutulur.

## 3. Çalıştırma

Masaüstü için aynı terminalde aşağıdaki komutu çalıştırın.

```sh
java -cp "out:target/postgresql.jar" Main
```

Bağımsız mobil servis için sunucuda aynı proje sürümünü, `harita` klasörünü, Java 21 JDK'yı, JDBC sürücüsünü ve veritabanı ayarlarını hazırlayın. İlk kayıt adımını tekrarlamayın. Örnek IP'yi sunucunun özel ağ IPv4 adresiyle değiştirin.

```sh
java -Djava.awt.headless=true -cp "out:target/postgresql.jar" MobilMain 100.70.10.20
```

Adres verilmezse servis yalnızca aynı bilgisayardan erişilebilir. Mobil uygulamada **Bağlantı bilgilerini elle gir** bölümüne sunucunun özel IP adresini ve terminalde yolu gösterilen geçici dosyadaki kodu girin. Kodu yalnızca kendi cihazlarınızda kullanın. TCP 8787 erişimini özel ağınızdaki yetkili cihazlarla sınırlayın. Yeniden başlatmada eşleştirme kodu değişir.

Windows'ta sınıf yolunun iki bölümünü noktalı virgülle ayırın. Yerel kayıt moduna dönmek için uygulamayı kapatıp tüm `TK_DB_*` ayarlarını kaldırın. Bu işlem eski yerel dosyayı açar, PostgreSQL'deki değişiklikleri geri kopyalamaz.

## Sunum için veri akışı

1. [MobilIslemler](../src/MobilIslemler.java) hesabı kontrol eder ve masaüstüyle aynı kargo işlemlerini çağırır.
2. [VeriDeposu](../src/VeriDeposu.java) kalıcı kayıt için dosyayı veya [Veritabani](../src/Veritabani.java) sınıfını seçer.
3. PostgreSQL'deki `tk_kargo` tablosunda tek satır bulunur. `veri` bütün Java nesnelerinin ikili kaydıdır. `zaman` son güncellemeyi gösterir. Böylece eski kayıtlar açılabilir. Kargolar tek tek SQL ile sorgulanamaz ve her kayıtta bütün veri yeniden yazılır. Bu yapı küçük ders projesine uygundur.
4. Uygulama açılışta kaydı okur. Telefonlar paneli çalışan uygulamadan yeniler. GPS ölçümleri yalnızca bellekte kalır.

Bağlantı kaybolursa uygulama kendiliğinden dosya moduna geçmez. Kayıt uyarısı alan işlem yalnızca bellekte kalmış olabilir. Bağlantıyı düzeltin, mümkünse yönetici panelinden yerel yedek alın ve yeniden başlattıktan sonra son işlemi kontrol edin.
