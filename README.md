![SolarArc Feature Graphic](fastlane/metadata/android/en-US/images/featureGraphic.png)

<!-- SCREENSHOTS:START -->
## Screenshots

| Screen 1 | Screen 2 | Screen 3 | Screen 4 |
| :---: | :---: | :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="210" alt="solar-arc screenshot 1" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="210" alt="solar-arc screenshot 2" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="210" alt="solar-arc screenshot 3" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="210" alt="solar-arc screenshot 4" /> |
<!-- SCREENSHOTS:END -->

# SolarArc (`io.appfactory.solararc`)

**100% offline sun, moon & golden-hour ephemeris, live astrolabe compass arc, and shadow calculator.**

[App Page](https://maansinghsidhu.github.io/northfield-software-ltd/apps/solar-arc.html) · [GitHub Releases](https://github.com/maansinghsidhu/solar-arc/releases)

> **Languages:** English | [Español](docs/i18n/README.es.md) | [Português (Brasil)](docs/i18n/README.pt-BR.md) | [Français](docs/i18n/README.fr.md) | [Deutsch](docs/i18n/README.de.md) | [Italiano](docs/i18n/README.it.md) | [日本語](docs/i18n/README.ja.md) | [한국어](docs/i18n/README.ko.md) | [简体中文](docs/i18n/README.zh-CN.md) | [हिन्दी](docs/i18n/README.hi.md) | [Bahasa Indonesia](docs/i18n/README.id.md) | [Türkçe](docs/i18n/README.tr.md) | [العربية](docs/i18n/README.ar.md)

SolarArc is an open-source, offline-first Android utility engineered for landscape photographers, outdoor explorers, and solar planners. Every solar, lunar, geomagnetic, shadow, and alignment calculation runs locally on-device with **zero ads, zero trackers, and zero mandatory sign-up walls**.

---

## Core Features

### Free Tier (100% Offline, Forever Free)
- **NOAA / Jean Meeus Ephemeris (1900–2100)**: Instant offline sunrise, sunset, solar noon, golden hour, blue hour, and civil/nautical/astronomical twilight timelines.
- **24-Hour Orbital Sun-Arc Scrubber**: Interactive custom Compose Canvas curve with golden/blue hour bands, moon trajectory, and haptic 15-minute scrubbing.
- **2D Astrolabe Compass Dial**: Rotating 360° degree bezel with sunrise/sunset bearing spokes, polar sky curve, spirit-level bubble, and offline **WMM2025 geomagnetic declination**.
- **Lunar Ephemeris & Phase Disk**: Geometrically shaded moon phase canvas, illumination percentage, lunar age, supermoon badge, and moonrise/moonset azimuths.
- **574+ World Cities & Custom Coordinate Pins**: Bundled offline `world_cities.json` catalog plus manual coordinate pins and optional device GPS (`LocationManager`).
- **Native Android Superpowers**:
  - **Jetpack Glance Home Screen Widget** showing live countdown to the next Golden or Blue Hour.
  - **Static App Shortcuts** (`Golden Hour Today`, `Sun Compass`, `Shadow Calc`).
- **Open Data Ownership**: Export daily ephemeris curves to CSV and full app backups to JSON.

### SolarArc Pro Tier (Advanced Photography & Planning Suite)
- **Live CameraX AR Sky-Arc Overlay**: Projects the 24h sun trajectory, moon, and compass markers over live camera preview or simulated starfield mode.
- **Shadow-Length & Solar-Panel Tilt Optimizer**: Simulates exact object shadow vector & seasonal solstice/equinox comparisons plus annual/seasonal solar-panel tilt & clear-sky yield.
- **Multi-Location Sun/Moon Alignment Planner + `.ICS` Export**: Scans up to 366 days for target bearing alignments (e.g., Manhattanhenge or mountain-peak sunrises) and exports RFC 5545 `.ics` calendar events.
- **Custom Golden-Hour / Moonrise Alerts**: Offline WorkManager reminders with configurable lead times per location.

---

## Dual-Flavor Privacy Architecture

| Feature | `foss` Flavor (F-Droid / IzzyOnDroid / GitHub) | `play` Flavor (Google Play) |
|---|---|---|
| Core Ephemeris, Compass, Cities, Shadow & Pro Tools | 100% Offline | 100% Offline |
| `INTERNET` Permission | None (Zero network capability) | Granted (for optional cloud sync) |
| Analytics / Trackers / Ads | Zero | Zero |
| Google Play Services / Firebase | **Zero** (`src/foss/` local profile only) | Optional Google Sign-In or Email/Password account for encrypted cloud backup sync to an isolated Firestore database (with full in-app Delete Account support) |
| Reproducible Build Metadata | `dependenciesInfo` excluded | Standard Play AAB ready |

---

## Build From Source

Requires **JDK 17** and **Android SDK 35**.

```bash
# Run formatting, Detekt, and unit/Robolectric tests
./gradlew spotlessCheck detekt testFossDebugUnitTest

# Build FOSS debug or release APK
./gradlew assembleFossDebug
./gradlew assembleFossRelease
```

## Documentation & Legal

- [Privacy Policy](docs/PRIVACY_POLICY.md)
- [Terms of Service](docs/TERMS_OF_SERVICE.md)

## License

Licensed under the [Apache License, Version 2.0](LICENSE).
