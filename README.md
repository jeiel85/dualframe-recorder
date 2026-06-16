<div align="center">

# 듀얼프레임 레코더 · DualFrame Recorder

한 번의 촬영으로 **16:9 가로 버전**과 **9:16 세로 버전**을 동시에 저장하는 독립적인 로컬 카메라 유틸리티 앱
*A local camera utility that captures both 16:9 landscape and 9:16 portrait videos simultaneously in a single recording.*

[![Platform](https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Min SDK](https://img.shields.io/badge/minSdk-26-3DDC84)](app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![License](https://img.shields.io/badge/license-Proprietary-lightgrey)](#)

[웹사이트](https://jeiel85.github.io/dualframe-recorder/) ·
[개인정보처리방침](https://jeiel85.github.io/dualframe-recorder/privacy/)

</div>

---

## 무엇을 하나요 · What it does

듀얼프레임 레코더(DualFrame Recorder)는 한 번의 녹화 조작만으로 YouTube 배포용 16:9 가로 비디오와 Shorts/Reels 배포용 9:16 세로 비디오를 **동시에 생성 및 저장**해주는 지능형 안드로이드 카메라 유틸리티입니다.

- 동일한 타임라인의 가로/세로 영상을 매번 번거롭게 잘라내거나 두 번 찍을 필요가 없습니다.
- 모든 인코딩 및 처리 작업은 기기 내부(On-device)에서 진행됩니다.
- 클라우드 서버나 트래킹 서버로 데이터를 절대 유출하지 않습니다.

## 핵심 기능

| | |
| --- | --- |
| 📹 **듀얼 포맷 인코딩** | 가로 16:9 프레임과 세로 9:16 프레임을 독립적으로 자동 구성하여 동시 저장 |
| 📂 **통합 히스토리 뷰** | 기기 내부에 저장된 촬영 세션 목록을 직관적으로 확인하고 내보내기 관리 |
| 🔒 **오프라인 우선 (On-device)** | 외부 연동 및 네트워크 전송이 원천 배제되어 프라이버시가 안전하게 보호됨 |
| 🚫 **광고 및 트래커 없음** | 불필요한 트래킹 SDK, 외부 마케팅 광고 일체 없음 |

## 기술 스택

- **언어**: Kotlin
- **UI**: Jetpack Compose · Material 3
- **상태 관리**: Lifecycle / ViewModel · Coroutines
- **카메라 제어**: CameraX (Camera2)
- **미디어 처리**: MediaCodec / MediaMuxer (로컬 비디오 합성 및 프레임 분할 추출)
- **저장소**: Room (KTX) / Preferences DataStore
- **테스트**: JUnit · Robolectric · Roborazzi (회귀 스크린샷 검증)
- **빌드**: Android Gradle Plugin

| 항목 | 값 |
| --- | --- |
| `applicationId` | `com.dualframe.recorder` |
| `minSdk` | 26 (Android 8.0 Oreo) |
| `targetSdk` | 36 |
| `versionName` | 1.1.0 |

## 빌드 및 실행

[Android Studio](https://developer.android.com/studio)에서 이 디렉터리를 열어 임포트한 뒤 컴파일 및 실행할 수 있습니다.

```bash
# Debug APK 빌드
./gradlew :app:assembleDebug

# Unsigned Release Bundle 빌드
./gradlew :app:bundleRelease

# Signed Release Bundle 빌드 및 데스크톱 내보내기
./gradlew :app:exportReleaseToDesktop
```

### 릴리즈 빌드 셋팅

`release-signing.properties`에 아래와 같은 서명 정보를 기입하여 루트 폴더에 배치해야 릴리즈 빌드가 활성화됩니다.
*(상세 가이드는 개발자 보안에 맞추어 관리됩니다.)*

```properties
STORE_FILE=my-upload-key.jks
STORE_PASSWORD=your_keystore_password
KEY_ALIAS=upload
KEY_PASSWORD=your_key_password
```

## 개인정보 보호

본 앱은 사용자의 비디오, 오디오 정보 및 카메라 권한 데이터를 외부 서버로 절대 전송하지 않습니다. 자세한 사항은 [개인정보처리방침](https://jeiel85.github.io/dualframe-recorder/privacy/)을 확인해 주세요.

## 개발자 정보

- 개발자: **Yongeun Park**
- 이메일: <pedaiah85@gmail.com>

---

<sub>© 2026 Yongeun Park. 모든 권리 보유. DualFrame Recorder is a personal camera utility project.</sub>
