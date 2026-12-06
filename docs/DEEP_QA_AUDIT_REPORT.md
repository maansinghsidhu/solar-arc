# SolarArc — Deep QA Button, Feature & 13-Language Visual Audit Report

**Repository**: `maansinghsidhu/solar-arc`  
**Branch**: `feat/deep-qa-button-i18n-audit`  
**Audit Date**: 2026-12-06  
**Verified CI Run**: [2-Stage Android KVM & Maestro CI #47661824881](https://github.com/maansinghsidhu/solar-arc/actions/runs/47661824881) (Stage 1 & Stage 2 KVM API 33 Emulator E2E passed; 36 button screenshots + 26 i18n screenshots inspected)

---

## 1. Executive Summary

A full end-to-end functional and visual audit was performed on **SolarArc** across all UI surfaces, all 65 interactive controls documented in [BUTTON_AUDIT_MATRIX.md](./BUTTON_AUDIT_MATRIX.md), and all **13 supported languages** (`en`, `es`, `pt-BR`, `fr`, `de`, `it`, `ja`, `ko`, `zh-CN`, `hi`, `id`, `tr`, `ar`) on a real KVM Android API 33 emulator.

All Stage 1 static/unit checks (`spotlessCheck`, `detekt`, `lintFossDebug`, `testFossDebugUnitTest`, `testPlayDebugUnitTest`) and Stage 2 checks (`assembleFossRelease`, `assemblePlayRelease` with R8, FOSS DEX/permission purity audit, 4 Maestro E2E flows, and 13-locale emulator sweep with logcat crash guard) passed.

---

## 2. Root-Cause Bugs Found & Fixed During Audit

### 2.1 City Search `OutlinedTextField` Keystroke Race (`LocationPickerSheet.kt`, `ObservatoryViewModel.kt`, `AppRoot.kt`)
- **Symptom**: During Maestro flow `01-today-and-locations` (and fast IME typing), typing `"Tokyo"` into `input_city_search` dropped leading characters and left `"o"`, failing to surface `Tokyo, JP`.
- **Root Cause**: `OutlinedTextField` read `value = searchQuery` directly from `ObservatoryViewModel.uiState`, which was coupled to `worldCityCatalog.search(...)` on `Dispatchers.Default`. Keystrokes arriving before the background emission completed overwrote earlier characters.
- **Fix**:
  - Separated synchronous `cityQuery` from background `citySearchResultsFlow` in `ObservatoryViewModel.kt`.
  - Added synchronous `rememberSaveable` `localQuery` state in `LocationPickerSheet.kt` driving `OutlinedTextField` immediately while streaming query updates to the ViewModel.
  - Cleared search query on sheet dismiss in `AppRoot.kt`.

### 2.2 Maestro Button Screenshot Collection (`.maestro/*.yaml`, `.github/scripts/run-maestro.sh`)
- **Symptom**: CI run `47657161422` reported `Button screenshots count: 0` because `takeScreenshot: "maestro-artifacts/buttons/..."` subpaths were not collected from Maestro's output directory.
- **Fix**: Standardized `.maestro/*.yaml` to flat screenshot names (`01_today_launch` .. `36_settings_reverted_free`), updated `run-maestro.sh` to collect `[0-9][0-9]_*.png` across `.`, `.maestro`, `maestro-artifacts/debug`, and `$HOME/.maestro` into `maestro-artifacts/buttons/`, and added a non-zero screenshot count guard.

### 2.3 German (`de`) & Indonesian (`id`) Settings & Navigation Truncation (`SettingsScreen.kt`, `values-de/strings.xml`)
- **Symptom**: Visual inspection of `de_02_settings.png` and `id_02_settings.png` revealed `"Observatorium"` truncated to `"Observator..."` in the 3-column theme selector, `"Datei wiederherstellen"` truncated to `"Datei wiederherst..."`, and `"Einstellungen"` truncated to `"Einstellung..."` in the bottom navigation bar.
- **Fix**:
  - Replaced wide-padded `FilterChip` items in `DisplaySettingsCard` with compact `Surface` pills (`padding(horizontal = 6.dp, vertical = 8.dp)`), giving `"Observatorium"` full unclipped fit in both German and Indonesian.
  - Added tighter `contentPadding` on `FossOfflineAccountContent` buttons and updated `values-de/strings.xml` (`nav_settings` -> `"Optionen"`, `settings_btn_restore_file` -> `"Wiederherstellen"`).

### 2.4 Arabic (`ar`) RTL Chart Scrubber & Signed Angle BiDi Alignment (`TodayObservatoryScreen.kt`, `Type.kt`)
- **Symptom**: Visual inspection of `ar_01_today.png` revealed two RTL issues:
  1. The time scrubber `Slider` flipped right-to-left while `SolarArcOrbitCanvas` plotted `00..24` left-to-right, desynchronizing the scrubber thumb from the solar dot on the curve.
  2. Negative solar elevation and axis labels rendered with trailing minus signs (`12.4°-`, `30°-`) and reversed AM/PM ordering (`AM 6:07`).
- **Fix**:
  - Wrapped `SolarArcOrbitCanvas` and its synchronized `Slider` inside `CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr)` so the scrubber thumb always aligns vertically with the sun dot on the `00..24` arc.
  - Added `textDirection = TextDirection.Ltr` to `TabularMetricStyle` (`Type.kt`) and numeric/angle/time cells (`ObservatoryHeader` coordinates, `MetricCell`, `TimelineRow`) so `-3.2°`, `-30°`, `116.2° ESE`, and `6:57 AM` render cleanly in RTL.

### 2.5 `About SolarArc` Row Truncation (`SettingsScreen.kt`)
- **Symptom**: Visual inspection of `35_settings_dev_preview.png` and `36_settings_reverted_free.png` showed `"Feedback"` truncated to `"Feed..."` in the 3-column `Row` inside `AboutAndGrowthCard`.
- **Fix**: Replaced the fixed 3-column `Row` with a responsive `FlowRow` and `PaddingValues(horizontal = 12.dp, vertical = 8.dp)` so `Rate`, `Share`, and `Feedback` render without ellipsis in English and wrap cleanly in verbose locales (`es`, `pt-BR`, `tr`).

### 2.6 Prior Audit Fixes on Branch (`2969755`)
- Localized Shoot Plan titles/summaries and Pro entitlement error messages (`ProRepositories.kt`, `AppContainer.kt`, `ToolsViewModel.kt`).
- Localized custom/GPS pin subtitles (`LocationRepository.kt`, `ObservatoryViewModel.kt`).
- Fixed Italian privacy button translation (`values-it/strings.xml`).
- Added decimal-comma normalization across numeric inputs (`ToolsStudioScreen.kt`, `ToolsViewModel.kt`, `LocationPickerSheet.kt`).
- Converted `ToolsSubTabRow` to `FlowRow` and allowed 2-line metric headers in `OrbitMetricsFooter`.
- Added `testTagsAsResourceId = true` and deterministic `testTag` coverage across all screens and dialogs.

---

## 3. Maestro E2E Flow & Button Screenshot Verification (36/36 Inspected)

| Flow | Screenshots Inspected | Verified Controls & Behaviors | Result |
|---|---|---|---|
| `01-today-and-locations.yaml` | `01_today_launch` .. `11_locations_tokyo_active` (11) | Today launch, DatePicker dialog + selection, Next Day + `Jump to Now` + `LIVE`, Twilights & Lunar cards, Locations sheet, Custom Pin (`Cascade Peak`), World city search (`Tokyo, JP`) & activation | Passed |
| `02-compass-and-ar.yaml` | `12_compass_dial` .. `16_compass_back_to_dial` (5) | 2D Astrolabe dial, AR Sky-Arc Free lock card, `Enable Pro Preview Free` unlock, `Starfield` <-> `Live Cam` toggle, return to 2D Astrolabe | Passed |
| `03-tools-studio-full.yaml` | `17_tools_free_locked` .. `22_tools_alert_scheduled` (6) | Tools Free lock state, Pro unlock + Solar-Panel Tilt Optimizer, `10`m height shadow & seasonal noon table, Alignment Planner (`East 90°`, `Both`, `Equinox Bridge`, 36 windows saved), `.ICS` Android Share sheet, Custom Alert (`Sunrise`, `30m lead`) scheduled | Passed |
| `04-settings-vault-and-subscription.yaml` | `23_settings_top` .. `36_settings_reverted_free` (14) | Settings cards, Subscription Free <-> Pro Preview flow, Language Picker dialog (13 locales + System Default), Parchment Light & Observatory Dark theme switches, Manual Declination slider, Daily CSV share sheet, Clear Cache dialog, Privacy / Terms / OSS Licenses dialogs, Developer Preview Free downgrade | Passed |

---

## 4. 13-Language Real Emulator Visual Inspection (26/26 Inspected)

| Locale | Language | Screenshots (`01_today`, `02_settings`) | Layout, Translation & Crash Audit |
|---|---|---|---|
| `en` | English | `en_01_today.png`, `en_02_settings.png` | Clean, zero clipping, zero crashes |
| `es` | Español | `es_01_today.png`, `es_02_settings.png` | Clean, zero clipping, zero crashes |
| `pt-BR` | Português (Brasil) | `pt-BR_01_today.png`, `pt-BR_02_settings.png` | Clean, zero clipping, zero crashes |
| `fr` | Français | `fr_01_today.png`, `fr_02_settings.png` | Clean, zero clipping, zero crashes |
| `de` | Deutsch | `de_01_today.png`, `de_02_settings.png` | Verified unclipped `Wiederherstellen`, `Observatorium`, `Optionen` |
| `it` | Italiano | `it_01_today.png`, `it_02_settings.png` | Clean (`Impostazioni` & `Osservatorio` unclipped), zero crashes |
| `ja` | 日本語 | `ja_01_today.png`, `ja_02_settings.png` | Clean, zero clipping, zero crashes |
| `ko` | 한국어 | `ko_01_today.png`, `ko_02_settings.png` | Clean, zero clipping, zero crashes |
| `zh-CN` | 简体中文 | `zh-CN_01_today.png`, `zh-CN_02_settings.png` | Clean, zero clipping, zero crashes |
| `hi` | हिन्दी | `hi_01_today.png`, `hi_02_settings.png` | Clean, zero clipping, zero crashes |
| `id` | Bahasa Indonesia | `id_01_today.png`, `id_02_settings.png` | Verified unclipped `Observatorium`, zero crashes |
| `tr` | Türkçe | `tr_01_today.png`, `tr_02_settings.png` | Clean, zero clipping, zero crashes |
| `ar` | العربية (RTL) | `ar_01_today.png`, `ar_02_settings.png` | Verified RTL mirroring, synchronized chart+scrubber thumb, LTR `-3.2°` / `-30°` / `6:57 AM` |

---

## 5. Final Verification Status
- **FOSS Binary Purity**: Verified zero Firebase / GMS / Billing SDK classes in DEX and zero `android.permission.INTERNET` in `fossRelease` manifest.
- **R8 Release Builds**: Both `assembleFossRelease` and `assemblePlayRelease` verified green.
- **No Unresolved Blockers**: All visual, RTL, i18n, and functional issues discovered during the audit are resolved.
