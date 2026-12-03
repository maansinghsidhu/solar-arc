# Politique de Confidentialité — SolarArc

**Date d’effet :** 2 décembre 2026 · **ID de paquet :** `io.appfactory.solararc` · **Contact :** support@appfactory.io

> **Langues :** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | **Français** | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

---

## Aperçu
SolarArc est conçu selon une architecture stricte **axée sur la confidentialité et le hors-ligne**. Vos lieux de prise de vue, plans et horaires astronomiques vous appartiennent exclusivement.

## 1. Édition FOSS (F-Droid / IzzyOnDroid / GitHub Releases)
- **Zéro accès Internet :** La version FOSS ne déclare **aucune permission `INTERNET`** dans son manifeste Android.
- **Traitement 100 % local :** Tous les calculs solaires et lunaires (Jean Meeus et NOAA 1900–2100), relèvements de boussole, formules d’ombres et catalogues de villes s’exécutent entièrement sur votre appareil.
- **Zéro collecte de données :** Zéro télémétrie, zéro analytique, zéro traceur.

## 2. Édition Google Play
- **Fonctionnement hors ligne préservé :** Tous les calculateurs astronomiques et bases de données fonctionnent intégralement hors ligne sans compte.
- **Synchronisation cloud optionnelle :** La connexion via Google ou E-mail/Mot de passe est facultative pour sauvegarder vos lieux, plans et alertes de façon chiffrée via Firebase Auth et Firestore isolés. Nous ne vendons ni ne partageons jamais vos données.
- **Contrôle & suppression de compte :** Exportez vos données en CSV/JSON à tout moment ou supprimez définitivement votre compte et vos données cloud dans **Paramètres -> Compte -> Supprimer le compte**.

## 3. Autorisations expliquées
- **`ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` (Optionnelle) :** Utilisée uniquement sur l’appareil pour calculer la position locale du soleil et de la lune.
- **`CAMERA` (Optionnelle, Pro) :** Utilisée exclusivement pour la superposition AR en direct avec CameraX sans enregistrer ni téléverser d’images.
- **`POST_NOTIFICATIONS` (Optionnelle) :** Utilisée par WorkManager pour délivrer les rappels locaux d’heure dorée, d’heure bleue et de lever de lune.

## 4. Contact
Pour toute question relative à la confidentialité, ouvrez un ticket sur [GitHub](https://github.com/maansinghsidhu/solar-arc/issues) ou contactez support@appfactory.io.
