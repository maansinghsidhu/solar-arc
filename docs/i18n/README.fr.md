# SolarArc (`io.appfactory.solararc`)

**Éphémérides soleil, lune et heure dorée 100 % hors ligne, boussole astrolabe en direct et calculateur d’ombres.**

> **Langues :** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | **Français** | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

SolarArc est un utilitaire Android open source conçu hors ligne d’abord pour les photographes de paysage, randonneurs et planificateurs solaires. Tous les calculs solaires, lunaires, géomagnétiques, d’ombres et d’alignement s’exécutent localement avec **zéro publicité, zéro traceur et zéro inscription obligatoire**.

---

## Fonctionnalités Clés

### Offre Gratuite (100 % Hors Ligne, Gratuite à Vie)
- **Éphémérides NOAA / Jean Meeus (1900–2100)** : Lever, coucher, midi solaire, heure dorée, heure bleue et crépuscules civil, nautique et astronomique instantanés hors ligne.
- **Courbe Solaire Orbitale 24 Heures** : Graphique Canvas interactif avec bandes d’heure dorée/bleue, trajectoire lunaire et crans haptiques toutes les 15 minutes.
- **Boussole Astrolabe 2D** : Cadran à 360° avec axes de lever/coucher du soleil, courbe polaire, niveau à bulle et **déclinaison géomagnétique WMM2025** hors ligne.
- **Éphémérides & Phases Lunaires** : Disque lunaire ombré géométriquement, pourcentage d’illumination, âge lunaire, badge super lune et azimuts de lever/coucher.
- **574+ Villes Mondiales & Repères Manuels** : Catalogue hors ligne `world_cities.json`, épingles personnalisées et GPS optionnel de l’appareil.
- **Atouts Natifs Android** : Widget **Jetpack Glance** avec compte à rebours en direct et **Raccourcis d’application** (*Heure Dorée Aujourd’hui*, *Boussole Solaire*, *Calc. Ombres*).
- **Données Ouvertes** : Exportez les courbes quotidiennes en CSV et vos sauvegardes complètes en JSON.

### SolarArc Pro (Suite Avancée Photo & Planification)
- **Superposition AR CameraX en Direct** : Projetez la trajectoire solaire 24h, la lune et les repères cardinaux sur la caméra en direct ou le simulateur de voûte céleste.
- **Simulateur d’Ombres & Inclinaison de Panneaux Solaires** : Calculez les vecteurs d’ombre, comparez solstices/équinoxes et optimisez l’inclinaison annuelle et saisonnière.
- **Planificateur d’Alignement Soleil/Lune + Export `.ICS`** : Recherchez sur 366 jours les dates d’alignement sur un azimut cible et exportez des événements `.ics`.
- **Alertes Personnalisées** : Rappels hors ligne WorkManager avec délai configurable par lieu.

---

## Architecture Double Confidentialité (`foss` vs `play`)

| Fonctionnalité | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
|---|---|---|
| Éphémérides, Boussole, Villes & Outils | 100 % Hors Ligne | 100 % Hors Ligne |
| Permission `INTERNET` | Aucune (zéro accès réseau) | Accordée (pour synchro cloud optionnelle) |
| Analytique / Traceurs / Pubs | Zéro | Zéro |
| Google Play Services / Firebase | **Zéro** (`src/foss/` local uniquement) | Connexion optionnelle Google ou E-mail pour sauvegarde Firestore chiffrée (avec suppression de compte intégrée) |

---

## Compilation & Licence

Nécessite **JDK 17** et **Android SDK 35**. Sous licence [Apache License 2.0](../../LICENSE).

```bash
./gradlew spotlessCheck detekt testFossDebugUnitTest
./gradlew assembleFossDebug
```
