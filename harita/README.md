# Örnek yollar

[OpenStreetMap katkıcıları](https://www.openstreetmap.org/copyright) © OpenStreetMap contributors, [ODbL 1.0](https://opendatacommons.org/licenses/odbl/1-0/). Yol verisinden [OSRM](https://project-osrm.org/) sürüş profili ile üretilen `rotalar.txt` aynı lisansla paylaşılır. Bu klasör harita görseli içermez.

Her satırda önce başlangıç ve bitiş boylam,enlem çiftleri noktalı virgülle ayrılır. Boşluktan sonraki bölüm OSRM'nin tam çözünürlüklü, beş ondalık basamaklı polyline çıktısıdır. Bir satırı yenilemek için ilk alanı `https://router.project-osrm.org/route/v1/driving/` sonuna ekleyip `?overview=full&geometries=polyline` ile sorgulayın. JSON yanıtından ilk rotanın `geometry` değerini alın. Ortak deneme hizmeti küçük ölçekli eğitim amaçlıdır.
