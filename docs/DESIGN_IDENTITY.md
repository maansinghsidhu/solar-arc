# Design Identity — SolarArc (`io.appfactory.solararc`)

## 1. Visual Archetype
**Tactile Instrument & Darkroom Observatory** — *Celestial Observatory & Brass Astrolabe*.
SolarArc feels like an heirloom mechanical astrolabe fused with a precision optical field meter: crisp concentric degree ticks, luminous solar-gold orbital arcs, tabular coordinates, and deliberate spring haptics. Zero generic purple/pastel card-feed boilerplate.

## 2. Brand Mood
Focused, calm, nocturnal-ready field craft for landscape photographers, astrophotographers, hikers, and solar engineers. High-contrast readability both in pre-dawn dark fields (`Observatory Midnight`) and bright midday sun (`Parchment Star-Chart`).

## 3. Primary & Accent Palette (Light / Dark)
- **Dark Mode — Observatory Midnight (Default dark / studio aesthetic)**
  - `background`: `#0B1020` (Deep Midnight Indigo)
  - `surface`: `#11182C` | `surfaceVariant`: `#1A233D` | `surfaceContainerHigh`: `#202B48`
  - `primary`: `#F59E0B` (Molten Solar Gold) | `onPrimary`: `#1F1300`
  - `primaryContainer`: `#4A3000` | `onPrimaryContainer`: `#FDE68A`
  - `secondary`: `#FB7185` (Twilight Coral) | `onSecondary`: `#3B0714`
  - `secondaryContainer`: `#4C1121` | `onSecondaryContainer`: `#FECDD3`
  - `tertiary`: `#93C5FD` (Blue-Hour Zenith) | `onTertiary`: `#082F49`
  - `tertiaryContainer`: `#1E293B` | `onTertiaryContainer`: `#E2E8F0`
  - `onBackground` / `onSurface`: `#F1F5F9` | `onSurfaceVariant`: `#CBD5E1` | `outline`: `#334155`
- **Light Mode — Parchment Star-Chart**
  - `background`: `#FBF8F1` (Warm Star-Chart Parchment)
  - `surface`: `#F5EFE2` | `surfaceVariant`: `#EAE1CE` | `surfaceContainerHigh`: `#E2D7C0`
  - `primary`: `#B45309` (Burnished Astrolabe Amber) | `onPrimary`: `#FFFFFF`
  - `primaryContainer`: `#FEF3C7` | `onPrimaryContainer`: `#451A03`
  - `secondary`: `#BE123C` (Horizon Coral) | `onSecondary`: `#FFFFFF`
  - `secondaryContainer`: `#FFE4E6` | `onSecondaryContainer`: `#4C0519`
  - `tertiary`: `#1E40AF` (Twilight Cobalt) | `onTertiary`: `#FFFFFF`
  - `tertiaryContainer`: `#DBEAFE` | `onTertiaryContainer`: `#1E3A8A`
  - `onBackground` / `onSurface`: `#111827` | `onSurfaceVariant`: `#475569` | `outline`: `#CBD5E1`
- **Celestial Semantic Tokens (`SolarArcColors`)**
  - `solarGold` (`#F59E0B`), `goldenHourGlow` (`#FBBF24`), `blueHourBlue` (`#60A5FA`), `twilightCoral` (`#FB7185`), `lunarSilver` (`#94A3B8`)
- **Material You Dynamic Color**: Optional toggle in Settings (`dynamicColor = false` by default so the signature Observatory palette establishes immediate identity).

## 4. Typography Pairing
Bundled locally in `app/src/main/res/font/` (100% offline, zero runtime font downloads):
- **Display & Headings**: `Space Grotesk` (`space_grotesk_regular`, `medium`, `bold`) — geometric astronomical display character.
- **Body & Controls**: `IBM Plex Sans` (`ibm_plex_sans_regular`, `medium`, `semibold`, `bold`) — crisp technical legibility at small field sizes.
- **Tabular Coordinates & Countdowns**: `JetBrains Mono` (`jetbrains_mono_regular`, `medium`) with `fontFeatureSettings = "tnum"` for azimuths, altitudes, shadow lengths, and live Golden Hour countdowns without jitter.

## 5. Signature Micro-Interactions & Haptics
1. **24h Orbital Sun-Arc Canvas + Interactive Time-Scrub Slider**: Smooth `Canvas` plotting Golden Hour (`-4°..+6°`) and Blue Hour (`-6°..-4°`) elevation bands, horizon line, Sun orbital path, Moon curve, and glowing solar/lunar orbs. Scrubbing emits `HapticFeedbackType.TextHandleMove` ticks on 15-minute intervals and horizon transitions.
2. **2D Brass Astrolabe Compass Dial**: Rotating 360° degree bezel (`5°` minor / `30°` major ticks), plotted sunrise/sunset/moonrise/moonset bearing vectors, concentric altitude rings, and animated live or manual heading needle.
3. **Custom Shadow Sweep Diagram & Moon Phase Geometry Canvas**: Live vector shadow length/direction diagram and geometrically shaded lunar phase disk.

## 6. Native Android Superpowers
1. **Jetpack Glance Home Screen Widget (`SolarArcGlanceWidget`)**: Displays active location, next Golden/Blue Hour countdown, sunrise/sunset times, and solar arc progress with one-tap launch.
2. **Static App Shortcuts (`res/xml/shortcuts.xml`)**: Direct launcher shortcuts for **Golden Hour**, **Sun Compass**, and **Shadow & Tools**.
3. **WorkManager Offline Alerts (`SolarAlertWorker`)**: Configurable pre-Golden Hour / Moonrise local notifications without background network calls.
