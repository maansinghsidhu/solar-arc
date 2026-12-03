# SolarArc (`io.appfactory.solararc`)

**100% 오프라인 태양·달·골든아워 천체력, 라이브 아스트롤라베 나침반 및 그림자 계산기.**

> **언어:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | **한국어** | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

SolarArc는 풍경 사진작가, 아웃도어 탐험가, 태양광 설계자를 위해 제작된 오픈소스 오프라인 우선 Android 유틸리티입니다. 모든 태양·달·지자기·그림자·정렬 계산은 기기에서 로컬로 실행되며 **광고 제로, 추적기 제로, 강제 회원가입 없음**을 보장합니다.

---

## 주요 기능

### 무료 등급 (100% 오프라인, 영구 무료)
- **NOAA / Jean Meeus 천체력 (1900–2100)**: 일출, 일몰, 태양 정오, 골든아워, 블루아워, 시민·항해·천문 박명을 오프라인으로 즉시 계산.
- **24시간 태양 궤적 스크러버**: 골든/블루아워 대역, 달 궤적, 15분 간격 햅틱 진동이 포함된 커스텀 Canvas 곡선.
- **2D 아스트롤라베 나침반**: 일출/일몰 방위선, 수평계 버블, 오프라인 **WMM2025 지자기 편각**을 갖춘 360° 나침반 다이얼.
- **달 위상 & 천체력**: 기하학적 음영 달 원반, 조도 백분율, 월령, 슈퍼문 배지, 월출/월몰 방위각.
- **574+ 세계 도시 & 사용자 지정 핀**: 오프라인 `world_cities.json` 카탈로그, 수동 좌표 핀 및 선택적 기기 GPS.
- **Android 네이티브 기능**: 다음 골든/블루아워 카운트다운 **Jetpack Glance 위젯** 및 **앱 바로가기**.
- **개방형 데이터 내보내기**: 일일 천체력 CSV 및 전체 백업 JSON 내보내기 지원.

### SolarArc Pro (고급 촬영 및 계획 도구)
- **라이브 CameraX AR 하늘 궤적**: 실시간 카메라 프리뷰 또는 별빛 시뮬레이터 위에 24시간 태양 궤적, 달 및 나침반 마커를 투영.
- **그림자 길이 & 태양광 패널 기울기 최적화**: 물체 그림자 벡터 시뮬레이션, 절기 비교 및 연간/계절별 태양광 패널 최적 기울기 계산.
- **태양/달 정렬 플래너 + `.ICS` 내보내기**: 최대 366일간 목표 방위각 정렬 날짜를 검색하고 `.ics` 캘린더 일정으로 내보내기.
- **맞춤형 골든아워 & 월출 알림**: WorkManager 기반 위치별 오프라인 사전 알림.

---

## 이중 플레이버 개인정보 아키텍처 (`foss` vs `play`)

| 기능 | `foss` 플레이버 (F-Droid / IzzyOnDroid / GitHub) | `play` 플레이버 (Google Play) |
|---|---|---|
| 천체력, 나침반, 도시 & 도구 | 100% 오프라인 | 100% 오프라인 |
| `INTERNET` 권한 | 없음 (네트워크 기능 제로) | 허용 (선택적 클라우드 동기화용) |
| 분석 / 추적기 / 광고 | 제로 | 제로 |
| Google Play Services / Firebase | **제로** (`src/foss/` 로컬 전용) | 선택적 Google/이메일 로그인을 통한 암호화 Firestore 동기화 (앱 내 계정 삭제 지원) |

---

## 빌드 및 라이선스

**JDK 17** 및 **Android SDK 35** 필요. [Apache License 2.0](../../LICENSE) 라이선스 적용.

```bash
./gradlew spotlessCheck detekt testFossDebugUnitTest
./gradlew assembleFossDebug
```
