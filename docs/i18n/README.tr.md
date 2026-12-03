# SolarArc (`io.appfactory.solararc`)

**%100 çevrimdışı güneş, ay ve altın saat efemerisi, canlı usturlab pusulası ve gölge hesaplayıcı.**

> **Diller:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | **Türkçe** | [العربية](README.ar.md)

SolarArc; manzara fotoğrafçıları, doğa kaşifleri ve güneş enerjisi planlayıcıları için geliştirilmiş açık kaynaklı, çevrimdışı öncelikli bir Android aracıdır. Tüm güneş, ay, jeomanyetik, gölge ve hizalanma hesaplamaları **reklamsız, izleyicisiz ve zorunlu kayıt olmadan** doğrudan cihazda çalışır.

---

## Temel Özellikler

### Ücretsiz Katman (%100 Çevrimdışı, Sonsuza Dek Ücretsiz)
- **NOAA / Jean Meeus Efemerisi (1900–2100)**: Gün doğumu, gün batımı, güneş öğleni, altın saat, mavi saat ile sivil, denizcilik ve astronomik alacakaranlık saatleri anında çevrimdışı.
- **24 Saatlik Güneş Yörünge Grafiği**: Altın/mavi saat bantları, ay izi ve her 15 dakikada bir dokunsal geri bildirim sunan etkileşimli Canvas eğrisi.
- **2D Usturlab Pusulası**: Gün doğumu/batımı ışınları, kutupsal gök yayı, su terazisi ve çevrimdışı **WMM2025 jeomanyetik sapma** içeren 360° kadran.
- **Ay Efemerisi ve Evreleri**: Geometrik gölgeli ay diski, aydınlanma yüzdesi, ay yaşı, süper ay rozeti ve doğuş/batış azimutları.
- **574+ Dünya Şehri ve Özel İşaretler**: Çevrimdışı `world_cities.json` kataloğu, manuel koordinat işaretleri ve isteğe bağlı cihaz GPS desteği.
- **Yerel Android Güçleri**: Canlı geri sayımlı **Jetpack Glance** ana ekran widget'ı ve **Uygulama Kısayolları** (*Bugün Altın Saat*, *Güneş Pusulası*, *Gölge Hesap.*).
- **Veri Mülkiyeti**: Günlük eğrileri CSV olarak, tam yedeklemeleri JSON olarak dışa aktarın.

### SolarArc Pro (Gelişmiş Fotoğrafçılık ve Planlama Paketi)
- **Canlı CameraX AR Katmanı**: 24 saatlik güneş yolunu, ayı ve yön işaretlerini canlı kamera görüntüsü veya simüle edilmiş yıldızlı gökyüzü üzerine yansıtın.
- **Gölge ve Güneş Paneli Eğim İyileştirici**: Hassas gölge vektörlerini simüle edin, gündönümü/ekinoks karşılaştırması yapın ve yıllık/mevsimlik en uygun eğimi hesaplayın.
- **Güneş/Ay Hizalanma Planlayıcı + `.ICS` Dışa Aktarma**: Hedef azimutla hizalanan tarihleri 366 güne kadar tarayın ve `.ics` takvim etkinliği olarak dışa aktarın.
- **Özel Altın Saat ve Ay Uyarıları**: Konum başına ayarlanabilir öncelik süresiyle WorkManager tabanlı çevrimdışı hatırlatıcılar.

---

## Çift Gizlilik Mimarisi (`foss` ve `play`)

| Özellik | `foss` Sürümü (F-Droid / IzzyOnDroid / GitHub) | `play` Sürümü (Google Play) |
|---|---|---|
| Efemeris, Pusula, Şehirler ve Araçlar | %100 Çevrimdışı | %100 Çevrimdışı |
| `INTERNET` İzni | Yok (sıfır ağ erişimi) | Verildi (isteğe bağlı senkronizasyon için) |
| Analitik / İzleyiciler / Reklamlar | Sıfır | Sıfır |
| Google Play Services / Firebase | **Sıfır** (`src/foss/` içinde yalnızca yerel profil) | Şifreli Firestore yedeklemesi için isteğe bağlı Google veya E-posta girişi (yerleşik hesap silme ile) |

---

## Derleme ve Lisans

**JDK 17** ve **Android SDK 35** gerektirir. [Apache License 2.0](../../LICENSE) ile lisanslanmıştır.

```bash
./gradlew spotlessCheck detekt testFossDebugUnitTest
./gradlew assembleFossDebug
```
