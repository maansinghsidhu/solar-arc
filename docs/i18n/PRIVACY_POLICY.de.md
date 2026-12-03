# Datenschutzerklärung — SolarArc

**Stand:** 2. Dezember 2026 · **Paket-ID:** `io.appfactory.solararc` · **Kontakt:** support@appfactory.io

> **Sprachen:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | **Deutsch** | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

---

## Überblick
SolarArc folgt einer strikten **Privacy-First- und Offline-First-Architektur**. Deine Fotostandorte, Aufnahmepläne und astronomischen Zeitpläne gehören allein dir.

## 1. FOSS-Edition (F-Droid / IzzyOnDroid / GitHub Releases)
- **Kein Internetzugriff:** Die FOSS-Version deklariert **keinerlei `INTERNET`-Berechtigung** im Android-Manifest.
- **100 % lokale Verarbeitung:** Alle Sonnen- und Mondberechnungen (Jean Meeus & NOAA 1900–2100), Kompasspeilungen, Schattenformeln und Städtedatenbanken laufen vollständig auf deinem Gerät.
- **Keine Datenerhebung:** Null Telemetrie, null Analyse, null Tracker.

## 2. Google-Play-Edition
- **Volle Offline-Nutzung:** Alle astronomischen Rechner und Offline-Datenbanken funktionieren ohne Konto komplett offline.
- **Optionaler Cloud-Sync:** Eine Anmeldung per Google oder E-Mail/Passwort ist optional für verschlüsselte Backups in isolierten Firebase-Auth-/Firestore-Instanzen. Wir verkaufen oder teilen niemals Daten.
- **Datenkontrolle & Kontolöschung:** Exportiere jederzeit als CSV/JSON oder lösche dein Konto samt Cloud-Daten dauerhaft unter **Einstellungen -> Konto -> Konto löschen**.

## 3. Berechtigungen erklärt
- **`ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` (Optional):** Wird nur lokal auf dem Gerät zur Standortbestimmung verwendet.
- **`CAMERA` (Optional, Pro):** Dient ausschließlich dem lokalen Live-AR-Overlay über CameraX ohne Aufzeichnung oder Upload.
- **`POST_NOTIFICATIONS` (Optional):** Dient WorkManager für lokale Erinnerungen an Goldene Stunde, Blaue Stunde und Mondaufgang.

## 4. Kontakt
Bei Datenschutzfragen erstelle bitte ein Issue auf [GitHub](https://github.com/maansinghsidhu/solar-arc/issues) oder schreibe an support@appfactory.io.
