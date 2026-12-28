# TK Kargo • UML sınıf diyagramları

[Yakınlaştırılabilir SVG](UML.svg) · [PNG](UML.png) · [Sayfa sayfa PDF](UML.pdf)

Sunumda önce **1–3** ile arayüzleri, kullanıcı rollerini ve çok biçimliliği gösterin. **4** konsol girişini, **7–8** teslimat ve zimmet akışını açıklar. **19–21** bölümleri 3D operasyon merkezini gösterir. **22–24** bulut bağlantısını, sunucuyu ve Atlas kaydını açıklar.

Diyagramlar `src/` altındaki 150 üst düzey Java tipini, `bulut/` altındaki 3 Java sınıfını ve mobil istemcilerin ana sınıflarını kapsar. Aynı sınıf farklı bölümlerde tekrar görünebilir. Okunabilirlik için seçili üyeler ve ilişkiler gösterilir. İç sınıflar, testler ve platform kütüphaneleri kapsam dışındadır. Üç nokta parametrelerin kısaltıldığını gösterir.

| Gösterim | Anlamı |
|---|---|
| `<\|--` | Kalıtım |
| `<\|..` | Arayüzü uygulama |
| `*--` | Bileşim |
| `-->` | İlişki |
| `..>` | Kullanım bağımlılığı |
| `+` / `-` / `#` / `~` | Genel, özel, korumalı ve paket içi erişim |

## 1. Kargo kaydı ve arayüzler

Görevli formu ile konsol aynı kayıt işlemini kullanır. Paket seçimi yalnızca ücret ve kupon bilgilerine ihtiyaç duyar.

```mermaid
classDiagram
    direction TB
    class KonsolOturumu {
        -Hesap aktifHesap
        ~kargolar() KargoIslemleri
        ~girisYap(Hesap) void
    }
    class KargoIslemleri {
        <<interface>>
        +kargoOlustur(...) Kargo
        +kargoBul(...) Kargo
        +kargoIlerlet(Gorevli, String) void
        +getRota(Kargo) List
    }
    class KargoKaydi {
        <<interface>>
        +kayitAc(...) Kargo
        +fiyatlandirma() Fiyatlandirma
    }
    class KargoSistemi {
        -Map kargolar
        +kayitAc(...) Kargo
        +kargoIlerlet(Gorevli, String) void
        +kargoBul(...) Kargo
    }
    class KargoKayitFormu {
        ~goster(...) Kargo
    }
    class PaketSecimi {
        -Fiyatlandirma ucretler
        ~sec(Component) Paket
    }
    class Fiyatlandirma {
        <<interface>>
        +tarife() Tarife
        +uygunKuponlar(Hesap) Map
        +indirim(...) int
    }
    class Yonetim {
        -Tarife tarife
        +uygunKuponlar(Hesap) Map
        +indirim(...) int
    }
    class Kargo {
        -String takipNumarasi
        -KargoDurumu durum
        -List hareketler
        ~ilerlet(List) void
        +getHareketler() List
    }
    KonsolOturumu ..> KargoIslemleri
    KargoKaydi <|-- KargoIslemleri
    KargoIslemleri <|.. KargoSistemi
    KargoKayitFormu ..> KargoKaydi
    KargoKayitFormu ..> PaketSecimi
    PaketSecimi --> Fiyatlandirma
    KargoKaydi ..> Fiyatlandirma
    KargoSistemi *-- Yonetim
    Fiyatlandirma <|.. Yonetim
    KargoKaydi ..> Kargo
```

## 2. Kargo ve kullanıcı rolleri

Kargo, gönderici ve alıcı bilgilerini taşır. Her hareket o andaki durumu, konumu ve zamanı saklar.

```mermaid
classDiagram
    direction TB
    class Gonderici {
        +getRol() String
    }
    class Kullanici {
        <<abstract>>
        -String ad
        -String telefon
        +getRol() String
    }
    class Alici {
        -String adres
        +getAdres() String
        +getRol() String
    }
    class Gorevli {
        +getRol() String
    }
    class KargoSistemi {
        -Map kargolar
        +kayitAc(...) Kargo
        +kargoIlerlet(Gorevli, String) void
        +kargoBul(...) Kargo
    }
    class Kargo {
        -String takipNumarasi
        -KargoDurumu durum
        -List hareketler
        ~ilerlet(List) void
        +getHareketler() List
    }
    class KargoHareketi {
        -KargoDurumu durum
        -LocalDateTime zaman
        -String konum
        +getAciklama() String
    }
    class KargoDurumu {
        <<enum>>
        HAZIRLANIYOR
        KABUL_EDILDI
        TRANSFERDE
        VARIS_SUBESINDE
        DAGITIMDA
        TESLIM_EDILDI
        TAZMIN
        IPTAL
        IADE_YOLUNDA
        IADE_EDILDI
    }
    class TeslimatTercihi {
        <<enum>>
        ADRESE
        SUBEDEN
    }
    class KargoMetni {
        ~kuryeDurumu(Kargo) String
        ~kalanSure(LocalDateTime) String
        ~depoOzeti(Kargo) String
    }
    Kullanici <|-- Gonderici
    Kullanici <|-- Alici
    Kullanici <|-- Gorevli
    KargoSistemi "1" *-- "0..*" Kargo
    KargoSistemi ..> Gorevli
    Kargo --> Gonderici
    Kargo --> Alici
    Kargo "1" *-- "1..*" KargoHareketi
    KargoHareketi --> KargoDurumu
    Kargo --> TeslimatTercihi
    Kargo ..> KargoMetni
```

## 3. Hizmet türleri ve paket ücreti

Tarife, seçilen kargo türünün ek ücretini kullanır. Her alt sınıf varış zamanını kendi hesaplar.

```mermaid
classDiagram
    direction TB
    class StandartKargo {
        +ekUcret(Tarife) int
        +varis(LocalDateTime) LocalDateTime
    }
    class KargoTuru {
        <<abstract>>
        +varis(LocalDateTime) LocalDateTime
        +ekUcret(Tarife) int
    }
    class EkspresKargo {
        +ekUcret(Tarife) int
        +varis(LocalDateTime) LocalDateTime
    }
    class AyniGunKargo {
        +ekUcret(Tarife) int
        +varis(LocalDateTime) LocalDateTime
    }
    class Paket {
        <<record>>
        -KargoTuru tur
        +desi() double
        -boolean hassas
    }
    class Kargo {
        -String takipNumarasi
        -KargoDurumu durum
        -List hareketler
        ~ilerlet(List) void
        +getHareketler() List
    }
    class UcretHesaplayici {
        +hesapla(double) int
    }
    class Tarife {
        <<record>>
        -int taban
        -int birim
        +hesapla(double, Paket) int
    }
    class Urun {
        -int id
        +getKutu() Kutu
        ~kutuAyarla(Kutu) void
    }
    class Kutu {
        <<record>>
        -int en
        ~varsayilan(int) Kutu
    }
    KargoTuru <|-- StandartKargo
    KargoTuru <|-- EkspresKargo
    KargoTuru <|-- AyniGunKargo
    Paket --> KargoTuru
    Kargo --> Paket
    Kargo ..> UcretHesaplayici
    UcretHesaplayici ..> Tarife
    Tarife ..> Paket
    Urun --> Kutu
    Kutu ..> Paket
```

## 4. Konsol ve menüler

KonsolMain oturumu başlatır. Menüler kullanıcı ve sistem bilgilerini aynı oturumdan alır.

```mermaid
classDiagram
    direction TB
    class KonsolMain {
        +main(String[]) void
    }
    class KonsolUygulamasi {
        -KonsolOturumu oturum
        +baslat() void
    }
    class KonsolKargo {
        ~kargoOlustur() void
        ~kargoIlerlet() void
        ~girissizTakip(String) void
    }
    class KonsolMagaza {
        -KonsolOturumu oturum
        ~magaza() void
        ~sepet() void
    }
    class KonsolHesap {
        -KonsolOturumu oturum
        ~bildirimlerim() void
        ~hesabim() void
    }
    class KonsolYonetim {
        -KonsolOturumu oturum
        ~siparisTalepleri() void
        ~gonderiTalepleri() void
    }
    class KonsolOturumu {
        -Hesap aktifHesap
        ~kargolar() KargoIslemleri
        ~girisYap(Hesap) void
    }
    class ParolaGirisi {
        +oku(String, Scanner) String
        -ayarGetir(File) String
    }
    class Iletisim {
        <<record>>
        -String ad
    }
    class TerminalGorunumu {
        +temizle() void
        +anaBaslik(String) void
    }
    class HalkaAcikTakipGorunumu {
        -KisiselBilgiMaskeleyici maskeleyici
        +goster(Kargo, List) void
        ~guvenliAciklama(KargoHareketi) String
    }
    class KisiselBilgiMaskeleyici {
        +ad(String) String
        +telefon(String) String
    }
    KonsolMain ..> KonsolUygulamasi
    KonsolUygulamasi *-- KonsolKargo
    KonsolUygulamasi *-- KonsolMagaza
    KonsolUygulamasi *-- KonsolHesap
    KonsolUygulamasi *-- KonsolYonetim
    KonsolKargo --> KonsolOturumu
    KonsolMagaza --> KonsolOturumu
    KonsolHesap --> KonsolOturumu
    KonsolYonetim --> KonsolOturumu
    KonsolOturumu ..> ParolaGirisi
    KonsolOturumu ..> Iletisim
    KonsolKargo ..> TerminalGorunumu
    KonsolKargo ..> HalkaAcikTakipGorunumu
    HalkaAcikTakipGorunumu ..> KisiselBilgiMaskeleyici
```

## 5. Hesaplar ve sepet

Hesap sahibinin sepeti, bakiyesi ve envanteri birlikte saklanır. Her sepet kalemi bir ürüne bağlıdır.

```mermaid
classDiagram
    direction LR
    class HesapServisi {
        +girisYap(String, String) Hesap
        ~musteriBul(String) Hesap
    }
    class Hesap {
        -String kullaniciAdi
        -HesapRolu rol
        -Sepet sepet
    }
    class HesapRolu {
        <<enum>>
        MUSTERI
        KURYE
        GOREVLI
        YONETICI
    }
    class Sepet {
        -Map urunler
        ~ekle(Urun, int) void
        ~adetAyarla(Urun, int) void
    }
    class Cuzdan {
        -int bakiye
        ~paraYukle(int, String) void
        ~odemeYap(int, String) void
    }
    class Envanter {
        -Map urunler
        ~ekle(Urun, int) void
        ~cikar(Urun, int) void
    }
    class Adres {
        <<record>>
        -String mahalle
        +ayir(String) Adres
    }
    class ParaHareketi {
        -String aciklama
        +getAciklama() String
        +getTutar() int
    }
    class SepetKalemi {
        -Urun urun
        +getUrunAdi() String
        +getUrun() Urun
    }
    class Urun {
        -int id
        +getKutu() Kutu
        ~kutuAyarla(Kutu) void
    }
    class Kurye {
        <<record>>
        -String ad
    }
    HesapServisi *-- Hesap
    Hesap --> HesapRolu
    Hesap *-- Sepet
    Hesap *-- Cuzdan
    Hesap *-- Envanter
    Hesap ..> Adres
    Cuzdan *-- ParaHareketi
    Sepet "1" *-- "0..*" SepetKalemi
    SepetKalemi --> Urun
    Envanter ..> Urun
    Hesap --> Kurye
```

## 6. Sipariş, gönderi ve iade

Mağaza işlemleri siparişleri, kişiden kişiye gönderileri ve iadeleri takip numaralarıyla eşleştirir.

```mermaid
classDiagram
    direction LR
    class KargoSistemi {
        -MagazaIslemleri magaza
        ~getSiparisler() List
        ~getIadeler() List
    }
    class MagazaIslemleri {
        ~siparisKabulEt(Gorevli, String) Kargo
        ~teslimAlindi(Kargo, IadeTalebi) void
        ~geriGonder(String, boolean) String
    }
    class Siparis {
        -Paket paket
        +getPaket() Paket
        +getTarih() LocalDateTime
    }
    class GonderiTalebi {
        -Paket paket
        +getPaket() Paket
        ~paketSec(Paket) void
    }
    class IadeTalebi {
        -String numara
        +getNumara() String
        +getSiparis() Siparis
    }
    class IadeDurumu {
        <<enum>>
        BEKLIYOR
        KARGODA
        REDDEDILDI
        TAMAMLANDI
    }
    class SiparisDurumu {
        <<enum>>
        BEKLIYOR
        KABUL_EDILDI
        REDDEDILDI
        IPTAL
        IADE_YOLUNDA
        IADE_EDILDI
    }
    class SepetKalemi {
        -Urun urun
        +getUrunAdi() String
        +getUrun() Urun
    }
    class GonderiDurumu {
        <<enum>>
        ALICI_ONAYI
        GOREVLI_ONAYI
        KABUL_EDILDI
        REDDEDILDI
        TESLIM_EDILDI
        IPTAL
        IADE_YOLUNDA
        IADE_EDILDI
    }
    class OdemeTipi {
        <<enum>>
        GONDERICI
        ALICI
    }
    class Urun {
        -int id
        +getKutu() Kutu
        ~kutuAyarla(Kutu) void
    }
    KargoSistemi *-- MagazaIslemleri
    MagazaIslemleri --> Siparis
    MagazaIslemleri --> GonderiTalebi
    MagazaIslemleri --> IadeTalebi
    IadeTalebi --> Siparis
    IadeTalebi --> IadeDurumu
    Siparis --> SiparisDurumu
    Siparis --> SepetKalemi
    GonderiTalebi --> GonderiDurumu
    GonderiTalebi --> OdemeTipi
    GonderiTalebi --> Urun
```

## 7. Teslimat ve hareketler

Teslimat işlemleri hareketi kontrol eder. Teslim gerçekleşince mağaza stok, envanter ve iade kayıtlarını işler.

```mermaid
classDiagram
    direction LR
    class KargoSistemi {
        -TeslimatIslemleri teslimat
        +getRota(Kargo) List
        +kargoIlerlet(Gorevli, String) void
    }
    class TeslimatIslemleri {
        ~kargoIlerlet(...) void
        ~teslimEdilemedi(...) void
        ~geriGonder(Kargo, Gorevli) String
    }
    class MagazaIslemleri {
        ~siparisKabulEt(Gorevli, String) Kargo
        ~teslimAlindi(Kargo, IadeTalebi) void
        ~geriGonder(String, boolean) String
    }
    class Kargo {
        -String takipNumarasi
        -KargoDurumu durum
        -List hareketler
        ~ilerlet(List) void
        +getHareketler() List
    }
    class KargoRotasi {
        ~dagitim(Kargo, List) List
        ~gondericiyeDonus(Kargo, List) List
        ~magazaIadesi(...) List
    }
    class Konum {
        -String ad
        +getAd() String
        +getEnlem() double
    }
    class Randevu {
        ~saatler(...) List
        ~gunler(LocalDateTime) List
    }
    class SunumSaati {
        ~simdi() LocalDateTime
        ~tarih() String
    }
    class TeslimBelgesi {
        -Map kayit
        ~ekle(...) void
        ~kontrol(Kargo, String) void
    }
    class Kasa {
        -KargoSistemi s
        ~tutar(Kargo) int
        ~belirle(...) void
    }
    class AlimServisi {
        -KargoSistemi s
        ~anlas(...) void
        ~bakiye(Hesap) long
    }
    KargoSistemi *-- TeslimatIslemleri
    KargoSistemi *-- MagazaIslemleri
    TeslimatIslemleri --> MagazaIslemleri
    TeslimatIslemleri ..> Kargo
    KargoSistemi ..> KargoRotasi
    KargoRotasi ..> Konum
    Kargo ..> Randevu
    Kargo ..> SunumSaati
    KargoSistemi *-- TeslimBelgesi
    KargoSistemi *-- Kasa
    Kasa ..> AlimServisi
```

## 8. Şube, depo ve zimmet

Depo planı raf kayıtlarını gösterir. Kurye paketi zimmetine aldığında hareket kargoya eklenir.

```mermaid
classDiagram
    direction TB
    class KargoSistemi {
        -SahaIslemleri saha
        +depo(Hesap, Sube) Depo
        +zimmetAl(Hesap, String) void
    }
    class SahaIslemleri {
        ~depoIslemi(...) void
        ~zimmetAl(Hesap, String) void
        ~kuryeTeslimEt(...) void
    }
    class RafSistemi {
        -KargoSistemi s
        ~sinir(Sube) int
        ~adet(Sube) int
    }
    class DepoIslemi {
        <<enum>>
        KABUL
        SEVK
        VARIS
        GERI_AL
    }
    class Depo {
        -Sube sube
        +sube() Sube
        +stok() List
    }
    class Sube {
        <<enum>>
        MERKEZ
        YESILYURT
        BATTALGAZI
        ELAZIG
        ANKARA
        ISTANBUL
    }
    class Kargo {
        -String takipNumarasi
        -KargoDurumu durum
        -List hareketler
        ~ilerlet(List) void
        +getHareketler() List
    }
    class Zimmet {
        <<record>>
        -LocalDateTime zaman
    }
    class Kurye {
        <<record>>
        -String ad
    }
    class DepoPlani {
        -Map alanlar
        -sec(String) void
        -ciz(Graphics2D) void
    }
    class YuvarlakKart {
        -boolean uzerinde
        #paintComponent(Graphics) void
    }
    KargoSistemi *-- SahaIslemleri
    KargoSistemi *-- RafSistemi
    SahaIslemleri ..> DepoIslemi
    SahaIslemleri ..> Depo
    Depo --> Sube
    Depo --> Kargo
    Kargo "1" *-- "0..*" Zimmet
    Zimmet --> Kurye
    Zimmet --> Sube
    YuvarlakKart <|-- DepoPlani
    DepoPlani --> RafSistemi
    DepoPlani ..> Depo
    RafSistemi ..> Sube
```

## 9. Operasyon ve yönetim

Konsol ve masaüstü aynı operasyon menüsünü kullanır. Görevler yetki ve şube koşullarıyla yürütülür.

```mermaid
classDiagram
    direction LR
    class KonsolUygulamasi {
        -KonsolOturumu oturum
        +baslat() void
    }
    class OperasyonMenu {
        -KargoSistemi s
        ~gruplar() List
        ~islemler(String) List
    }
    class OperasyonPaneli {
        -Supplier kaynak
        -secici(String, JComboBox) JPanel
        -bolum(String, String) JPanel
    }
    class KargoSistemi {
        -Filo filo
        -Mesai mesai
        -Finans finans
    }
    class Belge {
        -ByteArrayOutputStream veri
        ~yaz(...) Path
        ~excel(Path, String) void
    }
    class Filo {
        -KargoSistemi s
        ~arac(Kurye) Arac
        ~plaka(Kargo) String
    }
    class Dagitim {
        -KargoSistemi s
        ~mahalle(Kargo) String
        ~bolge(...) void
    }
    class Olaylar {
        -Map dosyalar
        ~liste(Hesap) List
        ~bekliyor(Kargo) boolean
    }
    class Mesai {
        -Map planlar
        ~plan(Object) Plan
        ~ayarla(...) void
    }
    class Finans {
        -KargoSistemi s
        ~gider(...) void
        ~rapor(...) String
    }
    class Sube {
        <<enum>>
        MERKEZ
        YESILYURT
        BATTALGAZI
        ELAZIG
        ANKARA
        ISTANBUL
    }
    class Kurye {
        <<record>>
        -String ad
    }
    KonsolUygulamasi ..> OperasyonMenu
    OperasyonPaneli ..> OperasyonMenu
    OperasyonMenu --> KargoSistemi
    OperasyonMenu ..> Belge
    KargoSistemi *-- Filo
    KargoSistemi *-- Dagitim
    KargoSistemi *-- Olaylar
    KargoSistemi *-- Mesai
    KargoSistemi *-- Finans
    Finans ..> Olaylar
    Mesai ..> Sube
    Filo ..> Kurye
```

## 10. Takip, fiş ve paket

Takip sayfası haritayı ve paket modelini birlikte gösterir. Paket etiketi ve teslimat kodu ayrı QR verileri kullanır.

```mermaid
classDiagram
    direction TB
    class TakipOzeti {
        -Kargo kargo
        ~ekYukseklik() int
        ~guncelle() void
    }
    class YuvarlakKart {
        -boolean uzerinde
        #paintComponent(Graphics) void
    }
    class TakipSayfasi {
        ~takipSayfasi() JPanel
        -fisGoster(Kargo) void
    }
    class PaketModeli {
        -BufferedImage etiket
        #paintComponent(Graphics) void
        -nokta(...) Point
    }
    class KargoFisi {
        +olustur(Kargo, String) String
        +kaydet(String, String) Path
    }
    class TakipKaresi {
        ~resim() BufferedImage
    }
    class KargoEtiketi {
        ~paket(String) BufferedImage
        ~olustur(String) BufferedImage
    }
    class HaritaPaneli {
        -KargoSistemi s
        ~aracSecildi(Consumer) void
        ~odak() Kargo
    }
    class KargoSistemi {
        +fisMetni(...) String
        +takipBilgisi(Hesap, String) String
    }
    class TakipBaglantisi {
        +olustur(String) String
        +numara(String) String
    }
    YuvarlakKart <|-- TakipOzeti
    TakipSayfasi ..> TakipOzeti
    TakipSayfasi ..> PaketModeli
    TakipSayfasi ..> KargoFisi
    TakipSayfasi ..> TakipKaresi
    KargoFisi ..> KargoEtiketi
    KargoEtiketi ..> TakipKaresi
    PaketModeli ..> KargoEtiketi
    TakipOzeti ..> HaritaPaneli
    KargoSistemi ..> TakipBaglantisi
    KargoSistemi ..> KargoFisi
```

## 11. Harita ve hareket

Canlı akış araç konumunu sağlar. Harita zemini yol görsellerini indirip önbelleğe alan sınıfı kullanır.

```mermaid
classDiagram
    direction LR
    class CanliHarita {
        -KargoSistemi s
        -tamEkran() boolean
        -ekranDegistir() void
    }
    class HaritaPaneli {
        -KargoSistemi s
        ~aracSecildi(Consumer) void
        ~odak() Kargo
    }
    class CanliAkis {
        ~KuryeKonumlari gps
        ~konum(Sefer) Point2D.Double
    }
    class AracIzi {
        -ArrayDeque izler
        ~ciz(...) double
    }
    class HaritaZemini {
        -Map resimler
        ~kapat() void
        ~guncelle(...) void
    }
    class HaritaParcasi {
        ~getir(...) BufferedImage
    }
    class KuryeKonumlari {
        -Map son
        ~guncelle(...) void
        ~bul(Kurye, long) Konum
    }
    class YolServisi {
        -Map hazir
        ~bul(YolRotasi.Hat) YolRotasi
        ~iste(Set) void
    }
    class YolRotasi {
        -double[] x
        ~sinirlar() Rectangle2D
        ~mobilCizgi() List
    }
    class Simulasyon {
        ~baslat(...) String
        ~duraklar(Kurye) List
    }
    class SunumSaati {
        ~simdi() LocalDateTime
        ~tarih() String
    }
    CanliHarita --> HaritaPaneli
    CanliHarita --> CanliAkis
    HaritaPaneli --> CanliAkis
    HaritaPaneli *-- AracIzi
    HaritaPaneli *-- HaritaZemini
    HaritaZemini ..> HaritaParcasi
    CanliAkis *-- KuryeKonumlari
    CanliAkis *-- YolServisi
    YolServisi ..> YolRotasi
    CanliAkis ..> Simulasyon
    Simulasyon ..> SunumSaati
```

## 12. Kurye rotası ve bildirimler

Dağıtım sırası simülasyondan alınır. Bildirim merkezi sıraya göre alıcıya gösterilecek mesajı belirler.

```mermaid
classDiagram
    direction TB
    class SahaSayfalari {
        -Sube seciliSube
        ~subeSec(Sube) void
        ~depoSayfasi() JPanel
    }
    class KuryeRotasi {
        <<record>>
        -Kurye kurye
        -List duraklar
        ~olustur(...) KuryeRotasi
    }
    class KuryeDurakListesi {
        -Map satirlar
        ~sec(KuryeRotasi.Durak) void
        -etiket(...) JLabel
    }
    class YuvarlakKart {
        -boolean uzerinde
        #paintComponent(Graphics) void
    }
    class HaritaPaneli {
        -KargoSistemi s
        ~aracSecildi(Consumer) void
        ~odak() Kargo
    }
    class KuryeIsaretleri {
        ~KuryeRotasi rota
        ~secildiginde(Consumer) void
        ~renk(KuryeRotasi.Durak) Color
    }
    class KargoSistemi {
        -bildirimMerkezi() BildirimMerkezi
        -Simulasyon sim
    }
    class Simulasyon {
        ~baslat(...) String
        ~duraklar(Kurye) List
    }
    class BildirimMerkezi {
        ~kargoBildir(Kargo, String) void
        ~yaklasmalariKontrolEt(Kurye) void
    }
    class Bildirim {
        -String telefon
        ~telefonTasi(String, String) void
        ~yaklasmaMetni(int) String
    }
    class TelefonBildirimi {
        <<record>>
        -UUID kimlik
        ~mesaj() String
    }
    SahaSayfalari ..> KuryeRotasi
    SahaSayfalari ..> KuryeDurakListesi
    YuvarlakKart <|-- KuryeDurakListesi
    KuryeDurakListesi ..> HaritaPaneli
    HaritaPaneli --> KuryeIsaretleri
    KuryeIsaretleri --> KuryeRotasi
    KuryeRotasi ..> KargoSistemi
    KargoSistemi *-- Simulasyon
    KargoSistemi *-- BildirimMerkezi
    BildirimMerkezi --> Bildirim
    BildirimMerkezi ..> TelefonBildirimi
```

## 13. Kayıt ve veri paylaşımı

Giriş noktaları aynı veri modelini kullanır. Kayıtlar dosyada veya yapılandırıldığında PostgreSQL üzerinde tutulur.

```mermaid
classDiagram
    direction TB
    class Main {
        +main(String[]) void
    }
    class VeriDeposu {
        +yukle() UygulamaVerisi
        +kaydet(UygulamaVerisi) void
    }
    class KonsolMain {
        +main(String[]) void
    }
    class MobilMain {
        +main(String[]) void
    }
    class UygulamaVerisi {
        -KargoSistemi kargoSistemi
        ~kuyruguGuncelle() void
        ~telefonKuyrugu() List
    }
    class Veritabani {
        -Connection baglanti
        ~etkin() boolean
        ~yukle() UygulamaVerisi
    }
    class TelefonServisi {
        -Set onceki
        ~uyandir(Path, List) void
        ~gonder(...) boolean
    }
    class HesapServisi {
        +girisYap(String, String) Hesap
        ~musteriBul(String) Hesap
    }
    class KargoSistemi {
        -Map kargolar
        +kayitAc(...) Kargo
        +kargoIlerlet(Gorevli, String) void
        +kargoBul(...) Kargo
    }
    class TelefonBildirimi {
        <<record>>
        -UUID kimlik
        ~mesaj() String
    }
    Main ..> VeriDeposu
    KonsolMain ..> VeriDeposu
    MobilMain ..> VeriDeposu
    VeriDeposu ..> UygulamaVerisi
    VeriDeposu --> Veritabani
    VeriDeposu --> TelefonServisi
    UygulamaVerisi --> HesapServisi
    UygulamaVerisi --> KargoSistemi
    UygulamaVerisi --> TelefonBildirimi
    TelefonServisi ..> TelefonBildirimi
```

## 14. Masaüstü sayfaları

Girişten sonra pencere role göre sayfaları açar. Ortak sayfa sınıfı düzen ve gezinme yardımcılarını paylaşır.

```mermaid
classDiagram
    direction LR
    class Main {
        +main(String[]) void
    }
    class GirisPenceresi {
        -UygulamaVerisi veri
        -sutun() JPanel
        -formAc(boolean) void
    }
    class UygulamaPenceresi {
        ~Hesap aktifHesap
        ~sayfaAc(String) void
    }
    class CanliHarita {
        -KargoSistemi s
        -tamEkran() boolean
        -ekranDegistir() void
    }
    class OperasyonPaneli {
        -Supplier kaynak
        -secici(String, JComboBox) JPanel
        -bolum(String, String) JPanel
    }
    class GorevliSayfasi {
        -Gorevli gorevli
        ~gorevliSayfasi() JPanel
        -sunumGunuSec() void
    }
    class Sayfa {
        <<abstract>>
        #UygulamaPenceresi pencere
        #sayfaAc(String) void
    }
    class SahaSayfalari {
        -Sube seciliSube
        ~subeSec(Sube) void
        ~depoSayfasi() JPanel
    }
    class MagazaSayfalari {
        -String magazaAramasi
        ~magazaSayfasi() JPanel
        ~sepetSayfasi() JPanel
    }
    class GonderiSayfalari {
        ~envanterSayfasi() JPanel
        ~gonderilerSayfasi() JPanel
    }
    class HesapSayfalari {
        -boolean kodGonderiliyor
        ~bildirimlerSayfasi() JPanel
        ~cuzdanSayfasi() JPanel
    }
    class TakipSayfasi {
        ~takipSayfasi() JPanel
        -fisGoster(Kargo) void
    }
    class YonetimSayfalari {
        ~raporSayfasi() JPanel
    }
    Main ..> GirisPenceresi
    GirisPenceresi ..> UygulamaPenceresi
    UygulamaPenceresi ..> CanliHarita
    UygulamaPenceresi ..> OperasyonPaneli
    UygulamaPenceresi ..> GorevliSayfasi
    Sayfa <|-- GorevliSayfasi
    Sayfa <|-- SahaSayfalari
    Sayfa <|-- MagazaSayfalari
    Sayfa <|-- GonderiSayfalari
    Sayfa <|-- HesapSayfalari
    Sayfa <|-- TakipSayfasi
    Sayfa <|-- YonetimSayfalari
```

## 15. Yönetici ekranları ve formlar

Raporlar satışları ve yoğunluğu gösterir. Görevli ekranından yeni kargo kaydı açılır.

```mermaid
classDiagram
    direction LR
    class YonetimSayfalari {
        ~raporSayfasi() JPanel
    }
    class SatisRaporu {
        -Map gelir
        +kuryeler() List
    }
    class GelirGrafigi {
        -Map gelir
        #paintComponent(Graphics) void
    }
    class YuvarlakKart {
        -boolean uzerinde
        #paintComponent(Graphics) void
    }
    class YogunlukHaritasi {
        -List noktalar
        #paintComponent(Graphics) void
    }
    class KargoSistemi {
        -Yonetim yonetim
    }
    class Yonetim {
        -Tarife tarife
        +uygunKuponlar(Hesap) Map
        +indirim(...) int
    }
    class DestekTalebi {
        -Hesap sahibi
        ~aitMi(Hesap) boolean
        ~acikMi() boolean
    }
    class Hesap {
        -String kullaniciAdi
        -HesapRolu rol
        -Sepet sepet
    }
    class GorevliSayfasi {
        -Gorevli gorevli
        ~gorevliSayfasi() JPanel
        -sunumGunuSec() void
    }
    class KargoKayitFormu {
        ~goster(...) Kargo
    }
    class AdresFormu {
        -JComboBox sube
        ~subeSecimi() JComboBox
        ~secilen(JComboBox) Sube
    }
    class Adres {
        <<record>>
        -String mahalle
        +ayir(String) Adres
    }
    class IslemFormu {
        ~ekle(String, JComponent) void
        ~metin(String, Object) JTextField
    }
    YonetimSayfalari ..> SatisRaporu
    YuvarlakKart <|-- GelirGrafigi
    YonetimSayfalari ..> GelirGrafigi
    YonetimSayfalari ..> YogunlukHaritasi
    SatisRaporu ..> KargoSistemi
    KargoSistemi *-- Yonetim
    Yonetim *-- DestekTalebi
    DestekTalebi --> Hesap
    GorevliSayfasi ..> KargoKayitFormu
    KargoKayitFormu ..> AdresFormu
    AdresFormu ..> Adres
    YuvarlakKart <|-- KargoKayitFormu
    YuvarlakKart <|-- IslemFormu
```

## 16. Görsel bileşenler

Sayfalar ortak stil, kart ve başlık bileşenlerini kullanır. Tema ile geçiş efektleri ayrı sınıflarda yönetilir.

```mermaid
classDiagram
    direction LR
    class Sayfa {
        <<abstract>>
        #UygulamaPenceresi pencere
        #sayfaAc(String) void
    }
    class Manzara {
        -BufferedImage resim
        #paintComponent(Graphics) void
        -oku(String) BufferedImage
    }
    class SayfaAkisi {
        +getPreferredScrollableViewportSize() Dimension
        +getScrollableTracksViewportWidth() boolean
    }
    class YuvarlakKart {
        -boolean uzerinde
        #paintComponent(Graphics) void
    }
    class ModernDugme {
        -Color zemin
        ~sayac(int) void
        +renkleriAyarla(Color, Color) void
    }
    class Rozet {
        -Color dolgu
        ~avatar(String) Rozet
        ~sabit() boolean
    }
    class KaydirmaStili {
        ~uygula(JScrollPane) void
        #createDecreaseButton(int) JButton
    }
    class Tema {
        ~karanlik(int, int) boolean
        ~marka(JLabel) JPanel
    }
    class Simge {
        -String ad
        +getIconWidth() int
        +getIconHeight() int
    }
    class UygulamaPenceresi {
        ~Hesap aktifHesap
        ~sayfaAc(String) void
    }
    class Hareket {
        ~oynat(...) void
        ~basari(JFrame, String) void
    }
    class UrunGorseli {
        -int urunId
        #paintComponent(Graphics) void
        -kulaklik(Graphics2D) void
    }
    class ArayuzStili {
        +yazi(int, int) Font
        +alan(JComponent) void
    }
    class SecimStili {
        +createUI(JComponent) ComponentUI
        #installDefaults() void
    }
    class AlanKenari {
        -String simge
        +paintBorder(...) void
        +getBorderInsets(Component, Insets) Insets
    }
    Sayfa ..> Manzara
    Sayfa ..> SayfaAkisi
    Sayfa ..> YuvarlakKart
    Sayfa ..> ModernDugme
    Sayfa ..> Rozet
    Sayfa ..> KaydirmaStili
    ModernDugme ..> Tema
    Tema ..> Simge
    UygulamaPenceresi ..> Hareket
    Hareket ..> UrunGorseli
    UygulamaPenceresi ..> Tema
    ArayuzStili ..> SecimStili
    SecimStili ..> AlanKenari
    Sayfa ..> ArayuzStili
```

## 17. Mobil sunucu

Sunucu istekleri mobil işlemlere iletir. Müşteri ve kurye ekranlarının verilerini mobil panel hazırlar.

```mermaid
classDiagram
    direction LR
    class MobilMain {
        +main(String[]) void
    }
    class MobilSunucu {
        -UygulamaVerisi veri
        ~kod() String
        ~port() int
    }
    class GirisPenceresi {
        -UygulamaVerisi veri
        -sutun() JPanel
        -formAc(boolean) void
    }
    class MobilIslemler {
        -UygulamaVerisi veri
        ~yenile(UygulamaVerisi) void
        ~yanit(Map, String) Map
    }
    class MobilJson {
        ~yaz(Object) String
        -metin(String) String
    }
    class TelefonBaglantisi {
        ~ozelAg(InetAddress) boolean
        ~goster(...) int
    }
    class UzakBaglanti {
        -Process tunel
        ~komut(String, String) List
        ~kapaninca(Runnable) void
    }
    class MobilPanel {
        -KargoSistemi sistem
        ~getir(...) Map
        -ozet(Kargo) Map
    }
    class KargoSistemi {
        +gorevler(Hesap) List
        +getRota(Kargo) List
    }
    class KuryeRotasi {
        <<record>>
        -Kurye kurye
        -List duraklar
        ~olustur(...) KuryeRotasi
    }
    class KargoEtiketi {
        ~paket(String) BufferedImage
        ~olustur(String) BufferedImage
    }
    MobilMain ..> MobilSunucu
    GirisPenceresi ..> MobilSunucu
    MobilSunucu *-- MobilIslemler
    MobilSunucu ..> MobilJson
    MobilSunucu ..> TelefonBaglantisi
    MobilSunucu --> UzakBaglanti
    MobilIslemler ..> MobilPanel
    MobilPanel --> KargoSistemi
    MobilPanel ..> KuryeRotasi
    MobilPanel ..> KargoEtiketi
```

## 18. Telefon uygulamaları

Android ve iOS aynı mobil sunucuya bağlanır. İki platform da ortak harita kodunu kullanır.

```mermaid
classDiagram
    direction TB
    class AnaEkran["AnaEkran · Android"] {
        -ExecutorService ag
        #onCreate(Bundle) void
        +onBackPressed() void
    }
    class KuryeGps {
        -LocationManager konum
        ~paylas(boolean) void
        ~dur() void
    }
    class TaramaEkrani {
        -ObjectAnimator hareket
        #onCreate(Bundle) void
        #onDestroy() void
    }
    class Baglanti {
        ~gonder(...) String
    }
    class MobilSunucu {
        -UygulamaVerisi veri
        ~kod() String
        ~port() int
    }
    class Uygulama {
        +application(...) Bool
    }
    class IosAnaEkran["AnaEkran · iOS"] {
        +viewDidLoad()
        +tara()
    }
    class Kimlik {
        +urlSession(...)
    }
    class Harita {
        +guncelle(...)
        +ciz()
    }
    AnaEkran *-- KuryeGps
    AnaEkran ..> TaramaEkrani
    AnaEkran ..> Baglanti
    Baglanti ..> MobilSunucu : HTTPS
    Uygulama ..> IosAnaEkran
    IosAnaEkran ..> Kimlik
    IosAnaEkran ..> MobilSunucu : HTTPS
    AnaEkran ..> Harita : WebView
    IosAnaEkran ..> Harita : WebView
```

## 19. 3D operasyon merkezi

Yönetici canlı görünümü, kayıtlı yolculuğu veya örnek turu açar. Oynatma saati gönderinin durumuna yazmaz.

```mermaid
classDiagram
    direction TB
    class UygulamaPenceresi {
        ~Hesap aktifHesap
        ~sayfaAc(String) void
    }
    class Operasyon3D {
        -PaketYolculugu tur
        -baslat(Mod) void
        -tik() void
    }
    class KargoSistemi {
        -Map kargolar
        +kayitAc(...) Kargo
        +kargoIlerlet(Gorevli, String) void
        +kargoBul(...) Kargo
    }
    class PaketYolculugu {
        ~ornek() PaketYolculugu
        ~gecmis(Kargo) PaketYolculugu
        ~ilerle(double) void
        ~git(int) void
    }
    class DepoKamerasi {
        -DepoSahnesi sahne
        ~goster(...) void
        ~kamera(double) void
    }
    class Kargo {
        -String takipNumarasi
        -KargoDurumu durum
        -List hareketler
        ~ilerlet(List) void
        +getHareketler() List
    }
    class KargoHareketi {
        -KargoDurumu durum
        -LocalDateTime zaman
        -String konum
        +getAciklama() String
    }
    class KargoDurumu {
        <<enum>>
        HAZIRLANIYOR
        KABUL_EDILDI
        TRANSFERDE
        VARIS_SUBESINDE
        DAGITIMDA
        TESLIM_EDILDI
        TAZMIN
        IPTAL
        IADE_YOLUNDA
        IADE_EDILDI
    }
    UygulamaPenceresi ..> Operasyon3D
    Operasyon3D --> KargoSistemi
    Operasyon3D *-- PaketYolculugu
    Operasyon3D *-- DepoKamerasi
    PaketYolculugu ..> Kargo
    PaketYolculugu ..> KargoHareketi
    Kargo "1" *-- "1..*" KargoHareketi
    KargoHareketi --> KargoDurumu
```

## 20. Depo, kamera ve modeller

Kamera bakış açısını belirler. Sahne çizim sırasında rafları, araçları ve hareketli paketleri aynı koordinatlarda birleştirir.

```mermaid
classDiagram
    direction TB
    class DepoKamerasi {
        -DepoSahnesi sahne
        ~goster(...) void
        ~kamera(double) void
    }
    class DepoSahnesi {
        ~ciz(...) void
        -kaldir(double, double) void
        -yukle(double) void
    }
    class DepoModelleri {
        ~koli(...) void
        ~kamyon(...) void
        ~forklift(...) void
    }
    class Cizim3D {
        ~basla(...) void
        ~nokta(...) Nokta
        ~kutu(...) void
        ~sec(...) Kargo
    }
    class PaketYolculugu {
        ~ornek() PaketYolculugu
        ~gecmis(Kargo) PaketYolculugu
        ~ilerle(double) void
        ~git(int) void
    }
    class Kargo {
        -String takipNumarasi
        -KargoDurumu durum
        -List hareketler
        ~ilerlet(List) void
        +getHareketler() List
    }
    DepoKamerasi *-- DepoSahnesi
    DepoSahnesi *-- DepoModelleri
    DepoSahnesi *-- Cizim3D
    DepoModelleri --> Cizim3D
    DepoKamerasi --> PaketYolculugu
    Cizim3D --> Kargo
```

## 21. Stok ve harita bağlantıları

Raf önizlemesi stok verisini okur. Canlı harita ortak araç konumunu kullanır. Geçmişte rota ayrı bir saatle canlandırılır.

```mermaid
classDiagram
    direction TB
    class Operasyon3D {
        -PaketYolculugu tur
        -baslat(Mod) void
        -tik() void
    }
    class RafSistemi {
        ~onizle(Depo) Map
        ~kod(int) String
    }
    class Depo {
        -Sube sube
        +sube() Sube
        +stok() List
    }
    class HaritaPaneli {
        -KargoSistemi s
        ~aracSecildi(Consumer) void
        ~odak() Kargo
    }
    class SevkHaritasi {
        ~double oran
        #paintComponent(Graphics) void
    }
    class CanliAkis {
        ~KuryeKonumlari gps
        ~konum(Sefer) Point2D.Double
    }
    class HaritaZemini {
        -Map resimler
        ~kapat() void
        ~guncelle(...) void
    }
    class YolServisi {
        -Map hazir
        ~bul(YolRotasi.Hat) YolRotasi
        ~iste(Set) void
    }
    class YolRotasi {
        -double[] x
        ~sinirlar() Rectangle2D
        ~mobilCizgi() List
    }
    Operasyon3D ..> RafSistemi
    RafSistemi ..> Depo
    Operasyon3D *-- HaritaPaneli
    Operasyon3D *-- SevkHaritasi
    HaritaPaneli --> CanliAkis
    SevkHaritasi *-- HaritaZemini
    SevkHaritasi *-- YolServisi
    YolServisi ..> YolRotasi
```

## 22. Buluta geçiş

Masaüstü ve konsol önce kayıt modunu seçer. Bulut istemcisi değişiklikleri Java sunucusuna sürüm numarasıyla gönderir.

```mermaid
classDiagram
    direction TB
    class Main {
        +main(String[]) void
    }
    class VeriDeposu {
        +yukle() UygulamaVerisi
        +kaydet(UygulamaVerisi) void
    }
    class KonsolMain {
        +main(String[]) void
    }
    class BulutBaglantisi {
        -HttpClient istemci
        ~telefon(JFrame) void
        ~yukle() UygulamaVerisi
    }
    class BulutKaydi {
        ~yaz(UygulamaVerisi) byte[]
        ~ozet(String) String
    }
    class UygulamaPenceresi {
        ~Hesap aktifHesap
        ~sayfaAc(String) void
    }
    class UygulamaVerisi {
        -KargoSistemi kargoSistemi
        ~kuyruguGuncelle() void
        ~telefonKuyrugu() List
    }
    class Hesap {
        -String kullaniciAdi
        -HesapRolu rol
        -Sepet sepet
    }
    class HesapServisi {
        +girisYap(String, String) Hesap
        ~musteriBul(String) Hesap
    }
    Main ..> VeriDeposu
    KonsolMain ..> VeriDeposu
    VeriDeposu --> BulutBaglantisi
    BulutBaglantisi ..> BulutKaydi
    BulutBaglantisi ..> UygulamaPenceresi
    BulutKaydi ..> UygulamaVerisi
    Hesap ..> BulutKaydi
    HesapServisi --> Hesap
```

## 23. Java sunucusu ve mobil bağlantı

Mobil istekler müşteri veya kurye oturumuyla işlenir. Tam kayda yalnızca Mac üzerindeki yetkili istemci erişebilir.

```mermaid
classDiagram
    direction TB
    class BulutSunucu {
        -AtlasDeposu depo
        +main(String[]) void
        -dinle(int, boolean) void
    }
    class AtlasDeposu {
        -MongoClient istemci
        ~oku() Kayit
        ~kaydet(...) long
    }
    class MobilIslemler {
        -UygulamaVerisi veri
        ~yenile(UygulamaVerisi) void
        ~yanit(Map, String) Map
    }
    class BulutKaydi {
        ~yaz(UygulamaVerisi) byte[]
        ~ozet(String) String
    }
    class MobilPanel {
        -KargoSistemi sistem
        ~getir(...) Map
        -ozet(Kargo) Map
    }
    class Hesap {
        -String kullaniciAdi
        -HesapRolu rol
        -Sepet sepet
    }
    class UygulamaVerisi {
        -KargoSistemi kargoSistemi
        ~kuyruguGuncelle() void
        ~telefonKuyrugu() List
    }
    class CanliAkis {
        ~KuryeKonumlari gps
        ~konum(Sefer) Point2D.Double
    }
    class KuryeKonumlari {
        -Map son
        ~guncelle(...) void
        ~bul(Kurye, long) Konum
    }
    BulutSunucu --> AtlasDeposu
    BulutSunucu *-- MobilIslemler
    BulutSunucu ..> BulutKaydi
    MobilIslemler *-- MobilPanel
    MobilIslemler --> Hesap
    MobilIslemler --> UygulamaVerisi
    MobilPanel --> CanliAkis
    CanliAkis *-- KuryeKonumlari
```

## 24. MongoDB Atlas ve kayıt bütünlüğü

İlk aktarım boş veritabanına yapılır. Sonraki işlemler tek sürüm altında tam kaydı ve yedi koleksiyonu birlikte günceller.

```mermaid
classDiagram
    direction TB
    class AtlasAktar {
        +main(String[]) void
    }
    class AtlasDeposu {
        -MongoClient istemci
        ~oku() Kayit
        ~kaydet(...) long
    }
    class VeriDeposu {
        +yukle() UygulamaVerisi
        +kaydet(UygulamaVerisi) void
    }
    class BulutKaydi {
        ~yaz(UygulamaVerisi) byte[]
        ~ozet(String) String
    }
    class UygulamaVerisi {
        -KargoSistemi kargoSistemi
        ~kuyruguGuncelle() void
        ~telefonKuyrugu() List
    }
    class Depo {
        -Sube sube
        +sube() Sube
        +stok() List
    }
    class KargoSistemi {
        -Map kargolar
        +kayitAc(...) Kargo
        +kargoIlerlet(Gorevli, String) void
        +kargoBul(...) Kargo
    }
    class HesapServisi {
        +girisYap(String, String) Hesap
        ~musteriBul(String) Hesap
    }
    AtlasAktar ..> AtlasDeposu
    AtlasAktar ..> VeriDeposu
    AtlasAktar ..> BulutKaydi
    AtlasDeposu ..> UygulamaVerisi
    AtlasDeposu ..> Depo
    UygulamaVerisi --> KargoSistemi
    UygulamaVerisi --> HesapServisi
    BulutKaydi ..> UygulamaVerisi
```
