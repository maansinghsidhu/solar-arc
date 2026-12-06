# SolarArc — Complete Button, Feature & Screen Audit Matrix

**App**: SolarArc (`io.appfactory.solararc` FOSS / `com.solararc` Play)  
**Audit Date**: 2026-12-06  
**Scope**: All UI screens, navigation tabs, dialogs, bottom sheets, toggles, sliders, chips, Free vs Pro Preview controls, and native Android superpowers.

---

## 1. Global Navigation & Native Android Superpowers

| # | Screen / Surface | Control / Element | `testTag` / Identifier | Expected Real Function | Code Status |
|---|---|---|---|---|---|
| 1 | Bottom Nav | Today Tab | `tab_today` | Switches to Today Observatory screen | Verified |
| 2 | Bottom Nav | Compass Tab | `tab_compass` | Switches to Compass & AR Sky-Arc screen | Verified |
| 3 | Bottom Nav | Tools Tab | `tab_tools` | Switches to Pro Tools Studio screen | Verified |
| 4 | Bottom Nav | Settings Tab | `tab_settings` | Switches to Settings & Vault screen | Verified |
| 5 | App Shortcuts | Golden Hour / Sun Compass / Shadow Calc | `shortcuts.xml` + `MainActivity` | Launches directly into Today, Compass, or Tools tab via Intent action | Verified |
| 6 | Home Widget | Glance AppWidget | `SolarArcGlanceWidget` | Displays live next Golden/Blue Hour countdown, sunrise/sunset, daylight progress; tap opens app | Verified |
| 7 | Offline Alerts | WorkManager Worker | `SolarAlertWorker` / `SolarAlertScheduler` | Computes next trigger via `AlertTriggerCalculator`, schedules `OneTimeWorkRequest`, posts notification, updates widget | Verified |

---

## 2. Today Observatory (`TodayObservatoryScreen.kt`)

| # | Control / Element | `testTag` | Expected Real Function | Code Status |
|---|---|---|---|---|
| 8 | Location Selector Chip | `btn_open_locations` | Opens `LocationPickerSheet` modal bottom sheet | Verified |
| 9 | Previous Day Button | `btn_prev_day` | Decrements `selectedDate` by 1 day, recomputes solar/lunar ephemeris, sets `isLiveNow = false` | Verified |
| 10 | Date Picker Chip | `btn_date_picker` | Opens `SolarDatePickerDialog` | Verified (added `testTag`) |
| 11 | Date Picker Confirm | `btn_date_confirm` | Applies selected UTC date to `ObservatoryViewModel` | Verified (added `testTag` + `testTagsAsResourceId`) |
| 12 | Date Picker Cancel | `btn_date_cancel` | Closes `SolarDatePickerDialog` without changing date | Verified (added `testTag`) |
| 13 | Next Day Button | `btn_next_day` | Increments `selectedDate` by 1 day, recomputes solar/lunar ephemeris, sets `isLiveNow = false` | Verified |
| 14 | Time Scrubber Slider | `slider_time_scrub` | Scrubs 0..1439 min of day, updates solar/lunar arc marker, azimuth, altitude, and triggers 15-min haptic detents | Verified |
| 15 | Live / Jump to Now Button | `btn_jump_now` | Resets `selectedDate` and `scrubMinuteOfDay` to active location's current time and enables `LIVE` mode | Verified |

---

## 3. Location Picker Sheet (`LocationPickerSheet.kt`)

| # | Control / Element | `testTag` | Expected Real Function | Code Status |
|---|---|---|---|---|
| 16 | World City Search Field | `input_city_search` | Filters 574+ bundled `WorldCityCatalog` entries via `ObservatoryViewModel.updateCitySearch` | Verified |
| 17 | Device GPS Button | `btn_use_gps` | Requests location permission (or reads `LocationManager`), pins nearest city/GPS coords, sets active, updates widget | Fixed (localized GPS subtitle) |
| 18 | Custom Pin Button | `btn_add_custom_pin` | Opens `CustomPinDialog` | Verified |
| 19 | Custom Pin Name / Lat / Lon | `input_pin_name`, `input_pin_lat`, `input_pin_lon` | Validates lat `[-90, 90]` & lon `[-180, 180]` (supports `.` and `,` decimals) | Fixed (comma decimal + localized subtitle + `testTag`s) |
| 20 | Save Custom Pin Button | `btn_save_custom_pin` | Saves custom coordinate pin to Room DB, sets active, updates widget, dismisses sheet | Verified (added `testTag` + `testTagsAsResourceId`) |
| 21 | Cancel Custom Pin Button | `btn_cancel_custom_pin` | Dismisses `CustomPinDialog` | Verified (added `testTag`) |
| 22 | Saved Pin Row | `saved_loc_<id>` | Activates saved pin in Room DB, updates ephemeris & widget, dismisses sheet | Verified |
| 23 | Delete Saved Pin Button | `btn_delete_pin_<id>` | Deletes non-active saved pin when > 1 pin exists | Verified (added `testTag`) |
| 24 | World City Row | `city_row_<id>` | Pins selected world city to Room DB, sets active, updates widget, dismisses sheet | Verified |

---

## 4. Compass & AR Sky-Arc (`CompassAndArScreen.kt`)

| # | Control / Element | `testTag` | Expected Real Function | Code Status |
|---|---|---|---|---|
| 25 | 2D Astrolabe Chip | `btn_mode_dial` | Switches viewport to `AstrolabeCompassDial` with live/scrubbed sun & moon bearings + spirit bubble | Verified |
| 26 | AR Sky-Arc Chip | `btn_mode_ar` | Switches viewport to `ArSkyViewportCard` (Pro) or `ProArLockCard` (Free) | Verified |
| 27 | Compass Time Scrub Slider | `slider_compass_time` | Scrubs solar/lunar position on 2D astrolabe dial | Verified (added `testTag`) |
| 28 | Unlock AR Pro Button (Free) | `btn_unlock_ar_pro` | Activates `AppTier.PRO` local preview immediately and unlocks AR Sky-Arc | Verified |
| 29 | Camera / Starfield Toggle (Pro) | `btn_ar_camera_toggle` | Requests `CAMERA` permission or toggles between CameraX Live AR and Starfield Sky Simulator | Verified (added `testTag`) |
| 30 | Manual Azimuth Slider | `slider_sim_heading` | Adjusts simulated magnetic azimuth `0..359°`, recomputes True North using WMM2025 declination | Verified |
| 31 | Camera Pitch Tilt Slider (AR Pro) | `slider_ar_pitch` | Adjusts simulated camera pitch `-20..75°` on AR sky projection | Verified (added `testTag`) |

---

## 5. Tools Studio (`ToolsStudioScreen.kt`)

| # | Control / Element | `testTag` | Expected Real Function | Code Status |
|---|---|---|---|---|
| 32 | Shadow & Tilt Subtab | `subtab_shadow_panel` | Opens Object Shadow Simulator, Solar-Panel Optimizer (Pro), Seasonal Noon Shadows (Pro) | Fixed (`FlowRow` prevents clipping) |
| 33 | Alignments Subtab | `subtab_alignment` | Opens Sun & Moon Alignment Planner & Saved Shoot Plans | Fixed (`FlowRow` prevents clipping) |
| 34 | Alerts Subtab | `subtab_alerts` | Opens Custom Golden Hour & Moonrise Alert Rule configurator & active rules | Fixed (`FlowRow` prevents clipping) |
| 35 | Unlock Pro Preview Banner CTA | `btn_tools_enable_pro` | Unlocks `AppTier.PRO` preview across all Tools subtabs | Verified |
| 36 | Object Height Input | `input_object_height` | Parses positive height (m/ft, `.` or `,`) and recalculates shadow length & seasonal table | Fixed (decimal comma support) |
| 37 | Evaluation Time Slider | `slider_shadow_time` | Scrubs 0..1439 min and updates shadow vector canvas, length, and bearing | Verified |
| 38 | Shoot Name Input | `input_shoot_name` | Sets title for alignment shoot plan and `.ICS` export | Verified (added `testTag`) |
| 39 | Target Azimuth Input | `input_target_azimuth` | Validates `[0, 360)` bearing (supports `.` and `,` decimals) | Fixed (decimal comma support) |
| 40 | Azimuth Preset Chips (90° / 270° / 299°) | `chip_preset_east`, `chip_preset_west`, `chip_preset_nyc` | Populates `targetAzimuthInput` with preset bearing | Verified (added `testTag`) |
| 41 | Celestial Body Chips (Sun / Moon / Both) | `chip_body_sun`, `chip_body_moon`, `chip_body_both` | Filters alignment search to Sun, Moon, or Both | Verified (added `testTag`) |
| 42 | Find & Save Button | `btn_find_alignments` | Searches 180-day celestial alignments, persists `ShootPlan` in Room DB with localized summary | Fixed (localized plan title & summary) |
| 43 | Export .ICS Button | `btn_export_ics` | Generates RFC 5545 `.ics` file via `FileProvider` and opens Android share chooser | Verified |
| 44 | Saved Plan Export / Delete | `btn_export_plan_ics_<id>`, `btn_delete_plan_<id>` | Exports saved plan `.ics` or deletes saved `ShootPlan` from Room DB | Verified (added `testTag`s) |
| 45 | Alert Event Chips (6 events) | `chip_alert_event_<event>` | Selects target solar/lunar event type | Verified (added `testTag`s) |
| 46 | Alert Lead Time Chips (10/20/30/45m) | `chip_alert_lead_<mins>` | Selects lead time in minutes | Verified (added `testTag`s) |
| 47 | Schedule Alert Rule Button | `btn_save_alert` | Requests `POST_NOTIFICATIONS` (API 33+) if needed, persists rule in Room DB, schedules `SolarAlertWorker` | Verified |
| 48 | Alert Rule Enable Switch | `switch_alert_<id>` | Toggles rule active state in Room DB and resyncs WorkManager | Verified (added `testTag`) |
| 49 | Alert Rule Delete Button | `btn_delete_alert_<id>` | Removes alert rule from Room DB and resyncs WorkManager | Verified (added `testTag`) |

---

## 6. Settings, Legal, Auth & Subscription (`SettingsScreen.kt`, `SubscriptionScreen.kt`, `LanguagePickerCard.kt`, `AccountDialogs.kt`, `LegalDocumentType.kt`, `AuthScreen.kt`)

| # | Screen / Dialog | Control / Element | `testTag` | Expected Real Function | Code Status |
|---|---|---|---|---|---|
| 50 | Settings (FOSS) | Local Backup / Restore File | `btn_foss_local_backup`, `btn_foss_restore_file` | Exports JSON backup via share sheet or opens document picker to restore JSON | Verified (added `testTag`s) |
| 51 | Settings (Play) | Sign In / Sync / Restore / Logout / Delete | `btn_open_auth`, `btn_sync_now`, `btn_restore_cloud`, `btn_logout`, `btn_delete_account` | Opens `AuthScreen`, syncs/restores Firestore backup, 2-step + reauth account deletion | Verified |
| 52 | Settings | Manage Plan & Pricing | `btn_open_subscription` | Opens full-screen `SubscriptionScreen` | Verified |
| 53 | Settings | Language Selector Card | `card_language_selector` | Opens `LanguagePickerDialog` with System Default + 13 languages | Verified |
| 54 | Language Dialog | Language Radio Options & Cancel | `lang_option_<tag>`, `btn_lang_cancel` | Applies per-app locale via `AppLocaleManager.setApplicationLocale` or cancels | Verified (added `testTag`s + `testTagsAsResourceId`) |
| 55 | Settings | Theme Mode Chips | `chip_theme_system`, `chip_theme_dark`, `chip_theme_light` | Persists `ThemeMode` in DataStore and updates live theme | Verified (added `testTag`s) |
| 56 | Settings | Dynamic Color / Metric / 24h / Haptics Switches | `switch_dynamic_color`, `switch_metric_units`, `switch_24h_time`, `switch_haptics` | Persists display & unit preferences in DataStore and updates UI immediately | Verified |
| 57 | Settings | Simulated Compass / Auto WMM2025 Switches | `switch_sim_compass`, `switch_auto_decl` | Toggles sensor simulation / WMM2025 auto declination | Verified |
| 58 | Settings | Manual Declination / AR FOV Sliders | `slider_manual_decl`, `slider_ar_fov` | Updates manual magnetic declination offset and AR horizontal FOV | Verified (added `testTag`s) |
| 59 | Settings | Daily CSV / JSON Backup / Restore JSON | `btn_export_csv`, `btn_export_json`, `btn_restore_json` | Exports daily CSV or full JSON backup, or opens SAF JSON restore picker | Verified (added `testTag`) |
| 60 | Settings | Clear Cache + Confirm Dialog | `btn_clear_cache`, `btn_confirm_clear_cache`, `btn_cancel_clear_cache` | Opens confirmation dialog and clears `cacheDir/exports` | Verified (added `testTagsAsResourceId`) |
| 61 | Settings | Privacy Policy / Terms / OSS Licenses / Online Privacy | `btn_privacy_policy`, `btn_terms_of_service`, `btn_oss_licenses`, `btn_settings_privacy_web` | Opens `LegalDocumentDialog` (`btn_legal_close`, `btn_privacy_web_link`) or external browser | Verified |
| 62 | Settings | Rate / Share / Feedback | `btn_rate_app`, `btn_share_app`, `btn_feedback` | Opens store/GitHub rating URL, Android share sheet, or GitHub Issues | Verified |
| 63 | Settings | Developer & Tier Preview Accordion + Switch | `section_developer_preview`, `switch_pro_preview` | Expands card and toggles Free ↔ Pro Preview in DataStore | Verified |
| 64 | Subscription | Back / Plan Cards / Primary CTA / Restore / Manage / Legal | `btn_sub_back`, `plan_card_*`, `btn_sub_primary_cta`, `btn_restore_purchases`, `btn_manage_subscription`, `btn_sub_privacy`, `btn_sub_terms` | Selects plan, toggles Pro Preview, refreshes entitlements, opens Play Subscriptions or Legal dialogs | Verified (added `testTag`s) |
| 65 | Auth (Play) | Back / Google / SignIn-SignUp Tabs / Email / Password / Forgot / Submit / Offline | `btn_auth_back`, `btn_google_signin`, `tab_auth_*`, `input_auth_*`, `btn_toggle_password`, `btn_forgot_password`, `btn_email_auth_submit`, `btn_continue_offline` | Authenticates via Credential Manager / Firebase Auth (or Local Preview fallback) | Verified |

---

## Summary of Fixes Applied During Audit
1. **Localized Shoot Plan Title & Match Summary (`ProRepositories.kt`, `AppContainer.kt`, `ToolsViewModel.kt`)**: Eliminated hardcoded `"Target Alignment"`, `"No window found in ...d range"`, `"N windows · Next ..."`, and English `ProEntitlementRequiredException` error text so all 13 locales render native strings.
2. **Localized Custom & GPS Pin Subtitles (`LocationRepository.kt`, `ObservatoryViewModel.kt`)**: Replaced hardcoded `"Custom Coordinate Pin"` with localized `R.string.loc_subtitle_custom` and `R.string.loc_subtitle_gps`.
3. **Italian Privacy Button Translation (`values-it/strings.xml`)**: Fixed untranslated `"Privacy Policy"` -> `"Informativa sulla Privacy"`.
4. **Decimal Comma Input Support (`ToolsStudioScreen.kt`, `ToolsViewModel.kt`, `LocationPickerSheet.kt`)**: Normalized `,` to `.` in numeric parsers so locales using decimal commas (`de`, `fr`, `es`, `it`, `pt-BR`, `tr`, `id`) never fail validation.
5. **Prevented Label Clipping (`ToolsStudioScreen.kt`, `TodayObservatoryScreen.kt`)**: Changed `ToolsSubTabRow` from equal-width `Row` to `FlowRow` and allowed `maxLines = 2` on `OrbitMetricsFooter` labels so long translations (`de`, `fr`, `es`, `id`, `tr`) render cleanly without truncation.
6. **Dialog `testTagsAsResourceId` & Full `testTag` Coverage**: Added `testTagsAsResourceId = true` on all `AlertDialog` / `DatePickerDialog` windows and `testTag`s on every interactive button/control for 100% deterministic E2E testing across all 13 languages.
