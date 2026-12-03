# 隐私政策 — SolarArc

**生效日期：** 2026年12月2日 · **包名：** `io.appfactory.solararc` · **联系邮箱：** support@appfactory.io

> **语言:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | **简体中文** | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

---

## 概述
SolarArc 采用严格的**隐私优先、离线优先**架构。您的拍摄地点、规划方案与天文日程完全归您所有。

## 1. FOSS 版本 (F-Droid / IzzyOnDroid / GitHub Releases)
- **零互联网访问：** FOSS 构建在 Android 清单中**不声明任何 `INTERNET` 权限**。
- **100% 本地处理：** 所有太阳/月亮星历 (Jean Meeus 与 NOAA 1900–2100)、罗盘方位、阴影公式与世界城市库均完全在设备本地运行。
- **零数据收集：** 不收集任何遥测、分析或崩溃日志。

## 2. Google Play 版本
- **完整离线功能：** 所有天文计算器与离线数据库无需账户即可完全离线使用。
- **可选云端同步：** 您可选择使用 Google 或邮箱密码登录，通过隔离的 Firebase Auth 与 Firestore 加密同步地点、计划与提醒。我们绝不出售或分享您的数据。
- **账户删除与数据控制：** 随时导出 CSV/JSON，或在 **设置 -> 账户 -> 注销账户** 中永久删除云端账户及全部同步数据。

## 3. 权限说明
- **`ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION`（可选）：** 仅在本地用于计算您所在坐标的太阳与月亮位置。
- **`CAMERA`（可选，Pro）：** 仅用于本地 CameraX AR 实景叠加预览，绝不录制或上传画面。
- **`POST_NOTIFICATIONS`（可选）：** 用于通过 WorkManager 发送本地黄金时刻、蓝调时刻与月出提醒。

## 4. 联系方式
如有隐私问题，请在 [GitHub](https://github.com/maansinghsidhu/solar-arc/issues) 提交 Issue 或发邮件至 support@appfactory.io。
