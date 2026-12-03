# Informativa sulla Privacy — SolarArc

**Data di entrata in vigore:** 2 dicembre 2026 · **ID pacchetto:** `io.appfactory.solararc` · **Contatto:** support@appfactory.io

> **Lingue:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | **Italiano** | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

---

## Panoramica
SolarArc è progettato con una rigorosa architettura **privacy-first e offline-first**. Le tue località fotografiche, i piani di scatto e gli orari astronomici appartengono esclusivamente a te.

## 1. Edizione FOSS (F-Droid / IzzyOnDroid / GitHub Releases)
- **Zero accesso a Internet:** La build FOSS dichiara **zero permessi `INTERNET`** nel manifest Android.
- **Elaborazione locale al 100%:** Tutti i calcoli solari e lunari (Jean Meeus e NOAA 1900–2100), i rilevamenti della bussola, le formule delle ombre e i database delle città girano interamente sul tuo dispositivo.
- **Zero raccolta dati:** Zero telemetria, zero analisi, zero tracciatori.

## 2. Edizione Google Play
- **Funzionalità offline preservata:** Tutti i calcolatori astronomici e database operano completamente offline senza richiedere account.
- **Sincronizzazione cloud opzionale:** L’accesso con Google o Email/Password è facoltativo per il backup crittografato su Firebase Auth e Firestore isolati. Non vendiamo né condividiamo mai i tuoi dati.
- **Controllo ed eliminazione account:** Esporta in CSV/JSON in qualsiasi momento o elimina definitivamente account e dati cloud in **Impostazioni -> Account -> Elimina account**.

## 3. Autorizzazioni spiegate
- **`ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` (Opzionale):** Usata solo sul dispositivo per calcolare posizione solare e lunare locale.
- **`CAMERA` (Opzionale, Pro):** Usata esclusivamente per la sovrapposizione AR CameraX senza registrare né caricare immagini.
- **`POST_NOTIFICATIONS` (Opzionale):** Usata da WorkManager per inviare promemoria locali di ora d’oro, ora blu e sorgere della luna.

## 4. Contatti
Per domande sulla privacy, apri una segnalazione su [GitHub](https://github.com/maansinghsidhu/solar-arc/issues) o scrivi a support@appfactory.io.
