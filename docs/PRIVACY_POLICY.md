# Privacy Policy — SolarArc

**Effective Date:** December 2, 2026  
**Package Name:** `io.appfactory.solararc`  
**Contact Email:** support@appfactory.io | GitHub: [https://github.com/maansinghsidhu/solar-arc](https://github.com/maansinghsidhu/solar-arc)

---

## Overview

SolarArc is engineered with a strict **privacy-first, offline-first** architecture. We believe your photography locations, shoot plans, and astronomical schedules belong exclusively to you. SolarArc is distributed in two distinct editions (**FOSS** and **Google Play**), tailored to your privacy preferences.

---

## 1. FOSS Edition (F-Droid / IzzyOnDroid / GitHub Releases)
- **Zero Internet Access:** The FOSS build of SolarArc declares **zero `INTERNET` permission** in its Android manifest.
- **100% On-Device Processing:** All solar calculations (Jean Meeus and NOAA ephemeris 1900–2100), sun/moon compass bearings, shadow formulas, and world city databases run entirely on your device.
- **Zero Data Collection:** We collect zero telemetry, zero analytics, zero crash logs, and zero personal data. Nothing ever leaves your device.

---

## 2. Google Play Edition
- **Core Offline Functionality:** Just like the FOSS edition, all core astronomical calculators, compass tools, and offline databases operate entirely offline without requiring an account.
- **Optional Cloud Sync & Authentication:** 
  - To support multi-device backup and sync of your saved custom locations, shoot plans, and alert preferences, the Google Play edition provides **optional** sign-in via Google Sign-In (Credential Manager) or Email/Password.
  - Authentication and encrypted cloud storage are handled securely via Google Firebase Auth and Firestore within an isolated database tenant.
  - **Zero Third-Party Trackers:** We do not sell, rent, or share your account credentials or backup data with any third-party advertisers or data brokers.
- **Account Deletion & Data Control:** You are in full control of your data. You can export your saved locations and settings to local JSON/CSV files at any time, or permanently delete your cloud account and associated Firestore data directly in-app under **Settings -> Account -> Delete Account**.

---

## 3. Permissions Explained
- **`ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` (Optional):** Used strictly on-device to compute local sun and moon azimuth/elevation for your exact coordinates. Location data is never transmitted to any server or third party.
- **`CAMERA` (Optional Pro Feature):** Used exclusively for the live CameraX AR Sun-Path Overlay. Camera frames are processed in real-time on your device and are never recorded, saved, or uploaded.
- **`POST_NOTIFICATIONS` (Optional):** Used by Android WorkManager to deliver local golden hour, blue hour, and moonrise reminders.

---

## 4. Children's Privacy
SolarArc does not knowingly collect any personal information from children under the age of 13.

## 5. Changes to This Privacy Policy
We may update our Privacy Policy from time to time. Any changes will be posted within this document and updated on our official GitHub repository.

---
*For questions or privacy concerns, please open an issue on [GitHub](https://github.com/maansinghsidhu/solar-arc/issues) or contact support@appfactory.io.*
