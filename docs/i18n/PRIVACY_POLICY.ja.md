# プライバシーポリシー — SolarArc

**施行日:** 2026年12月2日 · **パッケージID:** `io.appfactory.solararc` · **連絡先:** support@appfactory.io

> **言語:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | **日本語** | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

---

## 概要
SolarArc は厳格な **プライバシーファースト＆オフラインファースト** 設計で開発されています。撮影地点や計画、天文スケジュールは完全にユーザー個人のものです。

## 1. FOSS エディション (F-Droid / IzzyOnDroid / GitHub Releases)
- **インターネットアクセスなし:** FOSS ビルドは AndroidManifest にて **`INTERNET` 権限を一切宣言しません**。
- **100% 端末内処理:** 太陽・月計算 (Jean Meeus / NOAA 1900–2100)、コンパス方位、影計算、都市データベースはすべて端末内で完結します。
- **データ収集ゼロ:** テレメトリ、分析、トラッカーは一切ありません。

## 2. Google Play エディション
- **オフライン基本機能:** すべての天文計算・データベースはアカウントなしで完全オフライン動作します。
- **任意のクラウド同期:** Google またはメール/パスワードでのログインにより、分離された Firebase Auth / Firestore へ地点・計画・アラートを暗号化同期できます。データの販売や第三者共有は一切行いません。
- **アカウント削除とデータ管理:** CSV/JSON 出力や、**設定 -> アカウント -> アカウント削除** からのクラウドデータ完全削除にいつでも対応しています。

## 3. 権限の説明
- **`ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION`（任意）:** 現在地の太陽・月計算のみに端末内で使用。
- **`CAMERA`（任意・Pro）:** CameraX AR オーバーレイのローカル表示のみに使用し、録画やアップロードは行いません。
- **`POST_NOTIFICATIONS`（任意）:** WorkManager によるゴールデンアワー・月の出通知に使用。

## 4. お問い合わせ
プライバシーに関するご質問は [GitHub Issues](https://github.com/maansinghsidhu/solar-arc/issues) または support@appfactory.io までご連絡ください。
