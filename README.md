# 🏝️ 폴드 다이나믹 아일랜드 (Fold Dynamic Island)

갤럭시 Z 폴드(커버 화면 / 메인 화면)에 맞춘 **안드로이드 다이나믹 아일랜드 오버레이** 앱입니다.
안드로이드 스튜디오 프로젝트(Kotlin + Jetpack Compose) 전체 소스이며, GitHub Actions 에서
디버그 APK 를 자동으로 빌드합니다.

## 미리보기 (시안 그대로)

- **Idle**: 음악·알림·타이머가 없을 때 **시계·배터리 상태 알약**(160×32dp).
  왼쪽에 현재 시각(예: `18:04`), 오른쪽에 배터리 %(충전 중이면 초록 ⚡).
  필요할 때만 진동/무음·Wi-Fi 꺼짐·비행기 모드 미니 아이콘이 붙습니다.
  (끄면 예전처럼 96×30dp 점 알약)
- **Compact**: 음악 재생, 새 알림, 타이머, 충전 중일 때 내용이 담긴 알약(**292×36dp**, 화면 폭에 맞춰 클램핑).
  **맨 왼쪽 끝에 현재 시각, 맨 오른쪽 끝에 배터리 %(충전 중이면 초록 ⚡)** 가 항상 고정되고,
  가운데 **카메라 홀 자리(30dp)를 비워 둔** 그 사이에 그 모드의 내용(음악: 앨범아트+이퀄라이저 / 곡 제목,
  알림: 앱 아이콘+앱명 / 보낸 사람, 타이머: 아이콘+남은시간 / `타이머`)이 들어갑니다.
  (`시계·배터리 상시 표시` 를 끄면 예전처럼 220dp 내용 알약만 나옵니다)
- **Expanded**: 알약을 누르면 스프링 애니메이션으로 확장(최대 376dp × 188dp, 기본 상태는 204dp), 다시 누르거나
  `닫기`/`접기`를 누르면 원래 크기로 돌아갑니다.

## 핵심 기능

| 기능 | 구현 위치 |
| --- | --- |
| 오버레이 서비스 (`TYPE_APPLICATION_OVERLAY`, Foreground Service) | `IslandOverlayService.kt` |
| 접근성 오버레이 (`TYPE_ACCESSIBILITY_OVERLAY`) — 상태바 맨 위에서도 터치를 직접 받고, 꺼져 있으면 위 방식으로 자동 폴백 (창은 항상 하나) | `IslandAccessibilityService.kt`, `res/xml/accessibility_service_config.xml`, `IslandOverlayService.rebindOverlay()` |
| 상태바·카메라 홀 위까지 올라가는 창 (`FLAG_NOT_FOCUSABLE \| FLAG_LAYOUT_IN_SCREEN \| FLAG_LAYOUT_NO_LIMITS`) | `IslandOverlayService.showOverlay()` |
| 커버/메인 화면 자동 감지 (`screenWidthDp`, `ComponentCallbacks`, DisplayMetrics 보정) | `IslandOverlayService.onConfigurationChanged()`, `syncScreenFromMetrics()` |
| 화면별 X/Y/배율 독립 저장 (`SharedPreferences`) | `IslandPrefs.kt` |
| 음악 컨트롤 (`NotificationListenerService` + `MediaSessionManager`) | `MediaMonitor.kt`, `IslandNotificationListener.kt` |
| 음악 칸에서 앱 열기 — 앨범 아트·제목 또는 `앱 열기` 를 누르면 `sessionActivity` → 런처 인텐트 순서로 재생 앱이 열림 | `ui/IslandView.kt`, `IslandOverlayService.openMediaApp()`, `MediaMonitor.launchCurrentApp()` |
| 알림 팝업 (카톡·문자·일반 앱) | `IslandNotificationListener.kt` → `IslandBridge` |
| 충전 상태·배터리 % (`ACTION_BATTERY_CHANGED`) | `IslandOverlayService.registerBattery()` |
| 기본 상태 기기 상태 읽기 (시계·배터리·Wi-Fi·소리·알람·비행기 모드, 위험 권한 없음) | `SystemStatusMonitor.kt` |
| 퀵 타이머(1분/5분/정지, +1분) | `IslandOverlayService` |
| 권한 온보딩 + 미리보기 + 시뮬레이션 버튼 | `MainActivity.kt`, `ui/MainScreen.kt` |
| 알약 UI/애니메이션 | `ui/IslandView.kt` |

## 사용 방법

1. APK 설치 → 앱 실행
2. **다른 앱 위에 표시** 권한 허용 (`설정 → 앱 → 특별한 접근 → 다른 앱 위에 표시`)
3. **알림 접근** 권한 허용 (음악·알림 표시에 필요)
   - 추가 선택: **접근성 오버레이** (`설정 → 접근성 → 설치된 앱 → 폴드 다이나믹 아일랜드 (상태바 터치)`)
     를 켜면 상태바 맨 위(카메라 홀 자리)에서도 알약 터치가 바로 됩니다. 접근성의 '다른 앱 위에 표시'만
     있어도 아일랜드는 뜨고, 화면 내용은 읽지 않습니다.
4. **아일랜드 표시** 스위치를 켭니다.

권한을 주기 전에도 상단 **미리보기** 카드에서 알약을 눌러 확장/축소를 해 볼 수 있고,
`상태 테스트` 카드의 **음악 / 카톡 알림 / 타이머 / 충전** 버튼으로 각 상태를 바로 확인할 수 있습니다.

## 폴드 커버/메인 화면 보정

- 앱이 `Configuration.smallestScreenWidthDp >= 600`(짧은 변 기준)이면 **메인 화면(펼침)**,
  아니면 **커버 화면(접힘)** 으로 판단합니다. 회전해도 판정이 흔들리지 않도록 짧은 변으로
  판단하고, `ComponentCallbacks` + 0.5초 주기 DisplayMetrics 로 접힘/펼침을 따라갑니다.
- `화면별 위치 보정` 카드에서 **커버 / 메인** 탭을 골라 각각 `X`, `Y`, `크기`를 따로 저장합니다.
  - 기본값: 커버 `X 0dp`, 메인 `X +74dp` (오른쪽 카메라 홀 기준), Y `4dp`, 배율 `1.00×`
  - 슬라이더 범위: **X −360 ~ +360dp**, **Y −60 ~ +200dp** (v1.0.2부터 확장). 메인 화면
    오른쪽 카메라 홀처럼 화면 끝에서 160dp 이상 떨어진 곳까지 옮길 수 있습니다.
  - 슬라이더를 움직이면 오버레이 위치가 **즉시** 반영됩니다.
- 확장할 때는 가로 오프셋이 15%로 줄어들어 화면 가운데 기준으로 자연스럽게 펼쳐집니다.
  (창이 화면 밖으로 넘치지 않도록 확장 상태에서만 폭 기준으로 안전 처리하고, Idle/Compact
  상태에서는 지정한 X 그대로 이동합니다.)

## 직접 빌드하기

```bash
# JDK 17 + Android SDK 35 필요
./gradlew assembleDebug
# 결과: app/build/outputs/apk/debug/app-debug.apk
```

Android Studio 에서는 `File → Open` 으로 이 폴더를 열면 됩니다.

## GitHub Actions 자동 빌드

`.github/workflows/build-apk.yml` 이 `main` 브랜치 push 마다
`assembleDebug` 를 실행하고 `app-debug-apk` 아티팩트로 APK 를 올립니다.

저장소에 `.github/workflows/*.yml` 을 직접 올릴 권한이 없는 경우를 대비해 같은 내용을
`ci/build-apk.yml` 에도 두었습니다. 웹에서 `ci/build-apk.yml` 내용을 복사해
`.github/workflows/build-apk.yml` 로 커밋하면 됩니다.

## v1.0.6 변경

### 1) 음악·알림·타이머 중에도 시계·배터리를 양쪽 끝에 상시 표시
- `IslandData.status` 를 **모든 모드에 함께 담아** 내려 줍니다. 예전에는 Idle 알약에서만 상태를 읽었지만,
  이제 `showStatusBarInIdle`(앱에서는 **`시계·배터리 상시 표시`**) 이 켜져 있으면 음악·알림·타이머·충전
  Compact 에서도 같은 시각·배터리 값을 같이 보냅니다. (`IslandOverlayService.refreshIsland()`)
- Compact 레이아웃을 `[시각] [모드 왼쪽 요소] — (카메라 홀 30dp) — [모드 오른쪽 요소] [배터리 %]` 로 바꿔,
  **왼쪽 끝 시각 · 오른쪽 끝 배터리 % 가 어떤 알림에서도 자리를 지킵니다.** (`ui/IslandView.kt` `CompactStatusContent`)
- 폭은 **292dp** 로 넓히되 `minOf(292dp * scale, screenWidthDp - 24dp)` 로 잘라 커버/메인 어느 화면에서도
  화면 밖으로 잘리지 않습니다. 좌우 절반(각 120dp) 폭은 그대로라 카메라 홀 위치는 v1.0.5와 같습니다.
- 펼친 화면(Expanded)에도 헤더 줄로 시각(왼쪽)·배터리(오른쪽)를 유지하고, 그만큼 높이를 212dp 로 잡았습니다.
- 앱 미리보기도 음악/알림/타이머/충전 장면에 실제 기기 시각·배터리를 붙여 보여 주고,
  설정 스위치 이름을 **`시계·배터리 상시 표시`** 로 바꿨습니다.

## v1.0.5 변경

### 1) 접근성 오버레이 (`TYPE_ACCESSIBILITY_OVERLAY`)
- 새 서비스 `IslandAccessibilityService` (`res/xml/accessibility_service_config.xml`): 화면 내용은 읽지 않고
  (`canRetrieveWindowContent="false"`) **상태바 위에 창을 붙일 수 있는 WindowManager**만 제공합니다.
- 접근성 서비스가 켜져 있으면 `IslandOverlayService` 가 그 WindowManager 의
  **`TYPE_ACCESSIBILITY_OVERLAY`** 창으로 알약을 띄우므로, 상태바 맨 위(카메라 홀 자리)에서도 터치가
  SystemUI 에 먹히지 않고 알약에 바로 전달됩니다.
- 꺼져 있으면 기존 `TYPE_APPLICATION_OVERLAY` 로 자동 폴백하며, 두 창이 동시에 뜨지 않습니다
  (`hostManager` 하나만 유지하고 켜짐/꺼짐 때 `rebindOverlay()` 로 옮깁니다).
  접근성 창이 기기에서 거부되면 '다른 앱 위에 표시' 권한이 있을 때 일반 오버레이로 한 번 더 시도합니다.
- 앱 **권한 설정** 카드에 **`접근성 오버레이 (상태바 터치용)`** 항목 + `설정` 버튼(`ACTION_ACCESSIBILITY_SETTINGS`) 추가.
- 알약을 띄우는 조건이 '다른 앱 위에 표시' **또는** 접근성 오버레이 중 하나로 완화되었습니다.

### 2) 카메라 홀 회피 컴팩트 레이아웃
- 컴팩트 알약 폭 **156dp → 220dp**, 가운데 **30dp 는 카메라 홀 자리로 비워 둡니다**.
- 왼쪽 절반(음악: 앨범아트+이퀄라이저 / 알림: 앱 아이콘+앱명 / 타이머: 아이콘+남은시간 / 충전: ⚡+충전 중),
  오른쪽 절반(음악: 곡 제목 / 알림: 보낸 사람·제목 / 타이머: `타이머` / 충전: 배터리 %)에만 글자를 배치합니다.
- 기본(시계·배터리) 상태는 기존처럼 왼쪽 시각 / 가운데 여백 / 오른쪽 배터리 % 로 카메라 홀을 피합니다.
- 앱 **미리보기에 실제 카메라 홀(검은 원)을 그대로 표시**해, 글자가 가리는지 화면에서 바로 확인할 수 있습니다.

## v1.0.4 변경

- **기본(Idle) 상태에 시계·배터리 알약**: 굿락 QuickStar 에서 상태바 아이콘(시계·배터리·Wi-Fi·
  음량·알람)을 모두 끈 상태에서도 상단에 시각과 배터리를 볼 수 있습니다.
  - 왼쪽 `시각(H:mm)` + 진동/무음·Wi-Fi 꺼짐·비행기 모드일 때만 미니 아이콘, 가운데는 카메라 홀 여유 공간,
    오른쪽 `배터리 %` (충전 중이면 초록 ⚡).
  - 알약을 누르면 **시각·날짜·배터리**와 **Wi-Fi(연결됨/꺼짐) · 소리(벨/진동/무음) ·
    알람(다음 알람 시각/없음) · 비행기 모드(켜짐/꺼짐)** 배지가 펼쳐집니다.
  - 음악·알림·타이머가 들어오면 기존처럼 그 내용이 우선 표시되고, 끝나면 시계·배터리 알약으로 돌아옵니다.
- `SystemStatusMonitor.kt` 추가: 런타임 위험 권한 없이 `ACCESS_NETWORK_STATE`(일반 권한, 팝업 없음)와
  공식 API 만으로 상태를 읽습니다. 값은 5초마다 갱신하고 시각은 매 tick(0.5초)마다 계산합니다.
- 설정에 **`기본 상태에 시계·배터리 표시`** 스위치(기본 ON)를 추가했습니다.
- 시계·배터리 알약을 쓰는 동안에는 알약을 충전 화면이 계속 차지하지 않고, 시계 옆 ⚡·% 로 충전 상태를
  함께 보여 줍니다. (`기본 상태에 시계·배터리 표시` 를 끄면 예전처럼 충전 알약이 나오고,
  `충전 중에도 표시` 가 그 충전 알약을 켜고 끕니다.)
- 앱 미리보기의 기본 상태도 실제 기기 시계·배터리 값을 사용합니다.

## v1.0.3 변경

- 컴팩트 알약 배경을 **완전 불투명 리얼 블랙**(`#000000`, alpha 1.0)으로 바꿔 뒤의 상태바 시계·
  아이콘·삼성 Now Bar 알약이 비쳐 보이지 않습니다.
- 컴팩트 폭을 **214dp → 156dp** 로 줄여 왼쪽 시계/Now Bar 영역과의 겹침을 줄였습니다.
  (커버 화면 368dp 기준 왼쪽 끝과 제목 시작점이 Now Bar 오른쪽 끝 뒤로 들어갑니다.)
- 음악 확장 화면에서 **앨범 아트·곡 제목 영역** 또는 **`앱 열기 ↗`** 를 누르면 재생 중인 앱
  (스포티파이 등)이 바로 열리고 아일랜드는 접힙니다.

## 참고 / 제약

- 오버레이는 잠금 화면 위에는 표시되지 않습니다(Android 정책).
- **접근성 오버레이**는 선택 사항입니다. 켜지 않아도 '다른 앱 위에 표시'만으로 동작하며,
  이때는 상태바 바로 아래 띠에서는 SystemUI 가 터치를 먼저 받을 수 있습니다.
- APK 로 직접 설치한 앱은 Android 13+ 에서 접근성 항목이 **'제한된 설정'** 으로 막혀 있을 수 있습니다.
  `설정 → 접근성 → 설치된 앱 → 이 앱 → ⋮ → 제한된 설정 허용` 을 먼저 처리해야 켤 수 있습니다.
- 소리 모드·알람·비행기 모드는 Android 공식 API 로 읽습니다. 기기에 따라 `nextAlarmClock` 이
  노출되지 않으면 시스템 문자열(`NEXT_ALARM_FORMATTED`)로 보완하고, 둘 다 없으면 `없음` 으로 표시됩니다.
- 음악·알림은 **알림 접근 권한**을 허용해야 실제 내용이 뜹니다. 권한이 없으면
  시뮬레이션(테스트 버튼)만 동작합니다.
- 앱을 강제 종료하면 포그라운드 서비스도 함께 종료됩니다. 재부팅 후에는 앱을 한 번 열면
  (아일랜드 ON 상태라면) 서비스가 다시 시작됩니다.
- 이 프로젝트의 APK 는 디버그 서명입니다. 스토어 배포용이 아니라 개인 설치용입니다.
