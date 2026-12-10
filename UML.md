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
        -int fiyat
        -double agirlikKg
    }
    class Siparis {
        -String numara
        -Hesap hesap
        -List~SepetKalemi~ kalemler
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
        DAGITIMDA
        TESLIM_EDILDI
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
        GOREVLI
        YONETICI
    }
    class HesapServisi {
        -Map hesaplar
        +girisYap(String, String) Hesap
        +kullaniciOlustur(...) Hesap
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
        ~aliciOnayla()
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
    KonsolUygulamasi --> HesapServisi
    KonsolMain --> KonsolUygulamasi
    KonsolUygulamasi --> TerminalGorunumu
    KonsolUygulamasi --> ParolaGirisi
    UygulamaPenceresi --> KargoSistemi
    UygulamaPenceresi --> HesapServisi
    UygulamaPenceresi --> Hesap
    UygulamaPenceresi --> HaritaPaneli
    UygulamaPenceresi --> UrunGorseli
    HaritaPaneli --> Konum
    Main --> GirisPenceresi
    GirisPenceresi --> UygulamaPenceresi
    GirisPenceresi --> HesapServisi
```
