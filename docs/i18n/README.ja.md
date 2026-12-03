# SolarArc (`io.appfactory.solararc`)

**100%オフライン対応の太陽・月・ゴールデンアワー天体暦、ライブアストロラーベコンパス＆影計算ツール。**

> **言語:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | **日本語** | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

SolarArc は、風景写真家・アウトドア愛好家・太陽光プランナーのために設計されたオープンソースのオフラインファースト Android アプリです。すべての太陽・月・地磁気・影・アライメント計算は端末内でローカル完結し、**広告ゼロ・トラッカーゼロ・アカウント登録不要**で動作します。

---

## 主な機能

### 無料プラン（100% オフライン・永久無料）
- **NOAA / Jean Meeus 天体暦 (1900–2100)**: 日の出、日の入り、南中、ゴールデンアワー、ブルーアワー、市民・航海・天文薄明をオフラインで瞬時に算出。
- **24時間太陽軌道タイムスライダー**: ゴールデン／ブルーアワー帯や月軌道を描画し、15分ごとの触覚フィードバック付きで操作可能。
- **2D アストロラーベコンパス**: 日の出・日の入り方位線、天球弧、水準器、オフライン **WMM2025 地磁気偏角補正**を搭載。
- **月相＆月暦**: 幾何学的に描画された月面輝面図、照度%、月齢、スーパームーン表示、月の出・月の入り方位角。
- **574+ 世界都市＆カスタムピン**: `world_cities.json` オフラインデータベース、手動座標ピン、任意GPS測位に対応。
- **Android ネイティブ連携**: 次のゴールデン／ブルーアワーを表示する **Jetpack Glance ウィジェット** と **アプリショートカット**。
- **オープンデータ書き出し**: 日次天体暦の CSV 出力と全データの JSON バックアップに対応。

### SolarArc Pro（高度な撮影・計画ツール）
- **ライブ CameraX AR 空軌道オーバーレイ**: カメラ映像や星空シミュレーター上に24時間太陽軌道・月・方位マーカーを投影。
- **影の長さ＆ソーラーパネル角度最適化**: 物体の影ベクトル・冬至/夏至比較・太陽光パネルの年間/季節別最適角度を算出。
- **太陽・月アライメント計画＆ `.ICS` 出力**: 最大366日先まで目標方位角への一致日を検索し、`.ics` カレンダーとして出力。
- **カスタム通知アラート**: WorkManager による地点別・オフライン事前通知リマインダー。

---

## デュアルフレーバープライバシー設計 (`foss` vs `play`)

| 機能 | `foss` 版 (F-Droid / IzzyOnDroid / GitHub) | `play` 版 (Google Play) |
|---|---|---|
| 天体暦・コンパス・都市・ツール | 100% オフライン | 100% オフライン |
| `INTERNET` 権限 | なし（通信機能ゼロ） | あり（任意のクラウド同期用） |
| 分析 / トラッカー / 広告 | ゼロ | ゼロ |
| Google Play Services / Firebase | **ゼロ** (`src/foss/` ローカルのみ) | 任意の Google / メールログインで暗号化 Firestore 同期（アプリ内アカウント完全削除対応） |

---

## ビルドとライセンス

**JDK 17** および **Android SDK 35** が必要です。[Apache License 2.0](../../LICENSE) ライセンス。

```bash
./gradlew spotlessCheck detekt testFossDebugUnitTest
./gradlew assembleFossDebug
```
