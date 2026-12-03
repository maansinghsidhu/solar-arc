# Kebijakan Privasi — SolarArc

**Tanggal berlaku:** 2 Desember 2026 · **ID Paket:** `io.appfactory.solararc` · **Kontak:** support@appfactory.io

> **Bahasa:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | **Bahasa Indonesia** | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

---

## Ringkasan
SolarArc dirancang dengan prinsip **privasi utama dan kerja offline**. Lokasi pemotretan, rencana sesi, dan waktu astronomi sepenuhnya tetap menjadi milik Anda.

## 1. Edisi FOSS (F-Droid / IzzyOnDroid / GitHub Releases)
- **Nol Akses Internet:** Build FOSS mendeklarasikan **nol izin `INTERNET`** dalam manifes Android-nya.
- **Pemrosesan 100% di Perangkat:** Seluruh perhitungan matahari & bulan (Jean Meeus dan NOAA 1900–2100), arah kompas, rumus bayangan, dan basis data kota berjalan sepenuhnya di ponsel Anda.
- **Nol Pengumpulan Data:** Nol telemetri, nol analitik, dan nol pelacak.

## 2. Edisi Google Play
- **Fungsionalitas Offline Tetap Utuh:** Semua kalkulator astronomi dan basis data berjalan tanpa internet atau akun.
- **Sinkronisasi Cloud Opsional:** Anda dapat masuk secara opsional menggunakan Google atau Email/Kata Sandi untuk mencadangkan pin lokasi, rencana, dan aturan peringatan secara terenkripsi via Firebase Auth dan Firestore yang terisolasi. Kami tidak pernah menjual atau membagikan data Anda.
- **Kontrol & Penghapusan Akun:** Ekspor data Anda ke CSV/JSON kapan saja atau hapus akun serta data cloud Anda secara permanen dari **Pengaturan -> Akun -> Hapus Akun**.

## 3. Penjelasan Izin
- **`ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` (Opsional):** Digunakan secara lokal di perangkat hanya untuk menentukan koordinat lokasi Anda.
- **`CAMERA` (Opsional, Pro):** Digunakan khusus untuk hamparan AR Sky-Arc langsung CameraX tanpa merekam atau mengunggah gambar.
- **`POST_NOTIFICATIONS` (Opsional):** Digunakan melalui WorkManager untuk mengirim pengingat lokal golden hour, blue hour, dan terbit bulan.

## 4. Kontak
Untuk pertanyaan privasi, buka isu di [GitHub](https://github.com/maansinghsidhu/solar-arc/issues) atau kirim email ke support@appfactory.io.
