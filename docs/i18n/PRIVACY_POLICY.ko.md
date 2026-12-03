# 개인정보처리방침 — SolarArc

**시행일:** 2026년 12월 2일 · **패키지명:** `io.appfactory.solararc` · **문의:** support@appfactory.io

> **언어:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | **한국어** | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

---

## 개요
SolarArc는 엄격한 **개인정보 보호 우선, 오프라인 우선** 아키텍처로 설계되었습니다. 촬영 위치, 계획 및 천문 일정은 오직 사용자만의 것입니다.

## 1. FOSS 에디션 (F-Droid / IzzyOnDroid / GitHub Releases)
- **인터넷 접근 제로:** FOSS 빌드는 Android 매니페스트에 **`INTERNET` 권한을 전혀 선언하지 않습니다**.
- **100% 기기 내 처리:** 모든 태양·달 계산(Jean Meeus 및 NOAA 1900–2100), 나침반 방위, 그림자 공식 및 세계 도시 DB가 기기 내에서 실행됩니다.
- **데이터 수집 제로:** 원격 측정, 분석, 추적기가 전혀 없습니다.

## 2. Google Play 에디션
- **완전한 오프라인 기능:** 모든 천문 계산기와 오프라인 데이터베이스는 계정 없이 오프라인으로 작동합니다.
- **선택적 클라우드 동기화:** Google 또는 이메일/비밀번호 로그인을 선택하면 격리된 Firebase Auth 및 Firestore에 위치, 계획 및 알림을 암호화하여 백업합니다. 데이터는 절대 판매하거나 공유하지 않습니다.
- **계정 삭제 및 데이터 제어:** 언제든 CSV/JSON으로 내보내거나 **설정 -> 계정 -> 계정 삭제**에서 클라우드 데이터를 영구 삭제할 수 있습니다.

## 3. 권한 안내
- **`ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` (선택):** 기기 내 태양/달 고도 및 방위각 계산에만 사용됩니다.
- **`CAMERA` (선택, Pro):** 이미지 녹화나 업로드 없이 로컬 CameraX AR 오버레이에만 사용됩니다.
- **`POST_NOTIFICATIONS` (선택):** WorkManager로 로컬 골든아워·블루아워·월출 알림을 전송하는 데 사용됩니다.

## 4. 문의
개인정보 관련 문의는 [GitHub](https://github.com/maansinghsidhu/solar-arc/issues) 이슈 또는 support@appfactory.io로 연락해 주세요.
