# UML Sınıf Diyagramı

```mermaid
classDiagram
    class Kullanici {
        <<abstract>>
        -String ad
        -String telefon
        +getRol() String
    }
    class Gonderici
    class Alici {
        -String adres
    }
    class Gorevli
    class Urun {
        -int id
        -String ad
        -Integer stok
        -boolean arsiv
        -int fiyat
        -double agirlikKg
    }
    class Siparis {
        -String numara
        -Hesap hesap
        -List~SepetKalemi~ kalemler
        -Paket paket
        -int indirim
        -int urunTutari
        -int kargoUcreti
        -SiparisDurumu durum
        -String takipNumarasi
        ~kabulEt(String)
        ~reddet()
    }
    class SiparisDurumu {
        <<enumeration>>
        BEKLIYOR
        KABUL_EDILDI
        REDDEDILDI
        IPTAL
        IADE_YOLUNDA
        IADE_EDILDI
    }
    class Bildirim {
        -String telefon
        -String mesaj
        -boolean okundu
        ~okunduIsaretle()
    }
    class Kargo {
        -String takipNumarasi
        -String teslimKodu
        -String takipKodu
        -double agirlikKg
        -int ucret
        -KargoDurumu durum
        -int konumSirasi
        -boolean teslimatBasarisiz
        -int teslimatDenemesi
        -String teslimAlan
        -TeslimatTercihi teslimatTercihi
        -Paket paket
        -Kurye kurye
        -Sube cikis
        -List~Zimmet~ zimmetler
        +varisSubesi() Sube
        +depoSubesi() Sube
        +zimmetli() boolean
        +zimmetler() List~Zimmet~
        ~zimmetAl(Kurye, String)
        ~depoyaDon(String, boolean)
        -LocalDateTime randevu
        -int puan
        -String yorum
        -LocalDateTime subeyeVaris
        ~ilerlet(List~Konum~)
        ~ilerlet(List~Konum~, String)
        +getTahminiTeslimat() String
        +getGorunenDurum() String
        ~teslimEdilemedi(String, String)
        ~yenidenDagitimaCikar(String)
        ~teslimatTercihiDegistir(TeslimatTercihi, String)
        +getSubeBeklemeBilgisi() String
        +getTeslimZamani() String
    }
    class KargoDurumu {
        <<enumeration>>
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
        <<enumeration>>
        ADRESE
        SUBEDEN
    }
    class KargoHareketi {
        -KargoDurumu durum
        -String aciklama
        -String konum
        -LocalDateTime zaman
    }
    class Konum {
        -String ad
        -double enlem
        -double boylam
    }
    class KargoIslemleri {
        <<interface>>
        +kargoOlustur(...)
        +kargoBul(Hesap, String, String)
        +kargoIlerlet(...)
        +kargoIlerlet(..., String)
        +kargolariGetir(Hesap)
        +getRota()
        +getRota(Kargo)
    }
    class Hesap {
        -String kullaniciAdi
        -String parola
        -String ad
        -String telefon
        -HesapRolu rol
        -Sepet sepet
        -Cuzdan cuzdan
        -Envanter envanter
        -String varsayilanAdres
        -Siparis tekrar
        +varsayilanSec(String)
        +sepetAdresi() String
        +sepetTuru() KargoTuru
        +gonderilebilirAdet(Urun) int
        +bakiyeOzeti(int) String
        ~parolaDogruMu(String) boolean
        +sepeteEkle(Urun, int)
        +getSepetKalemleri() List~SepetKalemi~
        +getBakiye() int
        ~odemeYap(int, String)
        +getEnvanterUrunleri() Map
        ~envantereEkle(Urun, int)
    }
    class HesapRolu {
        <<enumeration>>
        MUSTERI
        KURYE
        GOREVLI
        YONETICI
    }
    class HesapServisi {
        -Map hesaplar
        +girisYap(String, String) Hesap
        +kullaniciOlustur(...) Hesap
        +kuryeHesabiAc(...) Hesap
        +ekipDuzenle(...)
        +hesaplariGetir(Hesap) List~Hesap~
        +bakiyeYukle(Hesap, String, int)
    }
    class Sepet {
        -Map urunler
        ~ekle(Urun, int)
        ~getGenelToplam() int
    }
    class SepetKalemi {
        -Urun urun
        -int adet
    }
    class Cuzdan {
        -int bakiye
        -List~ParaHareketi~ hareketler
        ~paraYukle(int, String)
        ~odemeYap(int, String)
    }
    class ParaHareketi {
        -String aciklama
        -int tutar
    }
    class Envanter {
        -Map urunler
        ~ekle(Urun, int)
        ~cikar(Urun, int)
    }
    class GonderiTalebi {
        -Hesap gonderici
        -Hesap alici
        -Urun urun
        -int adet
        -int ucret
        -GonderiDurumu durum
        -String adres
        +onayOzeti(String) String
        ~aliciOnayla(String)
        ~kabulEt(String)
        ~reddet()
        ~teslimEt()
    }
    class IadeTalebi {
        -String numara
        -Siparis siparis
        -String neden
        -IadeDurumu durum
        -String takipNumarasi
        ~kabulEt(String)
        ~reddet()
        ~tamamla()
    }
    class IadeDurumu {
        <<enumeration>>
        BEKLIYOR
        KARGODA
        REDDEDILDI
        TAMAMLANDI
    }
    class KargoFisi {
        +olustur(Kargo, String) String
        +kaydet(String, String) Path
    }
    class GonderiDurumu {
        <<enumeration>>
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
        <<enumeration>>
        GONDERICI
        ALICI
    }
    class UcretHesaplayici {
        +hesapla(double) int
    }
    class KargoSistemi {
        -Map kargolar
        -Map siparisler
        -Map gonderiler
        -Map iadeler
        -List bildirimler
        +sepettenSiparisOlustur(...)
        +siparisKabulEt(...)
        +siparisReddet(...)
        +gonderiTalebiOlustur(...)
        +aliciOnayla(Hesap, String, String)
        +gunIlerlet(Hesap, int) List~String~
        +kuryeOner(Hesap) Kurye
        +kuryeAta(Hesap, String, Kurye)
        +depo(Hesap, Sube) Depo
        +depoIslemi(Hesap, Sube, String, DepoIslemi)
        +gorevler(Hesap) List~Kargo~
        +zimmetAl(Hesap, String)
        +kuryeTeslimEt(...)
        +kuryeTeslimEdemedi(...)
        +kuryeYenidenDene(...)
        +bildirimTakipNo(Hesap, Bildirim) String
        +gonderiKabulEt(...)
        +iadeTalebiOlustur(...)
        +iadeKabulEt(...)
        +fisMetni(...) String
        +teslimEdilemedi(...)
        +yenidenDagitimaCikar(...)
        +bildirimiOku(Hesap, int)
        +teslimatTercihiDegistir(...)
        +girissizTakip(String, String) Kargo
        +takipBilgisi(Hesap, String) String
    }
    class TakipBaglantisi {
        +olustur(String) String
        +numara(String) String
    }
    class KisiselBilgiMaskeleyici {
        +ad(String) String
        +telefon(String) String
        +adres(String) String
    }
    class HalkaAcikTakipGorunumu {
        -KisiselBilgiMaskeleyici maskeleyici
        +goster(Kargo, List~Konum~)
    }
    class UygulamaVerisi {
        -KargoSistemi kargoSistemi
        -HesapServisi hesapServisi
    }
    class VeriDeposu {
        -Path dosya
        +yukle() UygulamaVerisi
        +kaydet(UygulamaVerisi)
        ~yedekle(Hesap, UygulamaVerisi) Path
        ~geriYukle(Hesap, UygulamaVerisi) UygulamaVerisi
    }
    class KonsolUygulamasi
    class ParolaGirisi
    class TerminalGorunumu
    class KonsolMain
    class UygulamaPenceresi
    class GirisPenceresi
    class Main
    class HaritaPaneli
    class UrunGorseli

    Kullanici <|-- Gonderici
    Kullanici <|-- Alici
    Kullanici <|-- Gorevli
    KargoIslemleri <|.. KargoSistemi
    Siparis --> Urun
    Siparis *-- SepetKalemi
    Siparis --> Hesap
    Siparis --> Alici
    Siparis --> SiparisDurumu
    Kargo --> Gonderici
    Kargo --> Alici
    Kargo --> KargoDurumu
    Kargo --> TeslimatTercihi
    Kargo *-- KargoHareketi
    KargoHareketi --> KargoDurumu
    KargoSistemi o-- Kargo
    KargoSistemi o-- Siparis
    KargoSistemi o-- GonderiTalebi
    KargoSistemi o-- IadeTalebi
    KargoSistemi o-- Bildirim
    KargoSistemi o-- Urun
    KargoSistemi o-- Konum
    Hesap --> HesapRolu
    Hesap *-- Sepet
    Hesap *-- Cuzdan
    Hesap *-- Envanter
    Sepet *-- SepetKalemi
    SepetKalemi --> Urun
    Envanter --> Urun
    Cuzdan *-- ParaHareketi
    GonderiTalebi --> Hesap
    GonderiTalebi --> Urun
    GonderiTalebi --> GonderiDurumu
    GonderiTalebi --> OdemeTipi
    IadeTalebi --> Siparis
    IadeTalebi --> IadeDurumu
    KargoFisi --> Kargo
    KargoSistemi --> KargoFisi
    KargoSistemi --> TakipBaglantisi
    HalkaAcikTakipGorunumu --> Kargo
    HalkaAcikTakipGorunumu --> Konum
    HalkaAcikTakipGorunumu --> KisiselBilgiMaskeleyici
    UygulamaVerisi --> KargoSistemi
    UygulamaVerisi --> HesapServisi
    VeriDeposu --> UygulamaVerisi
    KonsolMain --> VeriDeposu
    HesapServisi o-- Hesap
    Kargo --> UcretHesaplayici
    KonsolUygulamasi --> KargoSistemi
    KargoSistemi --> BildirimMerkezi
    BildirimMerkezi --> Bildirim
    KonsolUygulamasi --> KonsolOturumu
    KonsolOturumu --> HesapServisi
    KonsolOturumu --> KargoSistemi
    KonsolUygulamasi --> KonsolHesap
    KonsolUygulamasi --> KonsolKargo
    KonsolUygulamasi --> KonsolMagaza
    KonsolUygulamasi --> KonsolYonetim
    KonsolMain --> KonsolUygulamasi
    KonsolUygulamasi --> TerminalGorunumu
    KonsolOturumu --> ParolaGirisi
    UygulamaPenceresi --> KargoSistemi
    UygulamaPenceresi --> HesapServisi
    UygulamaPenceresi --> Hesap
    class Sayfa {
        <<abstract>>
    }
    UygulamaPenceresi --> Sayfa
    Sayfa <|-- TakipSayfasi
    Sayfa <|-- SahaSayfalari
    Sayfa <|-- GorevliSayfasi
    Sayfa <|-- MagazaSayfalari
    Sayfa <|-- HesapSayfalari
    Sayfa <|-- GonderiSayfalari
    Sayfa <|-- YonetimSayfalari
    SahaSayfalari --> HaritaPaneli
    TakipSayfasi --> HaritaPaneli
    MagazaSayfalari --> UrunGorseli
    HaritaPaneli --> Konum
    class KargoTuru {
        <<abstract>>
        +ekUcret(Tarife) int
        +varis(LocalDateTime) LocalDateTime
    }
    KargoTuru <|-- StandartKargo
    KargoTuru <|-- EkspresKargo
    KargoTuru <|-- AyniGunKargo
    Urun --> Kutu
    Kutu ..> Paket
    Paket --> KargoTuru
    Kargo --> Paket
    GonderiTalebi --> Paket
    Siparis --> Paket
    Kargo --> Kurye
    class Kurye {
        +ad() String
        +arac() String
        +plaka() String
    }
    class Sube {
        <<enumeration>>
        MERKEZ
        YESILYURT
        BATTALGAZI
        ELAZIG
        ANKARA
        ISTANBUL
        +konum() Konum
        ~adresten(String) Sube
        ~teslimNoktasi(String) Konum
    }
    class Depo {
        +sube() Sube
        +stok() List~Kargo~
        +gelen() List~Kargo~
        +sahada() List~Kargo~
        +agirlik() double
    }
    class DepoIslemi {
        <<enumeration>>
        KABUL
        SEVK
        VARIS
        GERI_AL
    }
    class Zimmet {
        +zaman() LocalDateTime
        +sube() Sube
        +kurye() Kurye
        +islem() String
        +yapan() String
    }
    Kargo *-- Zimmet
    Zimmet --> Sube
    Zimmet --> Kurye
    KargoSistemi ..> Depo
    KargoSistemi ..> DepoIslemi
    Depo --> Sube
    Depo --> Kargo
    Hesap --> Kurye
    Kargo --> Sube
    Sube --> Konum
    KargoSistemi *-- Yonetim
    Yonetim o-- Kurye
    Yonetim *-- Tarife
    Yonetim *-- DestekTalebi
    DestekTalebi --> Hesap
    SatisRaporu --> KargoSistemi
    KargoFisi --> KargoEtiketi
    KargoEtiketi --> TakipKaresi
    YonetimSayfalari --> GelirGrafigi
    HesapSayfalari --> AdresFormu
    AdresFormu ..> Adres
    Hesap ..> Adres
    KargoSistemi ..> SunumSaati
    Kargo ..> SunumSaati
    Kargo ..> Randevu
    Sayfa ..> Randevu
    KonsolMagaza ..> Randevu
    KonsolOturumu ..> Iletisim
    KonsolOturumu ..> Adres
    MagazaSayfalari --> PaketSecimi
    TakipSayfasi --> TakipOzeti
    Main --> VeriDeposu
    Main --> GirisPenceresi
    GirisPenceresi --> UygulamaPenceresi
    GirisPenceresi --> HesapServisi
    KargoSistemi *-- Filo
    KargoSistemi *-- RafSistemi
    KargoSistemi *-- Dagitim
    KargoSistemi *-- AlimServisi
    KargoSistemi *-- Olaylar
    KargoSistemi *-- Kasa
    KargoSistemi *-- Mesai
    KargoSistemi *-- Finans
    KargoSistemi *-- TeslimBelgesi
    KargoSistemi *-- Simulasyon
    Simulasyon ..> SunumSaati
    UygulamaPenceresi --> CanliHarita
    CanliHarita --> Simulasyon
    KargoSistemi *-- CanliAkis
    CanliHarita --> HaritaPaneli
    TakipOzeti --> HaritaPaneli
    HaritaPaneli --> CanliAkis
    HaritaPaneli --> HaritaZemini
    SahaSayfalari --> KuryeRotasi
    SahaSayfalari --> KuryeDurakListesi
    KuryeDurakListesi --> HaritaPaneli
    HaritaPaneli --> KuryeIsaretleri
    KuryeIsaretleri --> KuryeRotasi
    KuryeRotasi --> Simulasyon
    CanliAkis --> Simulasyon
    CanliAkis --> YolServisi
    YolServisi --> YolRotasi
    UygulamaPenceresi --> OperasyonPaneli
    OperasyonPaneli --> OperasyonMenu
    KonsolUygulamasi --> OperasyonMenu
    OperasyonMenu --> KargoSistemi
    OperasyonMenu ..> Belge
    OperasyonMenu ..> VeriDeposu
    Filo --> Kurye
    RafSistemi --> Sube
    Dagitim ..> Kargo
    Mesai ..> Kurye
    Finans ..> Olaylar
    Kasa ..> AlimServisi
```
