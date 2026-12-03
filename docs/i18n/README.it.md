# SolarArc (`io.appfactory.solararc`)

**Effemeridi solari, lunari e dell’ora d’oro offline al 100%, bussola astrolabio live e calcolatore di ombre.**

> **Lingue:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | **Italiano** | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

SolarArc è un’utility Android open source progettata offline-first per fotografi paesaggisti, escursionisti e progettisti solari. Ogni calcolo solare, lunare, geomagnetico, di ombra e allineamento avviene localmente sul dispositivo con **zero pubblicità, zero tracciatori e nessuna registrazione obbligatoria**.

---

## Funzionalità Principali

### Piano Gratuito (100% Offline, Gratis Per Sempre)
- **Effemeridi NOAA / Jean Meeus (1900–2100)**: Alba, tramonto, mezzogiorno solare, ora d’oro, ora blu e crepuscoli civile, nautico e astronomico istantaneamente offline.
- **Arco Orbitale Solare 24 Ore**: Grafico Canvas interattivo con bande ora d’oro/blu, traiettoria lunare e feedback aptico ogni 15 minuti.
- **Bussola Astrolabio 2D**: Quadrante a 360° con raggi di alba/tramonto, curva celeste, livella a bolla e **declinazione geomagnetica WMM2025** offline.
- **Effemeridi e Fasi Lunari**: Disco lunare ombreggiato geometricamente, percentuale di illuminazione, età lunare, badge superluna e azimut di sorgere/tramonto.
- **574+ Città Mondiali & Segnaposti**: Catalogo offline `world_cities.json`, segnaposti manuali e GPS opzionale.
- **Superpoteri Nativi Android**: Widget **Jetpack Glance** con conto alla rovescia live e **Scorciatoie App** (*Ora d’Oro Oggi*, *Bussola Solare*, *Calc. Ombre*).
- **Dati Aperti**: Esporta curve giornaliere in CSV e backup completi in JSON.

### SolarArc Pro (Suite Avanzata Fotografia & Pianificazione)
- **Sovrapposizione AR CameraX Live**: Proietta l’arco solare 24h, la luna e i marcatori cardinali sull’anteprima fotocamera o sul simulatore di cielo stellato.
- **Ottimizzatore Ombre e Pannelli Solari**: Simula vettori d’ombra, confronta solstizi/equinozi e ottimizza l’inclinazione annuale/stagionale dei pannelli solari.
- **Pianificatore Allineamento Sole/Luna + Export `.ICS`**: Cerca fino a 366 giorni gli allineamenti su un azimut target ed esporta eventi `.ics`.
- **Avvisi Personalizzati**: Promemoria offline con WorkManager configurabili per ogni località.

---

## Architettura Doppia Privacy (`foss` vs `play`)

| Funzionalità | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
|---|---|---|
| Effemeridi, Bussola, Città e Strumenti | 100% Offline | 100% Offline |
| Permesso `INTERNET` | Nessuno (zero accesso di rete) | Concesso (per sync cloud opzionale) |
| Analisi / Tracciatori / Pubblicità | Zero | Zero |
| Google Play Services / Firebase | **Zero** (`src/foss/` solo profilo locale) | Accesso opzionale Google/Email per backup crittografato Firestore (con eliminazione account integrata) |

---

## Compilazione & Licenza

Richiede **JDK 17** e **Android SDK 35**. Licenza [Apache License 2.0](../../LICENSE).

```bash
./gradlew spotlessCheck detekt testFossDebugUnitTest
./gradlew assembleFossDebug
```
