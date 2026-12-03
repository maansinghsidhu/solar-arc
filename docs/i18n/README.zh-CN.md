# SolarArc (`io.appfactory.solararc`)

**100% 离线太阳、月亮与黄金时刻星历、实时星盘罗盘与阴影计算器。**

> **语言:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | **简体中文** | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

SolarArc 是一款专为风光摄影师、户外探索者和太阳能规划师打造的开源、离线优先 Android 工具。所有太阳、月亮、地磁、阴影与对齐计算均在设备本地运行，**零广告、零追踪、无强制注册**。

---

## 核心功能

### 免费版（100% 离线，永久免费）
- **NOAA / Jean Meeus 星历 (1900–2100)**：即时离线计算日出、日落、太阳正午、黄金时刻、蓝调时刻及民用/航海/天文曙暮光。
- **24 小时太阳弧轨道滑块**：自定义 Canvas 曲线展示黄金/蓝调时段、月球轨迹，支持每 15 分钟触觉反馈。
- **2D 星盘罗盘**：360° 刻度盘绘制日出日落方位线、水平仪气泡与离线 **WMM2025 地磁偏角**。
- **月相与月历**：几何阴影渲染月相圆盘、照明比例、月龄、超级月亮徽章与月出月落方位。
- **574+ 全球城市与自定义坐标**：内置 `world_cities.json` 离线库，支持手动坐标钉选和可选 GPS 定位。
- **Android 原生超能力**：**Jetpack Glance** 桌面倒计时微件与 **应用快捷方式**。
- **开放数据导出**：随时导出每日星历 CSV 与完整 JSON 备份。

### SolarArc Pro（专业摄影与规划套件）
- **实景 CameraX AR 天空轨迹叠加**：在实时相机画面或星空模拟器上投影 24 小时太阳弧线、月亮与方位标记。
- **物体阴影与太阳能板倾角优化器**：精确模拟全天阴影矢量、对比二分二至阴影，并计算最佳太阳能板倾角。
- **多地点日月对齐规划器 + `.ICS` 导出**：扫描长达 366 天的目标方位角对齐日期并导出 `.ics` 日历文件。
- **自定义黄金时刻与月出提醒**：通过 WorkManager 为各地点预约离线提醒。

---

## 双风味隐私架构 (`foss` vs `play`)

| 特性 | `foss` 风味 (F-Droid / IzzyOnDroid / GitHub) | `play` 风味 (Google Play) |
|---|---|---|
| 星历、罗盘、城市与工具 | 100% 离线 | 100% 离线 |
| `INTERNET` 权限 | 无（零网络能力） | 授予（用于可选云同步） |
| 分析 / 追踪器 / 广告 | 零 | 零 |
| Google Play Services / Firebase | **零**（`src/foss/` 仅本地配置） | 可选 Google 或邮箱登录加密同步至独立 Firestore 数据库（支持应用内彻底注销账户） |

---

## 从源码构建与许可

需要 **JDK 17** 与 **Android SDK 35**。基于 [Apache License 2.0](../../LICENSE) 许可。

```bash
./gradlew spotlessCheck detekt testFossDebugUnitTest
./gradlew assembleFossDebug
```
