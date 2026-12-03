# SolarArc (`io.appfactory.solararc`)

**100 % Offline-Ephemeriden für Sonne, Mond & Goldene Stunde, Live-Astrolabium-Kompass und Schattenrechner.**

> **Sprachen:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | **Deutsch** | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

SolarArc ist ein quelloffenes Offline-First-Android-Werkzeug für Landschaftsfotografen, Outdoor-Entdecker und Solarplaner. Jede Sonnen-, Mond-, Geomagnetik-, Schatten- und Ausrichtungsberechnung läuft lokal auf dem Gerät — mit **null Werbung, null Trackern und ohne Registrierungszwang**.

---

## Kernfunktionen

### Kostenlose Stufe (100 % Offline, Dauerhaft Kostenlos)
- **NOAA / Jean Meeus Ephemeriden (1900–2100)**: Sofortige Offline-Berechnung von Sonnenauf-/-untergang, Sonnenhöchststand, Goldener Stunde, Blauer Stunde sowie bürgerlicher, nautischer und astronomischer Dämmerung.
- **24-Stunden-Sonnenbogen-Regler**: Interaktive Compose-Canvas-Kurve mit Goldener-/Blauer-Stunde-Bändern, Mondbahn und haptischen 15-Minuten-Rastpunkten.
- **2D-Astrolabium-Kompass**: Drehbarer 360°-Kompass mit Auf-/Untergangspeilungen, Polarbogen, Wasserwaagen-Libelle und **WMM2025 geomagnetischer Deklination**.
- **Mondephemeriden & Mondphase**: Geometrisch schattierte Mondscheibe, Beleuchtungsgrad, Mondalter, Supermond-Hinweis und Mondauf-/-untergang.
- **574+ Weltstädte & Eigene Koordinaten-Pins**: Offline-Katalog `world_cities.json`, manuelle Koordinaten-Pins und optionales Geräte-GPS.
- **Native Android-Features**: **Jetpack-Glance-Widget** mit Live-Countdown sowie **App-Shortcuts** (*Goldene Stunde heute*, *Sonnenkompass*, *Schattenrechner*).
- **Offener Datenexport**: Tagesephemeriden als CSV und Komplett-Backups als JSON exportieren.

### SolarArc Pro (Erweiterte Foto- & Planungssuite)
- **Live-CameraX-AR-Himmelsbogen**: Projiziert 24h-Sonnenbahn, Mond und Kompassmarkierungen über die Live-Kamera oder den Sternenhimmel-Simulator.
- **Schattenlängen- & Solarmodul-Neigungsoptimierer**: Simuliert exakte Schattenvektoren, vergleicht Sonnenwenden/Äquinoktien und berechnet optimale Modulneigungen.
- **Sonnen-/Mond-Ausrichtungsplaner + `.ICS`-Export**: Durchsucht bis zu 366 Tage nach Zielpeilungen und exportiert Termine als `.ics`-Kalenderdateien.
- **Eigene Alarme**: Offline-WorkManager-Erinnerungen mit konfigurierbarer Vorlaufzeit pro Standort.

---

## Dual-Flavor-Datenschutzarchitektur (`foss` vs `play`)

| Funktion | `foss`-Variante (F-Droid / IzzyOnDroid / GitHub) | `play`-Variante (Google Play) |
|---|---|---|
| Ephemeriden, Kompass, Städte & Tools | 100 % Offline | 100 % Offline |
| `INTERNET`-Berechtigung | Keine (null Netzwerkzugriff) | Gewährt (für optionalen Cloud-Sync) |
| Analysen / Tracker / Werbung | Null | Null |
| Google Play Services / Firebase | **Null** (`src/foss/` nur lokales Profil) | Optionales Google-/E-Mail-Login für verschlüsselten Firestore-Sync inkl. Kontolöschung in der App |

---

## Kompilierung & Lizenz

Erfordert **JDK 17** und **Android SDK 35**. Lizenziert unter der [Apache License 2.0](../../LICENSE).

```bash
./gradlew spotlessCheck detekt testFossDebugUnitTest
./gradlew assembleFossDebug
```
