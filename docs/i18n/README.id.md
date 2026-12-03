# SolarArc (`io.appfactory.solararc`)

**Efemeris matahari, bulan & golden hour 100% offline, kompas astrolab langsung, dan kalkulator bayangan.**

> **Bahasa:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | **Bahasa Indonesia** | [Türkçe](README.tr.md) | [العربية](README.ar.md)

SolarArc adalah utilitas Android sumber terbuka yang mengutamakan kerja offline untuk fotografer lanskap, penjelajah alam, dan perencana surya. Seluruh perhitungan matahari, bulan, geomagnetik, bayangan, dan keselarasan berjalan lokal di perangkat dengan **tanpa iklan, tanpa pelacak, dan tanpa kewajiban masuk akun**.

---

## Fitur Utama

### Tingkat Gratis (100% Offline, Gratis Selamanya)
- **Efemeris NOAA / Jean Meeus (1900–2100)**: Matahari terbit, terbenam, tengah hari surya, golden hour, blue hour, serta senja sipil, bahari, dan astronomis secara instan offline.
- **Grafik Orbit Surya 24 Jam**: Kurva Canvas interaktif dengan pita golden/blue hour, lintasan bulan, dan detak haptik setiap 15 menit.
- **Kompas Astrolab 2D**: Dial 360° dengan sinar terbit/terbenam, busur langit kutub, waterpas gelembung, dan **deklinasi geomagnetik WMM2025** offline.
- **Efemeris & Fase Bulan**: Cakram bulan berbayang geometris, persentase iluminasi, umur bulan, lencana supermoon, dan azimut terbit/terbenam.
- **574+ Kota Dunia & Pin Kustom**: Katalog `world_cities.json` offline, pin koordinat manual, dan GPS perangkat opsional.
- **Kemampuan Asli Android**: Widget beranda **Jetpack Glance** dengan hitung mundur langsung dan **Pintasan Aplikasi** (*Golden Hour Hari Ini*, *Kompas Surya*, *Kalk. Bayangan*).
- **Kepemilikan Data**: Ekspor kurva harian ke CSV dan cadangan penuh ke JSON.

### SolarArc Pro (Paket Fotografi & Perencanaan Lanjutan)
- **Hamparan AR CameraX Langsung**: Proyeksikan lintasan matahari 24 jam, bulan, dan penanda arah mata angin di atas kamera langsung atau langit berbintang simulasi.
- **Pengoptimal Bayangan & Kemiringan Panel Surya**: Simulasikan vektor bayangan presisi, bandingkan titik balik/ekuinoks, dan hitung kemiringan optimal tahunan maupun musiman.
- **Perencana Keselarasan Matahari/Bulan + Ekspor `.ICS`**: Pindai hingga 366 hari untuk tanggal keselarasan dengan azimut target dan ekspor acara kalender `.ics`.
- **Peringatan Kustom Golden Hour & Bulan**: Pengingat offline berbasis WorkManager dengan waktu tunggu per lokasi yang dapat diatur.

---

## Arsitektur Privasi Ganda (`foss` vs `play`)

| Fitur | Varian `foss` (F-Droid / IzzyOnDroid / GitHub) | Varian `play` (Google Play) |
|---|---|---|
| Efemeris, Kompas, Kota & Alat | 100% Offline | 100% Offline |
| Izin `INTERNET` | Tidak ada (nol akses jaringan) | Diberikan (untuk sinkronisasi opsional) |
| Analitik / Pelacak / Iklan | Nol | Nol |
| Google Play Services / Firebase | **Nol** (hanya profil lokal di `src/foss/`) | Masuk Google atau Email opsional untuk cadangan Firestore terenkripsi (dengan hapus akun bawaan) |

---

## Kompilasi & Lisensi

Memerlukan **JDK 17** dan **Android SDK 35**. Berlisensi di bawah [Apache License 2.0](../../LICENSE).

```bash
./gradlew spotlessCheck detekt testFossDebugUnitTest
./gradlew assembleFossDebug
```
