# 🏝️ 폴드 다이나믹 아일랜드 (Fold Dynamic Island)

갤럭시 Z 폴드(커버 화면 / 메인 화면)에 맞춘 **안드로이드 다이나믹 아일랜드 오버레이** 앱입니다.
안드로이드 스튜디오 프로젝트(Kotlin + Jetpack Compose) 전체 소스이며, GitHub Actions 에서
디버그 APK 를 자동으로 빌드합니다.

## 미리보기 (시안 그대로)

- **Idle**: 음악·알림·타이머가 없을 때 **시계·날씨·배터리 상태 알약** — v1.3.2 부터 **내용에 맞춰 좁아진 동적 폭**
  (날씨 없음 ~117dp · 날씨 ~151dp · 충전 ~164dp · 전자 앨범 썸네일 포함 ~187dp, 높이 32dp).
  왼쪽에 현재 시각(예: `18:48`)과 **진동/무음·Wi-Fi 꺼짐·비행기 모드 미니 아이콘**, 오른쪽에 **날씨·기온(예: 🌧️7°)** 과 배터리 %(충전 중이면 초록 ⚡).
  시각과 날씨·배터리가 **카메라 홀(30dp) 양옆에 딱 붙어** 가운데 검은 빈 공간이 없습니다.
- **Compact**: 음악 재생, 새 알림, 타이머, 충전, **내비·배달 진행**, **블루투스 연결 팝업**일 때 내용이 담긴 알약
  (**내용 글자 수에 따라 240~296dp**, 화면 폭에 맞춰 클램핑).
  **맨 왼쪽 끝에 현재 시각, 맨 오른쪽 끝에 배터리 %(충전 중이면 초록 ⚡)** 가 항상 고정되고,
  가운데 **카메라 홀 자리(30dp)를 비워 둔** 그 사이에 그 모드의 내용이 들어갑니다.
  (내비·배달: `🧭 티맵` / `12분 · 강남역`, 블루투스: `🎧 Galaxy Buds3 Pro` / `82%`)
- **카드 여러 개**: 음악과 내비가 동시에 떠 있어도 서로 밀어내지 않고, **좌우로 밀면 다음 카드**로 넘어갑니다.
  2개 이상이면 하단에 아주 작은 점(현재 위치)이 표시됩니다.
- **Expanded**: 알약을 누르면 스프링 애니메이션으로 확장(최대 376dp, 날씨 배지 포함 236dp),
  다시 누르거나 `닫기`/`접기`를 누르면 원래 크기로 돌아갑니다.
  알림 카드에는 **읽음/확인 액션 버튼**과 **원터치 답장 칩**(`응` `잠시만요` `확인했어요` `알겠어요`)이 나옵니다.
- **가로 회전 (v1.3.6)**: 커버 화면을 가로로 돌려 카메라 홀이 **왼쪽/오른쪽 옆면**으로 가면, 그 옆면에
  **정방향 세로쓰기 기둥**(Idle 34dp / Compact 36dp)이 붙습니다. 글자는 회전하지 않고 **한 글자씩
  위에서 아래로** 내려써서 조선시대 상소문처럼 읽힙니다(`신한투자` → 신·한·투·자).
  시각은 `11` 위 / `08` 아래 두 줄, 아래쪽에 날씨 `7°`·배터리 `61%`(충전 중이면 ⚡)가 쌓입니다.
  **펼친 메인 화면**도 v1.5.0 부터 가로모드에서 세로 기둥을 씁니다. 메인 화면은 UDC 라 컷아웃이 없어서
  **v1.5.1 부터는 기본값 `회전 따라 자동`** 이 폰을 돌린 방향의 실제 UDC 쪽으로 기둥을 옮기고,
  세로에서 맞춘 X 를 그 높이로 자동 변환합니다(설정에서 고정 왼쪽/오른쪽/위쪽으로 바꿀 수 있음).
  **v1.5.2 부터는 0° 세로 · 90° 왼쪽 · 270° 오른쪽 위치를 각도별로 따로 맞출 수 있습니다** — 폰을
  그 각도로 돌린 채 설정의 각도 칩을 고르고 슬라이더를 움직이면 알약이 그 자리에서 바로 움직입니다.
  설정의 **가로모드 아일랜드** 스위치로 끌 수 있습니다(기본 ON).
  (v1.3.5: 가로 알약을 90° 돌린 32dp — 글자가 누워 읽기 어렵다는 피드백으로 되돌렸습니다.
  v1.3.4: 글자를 정방향으로 쌓은 58~68dp 기둥 — 카메라 홀이 옆면으로 가는 경우 홀 위치를 따라갑니다.)
- **가로 길이·카메라 홀 위치 (v1.3.7)**: 커버·메인 화면마다 **가로 길이**(0.70×~1.80×, 메인 기본 1.25×)와
  **카메라 홀 위치**(−40~+40dp)를 따로 맞춥니다. 가로 길이는 **가로 폭에만** 곱해져 세로 두께(32/36dp)·
  글자·아이콘은 `크기` 슬라이더 그대로입니다. 홀 위치를 옮기면 30dp 홀 자리가 알약 안에서 좌우로
  움직이고, 오버레이 창이 그 반대로 움직여 홀은 실제 카메라 위에 그대로 앉습니다(알약 몸통만 이동).
- **분리형 미니 원 (v1.3.8)**: 활동이 **2개 이상**이면 1순위는 메인 알약이 맡고, 2순위는 알약 오른쪽에
  **7dp 떨어진 30dp 원**으로 **스프링 애니메이션과 함께 톡** 떨어져 뜹니다(자리가 없으면 왼쪽).
  원 안에는 그 활동만의 표시 — 음악은 초록 이퀄라이저, 타이머는 남은 비율 고리+⏱, 내비·배달은
  진행률 고리+🧭/🛵, 알림은 **앱 아이콘**(없으면 💬)+노란 점, 충전은 초록 ⚡, 블루투스는 기기 아이콘.
  **원을 탭하면** 그 활동이 메인으로 올라오고 확장 카드가 열려 바로 확인·조작할 수 있습니다.
  가로 회전의 옆면 기둥에서는 원이 **기둥 아래**에 붙습니다. 설정에서 끌 수 있습니다(기본 ON).
- **무지개 테두리 빛 (v1.4.0)**: 알약 외곽선을 따라 무지개색 빛이 돕니다. **새 알림**이 도착하면
  밝은 혜성 빛이 약 **3.8초** 돌고 부드럽게 사라지며(연달아 오면 처음부터 다시), **음악이 재생 중**이면
  빛이 둘레를 계속 돕니다 — 일시정지·종료하면 회전이 느려지면서 사라집니다. 빛은 모서리 곡률을 따라
  **1.2dp 심 + 2.6dp 글로우 + 5dp 번짐**의 세 겹이라 얇고 선명하면서 은은하며, 글자·아이콘·카메라
  홀은 가리지 않습니다. 카드·앱 서랍이 펼쳐지면 숨고, 가로 회전의 옆면 세로 기둥에서도 같은 빛이 돕니다.
  설정의 `🌈 알림 무지개 테두리`·`🎵 음악 무지개 테두리` 로 각각 끌 수 있습니다(기본 모두 ON).
- **앱 서랍 = 알림 카드와 같은 움직임 (v1.4.1)**: 꾹 누르면 열리는 앱 서랍도 이제 **같은 몸통**이
  `spring(0.78/380)` 으로 자라고 접힙니다(별도 패널·`expandVertically` 없음). 열고 닫을 때
  위아래로 튀거나 잔상이 남지 않고, 내용(탭·아이콘·상용구·메모)만 카드처럼 80ms 늦게 나타납니다.
- **재부팅 후 자동 실행 (v1.4.2)**: 폰을 다시 켜거나 앱을 업데이트해도 아일랜드가 **알아서 다시 뜹니다**.
  `BOOT_COMPLETED`·`MY_PACKAGE_REPLACED` 방송을 받는 `IslandBootReceiver` 가 켜고, 혹시 막히면
  알림 리스너·접근성 서비스가 시스템에 다시 붙는 순간 한 번 더 시도합니다. 앱에서 아일랜드를
  **꺼 두었으면 켜지 않고**, 오버레이 권한이 없을 때도 켜지 않습니다. 부팅 직후 포그라운드 서비스
  시작이 막히는 빌드를 위해 `ForegroundServiceStartNotAllowedException` 을 잡아
  20·40·60초 세 번까지 조용히 재시도합니다(크래시 없음).
- **메인 화면 가로모드 · 전체화면/제외 앱 자동 숨김 (v1.5.0)**: 펼친 메인 화면을 가로로 돌려도 옆면
  세로 기둥이 동작합니다. 메인 화면 내부 카메라(UDC)처럼 컷아웃이 없을 때는 설정에서 고른 폴백 위치
  (**왼쪽 세로 기둥** 기본 · 오른쪽 세로 · 위쪽 가로 알약 유지)에 놓입니다. 게임·영상 전체화면처럼
  상태바가 숨겨지면 알약·미니 버블을 자동으로 내리고(기본 ON), 설정의 **제외 앱** 목록에 넣은 앱이
  화면에 있을 때도 숨깁니다. 전체화면 해제·다른 앱 전환 시 즉시 다시 보입니다.
- **스마트뷰·미러링 자동 숨김 (v1.5.7)**: 스마트뷰(무선 미러링)나 케이블·DeX 로 **폰 화면이 다른 기기에
  비치는 동안**에는 알약·미니 버블을 내립니다. 폰에 보이는 화면이 TV 에 그대로 비치므로 설정 화면이나
  앱 서랍이 열려 있어도 숨기고, 연결을 끊으면 지연 없이 다시 나타납니다. 화면 녹화·캡처용 비공개
  가상 디스플레이와 폴드 보조 화면에는 반응하지 않습니다(오탐 방지). 설정의
  `스마트뷰·미러링 중 자동 숨김`(기본 ON)으로 끌 수 있습니다.
- **AOD 배터리 동기화 (v1.5.8)**: 화면이 꺼진 AOD 상태에서도 충전 중인 아일랜드의 배터리 % 가 실제
  충전량과 맞도록, **충전 중일 때만 15초마다** `BatteryManager.BATTERY_PROPERTY_CAPACITY` 와 sticky
  `ACTION_BATTERY_CHANGED` 를 직접 다시 읽습니다(비충전 시 폴링 없음). 화면이 꺼진 상태에서 잔량·충전
  상태가 바뀌면 Compose 프레임 갱신을 기다리지 않고 오버레이 창에 새 프레임을 강제로 그리며, 화면이
  다시 켜질 때(`ACTION_SCREEN_ON`)도 즉시 최신 값을 한 번 읽습니다.
- **iOS식 펼침·접힘 스프링 모션 (v1.6.0 → v1.6.2)**: 알약을 펼치고 접을 때의 움직임을 **방향이 다른 두 스프링**으로
  나눴습니다. **펼칠 때**(축소 알약 → 알림 카드 · 앱 서랍)는 감쇠비 **0.55** / 강성 **145** — 목표 크기를
  한 번 **12.63%** 넘었다가(폭 151→344dp 면 +24dp, 높이 32→236dp 면 +26dp) 약 312ms 에 정점을 찍고
  약 0.90초에 앉습니다. **접을 때**(카드 · 서랍 → 축소 알약)는 감쇠비 **0.60** / 강성 **175** — **9.48%**
  스냅-바운스, 첫 정점 약 297ms, 약 0.75초에 멈춥니다(v1.6.2: 탄성은 v1.6.1 그대로, 강성만 낮춰 약 1.31배 느리게).
  접힘 끝자락에는 표시 크기 클램프가 가리던 바운스를
  몸통 전체 `graphicsLayer` 스케일 탄성(1 → 0.95 → 1)으로 옮겨 내용 잘림 없이 통통 튀게 했습니다(v1.6.1).
  폭·높이·모서리 곡률이 함께 스프링하고 내용은 교차 페이드(420ms·120ms 지연 / 185ms, v1.6.3)됩니다. 가로모드 옆면
  세로 기둥도 같은 물리(기둥에서 카드로 스프링으로 부풀기 · 접힐 때 스프링 등장)를 씁니다. 오버슈트로 창이
  화면 끝에서 잘리지 않도록 **표시 크기만** 화면 양끝 2dp 여유 안에서 자르고, 접힐 때는 알약보다 가로 3dp·
  세로 2dp(32→30dp = 카메라 홀 높이)까지만 더 줄어들게 막습니다. 창에는 목표 크기만 알려 주며, **v1.6.4**
  에서는 v1.6.2 와 같은 `WRAP_CONTENT` 창 동작으로 돌아갔습니다(v1.6.3 의 고정 스테이지 방식은 펼치고 접을 때
  위치가 튀어 되돌림).
- **모션 끊김 개선 시도 (v1.6.3) → 되돌림 (v1.6.4) → 안전한 부분만 재적용 (v1.6.5)**: v1.6.2 실기기 피드백 “속도·탄성은 마음에 드는데 동작 사이에 약간 끊기는 느낌”을
  잡으려 v1.6.3 에서 지연 읽기·펼친 내용 고정 배치·고정 스테이지·창 지연 축소를 넣었으나, 실기기에서 펼치고 접을 때
  다른 위치로 갔다가 순간이동으로 원래 자리로 오는 현상이 생겨 **스테이지·지연 읽기 관련 변경을 모두 v1.6.2 기준으로 되돌렸습니다**.
  v1.6.3 에서 안전하게 검증된 **내용 전환 120ms 겹침**(`CONTENT_FADE_IN_DELAY_MS` 185 → 120)과 접근성 꺼짐 알림 보완만 남겼고,
  **v1.6.5** 에서는 v1.6.4 의 창 크기·위치 계산(`WRAP_CONTENT` 창)을 100% 그대로 둔 채 순수 UI/성능 최적화 2가지
  (스프링 값 지연 읽기 · 펼친 내용 고정 박스 리플로우 방지)만 다시 적용했습니다.
- **펴고 접을 때 효과음 (v1.6.7)**: 알약을 눌러 펼칠 때 **"삐욕~"**, 접을 때 **"삐곡~"** 짧은(약 115ms) 효과음이 납니다.
  펼침은 590Hz→920Hz→1240Hz 로 부드럽게 솟고, 접힘은 980Hz→720Hz→450Hz 로 꺾여 내려가며, 앞뒤를 raised-cosine 페이드로
  여닫아 딱딱거리는 팝 노이즈가 없습니다. 앱 서랍·전자 앨범을 열고 닫을 때도 한 번 울리고(펼친 카드에서 서랍으로 넘어가는
  동안은 '펼침'이 이어지므로 울리지 않음), 무음·진동 모드에서는 기기 설정과 상관없이 조용합니다.
  `SoundPool` + `USAGE_ASSISTANCE_SONIFICATION` 으로 오디오 포커스를 잡지 않아 음악·영상을 멈추지 않습니다.
  **v1.6.8** 부터는 무음·진동 모드라도 **블루투스 이어폰 등 블루투스 오디오 출력 기기**가 연결돼 있으면
  `USAGE_MEDIA` 스트림으로 그 기기(이어폰)에 들립니다(스피커폰·유선 이어폰만 있을 때는 무음·진동 모드에서
  여전히 조용).
  설정의 **`🔊 펴고 접을 때 효과음`**(기본 ON)으로 끌 수 있고, 설정 미리보기에서도 같은 소리를 들을 수 있습니다.
  **v1.6.9** 부터는 기기 볼륨을 실시간으로 따라갑니다 — 재생 직전에 기준 스트림(미디어 스트림이면 `STREAM_MUSIC`,
  아니면 `STREAM_SYSTEM`) 볼륨이 **0이면 소리를 내지 않고**, 1 이상이면 볼륨 비율을 지각 곡선(지수 1.3, 30% 이하
  약한 추가 감쇠)으로 접어 좌우 볼륨에 곱합니다. 스위치 바로 아래 **`효과음 크기` 슬라이더(10~100%, 기본 60%)**로
  효과음 자체의 크기를 기기 볼륨과 별도로 조절하고, 놓으면 그 크기로 바로 미리 들려줍니다.
- **펼침 카드 크기 조절 · 커버 화면 아이콘 잘림 수정 (v1.6.6)**: 알약을 눌러 크게 펼쳤을 때의 카드 크기를 설정의
  **`펼침 가로 크기 (Width)` · `펼침 세로 크기 (Height)`** 슬라이더(0.75×~1.35×, 기본 1.00× = v1.6.5 크기)로
  각각 조절합니다. 슬라이더를 움직이면 바로 저장되고 실행 중인 오버레이에 즉시 반영됩니다. 기본 376dp(가로)와
  카드별 208~242dp(세로)에 곱하고 화면 크기(가로·세로 −16dp)를 넘지 않게 자릅니다. 줄이면 안쪽 글자·아이콘도
  같은 비율로 작아져 잘리지 않고, 키우면 카드 여백이 넓어집니다. 또 커버 화면 접힌 알약이 실제로 그린 내용보다
  좁아지면 `17:47 + 무음 + 와이파이 꺼짐` 오른쪽 아이콘이 카메라 홀 자리에 걸려 잘리던 문제를 고쳤습니다 —
  알약이 실제 내용 폭을 레이아웃에서 실측해 하한으로 지키고, 그 실측 폭으로 홀 자리도 맞춥니다.
- **접근성 꺼짐 원탭 복구 알림 (v1.5.9 → v1.6.3 보완)**: 갤럭시(One UI)에서 하루 이틀에 한 번꼴로 상태바 터치용
  접근성 서비스(`IslandAccessibilityService`) 연결이 끊겨 일반 오버레이로 폴백되는 문제를 위해,
  아일랜드가 켜져 있는데 접근성이 끊긴 채 2초 넘게 이어지면 **"접근성 오버레이가 꺼졌어요 — 탭해서
  바로 다시 켜기"** 알림을 **한 번만** 띄웁니다. 알림을 탭하면 접근성 설정이 바로 열리고, 다시
  연결되면 알림이 저절로 사라집니다. 새 설치 직후나 앱에서 아일랜드를 끈 뒤에는 알리지 않습니다.
  **v1.6.3** 부터는 끊김 시각도 저장소에 기록해 프로세스가 재시작돼도 확인 시간이 이어지고, 알림을 실제로
  띄운 뒤에만 가드를 닫으며(권한·알림 꺼짐이면 다음 tick 에서 재시도), 잠깐 붙었다 끊기는 ‘튐’으로는 확인
  시간이 초기화되지 않습니다.
  설정의 `접근성 꺼짐 알림`(기본 ON)으로 끌 수 있습니다.
- **회전 각도별 위치 (v1.5.2)**: 메인 화면의 `0° 세로` · `90° 왼쪽` · `270° 오른쪽` 위치를 **각도마다
  따로** 저장합니다. 각도 칩을 고른 뒤 **세로 위치(Y, ±200dp)** · **가장자리 여백(±40dp)** · **카메라 홀 자리
  (±40dp)** 슬라이더로 맞추면, 폰을 그 각도로 돌린 채 알약이 그 자리에서 바로 움직입니다.
- **슬라이더 수정 · 커버 가로 보정 · 카메라 홀 가이드 원 (v1.5.3)**: 슬라이더가 **정수 반올림 고정**
  때문에 끌어도 막대가 꼼짝하지 않던 문제를 고쳤고(드래그 중에는 소수초안으로 부드럽게), `카메라 홀 자리`
  보정이 기둥 안 빈 자리와 창 위치에서 서로 상쇄되던 것을 없애 **홀(과 가이드 원)이 화면에서 바로 위/아래로
  움직입니다**. **커버 화면**에도 `0° 세로 | 90° 왼쪽 | 270° 오른쪽` 각도 칩과 보정 슬라이더를 추가했고,
  **하얀 카메라 홀 가이드 원**을 접힌 알약·세로 기둥의 30dp 홀 자리 테두리에 그립니다 — 설정 화면이 열려
  있으면 자동으로 보이고, 설정의 `카메라 홀 가이드 원 표시`(기본 OFF)로 상시 표시합니다.

## 핵심 기능

| 기능 | 구현 위치 |
| --- | --- |
| 오버레이 서비스 (`TYPE_APPLICATION_OVERLAY`, Foreground Service) | `IslandOverlayService.kt` |
| **재부팅·업데이트 후 자동 실행 (v1.4.2)** — `RECEIVE_BOOT_COMPLETED` + `IslandBootReceiver`(`BOOT_COMPLETED`·`QUICKBOOT_POWERON`·`MY_PACKAGE_REPLACED`) → 켜 둔 상태(`IslandPrefs.enabled`)·오버레이 권한·미실행일 때만 시작. 리스너·접근성 서비스 재연결에서도 한 번 더 시도하고 중복 시작은 막음. `ForegroundServiceStartNotAllowedException` 은 잡아서 20·40·60초 재시도 3회 | `AutoStartPolicy.kt`, `IslandBootReceiver.kt`, `AndroidManifest.xml`, `IslandNotificationListener.onListenerConnected()`, `IslandAccessibilityService.onServiceConnected()` |
| 접근성 오버레이 (`TYPE_ACCESSIBILITY_OVERLAY`) — 상태바 맨 위에서도 터치를 직접 받고, 꺼져 있으면 위 방식으로 자동 폴백 (창은 항상 하나) | `IslandAccessibilityService.kt`, `res/xml/accessibility_service_config.xml`, `IslandOverlayService.rebindOverlay()` |
| 상태바·카메라 홀 위까지 올라가는 창 (`FLAG_NOT_FOCUSABLE \| FLAG_LAYOUT_IN_SCREEN \| FLAG_LAYOUT_NO_LIMITS`) — 메모 입력 때만 포커스를 잠시 허용 | `IslandOverlayService.showOverlay()`, `enableKeyboard()` |
| 커버/메인 화면 자동 감지 (`screenWidthDp`, `ComponentCallbacks`, DisplayMetrics 보정) | `IslandOverlayService.onConfigurationChanged()`, `syncScreenFromMetrics()` |
| 화면별 X/Y/배율 독립 저장 (`SharedPreferences`) | `IslandPrefs.kt` |
| **카드 목록 + 좌우 스와이프 + 점 표시** (`activeItems` / `activeIndex`) | `IslandRepository.kt`, `ui/IslandView.kt` |
| **현재 날씨·기온** — `LocationManager`(없으면 동탄 37.1634,127.1133) + Open-Meteo, 30분 캐시 | `WeatherMonitor.kt` |
| **내비·배달 실시간 진행** — Ongoing/Navigation/주요 앱 패키지 파싱, 음악과 별도 슬롯 | `LiveActivityParser.kt`, `IslandNotificationListener.kt` |
| **블루투스 연결 팝업** — ACL_CONNECTED / BATTERY_LEVEL_CHANGED, 5초 카드 | `BluetoothMonitor.kt` |
| **알림 액션·원터치 답장** (`PendingIntent` + `RemoteInput.addResultsToIntent`) | `IslandNotificationListener.readActions()`, `IslandNotificationGateway`, `ui/IslandView.kt` |
| 음악 컨트롤 (`NotificationListenerService` + `MediaSessionManager`) | `MediaMonitor.kt`, `IslandNotificationListener.kt` |
| 음악 칸에서 앱 열기 — 앨범 아트·제목 또는 `앱 열기` 를 누르면 `sessionActivity` → 런처 인텐트 순서로 재생 앱이 열림 | `ui/IslandView.kt`, `IslandOverlayService.openMediaApp()`, `MediaMonitor.launchCurrentApp()` |
| 알림 팝업 (카톡·문자·일반 앱, 최근 5개) — 상태바에 남아 있는 동안 유지, 누르면 그 알림 화면으로 (v1.2.2) | `IslandNotificationListener.kt` → `IslandBridge` |
| 충전 상태·배터리 % (`ACTION_BATTERY_CHANGED`) · **AOD 배터리 동기화 (v1.5.8)** — 충전 중 15초 직접 조회(`BATTERY_PROPERTY_CAPACITY`)·화면 꺼짐 강제 리드로 | `IslandOverlayService.registerBattery()`, `BatterySyncPolicy.kt`, `SystemStatusMonitor.kt` |
| **접근성 꺼짐 원탭 복구 알림 (v1.5.9)** — 접근성 연결이 2초 넘게 끊긴 채면 고우선 채널로 한 번만 알림, 탭 → `ACTION_ACCESSIBILITY_SETTINGS`(폴백: 앱 설정 → 시스템 설정), 재연결 시 자동 취소·가드 리셋. 새 설치·아일랜드 끄기·토글 끄기는 오탐 없음 | `AccessibilityAlertPolicy.kt`, `IslandOverlayService.evaluateAccessibilityDrop()`, `IslandAccessibilityService.onServiceConnected()`, `MainActivity.handleAccessibilityAlertIntent()`, `IslandPrefs.remindAccessibilityDrop` |
| 기본 상태 기기 상태 읽기 (시계·배터리·날씨·Wi-Fi·소리·알람·비행기 모드) | `SystemStatusMonitor.kt` |
| 퀵 타이머(1분/5분/정지, +1분) | `IslandOverlayService` |
| **앱 서랍 (꾹 누르기, 최대 5개)** — 실제 아이콘·이름, 탭하면 즉시 실행. **v1.4.1**: 알약 아래 별도 패널을 없애고 알림 카드와 **같은 몸통**을 같은 스프링으로 자라게 함(내용은 120ms 늦게 420ms 페이드, v1.6.3) | `AppDrawer.kt`, `ui/IslandView.kt`, `ui/IslandMotion.kt`, `ui/MainScreen.kt` |
| **상용구 · 빠른 메모 (v1.3.0)** — 꾹 누른 패널 위쪽 탭에서 바로 전환, 상용구 한 번 탭 = 클립보드 복사, ＋ 새 메모는 키보드로 입력 | `SnippetStore.kt`, `ui/IslandView.kt`, `IslandOverlayService.kt`, `ui/MainScreen.kt` |
| **전자 앨범** — 사진 등록(1080px JPEG)·미니 썸네일·확장 보기·10초 슬라이드·**정말 새 알림일 때만** 자동 꺼짐 (v1.2.1), ✕ 터치 영역 40dp·가운데 탭 닫기 (v1.3.0), ✕·닫기 = **앨범 모드 완전 종료** (v1.3.1) | `AlbumStore.kt`, `ui/IslandView.kt`, `IslandOverlayService.kt`, `AlertKeyTracker.kt`, `IslandRepository.kt` |
| 권한 온보딩 + 미리보기 + 시뮬레이션 버튼 | `MainActivity.kt`, `ui/MainScreen.kt` |
| 알약 UI/애니메이션 | `ui/IslandView.kt`, `ui/IslandWidth.kt` |
| **동적 가로 폭 (v1.3.2)** — Idle 은 그릴 글자를 글꼴 그대로 잰 폭 + 홀 30dp, Compact 는 내용 글자 수로 240~296dp, 스프링으로 확장·축소(v1.6.2: 펼침 0.55/145 · 접힘 0.60/175). 카메라 홀 정렬을 위해 오버레이 창 X 를 보정 | `ui/IslandWidth.kt`, `ui/IslandView.kt`, `IslandOverlayService.onIslandMetrics()` |
| **펼침·접힘 스프링 모션 (v1.6.0 → v1.6.2)** — `IslandMotion` 에 펼침(0.55/145, 한 번 12.63% 오버슈트, 정점 312ms·정착 905ms) · 접힘(0.60/175, 9.48% 스냅-바운스, 정점 297ms·정착 755ms) 스프링을 두고 `Animatable` 로 방향별로 적용. 표시 크기는 화면 안전 상한(양끝 2dp)과 접힘 스쿼시 하한(가로 3dp · 세로 2dp)으로 클램프하되, 접힘 끝자락은 `collapseBounceScale` 로 몸통 `graphicsLayer` 스케일 1 → 0.95 → 1 탄성을 더합니다. 창에는 목표값만 전달. 분리형 미니 원도 펼침 스프링으로 등장하고 데이터가 사라질 때 420ms 자리를 지키며 260ms 페이드로 접혀 나갑니다. 옆면 세로 기둥은 실측한 기둥 크기에서 카드로 스프링 부풀기 · 접힘 스프링 등장 | `ui/IslandMotion.kt`, `ui/IslandView.kt`, `IslandOverlayService.targetXFor()` |
| **가로 길이 · 카메라 홀 위치 (v1.3.7)** — 화면별 `widthScale`(0.70~1.80×)은 Idle·Compact **가로 폭에만** 곱해지고(세로 두께 32/36dp·글자·아이콘은 `scale` 그대로), `cameraGapOffsetDp`(−40~+40dp)는 알약 안 30dp 홀 자리를 좌우로 옮기되 오버레이 창을 반대로 옮겨 홀은 실제 카메라 위에 유지. 값은 커버/메인 독립 저장·초기화 | `ui/IslandWidth.kt`, `ui/IslandView.kt`, `IslandPrefs.ScreenProfile`, `ui/MainScreen.kt` |
| **분리형 미니 원 (v1.3.8)** — 카드가 2개 이상이고 설정이 켜져 있으면 2순위 활동을 알약 옆 **7dp 간격·30dp 원**으로 분리(자리가 좁으면 왼쪽·최소 22dp로 축소, 홀 양옆 여유를 미리 빼 두어 화면 밖으로 나가지 않음). 원을 탭하면 그 활동을 메인으로 올리고 확장 카드를 엶. 옆면 세로 기둥에서는 기둥 아래에 붙음 | `ui/MiniBubble.kt`, `ui/IslandView.kt`, `IslandOverlayService.promoteSecondary()`, `IslandPrefs.miniBubble` |
| **오버레이 창 크기 동기화 (v1.3.2)** — 창은 항상 `WRAP_CONTENT`(알약 바깥 투명 여백 0). 알약이 커지면 즉시 따라가고, 줄어들면 애니메이션이 끝난 뒤(접힘 스프링 기준 ≈780ms, v1.6.2) 창·터치 영역을 실제 알약 폭으로 확정 | `OverlayWindowPolicy.kt`, `IslandOverlayService.settleWindowSize()` |
| **화면 회전·카메라 컷아웃 추적 (v1.3.4)** — `WindowManager.currentWindowMetrics.windowInsets.displayCutout` + 창 인셋 리스너로 회전·접힘/펼침마다 컷아웃 위치를 다시 읽어 어느 변(TOP/LEFT/RIGHT)인지 판정. 옆면이면 세로 알약, 위쪽이면 홀 중심 정렬 | `ui/CutoutPlacement.kt`, `IslandOverlayService.refreshCutout()` |
| **옆면 정방향 세로쓰기 기둥 (v1.3.6)** — 글자를 회전하지 않고 **한 글자씩 위→아래**로 쌓아(상소문식) 폭 34dp(Compact 36dp)를 지킴. 시각은 `11`/`08` 두 줄, 6~8글자를 넘으면 세로 말줄임 `⋮`, 화면 높이에 맞춰 줄 수를 줄임. 30dp 홀은 컷아웃 중심에 맞춤. 메인 화면·토글 OFF 는 가로 알약 유지 | `ui/VerticalPill.kt`, `ui/IslandView.kt`, `IslandPrefs.landscapeIsland`, `ui/MainScreen.kt` |
| **회전 각도별 위치 (v1.5.2)** — 메인 화면 90°/270° 를 따로 저장(`RotationProfile`: Y ±200dp · 가장자리 여백 ±40dp · 홀 자리 ±40dp). 지금 회전에 맞는 값만 `targetLayout()` 이 적용하고, 0° 는 기존 `ScreenProfile` 그대로. 설정은 `0° 세로`/`90° 왼쪽`/`270° 오른쪽` 칩 + 각도별 초기화 | `IslandPrefs.RotationProfile`, `IslandOverlayService.targetLayout()`, `ui/CutoutPlacement.pillarInsetPx()`, `ui/IslandView.VerticalIslandPill()`, `ui/MainScreen.kt` |
| **슬라이더 고정 수정 · 커버 가로 보정 · 카메라 홀 가이드 원 (v1.5.3)** — `SliderRow` 에 소수 초안(draft)을 두어 정수 반올림으로 막대가 멈추지 않게 함. 커버 화면 90°/270° 를 `coverRotation90/270`(키 `cover_rot*`)로 따로 저장하고 `activeRotationProfile()` 이 커버·메인 모두 지금 회전 값을 적용. `verticalHoleCenterYPx()` 로 `홀 자리` 를 목표 홀 중심에 더해 상쇄 제거. `showHoleGuide` 토글 + 설정 화면 포그라운드(`IslandPrefs.guidePreview`) 동안 하얀 2dp 가이드 원을 가로 알약·세로 기둥 30dp 홀 자리에 그림 | `IslandPrefs.coverRotation*`, `IslandOverlayService.activeRotationProfile()`, `ui/CutoutPlacement.verticalHoleCenterYPx()`, `ui/IslandView.kt`, `ui/MainScreen.SliderRow()`, `MainActivity.kt` |

## 사용 방법

1. APK 설치 → 앱 실행
2. **다른 앱 위에 표시** 권한 허용 (`설정 → 앱 → 특별한 접근 → 다른 앱 위에 표시`)
3. **알림 접근** 권한 허용 (음악·알림·내비·배달 표시에 필요)
   - 추가 선택: **접근성 오버레이** (`설정 → 접근성 → 설치된 앱 → 폴드 다이나믹 아일랜드 (상태바 터치)`)
     를 켜면 상태바 맨 위(카메라 홀 자리)에서도 알약 터치가 바로 됩니다. 접근성의 '다른 앱 위에 표시'만
     있어도 아일랜드는 뜨고, 화면 내용은 읽지 않습니다.
   - 추가 선택: **위치 (현재 동네 날씨용)** — 허용하지 않아도 동탄 기본 좌표로 날씨를 보여 줍니다.
   - 추가 선택: **블루투스 기기** — 허용해야 이어폰·워치 연결 팝업에 기기명·배터리가 나옵니다.
4. **아일랜드 표시** 스위치를 켭니다.

권한을 주기 전에도 상단 **미리보기** 카드에서 알약을 눌러 확장/축소를 해 볼 수 있고,
`상태 테스트` 카드의 **음악 / 카톡 알림 / 내비 / 배달 / 답장 알림 / 블루투스 / 타이머 / 충전** 버튼으로
각 상태를 바로 확인할 수 있습니다. 여러 버튼을 함께 켜면 **알약을 좌우로 밀어 카드를 넘기는** 동작까지 미리보기에서 확인됩니다.

## 상용구 · 빠른 메모 (v1.3.0)

- 아일랜드를 **꾹 누르면** 패널 위쪽에 `앱 서랍` | `상용구·메모` 탭이 나옵니다. 한 번 탭으로 오가며,
  마지막으로 본 탭을 기억해 다음에 그 탭으로 바로 열립니다.
- **상용구** 를 한 번 탭하면 본문이 클립보드에 복사되고 `복사됨!` 토스트와 함께 패널이 닫힙니다.
  바로 다른 앱에 붙여넣으면 됩니다.
- **＋ 새 메모** 를 누르면 그때만 오버레이 창이 키보드를 받습니다(`FLAG_NOT_FOCUSABLE` 일시 해제 +
  `SOFT_INPUT_STATE_ALWAYS_VISIBLE`). 저장·취소·패널이 닫히면 곧바로 원래대로 돌아가 다른 앱의 터치·키 입력을
  막지 않습니다. 메모는 탭하면 복사, ✎ 는 수정, ✕ 는 삭제입니다.
- 앱 설정의 **`상용구 · 빠른 메모`** 카드에서 상용구를 추가·수정·삭제하고, 빠른 메모를 직접 추가하거나
  저장된 메모를 복사·삭제할 수 있습니다. (오버레이 키보드가 안 뜨는 기기에서도 메모를 넣을 수 있는 길입니다)
- 저장은 `SharedPreferences`(한 줄씩 이스케이프한 자체 형식)로 하며, 탭·줄바꿈·역슬래시가 들어가도 그대로 다시 읽힙니다.
  같은 제목의 상용구를 다시 추가하면 새로 쌓지 않고 그 항목을 고칩니다.
- 처음 한 번만 예시 상용구 3개(인사말·감사 인사·자리 비움)를 넣습니다. 주소·회사명처럼 확인되지 않은 정보는 넣지 않았습니다.

## 분리형 미니 원 (v1.3.8)

애플 다이나믹 아일랜드가 옆에 하나 더 띄우는 **작은 원**을 따라한 것입니다.

```
  음악이 메인, 알림이 2순위          옆면 기둥(가로 회전)
                               ┌────┐
  ┌──────────────────┐  ●      │ 🎵 │
  │ 9:12  ♪ ── 🎵 88% │         │ AP │
  └──────────────────┘         │ T. │
         ↑ 7dp 간격            ├────┤
                               │ 홀 │
                               ├────┤
                               │88% │
                               └────┘
                                 ●   ← 2순위 원
```

- **언제 뜨나**: 살아 있는 카드가 **2개 이상**일 때(음악 + 알림, 내비 + 타이머 …). 1순위(목록 앞쪽)가
  메인 알약, 그다음이 미니 원입니다. 설정의 `분리형 미니 버블`(기본 ON)을 끄면 예전처럼 알약 하나만 뜨고
  좌우 스와이프로만 넘깁니다. 확장 카드·앱 서랍·전자 앨범을 펼친 동안에는 자리를 비웁니다.
- **무엇이 보이나**: 원 안은 모드별로 다릅니다 — 음악 **초록 이퀄라이저**, 타이머 **남은 비율 고리 + ⏱**,
  내비·배달 **진행률 고리 + 🧭/🛵**, 알림 **앱 아이콘 + 노란 점(새 알림)**, 충전 **초록 ⚡**,
  블루투스 **기기 아이콘(🎧/⌚/🔊)**. 알약과 같은 리얼 블랙 + 얇은 테두리라 '형제'처럼 보입니다.
- **탭하면**: 그 활동이 메인 알약으로 올라오고 **확장 카드가 열립니다** — 알림이면 답장 칩까지, 음악이면
  재생 컨트롤까지 바로 나옵니다(`IslandOverlayService.promoteSecondary()`). 짧은 진동 한 번으로 알려 줍니다.
  알약의 탭(확장)·꾹 누르기(앱 서랍)와는 따로 떨어진 터치 영역이라 서로 부딪히지 않습니다.
- **폭·위치 보정** (`ui/MiniBubble.kt`, 순수 함수): 카메라 홀은 화면 가운데 고정이라 알약도 홀을 중심으로
  놓입니다. 원이 한쪽에 들어가려면 반대쪽에도 같은 여유가 필요하므로 알약 폭 계산에서
  `간격 + 최소 지름` 의 **2배**를 미리 빼 두고(`IslandWidth.idleWidthDp(..., reserveDp)`), 남는 자리에 따라
  **오른쪽 → 왼쪽 → 지름 축소(30→22dp) → 그리지 않음** 순서로 결정합니다. 창(터치 영역)은
  `알약 + 간격 + 원` 만큼 넓어지고, 그 절반만큼 창 X 를 옮겨 **카메라 홀은 제자리**에 남깁니다.
- 단위 테스트 `MiniBubbleTest`(15) 로 2순위 선택·좌우 뒤집힘·지름 축소·화면 밖 넘침·배율 1.8× 클램프를,
  `IslandSettingsTest` 에 토글 기본값(ON)을 고정했습니다.

## 화면 회전 · 옆면 정방향 세로쓰기 (v1.3.6)

- **커버 화면을 가로로 돌리면** 카메라 홀이 화면 옆면(`LEFT`/`RIGHT`)으로 가고, 그 옆면에 알약이 붙습니다.
  v1.3.6 부터는 **글자를 회전하지 않고 세워 한 글자씩 위에서 아래로** 내려씁니다 — 조선시대 상소문처럼
  고개를 기울이지 않고 읽히고, 폭은 **34dp**(Compact 36dp)로 v1.3.5 만큼 날씬합니다.
  ```
    ┌────┐            ┌────┐
    │ 11 │            │ 📮 │  ← 앱 아이콘
    │ 08 │            │ 우  │  ← 앱 이름 세로쓰기(5글자까지)
    │ 🔊 │            │ 체  │
    ├────┤            ├────┤
    │ 홀 │  30dp      │ 홀 │  30dp
    ├────┤            ├────┤
    │ 7° │            │ 배  │  ← 알림 제목 세로쓰기(8글자까지, 넘으면 ⋮)
    │ ⚡ │            │ 송  │
    │61% │            │ 조  │
    └────┘            │61% │
                      └────┘
  ```
  - **시각(`11:08`)**: 34dp 폭 안에 정방향으로 들어가도록 `11` 위 / `08` 아래 **두 줄**(SemiBold 12.5sp,
    줄 높이 14dp)로 나눠 씁니다(`VerticalPill.clockLines`).
  - **날씨(`7°`)·배터리(`61%`)**: 각각 한 줄(11sp / 10.5sp). 충전 중이면 배터리 위에 작은 초록 ⚡.
  - **앱 이름·알림 제목·곡 제목**: 1글자 = 1줄(`신한투자` → 신·한·투·자). 공백은 줄을 차지하지 않고,
    이모지(ZWJ 가족·피부색·국기·❤️)는 한 덩어리로 묶습니다. 6글자(Compact 8글자)를 넘으면 마지막 줄이
    세로 말줄임 `⋮` 가 됩니다(`VerticalPill.toVerticalLines`).
  - **높이**: 내용에 맞춰 자동으로 늘고, 화면이 낮으면(멀티윈도우) 세로 글자 줄 수를 줄여
    화면 위아래 8dp 여유 안에 들어갑니다(`VerticalPill.maxTextCharsForHeight`).
  - 30dp 카메라 홀 자리는 가운데를 비우고, Compose 가 실제로 잰 홀 중심을 `IslandMetrics` 로 돌려
    컷아웃 중심 높이에 맞춥니다. 홀은 항상 기둥 가로 가운데라 창 X 보정이 필요 없습니다.
- **펼친 메인 화면은 제외**: 메인 화면(`isMainScreen`)에서는 가로로 돌려도 세로 기둥으로 바꾸지 않고
  지금까지의 상단 가로 알약을 그대로 씁니다 (`CutoutPlacement.orientationFor(..., isMainScreen = true)`).
- **설정 토글 — 가로모드 아일랜드**: 앱 설정의 `아일랜드 표시` 카드에 ON/OFF 스위치를 두었습니다(기본 ON).
  끄면 커버 화면을 가로로 돌려도 상단 가로 알약 그대로입니다 (`IslandPrefs.landscapeIsland`).
  설정을 바꾸면 오버레이가 즉시 다시 판정합니다(서비스가 `IslandPrefs.flow` 에서 `refreshCutout()` 호출).
- **확장 카드·앱 서랍·상용구·메모·전자 앨범**은 지금처럼 **정방향 가로 글씨**로 화면 안쪽에 펼쳐집니다.
- 단위 테스트 `VerticalPillTest`(15) 로 폭·두 줄 시각·세로쓰기 변환(공백/영문/이모지/`⋮` 절단)·
  높이 클램프를 고정했습니다.

## 화면 회전 · 옆면 세로 기둥 (v1.3.4)

- **카메라 홀이 어디로 갔는지 따라갑니다.** `WindowManager.currentWindowMetrics.windowInsets.displayCutout`
  의 `boundingRects` 를 우선 읽고, 비어 있으면 `View.setOnApplyWindowInsetsListener` 가 알려 준 값을 씁니다.
  회전·접힘/펼침(`onConfigurationChanged`)·창 인셋 변경·2초 주기 확인에서 다시 읽습니다.
- **어느 변인지 판정** (`ui/CutoutPlacement.kt`, 순수 함수): 화면 변에 닿은 컷아웃 중 가장 큰 것을
  전면 카메라로 보고, 사각형 비율로 `TOP` / `LEFT` / `RIGHT` / `BOTTOM` 을 정합니다. 홀이 없으면(메인 화면 UDC)
  `NONE` 으로 두고 지금까지의 상단 중앙 배치를 그대로 씁니다.
- **가로 + 위쪽 홀**: 가로 알약을 쓰되, 30dp 홀 중심을 컷아웃 중심(`centerX`, `centerY`)에 정확히 앉기도록
  창의 `gravity`·`x`·`y` 를 계산합니다(사용자의 세로 X/Y 보정값은 세로 모드에서만 씁니다).
- **가로 + 옆면 홀(LEFT/RIGHT) — 세로 기둥**:
  - 글씨는 **회전시키지 않고 정방향** 그대로 두고 30dp 카메라 홀 자리를 가운데 비웁니다.
  - **평소(Idle)**: 폭 **58dp × 배율** ('12:59'·'⚡100%' 가 한 줄로 들어가는 폭) — 위 `시계` + 진동·비행기·Wi-Fi
    미니 아이콘, 아래 `앨범 썸네일 · 날씨 기온 · 배터리 %(충전 ⚡)`.
  - **Compact**: 폭 **68dp × 배율** — 위 `아이콘 + 앱 이름`, 아래 `제목 · 보낸 사람/목적지 · 배터리 %`.
    화면이 좁으면 `화면 폭 - 8dp` 로 클램프합니다.
  - 기둥의 홀 중심을 컷아웃 중심 높이에 맞추고, 화면 위아래로 나가지 않게 가둡니다.
  - **확장·앱 서랍·메모·전자 앨범**: 기둥을 탭/꾹 누르면 화면 안쪽(LEFT면 오른쪽, RIGHT면 왼쪽)으로 펼쳐지고,
    창을 컷아웃 깊이 + 6dp 만큼 안쪽으로 들여 카드가 컷아웃에 가려지지 않게 합니다.
- 단위 테스트 `CutoutPlacementTest`(17)·`VerticalPillTest`(8) 추가.

## 동적 가로 크기 (v1.3.2)

- **평소(Idle) 알약이 확 작아집니다.** 폭을 248~256dp 로 고정해 두던 것을, 실제로 그릴 글자
  (시각 `0:34` · 날씨 `☁️8°` · 배터리 `80%` · ⚡ · 썸네일)를 **글꼴 그대로 잰 폭**으로 바꿨습니다.
  - 날씨 없음 약 **117dp**, 날씨 약 **151dp**, 충전 중 약 **164dp**, 전자 앨범 썸네일까지 있으면 약 **187dp**
    (v1.3.1 고정 248dp 대비 **25% 짧아짐**). `11°`·`100%` 처럼 자리수가 늘거나 `-12°` 여도 측정값이 함께
    커져 글자가 잘리거나 `...` 되지 않습니다.
  - 시각은 **왼쪽 끝이 아니라 카메라 홀 쪽**, 날씨·배터리는 **홀 쪽**에 붙여 가운데 검은 빈 공간을 없앴습니다.
- **카메라 홀 정렬 보정**: Idle 알약은 왼쪽(시각)보다 오른쪽(날씨·배터리) 내용이 길어 30dp 홀이 알약
  가운데가 아닙니다. Compose 가 알려 준 보정값(dp)만큼 오버레이 **창 X 를 옮겨** 홀이 실제 카메라 홀에
  정확히 앉습니다. (화면별 X 보정값은 그대로 유지 — 그 위에 더해집니다)
- **알림이 오면 가로로 늘어납니다**: Compact 는 내용 글자 수에 따라 **240dp(짧은 알림) ~ 296dp(긴 알림·곡 제목)**,
  알약을 확인·삭제(`CLOSE`)하면 평소 폭으로 **다시 줄어듭니다**. 애니메이션은 `spring(dampingRatio 0.78, stiffness 380)` → v1.6.0 에서 펼침 `0.62/520` · 접힘 `0.70/600` 으로, v1.6.1 에서 펼침 `0.55/250` · 접힘 `0.60/300` 으로 나뉘었고, v1.6.2 에서 속도만 늦춰 펼침 `0.55/145` · 접힘 `0.60/175` 가 되었습니다.
- **터치 통과**: 오버레이 창은 항상 `WRAP_CONTENT` 로 **알약과 정확히 같은 크기**입니다(투명 여백 0).
  알약이 커지면 창도 즉시 따라 커져 잘리지 않고, 줄어들면 애니메이션이 끝난 뒤(≈320ms)
  창 크기를 다시 계산해 확정합니다 — 작아진 알약 바깥이 아래 앱의 상단 버튼(뒤로가기·검색·메뉴) 터치를
  가로막지 않습니다. 꾹 누른 앱 서랍이 열리면 창은 **알약 홀 자리에 그대로** 두고 서랍 폭만큼만
  넓어집니다(알약은 제자리 — v1.3.9).
- 단위 테스트 `IslandWidthTest`(12)·`OverlayWindowPolicyTest`(4) 추가.

## 전자 앨범 닫기 (v1.3.1)

- 확장된 앨범에서 `✕` · 아래 `닫기` 칩 · **사진 가운데 짧은 탭** 은 모두 `IslandAction.CLOSE` 로
  **전자 앨범 모드를 완전히 끝냅니다** (`albumActive = false`, `albumLastAdvance = 0L`, 확장 해제).
- v1.3.0 까지는 큰 사진만 접혀도 알림·음악과 함께 있던 앨범 카드가 목록에 그대로 남아, 알약이 계속
  `전자 앨범 17 / 20` 을 보여 주었습니다. 이제 닫으면 그 카드 대신 이웃 카드(알림·음악·타이머)를 보고,
  남는 카드가 없으면 평소 **시계·날씨(IDLE)** 알약으로 돌아갑니다(`IslandRepository.selectAside`).
- 앨범 카드는 목록에 한 칸 남아 있어 필요하면 좌우 스와이프로 다시 만나 열 수 있습니다.
- 회귀 테스트 `IslandRepositoryTest` 6개 추가.

## 전자 앨범 닫기 (v1.3.0)

- 확장된 앨범의 `✕` 는 **터치 영역 40dp**(보이는 원 30dp)로 키우고 상단 여백을 `top 10dp / end 10dp` 로 넓혀,
  모서리에서 살짝 빗나가도 눌립니다. 상단 바 여백을 잘못 눌러 사진이 넘어가던 문제도 함께 막았습니다.
- 사진 **가운데를 한 번 짧게 탭**해도 앨범이 닫히고, 아래쪽에 `닫기` 칩도 하나 더 있습니다.

## 폴드 커버/메인 화면 보정

- 앱이 `Configuration.smallestScreenWidthDp >= 600`(짧은 변 기준)이면 **메인 화면(펼침)**,
  아니면 **커버 화면(접힘)** 으로 판단합니다. 회전해도 판정이 흔들리지 않도록 짧은 변으로
  판단하고, `ComponentCallbacks` + 0.5초 주기 DisplayMetrics 로 접힘/펼침을 따라갑니다.
- `화면별 위치 보정` 카드에서 **커버 / 메인** 탭을 골라 각각 `X`, `Y`, `크기`, **`가로 길이`**, **`카메라 홀 위치`** 를 따로 저장합니다.
  - 기본값: 커버 `X 0dp`, 메인 `X +74dp` (오른쪽 카메라 홀 기준), Y `4dp`, 배율 `1.00×`,
    **가로 길이 커버 `1.00×` · 메인 `1.25×`**(v1.3.7: 펼친 화면은 넓으니 처음부터 조금 길게), 홀 위치 `0dp`
  - 슬라이더 범위: **X −360 ~ +360dp**, **Y −60 ~ +200dp** (v1.0.2부터 확장). 메인 화면
    오른쪽 카메라 홀처럼 화면 끝에서 160dp 이상 떨어진 곳까지 옮길 수 있습니다.
  - **가로 길이 −0.70× ~ 1.80×** (v1.3.7): 알약의 **가로 폭만** 늘입니다. 세로 두께(32/36dp)·글자·
    아이콘은 `크기` 슬라이더만 따르므로, `크기` 처럼 가로·세로가 같이 커지지 않습니다.
  - **카메라 홀 위치 −40 ~ +40dp** (v1.3.7): 알약 안의 30dp 카메라 홀 자리를 오른쪽(+)·왼쪽(−)으로
    옮깁니다. 홀은 실제 카메라 위에 그대로 있고 알약 몸통이 그만큼 움직이며, 반대쪽 시계·배터리는
    제자리에 남습니다(홀을 옮긴 만큼 알약 폭도 2배로 늘어 글자가 잘리지 않습니다).
  - 슬라이더를 움직이면 오버레이 위치·폭이 **즉시** 반영됩니다.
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

## v1.6.9 변경

### 1) 효과음이 기기 볼륨을 따라가고 크기를 슬라이더로 조절
- **요청**: 박희준 님 `"다이나믹 아일랜드 소리를 음량에 따라 조절되게 가능할까 소리를 작게 해도 효과음은 크네"`.
- **원인**: `IslandSoundPlayer` 가 `SoundPool.play(id, 1f, 1f, …)` 로 항상 100% 로 재생했고, 시스템 스트림
  (`STREAM_SYSTEM`)은 사용자가 줄이는 미디어·벨소리 볼륨과 따로 움직여 다른 스트림이 크게 들릴 수 있었습니다.
- **기기 볼륨 반영 (`IslandSoundPolicy.kt`, `IslandSoundPlayer.kt`)**
  - 재생 직전에 기준 스트림의 `AudioManager.getStreamVolume` / `getStreamMaxVolume` 을 읽습니다.
    기준 스트림은 `mediaStream == true`(블루투스 연결 · 무음/진동 모드)면 `STREAM_MUSIC`,
    `false`(벨소리 모드 + 블루투스 없음)면 `STREAM_SYSTEM` (`IslandSoundPolicy.referenceStream`).
  - **스트림 볼륨이 0이면 재생하지 않습니다** (`playVolume == 0` → `play()` 가 `false` 반환, 다른 스트림으로 새지 않음).
  - 1 이상이면 `linear^1.3` 지각 곡선 + 30% 이하 구간에서 최대 20% 약한 추가 감쇠(`streamVolumeFactor`)를
    `SoundPool.play()` 좌우 볼륨에 적용합니다. `SoundPool` 이 스트림 볼륨을 한 번 더 곱하므로 지수는 1.6 보다
    완만한 1.3 으로 두어 낮은 볼륨에서 안 들리는 일을 막았고, 볼륨 0 만 0이며 1 이상 단계는 모두 > 0 입니다.
  - 최종 좌우 볼륨 = `사용자 슬라이더(10~100%) × streamVolumeFactor` (`IslandSoundPolicy.playVolume`).
- **설정 (`IslandPrefs.kt`, `ui/MainScreen.kt`, `MainActivity.kt`)**
  - `soundVolumePercent` 추가(저장 키 `sound_volume_percent`, 기본 **60**, 범위 **10~100** — `clampSoundVolumePercent`).
  - 설정의 `🔊 펴고 접을 때 효과음` 스위치 **바로 아래**에 `효과음 크기` 슬라이더(기존 `SliderRow` 톤, `-10/-5/+5/+10`
    칩, 1% 단위)를 추가했습니다. 스위치가 꺼져 있으면 숨깁니다.
  - 슬라이더를 놓거나 칩을 누르면 그 크기로 바로 한 번 미리 들려주고, `▶ 미리 듣기 (펼침)` · `기본값 (60%)` 버튼을
    두었습니다. 미리듣기도 실제와 같은 스트림·볼륨 규칙(무음·진동 + 블루투스 없음이면 조용)을 따릅니다.
  - `IslandOverlayService.syncExpandSound()` · `MainActivity` 미리보기가 `IslandPrefs.settings.soundVolumePercent` 를
    `play()` 에 전달합니다.

### 2) 검증
- 단위 테스트 **397개 전체 통과** (`IslandSoundPolicyTest` 27개 — v1.6.8 20개 + 신규 7개: 기본값·슬라이더 클램핑
  10~100, 기준 스트림(`STREAM_MUSIC`/`STREAM_SYSTEM`), 볼륨 0 음소거·최대 볼륨 감쇠 없음, 지각 곡선·30% 이하 약한
  추가 감쇠·0 아님, 최종 볼륨 = 슬라이더×기기 곡선, 벨소리 모드 + `STREAM_SYSTEM` 0이면 재생 안 함, 저장·클램핑).
- `lintDebug` 오류 0 (경고 13), `assembleDebug` 성공, `apksigner verify` 통과
  (v1.6.8 과 같은 debug 키 SHA-256 `45887948f1b87275cc2c2d17a650c463138168d67878a663ea518e683951fd09`).
- `versionCode = 46`, `versionName = "1.6.9"` → `downloads/fold-dynamic-island-v1.6.9.apk`
  (10,082,844 bytes, SHA-256 `93ad6513c8cf84d1dc36ff3737ca8e152a087d6c69d11ad9f1efc650e9987df5`).
- **실기기 확인은 아직 없습니다** — 설치 후 볼륨을 낮췄을 때 효과음이 함께 작아지는지, 슬라이더 10~100% 와
  기본 60% 체감, 볼륨 0에서 조용한지 확인해 주세요.

## v1.6.8 변경

### 1) 무음·진동 모드에서도 블루투스 이어폰으로 효과음
- **요청**: 진동·무음 모드여도 블루투스 이어폰(오디오 기기)이 연결돼 있으면 '삐욕·삐곡' 효과음이 이어폰으로 들리도록 수정.
- **판별 (`IslandSoundPolicy.kt`, `IslandSoundPlayer.kt`)**
  - `IslandSoundPolicy.shouldPlay(enabled, ringerMode, bluetoothConnected = false)` · `decide(...)` ·
    `IslandExpandSoundTracker.onStateChanged(...)` 에 `bluetoothConnected` 를 추가해
    `enabled && (벨소리 모드 || 블루투스 오디오 연결)` 일 때 재생을 허용합니다.
  - `IslandSoundPlayer.bluetoothAudioConnected()` 가 `AudioManager.getDevices(GET_DEVICES_OUTPUTS)` 로
    출력 기기를 읽어 **별도 블루투스 권한 없이** 판별합니다. `BLUETOOTH_A2DP` · `BLUETOOTH_SCO` ·
    `HEARING_AID`(API 28+) · `BLE_HEADSET` · `BLE_SPEAKER`(API 31+) · `BLE_BROADCAST`(API 33+) 만 포함하고,
    내장 스피커·수화부(스피커폰) · 유선 이어폰 · USB 오디오는 제외합니다(`IslandSoundPolicy.isBluetoothAudioDevice`).
- **스트림 분리 (`IslandSoundPlayer.kt`)**
  - `SoundPool` 을 두 벌로 나눴습니다 — ① `USAGE_ASSISTANCE_SONIFICATION`(시스템 스트림, 벨소리 모드 + 블루투스 없음)
    ② `USAGE_MEDIA` + `CONTENT_TYPE_SONIFICATION`(미디어 스트림, 블루투스 연결 시 이어폰 라우팅 · 무음/진동 모드).
  - 무음·진동 모드에서 시스템 스트림이 0으로 음소거돼도 미디어 스트림은 살아 있어 이어폰으로 소리가 납니다.
    `SoundPool` 은 오디오 포커스를 요청하지 않아 재생 중인 음악·영상은 멈추지 않습니다.
  - 선택 규칙은 `IslandSoundPolicy.usesMediaStream(ringerMode, bluetoothConnected)` — 블루투스 연결 시 항상
    미디어 스트림, 벨소리 모드가 아니면 미디어 스트림, 그 외는 시스템 스트림입니다.
- **호출부·문구**
  - `IslandOverlayService.syncExpandSound()` · `MainActivity` 설정 미리보기가 블루투스 연결을 읽어 정책과 스트림에 전달합니다.
  - 설정 스위치 부제(`ui/MainScreen.kt`): "무음·진동 모드에서는 조용히 넘어가며, 블루투스 이어폰(오디오 기기)이
    연결돼 있으면 이어폰으로 들립니다".

### 2) 검증
- 단위 테스트 **390개 전체 통과** (`IslandSoundPolicyTest` 20개 — v1.6.7 13개 + 신규 7개: 무음/진동+블루투스 허용,
  설정 OFF 차단, `decide` 전이, `usesMediaStream`, 기기 종류 판별(스피커폰·유선 제외), API 버전별 BLE 종류, 추적기 기록).
- `lintDebug` 오류 0 (경고 17), `assembleDebug` 성공, `apksigner verify` 통과
  (v1.6.7 과 같은 debug 키 SHA-256 `45887948f1b87275cc2c2d17a650c463138168d67878a663ea518e683951fd09`).
- `versionCode = 45`, `versionName = "1.6.8"` → `downloads/fold-dynamic-island-v1.6.8.apk`
  (10,082,844 bytes, SHA-256 `9e232826af32c40aaee5cf7497ebf9393f720d2a0f37941c18c1c85d0c2e895a`).
- **실기기 확인은 아직 없습니다** — 블루투스 이어폰 연결 + 진동/무음 모드에서 펼침·접힘 소리가 이어폰으로 들리는지 확인해 주세요.

## v1.6.7 변경

### 1) 펼침·접힘 효과음 "삐욕 / 삐곡"
- **요청**: 박희준 님 `"다이나믹 아일랜드 펴고 접을때 효과음 넣어줘 삐욕 삐곡 이런 느낌으로"`.
- **효과음 파일 (`app/src/main/res/raw/`, `tools/generate_island_sounds.py` 로 재생성 가능)**
  - `island_expand.wav` — **펼침 "삐욕~"**: 44.1kHz · 16-bit mono PCM · 115ms, 590Hz → 920Hz → 1240Hz 로 치고 올라가는 톤
    (2·3배음을 약하게 섞은 부드러운 사인 합성, 피크 0.512).
  - `island_collapse.wav` — **접힘 "삐곡~"**: 같은 형식 · 115ms, 980Hz → 720Hz → 450Hz 로 살짝 꺾이며 내려 닫히는 톤 (피크 0.466).
  - 앞 6~7ms raised-cosine 페이드 인, 끝 30~32ms 페이드 아웃으로 시작·끝 샘플이 0 — 클리핑이나 딱딱거리는 팝 노이즈가 없습니다.
- **재생 (`IslandSoundPlayer.kt`)**
  - `SoundPool`(maxStreams 2) 로 미리 읽어 두고 `play()` 한 번으로 지연 없이 재생합니다.
  - `AudioAttributes` 는 `USAGE_ASSISTANCE_SONIFICATION` + `CONTENT_TYPE_SONIFICATION` — 오디오 포커스를 요청하지 않아
    **재생 중인 음악·영상을 멈추지 않습니다**.
- **언제 울리는지 (`IslandSoundPolicy.kt` — 순수 정책, `IslandSoundPolicyTest` 로 고정)**
  - 확장 카드(`expanded`) · 앱 서랍(`drawerOpen`) · 전자 앨범(`albumActive`)을 하나의 **통합 '펼침' 상태**로 봅니다.
    접힘 → 펼침이면 `EXPAND`, 펼침 → 접힘이면 `COLLAPSE`, 상태가 같으면(리컴포지션·중복 콜백) `NONE`.
  - `IslandExpandSoundTracker` 가 마지막 상태를 기억해 실제 전이에서만 **1회** 재생합니다. 서비스 시작 초기 상태(접힘)나
    같은 상태의 반복 보고, 설정 화면 리컴포지션에서는 울리지 않습니다.
  - 펼친 카드에서 앱 서랍으로 넘어가는 전환은 `drawerOpen` 을 먼저 켜 두어 '열림'이 이어진 것으로 처리 — 접힘 소리 → 펼침 소리가
    연달아 나지 않고 한 번만 울립니다. 당겨서 새 알림이 앨범을 닫는 등 실제로 접히는 경우는 접힘 소리가 납니다.
  - 전체화면·미러링 자동 숨김(`collapseForHide`)은 사용자 동작이 아니므로 `reset` 으로 소리 없이 추적 상태만 맞춥니다.
  - **설정 OFF** (`IslandPrefs.settings.expandSound`) 또는 기기가 **무음(`RINGER_MODE_SILENT`)·진동(`RINGER_MODE_VIBRATE`)** 모드면
    `AudioManager.ringerMode` 확인 후 재생하지 않습니다. 소리가 꺼진 동안의 전이도 상태로 기록되어, 다시 켰을 때 엉뚱한 소리가 나지 않습니다.
- **설정 (`IslandPrefs.kt`, `ui/MainScreen.kt`, `MainActivity.kt`)**
  - `펴고 접을 때 효과음` 토글 추가 — 저장 키 `expand_sound`, 기본값 **ON**(`DEFAULT_EXPAND_SOUND`).
    설정 화면 `아일랜드 표시` 패널의 `분리형 미니 버블` 아래에 `🔊 펴고 접을 때 효과음` 스위치로 있습니다.
  - 설정 화면 미리보기에서 알약을 펼치고 접을 때도 같은 효과음이 들립니다(현재 토글·소리 모드 그대로 적용).

### 2) 검증
- 단위 테스트 **383개 전체 통과** (`IslandSoundPolicyTest` 13개 추가 — 전이 방향, 중복 차단, 시작 초기 상태, 설정 OFF, 무음·진동 차단,
  통합 펼침 상태, WAV 형식·길이·클리핑·페이드·음높이 방향 포함).
- `lintDebug` 오류 0 (경고 17 · 정보 5 — v1.6.6 과 같음), `assembleDebug` 성공,
  `apksigner verify` 통과(같은 debug 키 SHA-256 `45887948f1b87275cc2c2d17a650c463138168d67878a663ea518e683951fd09`).
- `versionCode = 44`, `versionName = "1.6.7"` → `downloads/fold-dynamic-island-v1.6.7.apk`
  (10,082,844 bytes, SHA-256 `a9e2556921ffa3a02c693a8dfd0023412b97295301e8b37dd76705856fc0add7`).
- **실기기 확인은 아직 없습니다** — 설치 후 펼침·접힘 소리, 설정 토글, 무음·진동 모드에서 조용한지 확인해 주세요.

## v1.6.6 변경

### 1) 펼침(확장) 카드 크기 조절 슬라이더
- **요청**: 박희준 님 `"알약을 눌러 크게 했을때 사이즈도 조절 가능 하게 해줘"`.
- **새 설정 (`IslandPrefs.kt`, `ui/ExpandedSize.kt`, `ui/MainScreen.kt`, `MainActivity.kt`)**
  - 설정 화면 **`펼침 카드 크기`** 패널에 슬라이더 2개를 추가했습니다(커버·메인 화면 공통):
    - **`펼침 가로 크기 (Width)`** — `0.75×` ~ `1.35×`, 기본 **`1.00×`** (v1.6.5 의 376dp 기준)
    - **`펼침 세로 크기 (Height)`** — `0.75×` ~ `1.35×`, 기본 **`1.00×`** (카드별 208~242dp + 답장 칩 34dp 기준)
    - 미세 조절 칩(`-0.1 / -0.01 / +0.01 / +0.1`)·`0.01` 단위, **`펼침 크기 기본값 (1.00×)`** 초기화 버튼.
  - 저장 키 `expand_width_scale` · `expand_height_scale`. 저장 전후 모두 0.75~1.35 로 클램프(NaN → 1.00).
  - 슬라이더 값은 `IslandPrefs.flow` → `IslandOverlayService.observeSettings()` → `IslandUiState.expandWidthScale/expandHeightScale`
    로 바로 전달되어 **펼친 상태에서도 그 자리에서 크기가 바뀝니다**. 설정 미리보기 카드도 같은 값을 씁니다.
- **크기 계산 (`ui/ExpandedSize.kt` — 순수 함수)**
  - 가로: `min(376dp × scale × widthFactor, max(200, 화면폭 − 16dp))`
  - 세로: `min((기본높이 + 답장칩) × scale × heightFactor, 화면높이 − 16dp)` (하한 120dp)
  - **1.00× 는 v1.6.5 와 정확히 같은 크기**입니다. `islandFixedContentBox(expandedWidth × expandedHeight)` 는 이 값을 그대로 씁니다.
  - **내용 호환**: 안쪽 글자·아이콘·여백에는 `contentScale = scale × min(1, 실제폭/기본폭, 실제높이/기본높이)` 를 넘깁니다 —
    줄인 비율만큼만 비례해 작아져(알약 크기 슬라이더처럼) 글자·배지가 겹치거나 잘리지 않고, 키울 때는 내용은 그대로 두고
    여백이 넓어집니다. 커버 화면처럼 화면폭에 막혀 실제로 커지지 못하면 내용 배율도 커지지 않습니다.
  - 앱 서랍은 원래 자기 폭·내용 높이로 따로 계산되므로 이 설정에 영향받지 않습니다(그대로).
- **창 이동(`IslandOverlayService.targetXFor`)·컷아웃 위치 계산·스프링(0.55/145 · 0.60/175)은 v1.6.5 그대로**입니다(목표 폭을 그대로 알려 주므로 자동으로 따라갑니다).

### 2) 커버 화면 접힌 알약 아이콘 잘림 수정 (실기기 제보)
- **제보**: 박희준 님 스크린샷 — 커버 화면에서 `17:47 [무음] [와이파이 꺼짐]` 오른쪽(와이파이 꺼짐)이 잘려 보이고 배터리 % 가 사라짐. 메인 화면은 정상.
- **원인**: 접힌 Idle 알약 폭이 글꼴 추정값(`measureIdleContentWidths`)으로만 정해져, 실제로 그린 내용(미니 아이콘·이모지 날씨·자간 등)
  보다 좁아지면 Row 가 뒤쪽 내용을 잘라 버렸습니다. 커버 화면 기본 `가로 길이 1.0×` 에서는 그대로 드러나고, 메인 화면 `1.25×` 여유에선 가려졌습니다.
  홀 자리도 함께 밀려 왼쪽 아이콘이 실제 카메라 홀 자리에 걸렸습니다.
- **수정 (`ui/IslandView.kt`, `ui/IslandWidth.kt`)**
  - `IdleStatusCompact` 를 **커스텀 `Layout`** 으로 바꿔 왼쪽·가운데 홀·오른쪽을 제한 없이 먼저 재고, **실제 자연 폭(왼쪽·오른쪽 dp)** 을
    `onContentWidthsMeasured` 로 알려 줍니다. 남는 폭은 예전처럼 양쪽에 반씩 나눠 가운데 정렬 배치를 유지합니다.
  - `IslandView` 는 이 실측 폭으로 알약 폭(`idleWidthDp`)과 홀 자리(`gapOffsetDp`·`measuredHoleUsable`)를 계산합니다(추정값은 첫 프레임 폴백만).
  - `IslandWidth.idleContentFloorDp(left, right, scale, manualGap)` 하한을 추가 — `내용 + 여백 16dp×2 + 홀 30dp + 홀 이동 2|d|`.
    `idleWidthDp` 는 `widthScale < 1` 이어도 이 하한 아래로 내려가지 않습니다(가로 길이를 줄여도 내용은 절대 잘리지 않음).
  - `measureIdleContentWidths` 추정에도 실제 `Text` 가 물려받는 자간 `0.5sp` 를 반영하고, `HoleOffsetSpacer` 는 0 일 때도 자리를 내 자식 순서를 고정했습니다.

### 3) 검증
- 단위 테스트 **370개 전체 통과** (`ExpandedSizeTest` 10 · `IslandWidthTest` 27 포함), `lintDebug` 오류 0(경고 17·정보 5 — v1.6.5 와 같음), `assembleDebug` 성공,
  `apksigner verify` 통과(같은 debug 키 SHA-256 `45887948f1b87275cc2c2d17a650c463138168d67878a663ea518e683951fd09`).
- `versionCode = 43`, `versionName = "1.6.6"` → `downloads/fold-dynamic-island-v1.6.6.apk`
  (10,045,556 bytes, SHA-256 `1d8ec025a53240bfa3968f789883174d8ee5d480a9a5ff36b3e95584075c8399`).
- **실기기 확인은 아직 없습니다** — 설치 후 펼침 크기 슬라이더와 커버 화면 아이콘 잘림 해소를 확인해 주세요.

## v1.6.5 변경

### v1.6.4 모션·창 위치 위에 안전한 최적화만 재적용 (버벅임 개선)
- **요청**: v1.6.4 의 위치·모션에 만족하면서 “약간의 버벅임”을 개선해 달라는 승인(`"응"`).
- **원칙**: v1.6.3(`21168be0`)에서 순간이동을 유발했던 **창 크기 고정/지연 축소(스테이지 박스)** 는 절대 넣지 않고,
  v1.6.4(`46a94906`)의 창 크기·컷아웃 위치 계산 위에 **순수 UI/성능 최적화 2가지**만 옮겼습니다.
- **① 스프링 값 지연 읽기 — 리컴포지션 제거 (`ui/IslandView.kt`, `ui/RainbowRim.kt`)**
  - `widthAnim.value`·`heightAnim.value`·`radiusAnim.value` 를 `IslandView` 컴포지션 본문에서 직접 읽지 않고 지연 단계에서만 읽습니다:
    몸통 크기 `Modifier.islandBodySize`(측정 람다 `Modifier.layout`) · 모서리 클립·접힘 스케일 탄성 `Modifier.islandBodyLayer`(`graphicsLayer` 블록) ·
    배경·테두리 `Modifier.islandBodyChrome`(`drawBehind`·`drawWithContent`) · 접힌 알약 내용 폭 `Modifier.islandCollapsedPillBox`(측정 람다) ·
    무지개 테두리 곡률 `RainbowPillRim(cornerRadiusDp = { … })` · 홀 가이드 원은 그리는 순간의 폭.
  - 홀 실측은 `HoleMeasure` 로 분리 — 알약 중심·홀 중심의 절대 X(px)는 레이아웃 콜백에서만 기억하고(상태 아님),
    차이(홀 어긋남, dp)가 **0.3dp 이상 변할 때만** 상태를 갱신합니다.
- **② 펼친 내용 리플로우 방지 (`ui/IslandView.kt`)**
  - 카드·앨범 내용을 **펼친 최종 크기**(`expandedWidth`×`expandedHeight`)로 한 번만 측정·배치하는 고정 박스
    `Modifier.islandFixedContentBox` 에 넣고 몸통 레이어 클립으로 잘라 보여 줍니다 — 애니메이션 중 매 프레임 줄바꿈·`weight` 재계산이 사라집니다.
- **변경하지 않은 것 (v1.6.4 그대로)**:
  - `IslandOverlayService.kt`·`ui/CutoutPlacement.kt`·`ui/IslandMotion.kt`·`IslandAccessibilityService.kt`·`AccessibilityAlertPolicy.kt` — `git diff 46a94906` 없음.
  - 창 크기(`widthPx`/`heightPx`)와 컷아웃 위치 계산(`targetXFor` 등), `islandStageBox`·`expandHeadroomDp`·`stageWidthDp`·지연 축소 없음.
  - 스프링 물리(펼침 0.55/145, 접힘 0.60/175, 접힘 스케일 0.95), `CONTENT_FADE_IN_DELAY_MS = 120`, 접근성 꺼짐 알림 누락 보완.
- **검증**: 단위 테스트 **357개** 전부 통과, `lintDebug` 오류 0(경고 17·정보 5 — v1.6.4 와 같음), `assembleDebug` 성공,
  `apksigner verify` 통과(같은 debug 키 SHA-256 `45887948f1b87275cc2c2d17a650c463138168d67878a663ea518e683951fd09`).
- `versionCode = 42`, `versionName = "1.6.5"` → `downloads/fold-dynamic-island-v1.6.5.apk`
  (10,045,556 bytes, SHA-256 `6f9c0c31d82a94b91a0f9b4da1f9300d8074eb7d3786a7bad0a0b58b2f14723c`).
- **실기기 확인은 아직 없습니다** — 설치 후 펼침·접힘 체감 확인 필요.

## v1.6.4 변경

### v1.6.2 모션·창 위치로 복구 (v1.6.3 실기기 피드백)
- **피드백**: "오히려 더 이상해 졌어 펼치고 접을때 다른 위치로 갔다가 다시 순간이동으로 원래 위치로가. 개선이 어려우면 그냥 이전 버전으로 쓸께"
- **원인**: v1.6.3 의 **고정 스테이지**(`islandStageBox` — 스프링 동안 오버슈트까지 담는 여유 크기 `expandHeadroomDp` 로 창을
  고정했다가 스프링이 멈춘 뒤 목표 크기로 지연 축소)가 창 크기·홀 중심·컷아웃 정렬 계산을 바꿨습니다. 펼칠 때는 창이 여유
  크기로 커지며 위치가 이동하고, 1.5초 뒤 축소될 때 다시 제자리로 순간이동해 그렇게 보였습니다.
- **되돌림 (v1.6.2 `3337b3ab` 과 파일 단위로 동일)**:
  - `ui/IslandView.kt` — `islandStageBox`·`islandBodySize`·`islandBodyLayer`·`islandBodyChrome`·`islandCollapsedPillBox`·
    `islandFixedContentBox`·`HoleMeasure`·스테이지 상태(`stageWidthSettled`·`heldStageWidth` 등)·`STAGE_SHRINK_RECHECK_MS` 를
    모두 제거하고 v1.6.2 의 `Modifier.width(width)`·`Modifier.height(height)`·`clip(shape)`·`graphicsLayer { scaleX/scaleY }`
    구조로 복구.
  - `ui/IslandMotion.kt` — `STAGE_HEADROOM_PAD_DP`·`expandHeadroomDp()` 제거.
  - `ui/CutoutPlacement.kt` — `IslandMetrics.stageWidthDp`·`stageHeightDp` 제거.
  - `ui/RainbowRim.kt` — `cornerRadiusDp: () -> Float` 지연 람다 → v1.6.2 의 `Float` 인자로 복구.
  - `IslandOverlayService.kt` — `stageWidthPx`·`stageHeightPx` 와 이를 쓰는 `windowWidthPx`·`windowHeightPx`(컷아웃 정렬) 계산을
    v1.6.2 의 `widthPx`·`heightPx` 로 복구.
- **유지한 것**:
  - `CONTENT_FADE_IN_DELAY_MS = 120` (접힌 내용 페이드 아웃 170ms 와 겹쳤던 15ms 빈 틈 제거).
  - v1.6.3 의 **접근성 꺼짐 알림 누락 보완**(끊김 시각 영속 저장·실제로 띄운 뒤에만 가드 기록·`setOnlyAlertOnce` 제거·
    `RECONNECT_STABLE_MS` 짧은 재연결 보호·서비스 시작 시 즉시 판정)과 `IslandAccessibilityService` 예외 안전성 — 아래 v1.6.3 절 그대로.
  - v1.6.2 의 스프링 물리(펼침 0.55/145, 접힘 0.60/175, 접힘 스케일 탄성 0.95)·페이드·미니 버블 박자.
- **검증**: `IslandView.kt`·`CutoutPlacement.kt`·`RainbowRim.kt` 가 v1.6.2 와 바이트 단위로 같고(`git diff 3337b3ab` 없음),
  `IslandMotion.kt` 는 페이드 지연 상수 1곳만 다릅니다. 단위 테스트 **357개** 전부 통과(v1.6.3 의 스테이지 여유 테스트 1개 제거),
  `lintDebug` 오류 0(경고 17·정보 5 — v1.6.2 와 같음), `assembleDebug` 성공, `apksigner verify` 통과(같은 debug 키 SHA-256
  `45887948f1b87275cc2c2d17a650c463138168d67878a663ea518e683951fd09`).
- `versionCode = 41`, `versionName = "1.6.4"` → `downloads/fold-dynamic-island-v1.6.4.apk`
  (10,029,176 bytes, SHA-256 `c91df6fb5c1b104a51336b2811c8b95d8c97ff5af26f34b49cbc5a046345c618`).

## v1.6.3 변경

> **v1.6.4 에서 되돌린 부분**: 이 절의 모션 끊김 개선(지연 읽기·고정 스테이지·창 지연 축소·펼친 내용 고정 배치)과
> `IslandMetrics.stageWidthDp/stageHeightDp`·`expandHeadroomDp`·`RainbowPillRim` 람다 인자는 위치 튐 때문에 되돌렸습니다.
> `CONTENT_FADE_IN_DELAY_MS = 120` 과 접근성 꺼짐 알림 보완·`IslandAccessibilityService` 예외 안전성은 유지합니다.

### 동작 사이에 살짝 끊기는 느낌 — 원인 네 가지를 고침 (v1.6.2 실기기 피드백)
- **피드백**: "속도 탄성 둘다 맘에 드는데 뭐랄까 약간 동작간 끊기는 느낌이 들어." — 속도(펼침 145 · 접힘 175)와
  탄성(0.55 / 0.60, 접힘 스케일 0.95)은 **그대로** 두고 끊김의 원인만 고쳤습니다.
- **원인 1 — 스프링 값을 컴포지션에서 읽어 매 프레임 전체 재구성 (`ui/IslandView.kt`)**
  v1.6.2 는 `widthAnim.value`·`heightAnim.value`·`radiusAnim.value` 를 `IslandView` 본문(컴포지션)에서 읽어
  `Modifier.width(...)`·`clip(RoundedCornerShape(radius))`·`graphicsLayer { scaleX = … }` 를 매 프레임 새로 만들었습니다.
  그래서 스프링이 도는 동안(≈0.9초, 120Hz 면 100프레임+) 접힌 알약·카드·서랍·무지개 테두리까지 `IslandView` 전체가
  매 프레임 재구성됐습니다. 이제 스프링 값은 **측정·레이어·그리기 단계에서만** 읽습니다:
  - 몸통 크기 → `Modifier.islandBodySize` (`Modifier.layout` 측정 람다 — 재구성 없이 측정만)
  - 접힘 스케일 탄성·모서리 클립 → `Modifier.islandBodyLayer` (`graphicsLayer` 블록 — 레이어만 갱신)
  - 배경(리얼 블랙)·테두리(흰색 10%) → `Modifier.islandBodyChrome` (`drawBehind`·`drawWithContent` — 그림만)
  - 무지개 테두리 곡률 → `RainbowPillRim(cornerRadiusDp = { … })` 그릴 때만 읽기, 홀 가이드 원도 그리는 순간의 폭 사용,
    접힌 알약 내용 폭 → `Modifier.islandCollapsedPillBox` 측정 람다.
  - 홀 실측(`pillCenterInRootPx`·`holeCenterInRootPx`)이 **상태**여서 폭 스프링 중 두 절대 X 가 함께 움직일 때마다
    매 프레임 상태를 바꾸던 것도 `HoleMeasure` 로 분리 — 차이(홀 어긋남)가 0.3dp 이상 바뀔 때만 상태를 갱신합니다.
- **원인 2 — 펼친 내용의 매 프레임 리플로우 (`ui/IslandView.kt`)**
  카드·앨범 내용이 `fillMaxSize()` 라 몸통이 자라는 매 프레임 폭·높이 제약이 바뀌며 글자 줄바꿈·`weight` 배분이
  다시 계산됐습니다(접힌 알약·서랍은 원래 고정 폭 배치). 이제 펼친 내용은 **펼친 최종 크기**
  (`expandedWidth`×`expandedHeight`)로 한 번만 측정·배치하고 가로 가운데·위쪽에 두며(`islandFixedContentBox`),
  몸통 밖은 몸통 레이어 클립이 잘라 보여 줍니다 — 서랍과 같은 방식입니다.
- **원인 3 — `WRAP_CONTENT` 오버레이 창이 몸통 크기를 따라 매 프레임 재배치**
  몸통 `Box` 가 커지고 작아지는 만큼 Compose 루트(= `ComposeView` 측정 크기 = 창 크기)도 매 프레임 바뀌어
  `ViewRootImpl` relayout → WindowManager 창 재배치·서피스 버퍼 재할당이 120Hz 로 일어났습니다.
  이제 몸통을 감싸는 **고정 스테이지**(`Modifier.islandStageBox(stageWidthDp, stageHeightDp)`)를 두고:
  - 스프링이 도는 동안에는 **오버슈트까지 담는 크기**(`IslandMotion.expandHeadroomDp`: 목표×1.1263 + 1dp, 화면 상한
    안)로 고정 — 미니 원이 붙어 있으면 그 자리만큼 더 넓힘.
  - 폭·높이 스프링이 **다 멈춘 뒤에만**(`Animatable.isRunning`, 축마다 따로) 실제 목표 크기로 계산된 창/터치 영역을
    한 번에 맞춤 — 창 크기 변경은 전환당 1~2회뿐입니다.
  - `IslandMetrics` 에 `stageWidthDp`·`stageHeightDp` 를 추가해 컷아웃 정렬(`CutoutPlacement.topPlacement`·
    `verticalPlacement`)의 화면 밖 가둠은 **실제 창 크기**로 계산합니다. 홀 중심(`gapCenterXDp`)도 스테이지 안의
    실제 홀 자리로 보냅니다.
- **원인 4 — 내용 전환의 15ms 빈 틈 (`ui/IslandMotion.kt`)**
  접힌 내용이 빠지는 시간(170ms)보다 펼친 내용 페이드 인 지연(185ms)이 길어 그 사이 몸통 안이 비었습니다.
  `CONTENT_FADE_IN_DELAY_MS` 185 → **120ms** — 두 내용이 겹치는 동안 서로 바통을 넘깁니다(420ms 페이드 인, 185ms
  페이드 아웃은 그대로).
- **변경하지 않은 것**: v1.6.2 의 스프링 물리(펼침 0.55/145, 접힘 0.60/175, 접힘 스케일 탄성 0.95), 펼침 오버슈트
  12.63%·접힘 9.48%, 표시 크기 클램프, 창 위치 규칙.

### 접근성 꺼짐 원탭 복구 알림이 뜰 때도 있고 안 뜰 때도 있던 문제 (v1.5.9 보완)
- **원인** — v1.5.9 구현에서
  1. 끊김 확인 시작 시각(`accessibilityDropSince`)이 **메모리 변수만** 있어, 앱 프로세스가 시스템에 의해 죽었다 다시
     살아나면(One UI 메모리 정리·'모두 닫기' — 접근성이 끊기는 가장 흔한 경로) 확인 시간을 처음부터 다시 셌습니다.
  2. 정책이 `notified=true` 를 **알림을 띄우기 전에** 저장했습니다. `POST_NOTIFICATIONS` 권한·알림 꺼짐 등으로
     `postAccessibilityDropNotification()` 이 조용히 빠지면 그 끊김은 이미 ‘알림함’으로 잠겨 영영 다시 시도하지 않았습니다.
  3. 같은 ID(9102)의 예전 알림이 남아 있으면 `setOnlyAlertOnce(true)` 때문에 새 알림이 ‘업데이트’로 보여 헤드업·진동이
     뜨지 않았습니다.
  4. 접근성이 잠깐 다시 붙었다(1.5초 미만) 곧바로 다시 끊기는 ‘튐’ 이 반복되면 확인 시간과 알림 가드가 매번
     초기화되어 2초 확인 시간이 끝나지 않았습니다.
  5. 오버레이 서비스가 새로 살아났을 때는 첫 ticker(0.5초)까지 끊김을 판정하지 않았습니다.
- **수정**
  - `IslandPrefs.accessibilityDropSinceMs()`·`setAccessibilityDropSinceMs()` — 끊김 시각을 저장소에 기록해
    프로세스 재시작 뒤에도 남은 확인 시간만 이어 셉니다(아일랜드를 끄면 0 으로 리셋).
  - `postAccessibilityDropNotification(): Boolean` — **실제로 띄운 뒤에만** `notified` 가드 기록. 권한·알림 꺼짐·예외면
    `false` 로 남겨 다음 tick(0.5초)에서 다시 시도. 띄우기 전에 같은 ID 를 먼저 지우고 `setOnlyAlertOnce` 를 뺐습니다.
  - `AccessibilityAlertPolicy.RECONNECT_STABLE_MS = 1_500ms` — 끊김 에피소드 도중 1.5초 미만의 재연결은 복구로 치지 않고
    시계·가드를 유지. 1.5초 이상 이어지면 진짜 복구로 보고 알림을 거두고 가드를 풉니다(`State.connectedSinceMs`).
  - `IslandOverlayService.onCreate()` 끝과 `ACTION_START` 에서 바로 `evaluateAccessibilityDrop()` 호출.

### `IslandAccessibilityService` 예외 안전성 (안드로이드 접근성 강제 해제 예방)
- `onAccessibilityEvent` 본문을 `try/catch(Exception)` 로 감쌌습니다 — 이벤트 처리에서 예외가 밖으로 나가면 프로세스가
  죽고 시스템이 접근성 서비스를 ‘작동 안 함’으로 꺼 버립니다. 앱 이름 캐시(`launchableCache`)도 256개에서 비웁니다.
- `onServiceConnected`·`onUnbind`·`onDestroy`·`isEnabled` 의 각 단계를 `runCatching` 으로 감싸 연결 처리 중 예외로
  서비스가 죽지 않게 했습니다. `onAccessibilityEvent` 는 `TYPE_WINDOW_STATE_CHANGED` 의 패키지 이름만 읽는 기존 경량
  경로 그대로입니다(무거운 작업·메인 스레드 블로킹 없음).
- **검증**: 단위 테스트 **358개** 전부 통과(신규 6개 — 스테이지 여유 계산 1·짧은 재연결 ‘튐’ 보호 3·끊김 시각 저장 1·기존
  페이드 상수 기대값 갱신 1), `lintDebug` 오류 0(경고 17·정보 5 — v1.6.2 와 같음), `assembleDebug` 성공,
  `apksigner verify` 통과(같은 debug 키 SHA-256 `45887948f1b87275cc2c2d17a650c463138168d67878a663ea518e683951fd09`).
- `versionCode = 40`, `versionName = "1.6.3"` → `downloads/fold-dynamic-island-v1.6.3.apk`
  (10,663,343 bytes, SHA-256 `6fbb9996646e07104deed393f332aa361220d5fe359a4cd148124b43ae2bdc3b`).

## v1.6.2 변경

### 탄성은 그대로, 속도만 한 박자 더 천천히 (v1.6.1 실기기 피드백)
- **요청**: "탄성은 이제 적당한것 같고 속도를 더 줄여 줄 수 있어?"
- **스프링 물리 (`ui/IslandMotion.kt`)** — 감쇠비(탄성)는 v1.6.1 그대로 두고 **강성만** 낮춰 스프링을 약 **1.31배** 느리게 했습니다.
  - **펼침** `EXPAND_DAMPING_RATIO = 0.55`(그대로), `EXPAND_STIFFNESS` 250 → **145** — 오버슈트 **12.63%**(그대로),
    첫 정점 238 → **≈312ms**, 0.5dp 정착 689 → **≈905ms**.
  - **접힘** `COLLAPSE_DAMPING_RATIO = 0.60`(그대로), `COLLAPSE_STIFFNESS` 300 → **175** — **9.48%** 스냅-바운스(그대로),
    첫 정점 227 → **≈297ms**, 0.5dp 정착 577 → **≈755ms**. 접힘 스케일 탄성(1 → 0.95 → 1)도 그대로입니다.
  - `COLLAPSE_SETTLE_MS`·`OverlayWindowPolicy.SHRINK_SETTLE_MS` 590 → **780ms** — 창(터치 영역)은 접힘 스프링이
    멈춘 뒤(≈755ms) 실제 알약 폭으로 확정합니다.
- **페이드·미니 버블 박자 동기화** — 내용 페이드 인 **420ms**(**185ms** 지연)/아웃 **185ms**, 접힌 알약 페이드 인
  **315ms**/아웃 **170ms**. 분리형 미니 원 퇴장은 `MINI_BUBBLE_EXIT_MS` 320 → **420ms**, 페이드
  `MINI_BUBBLE_EXIT_FADE_MS` 200 → **260ms**(등장 페이드 110 → 145ms), 등장 스프링도 펼침 스프링(0.55/145)을 씁니다.
- **검증**: 단위 테스트 **352개** 전부 통과(기존 스프링·페이드 기대값 갱신), `lintDebug` 오류 0(경고 17·정보 5 — 변경 전과 같음),
  `assembleDebug` 성공, `apksigner verify` 통과(같은 debug 키 SHA-256
  `45887948f1b87275cc2c2d17a650c463138168d67878a663ea518e683951fd09`).
- `versionCode = 39`, `versionName = "1.6.2"` → `downloads/fold-dynamic-island-v1.6.2.apk`
  (10,029,172 bytes, SHA-256 `7a82a5c37d4d5db13c6b44c1311f5627fbfbcac00b3ef1a99f3b37ad42500d1c`).

## v1.6.1 변경

### 펼침·접힘 스프링을 더 여유 있고 통통 튀게 (v1.6.0 실기기 피드백)
- **피드백**: "열리고 닫히는 속도가 너무 빨라, 그리고 튀는 강도도 약하고"
- **스프링 물리 (`ui/IslandMotion.kt`)** — 강성을 크게 낮추고 감쇠비를 낮춰 한 박자씩 보이게 했습니다.
  - **펼침** `EXPAND_DAMPING_RATIO = 0.55`, `EXPAND_STIFFNESS = 250` — 오버슈트 **12.63%**
    (151→344dp 폭이면 정점에서 368.4dp = +24.4dp, 높이 32→236dp 면 261.8dp), 첫 정점 ≈ **238ms**,
    진폭 0.5dp 아래까지 약 **689ms** (v1.6.0: 8.35% · 176ms · 424ms).
  - **접힘** `COLLAPSE_DAMPING_RATIO = 0.60`, `COLLAPSE_STIFFNESS = 300` — **9.48%** 스냅-바운스,
    첫 정점 ≈ **227ms**, 약 **577ms** 에 멈춥니다(v1.6.0: 4.6% · 180ms · 350ms).
  - `COLLAPSE_SETTLE_MS`·`OverlayWindowPolicy.SHRINK_SETTLE_MS` 360ms → **590ms** — 창(터치 영역)은
    접힘 스프링이 멈춘 뒤(≈577ms) 실제 알약 폭으로 확정합니다.
- **접힘 바운스 체감 (`collapseBounceScale`)** — 표시 크기의 스쿼시 하한(가로 3dp·세로 2dp)이
  스프링 언더슈트를 거의 가려 접힘이 밋밋했습니다. 표시 크기 클램프는 그대로 두고, 스프링 원값이
  목표 크기를 넘어 줄어든 비율만큼 몸통 전체에 `graphicsLayer` 스케일 탄성을 **1 → 0.95 → 1** 로
  적용합니다(정점에서 5%, 60/120fps 프레임 그대로 스프링 값과 동기 — 별도 애니메이터·별도 레이아웃 없음).
  내용·테두리도 비례해 줄었다 돌아와 잘리지 않습니다. 이동 100dp 이하(Idle↔Compact 폭 변화 등)에는
  스프링 언더슈트가 이미 그대로 보이므로 더하지 않습니다. v1.4.0 의 별도 패널처럼 창 높이를 흔들지 않습니다.
- **페이드·주변 박자 맞춤** — 내용 페이드 인 **320ms**(**140ms** 지연)/아웃 **140ms**, 접힌 알약 페이드 인
  **240ms**/아웃 **130ms**. 분리형 미니 원 퇴장은 `MINI_BUBBLE_EXIT_MS` 200 → **320ms**, 페이드
  `MINI_BUBBLE_EXIT_FADE_MS = 200ms` 로 늘렸고, 등장 스프링도 펼침 스프링(0.55/250)을 그대로 씁니다.
  옆면 세로 기둥 등장도 새 접힘 스프링(0.60/300)을 그대로 이어받습니다.
- **검증**: 단위 테스트 **352개** 전부 통과(신규 1개 — 접힘 스케일 탄성의 정점 0.95·절반 지점·반동·100dp 이하
  제외·비정상 값, 기존 스프링 기대값 갱신), `lintDebug` 오류 0(경고 17·정보 5 — 모두 변경 전부터 있던 것),
  `assembleDebug` 성공, `apksigner verify` 통과(같은 debug 키 SHA-256
  `45887948f1b87275cc2c2d17a650c463138168d67878a663ea518e683951fd09`).
- `versionCode = 38`, `versionName = "1.6.1"` → `downloads/fold-dynamic-island-v1.6.1.apk`
  (10,029,172 bytes, SHA-256 `e3312c7ab8e1ccd735ee5198f3cfc35c77b5cb5e72a727306de39fc2976f1f63`).

## v1.6.0 변경

### 접고 펼칠 때 iOS 다이나믹 아일랜드처럼 부드럽고 통통 튀는 스프링 모션
- **요청**: "다이나믹 아일랜드 접고 피고 할때 동작 좀더 부드럽게 가능할까 뭔가 통통 튀는 느낌으로 애플처럼"
  — v1.4.1 의 단일 몸통 `spring(0.78/380)` 은 깔끔했지만 오버슈트가 2% 뿐이라 밋밋했습니다.
- **스프링 물리 (`ui/IslandMotion.kt`)** — 펼침과 접힘을 **방향이 다른 두 스프링**으로 나눴습니다.
  - **펼침** `EXPAND_DAMPING_RATIO = 0.62`, `EXPAND_STIFFNESS = 520` — 한 번 넘치는 비율
    `exp(-πζ/√(1-ζ²)) = 8.35%`, 첫 정점 ≈ **176ms**, 약 **424ms** 에 앉습니다(151→344dp 카드 폭이면
    정점 +16dp, 높이 32→236dp 면 +17dp).
  - **접힘** `COLLAPSE_DAMPING_RATIO = 0.70`, `COLLAPSE_STIFFNESS = 600` — **4.6%** 만 스냅-바운스,
    첫 정점 ≈ **180ms**, 진폭 0.5dp 아래까지 약 **350ms**(옛 0.78/380 은 394ms)에 멈춥니다.
  - `specFor(expanding)`·`springProgress`·`springValue`·`settleMs` 는 화면 없이 검증하는 순수 함수입니다.
- **몸통 스프링 (`ui/IslandView.kt`)** — 폭·높이·곡률을 `animateDpAsState` 대신 `Animatable` 으로 바꿔,
  목표가 커지는지 작아지는지에 따라 **방향별 스프링**을 고릅니다. `LaunchedEffect` 키는 지금처럼
  **목표값**뿐이라 애니메이션 중 서비스가 창을 다시 잡지 않습니다(떨림 방지). 내용 교차 페이드는
  기존 220ms(80ms 늦게)/80ms 그대로 스프링 박자에 맞췄습니다.
- **클리핑·찌그러짐 방지 (`IslandMotion.displaySizeDp`)** — 스프링 원값은 그대로 두고 **표시 크기만** 자릅니다.
  - 펼침: 화면 양끝 `OVERSHOOT_EDGE_DP = 2dp` 를 남긴 안전 상한까지. 창은 `Gravity.CENTER_HORIZONTAL` +
    x 보정이라 `overshootMaxWidthDp(화면폭, 창 x)` = `화면폭 − 2(|x| + 2)` — 예: 커버 360dp·기본 위치면
    356dp(목표 344dp + 12dp 께지), 메인 725dp 면 699dp(오버슈트를 그대로 보여 줌).
  - 접힘: 목표 알약보다 가로 `3dp` · 세로 `2dp` 만 더 줄어들 수 있습니다(32dp 알약 → 30dp = 카메라 홀 높이).
    클램프가 없으면 접힘 정점에서 폭 151→142dp·높이 32→22.6dp 까지 내려가 시계·배터리가 잘렸습니다.
  - **서비스 창 X 보정 (`IslandOverlayService.targetXFor`)** — 펼치는 중 `view.width` 가 아직 알약 폭이면
    x 한계가 너무 넓어 카드가 화면 밖으로 나갈 수 있었습니다. 목표 폭(`islandWidthDp`)과 그린 폭 중 큰 쪽으로
    가둬 스프링 오버슈트까지도 화면 안에 넣습니다.
  - **창 정착 시점 (`OverlayWindowPolicy.SHRINK_SETTLE_MS`)** — 접힘 스프링 종료에 맞춰 320ms → 360ms
    (`IslandMotion.COLLAPSE_SETTLE_MS`).
- **분리형 미니 원 (v1.6.0)** — 등장 스프링을 0.52/640 → 펼침 스프링(0.62/520)으로 맞췄고, 2순위 활동이
  끝나거나 메인으로 승격될 때는 자리(간격+지름)를 `MINI_BUBBLE_EXIT_MS = 200ms` 동안 지킨 채 스케일 1→0.45 ·
  130ms 페이드로 접혀 나갑니다(창이 먼저 좁아져 잘리는 일 방지). 확장 카드·서랍·앨범으로 바뀔 때는 바로 치웁니다.
- **가로모드 옆면 세로 기둥** — 기둥이 새로 나타날 때(카드에서 접힐 때·가로로 돌릴 때) 접힘 스프링 곡선으로
  살짝 자라며(`0.86→1`, 창 밖 잘림 방지로 1 이하 클램프) 160ms 페이드 인합니다. 기둥을 탭해 펼치면 실측한
  기둥 크기(폭 34/36dp × 높이)에서 가로 몸통이 **스프링으로 부풀어** 알림 카드·앱 서랍이 됩니다(기둥 높이를
  `onPillSize` 로 받아 `Animatable` 을 그 크기로 맞춰 둠).
- **검증**: 단위 테스트 **351개** 전부 통과(신규 7개 — 펼침/접힘 스펙 값, 8.35%·4.6% 오버슈트와 정점 시간,
  정착 시간·창 정착 일치, 화면 안전 상한, 창 X 규칙, 표시 크기 클램프), `lintDebug` 오류 0(경고 12),
  `assembleDebug` 성공, `apksigner verify` 통과(같은 debug 키 SHA-256
  `45887948f1b87275cc2c2d17a650c463138168d67878a663ea518e683951fd09`).
- `versionCode = 37`, `versionName = "1.6.0"` → `downloads/fold-dynamic-island-v1.6.0.apk`.

## v1.5.9 변경

### 접근성 오버레이가 끊겼을 때 한 번 탭으로 바로 다시 켜기
- **제보**: 갤럭시 Z 폴드에서 하루 이틀에 한 번꼴로 One UI 가 접근성 서비스(`IslandAccessibilityService`)
  연결을 끊어, 오버레이가 `TYPE_APPLICATION_OVERLAY` 로 폴백되고 상태바 맨 위 터치가 안 먹힘.
  안드로이드는 일반 앱이 자기 접근성 서비스를 대신 다시 켤 수 없음.
- **정책 (`AccessibilityAlertPolicy.kt` 신규)**: 안드로이드 클래스 없이 숫자·불리언만 보는 순수 정책.
  - `decide(State)` 는 `islandEnabled`·`alertEnabled`·`connected`·`enabledInSettings`·`armed`·
    `notified`·`disconnectedSinceMs`·`nowMs` 를 받아 `Action`(`NONE`/`NOTIFY`/`CANCEL`)과 다음 상태를 돌려줍니다.
  - **오탐 방지**: 접근성 서비스가 한 번도 붙은 적 없는 새 설치(`armed=false`, `enabledInSettings=false`)에는
    알리지 않습니다. 앱에서 아일랜드를 끄면(`islandEnabled=false`) 알림을 거두고 `armed` 를 풉니다 —
    다시 켰을 때 접근성이 꺼져 있어도 조용합니다. 접근성이 연결되면 `armed=true` 로 다시 무장합니다.
  - **확인 시간**: 끊긴 지 `DISCONNECT_CONFIRM_MS`(2초) 이어질 때만 알립니다. 부팅·업데이트·설정에서 막
    켠 직후의 짧은 재연결 틈을 오탐으로 잡지 않습니다.
  - **반복 알림 방지**: 알린 뒤 `notified=true` 가드로 같은 끊김에는 다시 알리지 않고, 재연결되면
    가드를 풉니다. `armed`·`notified` 는 `IslandPrefs` 에 저장해 서비스가 재시작돼도 가드가 유지됩니다.
  - **알림 토글**: `접근성 꺼짐 알림`(기본 ON)을 끄면 떠 있던 알림만 거두고 연결 기억은 유지합니다.
- **서비스 (`IslandOverlayService`)**
  - 0.5초 ticker·접근성 연결 리스너·설정 변경(`observeSettings`)에서 `evaluateAccessibilityDrop()` 을 불러
    정책대로 알림을 띄우거나(`NOTIFY`) 거둡니다(`CANCEL`).
  - 알림 채널 `island_accessibility_alert`(HIGH, 진동·헤드업), ID `9102`, 제목 **"접근성 오버레이가 꺼졌어요"**,
    본문 **"탭해서 바로 다시 켜기"**. `autoCancel`·`onlyAlertOnce`, Android 13+ 는 `POST_NOTIFICATIONS`
    권한을 확인한 뒤에만 띄웁니다.
  - 알림 탭 `PendingIntent` 는 `MainActivity` 에 `ACTION_ACCESSIBILITY_DROP`/`EXTRA_OPEN_ACCESSIBILITY_SETTINGS`
    로 전달되고, `MainActivity` 가 열리자마자 `openAccessibilitySettings()` 로 접근성 설정을 엽니다 —
    `Settings.ACTION_ACCESSIBILITY_SETTINGS` → 앱 설정(`ACTION_APPLICATION_DETAILS_SETTINGS`) → 시스템 설정
    (`ACTION_SETTINGS`) 순서로 폴백합니다.
  - 아일랜드를 끄면(`stopEverything`) 알림을 거두고 `armed`·`notified` 를 초기화합니다.
- **재연결 (`IslandAccessibilityService.onServiceConnected`)**: 재연결 순간 떠 있던 알림을
  `NotificationManagerCompat.cancel` 로 거두고 `notified=false` 로 가드를 풉니다(아일랜드가 켜져 있으면
  `armed=true` 로 기억). 연결 리스너를 타고 서비스의 `evaluateAccessibilityDrop()` 도 바로 취소를 판단합니다.
- **설정 (`IslandPrefs`·`MainScreen`)**: `remindAccessibilityDrop`(키 `remind_accessibility_drop`, 기본 ON)
  토글 `접근성 꺼짐 알림` 을 권한 설정 패널의 접근성 오버레이 카드 바로 아래에 넣었습니다.
- 단위 테스트 `AccessibilityAlertPolicyTest` 18개(새 설치·아일랜드 끄기·토글 끄기·연결·확인 시간·가드·
  재연결 후 재알림·서비스 재시작·설정에만 켜진 경우) + `AccessibilityAlertPrefsTest` 5개(기본값·저장 키·
  재시작 유지) 추가.

### 검증
- 단위 테스트 **344개** 전부 통과(신규 23개), `lintDebug` 오류 0(경고 12), `assembleDebug` 성공.
- `versionCode = 36`, `versionName = "1.5.9"`, v1.5.8 과 같은 debug 키로 서명(SHA-256
  `45887948f1b87275cc2c2d17a650c463138168d67878a663ea518e683951fd09`) — 덮어쓰기 설치 가능.
- `downloads/fold-dynamic-island-v1.5.9.apk` (versionCode 36).

## v1.5.8 변경

### AOD(화면 꺼짐) 상태 배터리 % 동기화
- **제보**: 갤럭시 Z 폴드에서 충전 중 화면이 꺼진 AOD 상태에 떠 있는 다이나믹 아일랜드의 배터리 % 숫자가
  실제 충전량과 맞지 않는다(화면 끄기 직전 숫자에 멈춰 있는 경우가 많음).
- **원인**: 안드로이드는 배터리 1% 마다 `ACTION_BATTERY_CHANGED` 를 보내지만, 삼성 One UI AOD
  상태(`AOD_SHOW_STATE`)에서는 OS 가 일반 앱의 프레임 갱신(Choreographer / Compose 리컴포지션)을
  멈추거나 건너뛰고 브로드캐스트 전달도 밀릴 수 있습니다.
- **충전 중 15초 직접 조회 (`BatterySyncPolicy.kt` 신규)**: 안드로이드 클래스 없이 숫자만 보는 순수 정책을
  더했습니다.
  - `shouldPoll(charging, now, lastPollAt)` — **충전 중일 때만** 15초(`CHARGING_POLL_INTERVAL_MS`)마다
    조회합니다(비충전 시 폴링 없음).
  - `resolveReading(capacity, stickyPercent, stickyCharging, managerCharging, fallback)` —
    `BatteryManager.BATTERY_PROPERTY_CAPACITY`(신선한 직접 값)를 우선하고, sticky `ACTION_BATTERY_CHANGED`
    의 `EXTRA_LEVEL`·`EXTRA_SCALE`·`EXTRA_STATUS`·`EXTRA_PLUGGED` 와 `BatteryManager.isCharging` 으로
    보완하며, 둘 다 못 읽으면 직전 값을 유지합니다.
  - `changeBetween`·`needsForcedRedraw` — 잔량·충전 상태 변경 감지와, 화면 꺼짐에서만 강제 리드로가 필요한지
    판정합니다.
- **서비스 (`IslandOverlayService.kt`)**:
  - 0.5초 tick 안에서 충전 중일 때만 15초마다 `pollBatteryFromSystem()` → `readBatteryFromSystem()` 으로
    잔량·충전 상태를 최신화하고, 값이 바뀌면 `refreshIsland()` 를 부릅니다.
  - `ACTION_POWER_CONNECTED`·`ACTION_POWER_DISCONNECTED` 때도 바로 다시 읽고, `ACTION_SCREEN_ON` 이면
    즉시 최신 상태를 한 번 읽어 `refreshIsland()`, `ACTION_SCREEN_OFF` 이면 그 순간 값을 기준선으로 잡고
    15초 충전 폴링을 시작합니다. 화면 상태는 `PowerManager.isInteractive` 로 판정합니다.
  - 배터리 값이 바뀌면 Idle 시계·배터리 알약(`SystemStatusMonitor`)의 5초 캐시도 `snapshot(force = true)` 로
    바로 다시 읽게 합니다.
  - 화면이 꺼진 AOD 에서 배터리 %·충전 상태가 바뀌면 `forceOverlayRedraw()` — `requestLayout()`·
    `invalidate()`·`updateViewLayout()` 으로 새 프레임을 요청하고, `REDRAW_VERIFY_MS`(450ms) 안에 실제로
    그려지지 않으면(OnDrawListener 로 확인) 같은 오버레이 뷰를 잠깐 떼었다 다시 붙여
    (`reattachOverlayForRedraw`) Compose 첫 프레임을 강제로 그립니다. 접근성 창 → 일반 오버레이 순서로
    시도하고, 다시 붙이지 못하면 다음 tick 의 `attachOverlayView()` 로 복구합니다.
- **상태 모니터 (`SystemStatusMonitor.kt`)**: `readBattery()` 가 `BATTERY_PROPERTY_CAPACITY` 와 sticky
  브로드캐스트·`isCharging` 을 같은 `BatterySyncPolicy` 규칙으로 합칩니다.
- 단위 테스트 `BatterySyncPolicyTest` 16개 추가(잔량 계산·충전 판정·소스 합치기·15초 폴링 조건·변화 감지·
  강제 리드로 조건).

### 검증
- 단위 테스트 **321개** 전부 통과(신규 16개), `lintDebug` 오류 0(경고 16), `assembleDebug` 성공.
- `versionCode = 35`, `versionName = "1.5.8"`, v1.5.7 과 같은 debug 키로 서명(SHA-256
  `45887948f1b87275cc2c2d17a650c463138168d67878a663ea518e683951fd09`) — 덮어쓰기 설치 가능.
- `downloads/fold-dynamic-island-v1.5.8.apk` (versionCode 35, 10,011,924 bytes).

## v1.5.7 변경

### 스마트뷰(화면 미러링)·케이블/DeX 연결 중 자동 숨김
- **요청**: "다이나믹 아일랜드 미러링 그러니까 삼성에서는 스마트뷰 이게 동작할때는 사라지게 할 수 있어?"
  (2026-12-17 밤) → "응". 폰 화면이 TV·PC 로 그대로 비칠 때 알약이 함께 비치면 거슬리고, 카메라 홀
  자리 계산도 상대 화면에서는 의미가 없습니다.
- **판정 (`MirroringPolicy.kt` 신규)**: `DisplayInfo(displayId, flags, type, name, isValid)` 순수 스냅샷에서
  실제 화면 출력만 골라냅니다.
  - 포함: `TYPE_WIFI`(무선 미러링·스마트뷰), `TYPE_HDMI`·`TYPE_EXTERNAL`(케이블·DeX),
    `FLAG_PRESENTATION` 이 붙은 비공개 아닌 디스플레이(삼성 스마트뷰가 `TYPE_VIRTUAL +
    FLAG_PRESENTATION` 으로 잡히는 경우), `DISPLAY_CATEGORY_PRESENTATION`·MediaRouter 라이브 비디오
    경로의 프레젠테이션 디스플레이.
  - 제외: 기본 디스플레이(`displayId 0`), `FLAG_PRIVATE`(화면 녹화·캡처·화면 공유용 비공개 가상
    디스플레이, 폴드 내부 보조 화면), 프레젠테이션 표시가 없는 `TYPE_BUILT_IN`·`TYPE_OVERLAY`,
    아직 유효하지 않은(`isValid == false`) 연결 과도기 디스플레이.
  - `Display.getType()` 은 공개 API 가 아니어서 리플렉션으로 읽고, 막히면 알 수 없음으로 두고
    플래그·프레젠테이션 목록·MediaRouter 신호가 판정을 맡습니다(크래시 없이 폴백).
- **숨김 판단 (`OverlayAutoHide`)**: `HideReason.MIRRORING` 과 `State.autoHideMirroring`(기본 ON)·
  `State.mirroringActive`(기본 false) 를 더했습니다. 미러링은 **다른 규칙보다 먼저, 지연·유예 없이**
  숨깁니다 — 폰 화면이 비치는 동안에는 설정 화면(`ownAppForeground`)·앱 서랍·확장 카드(`ownUiBusy`)
  여부를 보지 않습니다. 연결을 끊으면 그 자리에서 나머지 규칙(제외 앱·전체화면)만 다시 평가합니다.
- **서비스 (`IslandOverlayService`)**: 이미 등록돼 있던 `DisplayManager.DisplayListener` 의
  `onDisplayAdded`·`onDisplayRemoved`·`onDisplayChanged` 가 `refreshMirroringState()` →
  `refreshVisibility()` 를 부르도록 했고(2초 tick 을 기다리지 않음), 2초마다 도는 tick 에서도 상태를
  다시 읽어 이벤트 누락을 막습니다. 서비스가 켜질 때 이미 미러링 중이어도 첫 프레임부터 숨깁니다.
- **설정 (`IslandPrefs`·`MainScreen`)**: `autoHideMirroring`(기본 ON)을 `SharedPreferences`
  `auto_hide_mirroring` 키로 저장하고, 자동 숨김 영역에 **`스마트뷰·미러링 중 자동 숨김`** 스위치를
  넣었습니다 — "스마트뷰나 케이블로 화면을 다른 기기에 비출 때 아일랜드를 자동으로 숨깁니다. 연결을
  끊으면 즉시 다시 보입니다".
- 단위 테스트 `MirroringPolicyTest`(17개: 스마트뷰 3형태·케이블·DeX·녹화·보조 화면·과도기·목록 합치기)와
  `OverlayAutoHideTest` 미러링 8개(즉시 숨김/복원, 토글 OFF, 설정 화면·서랍 중 숨김, 규칙 우선순위,
  유예 무시, 기존 규칙 회귀), `IslandSettingsTest` 2개(기본값·저장 경로).

### 검증
- 단위 테스트 **305개** 전부 통과(신규 27개), `lintDebug` 오류 0, `assembleDebug` 성공.
- `versionCode = 34`, `versionName = "1.5.7"`, v1.5.6 과 같은 debug 키로 서명(SHA-256
  `45887948f1b87275cc2c2d17a650c463138168d67878a663ea518e683951fd09`) — 덮어쓰기 설치 가능.

## v1.5.6 변경

### 앱 서랍·확장 카드를 닫으면 아일랜드가 사라지던 문제
- **증상**: "다이나믹 아일랜드 앱서랍 실행 후 닫으면 아일랜드 자체가 사라짐".
- **원인 1 — 닫는 순간의 높이 불일치**: `closeDrawer()` 는 `drawerOpen = false` 로 바꾸자마자(그리고
  `setExpanded(false)` 도 곧바로) 창 위치를 다시 잡는데, 그때 `islandMetrics.heightDp` 는 아직 **방금
  전에 열려 있던 서랍의 높이(≈380dp)** 입니다. v1.5.5 는 홀 정렬을 위해 접힌 알약에서
  `세로 위치 + 18dp − 높이/2` 로 창을 올렸으므로, 380dp 가 들어오면 `18 − 190 ≈ −172dp` — **화면 위
  바깥**으로 계산되어 알약이 통째로 사라졌습니다.
- **원인 2 — 취소되지 않는 애니메이터**: `applyWindowPosition(animated = true)` 가 켠 260ms
  `ValueAnimator` 를 다음 배치가 `cancel()` 하지 않아, 애니메이터가 끝날 때까지 `params.y` 를 음수
  좌표로 계속 덮어썼습니다.
- **원인 3 — 세로 모드에서 자리 회복 경로가 없음**: `onIslandMetrics()` 는 `windowShiftDp` 가 바뀌지
  않으면 아무 분기도 타지 않아, 접힌 알약 높이가 다시 들어와도 창을 다시 놓지 않았습니다(가로
  컷아웃 정렬에서만 재배치).
- **수정 1 — 접힌 알약 높이일 때만 홀 보정**: `CutoutPlacement.pillTopYPx()` 를 더했습니다
  (`isCollapsedPillHeight()` = 60dp × 배율 이하). 서랍·확장 카드 본문과 **닫히는 과도기 높이**에는
  사용자가 고른 `세로 위치(Y)` 를 그대로 씁니다. 접힌 알약에서 두 값의 차이는 2dp(32dp 알약)뿐이고,
  보정이 창을 `세로 위치` **위로** 올리지 않도록 하한도 두었습니다.
- **수정 2 — 애니메이터 취소**: `positionAnimator` 필드를 두고 `applyWindowPosition` 진입 즉시(early
  return 보다 앞) `cancel()` + `null`. `onDestroy()` 에서도 취소합니다.
- **수정 3 — 세로 모드 재배치**: `onIslandMetrics()` 에서 `!expanded && !drawerOpen` 이고 접힌 알약
  높이가 들어오면 세로 모드에서도 `applyWindowPosition(animated = false)` 를 부릅니다(값이 같으면 창을
  다시 붙이지 않음).
- **수정 4 — 전체화면 신호 동기화**: `closeDrawer()`·`setExpanded(false)` 가 상태를 바꾼 뒤
  `updateFullscreenSignal()` → `refreshVisibility()` 를 부르도록 해, 서랍·카드가 열려 있던 동안의 낡은
  신호로 닫는 순간 창이 숨지 않게 했습니다.
- **수정 5 — 가로 회전 세로 기둥도 함께 방어**: `pinHole` 을 접힌 기둥 높이일 때만 켜서, 서랍이
  닫히는 과도기에 창 위쪽이 몸통 높이의 절반만큼 화면 밖으로 나가지 않게 했습니다(화면 안으로 가둠).
- 단위 테스트 `CollapsedPillCloseTest`(12개) — 서랍 380dp 가 남은 순간 창이 음수로 튀지 않는지,
  v1.5.5 식이라면 실제로 음수가 나오는지(회귀 방지), 접힌 알약 32dp/36dp 가 들어오면 정상 y 로
  앉는지, 닫히는 동안 어느 높이에서도 화면 안에 머무는지, 배율 0.7×~1.35× 와 확장 카드·세로 기둥까지
  검증합니다.

### 검증
- 단위 테스트 **278개** 전부 통과(`CollapsedPillCloseTest` 12개 추가), `lintDebug` 오류 0,
  `assembleDebug` 성공.
- `versionCode = 33`, `versionName = "1.5.6"`, v1.5.5 와 같은 debug 키로 서명(SHA-256
  `45887948f1b87275cc2c2d17a650c463138168d67878a663ea518e683951fd09`) — 덮어쓰기 설치 가능.

## v1.5.5 변경

### 1) 가로모드(90°/270°) 위치 보정이 저장되지 않던 핵심 버그
- **증상**: "카메라 홀 위치는 알약 위치든 가로 모드에서는 전혀 조절이 안돼" — 90°/270° 로 돌린 뒤
  `세로 위치(Y)`·`가장자리 여백`·`카메라 홀 자리` 슬라이더를 움직여도 오버레이가 꿈짝도 안 했습니다.
- **원인**: 설정 화면(`MainScreen`)은 회전을 **각도 숫자**(`90`·`270`)로 넘기는데, 저장소
  (`MainRotationKeys`·`CoverRotationKeys`·`IslandPrefs`)와 서비스는 안드로이드 상수
  (`Surface.ROTATION_90 == 1`, `ROTATION_270 == 3`)를 기대했습니다. 그래서
  `setMainRotationProfile(90, …)` 이 `if (!isStoredRotation(90)) return` 에 걸려 **저장이 통째로 무시**됐고,
  값은 0 에 박혀 있었습니다.
- **수정**: `normalizeRotation(rotation)` 을 더해 `90↔ROTATION_90`, `270↔ROTATION_270`, `180↔ROTATION_180`
  두 표기를 모두 하나로 맞췄습니다. 키 생성·저장·조회·읽기(`readRotationProfile`) 어디서 불러도 같은
  키(`main_rot1_y` 등)를 쓰므로 **기존 저장값과 그대로 호환**됩니다.
- **함께**: `가로모드 세로 위치(Y)` 범위를 ±200dp → **±240dp** 로 넓혔습니다(홀이 화면 아래쪽에 있는
  기기에서도 슬라이더로 닿게).
- 단위 테스트 `RotationStorageTest`(10개) — 가짜 `SharedPreferences`(`FakeSharedPreferences`) 로
  "각도 숫자로 저장 → 안드로이드 상수로 읽기", 90°/270°/커버/메인 분리, 재시작 후 유지, 되돌리기까지
  저장 경로를 통과시켜 검증합니다(v1.5.4 의 버그라면 이 테스트가 바로 실패합니다).

### 2) 알림이 없을 때(idle) 홀이 어긋나던 문제
- **증상**: "이번엔 알림 없을때가 안맞아 알림이 길게 오면 어느정도 맞고".
- **원인 1(가로)**: idle 알약은 좌우 내용 폭이 달라 홀이 알약 가운데가 아닌데, 그 차이를 **글꼴·아이콘
  폭 추정값**으로 계산했습니다. 추정이 몇 dp 틀리면 홀이 그 절반만큼 옆으로 밀렸고, 가로 길이를
  바꿀 때도 그 값이 흔들렸습니다.
- **수정 1**: `CameraGapSpacer` 가 **실제로 그려진 30dp 홀 자리**를 `onGloballyPositioned` 로 재어
  (`pillCenterInRootPx`/`holeCenterInRootPx`) 그 값을 창 배치에 씁니다. idle·알림·음악·내비 모두 홀이
  측정된 제자리에 앉습니다(모드가 막 바뀐 첫 프레임은 추정값으로 안전하게 폴백, 허용 차이 12dp).
- **원인 2(세로)**: 평소 알약(32dp)과 알림 알약(36dp)의 높이가 달라, 창 위쪽을 `세로 위치(Y)` 에 맞추던
  v1.5.4 에서는 알림이 오면 홀 중심이 2dp(배율 1.35 면 2.7dp) 내려갔습니다.
- **수정 2**: `CutoutPlacement.horizontalPillTopYPx()` 가 **30dp 홀 중심**을 `세로 위치 + 18dp` 에
  고정합니다 — 알약 높이가 달라도 홀은 같은 화면 Y 에 머뭅니다(`HorizontalPillAnchorTest`).

### 3) 가로 길이를 바꾸면 가로 위치(홀)가 같이 움직이던 문제
- **증상**: "커버든 메인이든 세로모드 가로모드 상관없이 가로 길이란 가로 위치가 같이 조절돼".
- **원인**: 홀을 맞추려고 옮기는 창 이동값(`clampGapShiftDp`)을 화면 안으로 **잘랐습니다**. 알약이
  길어져 화면 끝에 닿으면 이동이 줄어들고, 그만큼 홀이 실제 카메라에서 밀려났습니다. 게다가 그 이동값이
  idle 추정 폭에서 나왔기 때문에 폭과 홀 자리가 서로 엮여 있었습니다.
- **수정**: 창 이동을 **자르지 않고**, 대신 `IslandWidth.maxPillWidthForHoleDp()` 로
  `폭 ≤ 화면 − 2×여유 − 2×|창 x|` 만큼만 **알약 폭을 먼저 멈춥니다**. 창이 화면을 넘으면 시스템이
  창을 밀어 넣으며 홀까지 밀리는데, 폭을 미리 멈춰 그 일이 생기지 않게 했습니다. 홀 어긋남
  (`gapOffsetDp`)은 폭과 무관한 값이라, 가로 길이가 0.70×~1.80× 로 변해도 홀의 화면 X 는 그대로입니다.
- 단위 테스트 `HorizontalHoleAnchorTest`(6개) — 커버(360dp)·메인(673dp)·카메라 홀 위치 ±40dp·
  알림 알약 전 구간에서 가로 길이를 바꿔도 홀 화면 X 가 1px 도 변하지 않는지, 그리고 알약이 화면
  여유 4dp 안에 머무는지 검증합니다.

### 검증
- 단위 테스트 **266개** 전부 통과(`RotationStorageTest` 10 · `HorizontalHoleAnchorTest` 6 ·
  `HorizontalPillAnchorTest` 5 추가), `lintDebug` 오류 0, `assembleDebug` 성공.
- `versionCode = 32`, `versionName = "1.5.5"`, v1.5.4 와 같은 debug 키로 서명(SHA-256
  `45887948f1b87275cc2c2d17a650c463138168d67878a663ea518e683951fd09`) — 덮어쓰기 설치 가능.

## v1.5.4 변경

### 알림이 와도 세로 기둥의 30dp 카메라 홀이 밀리지 않음
- **증상**: "두번째사진의 글자 스크자리에 실제 카메라 홀이 있음 … 알림이 올때랑 안올때랑 카메라 홀
  가이드가 바뀌는거 봐서는 그게 문제인거 같은데" — 가로모드 세로 기둥에 알림이 오면 아래쪽 글자가
  실제 카메라 홀 자리까지 올라와 가려졌습니다.
- **원인**: `IDLE` 에서는 기둥이 짧아 `cutoutRect.centerY` 에 홀이 앉았지만, `NOTIFICATION` 이면
  `VerticalPillBottom` 에 `스크린샷저장됨`(7~8줄) + `스크린…`(4줄) + 배터리 + 페이지 점이 쌓여
  기둥이 화면 바닥에 닿았고, `CutoutPlacement.verticalPlacement` 의 `coerceIn(margin, maxY)` 가
  창 전체를 위로 밀어 올려 홀(과 가이드 원)이 물리적 카메라 홀에서 벗어났습니다.
- **수정 1 — 홀은 화면 경계로 밀지 않음**: `verticalPlacement(..., pinHole = true)` 를 추가해 접힌
  세로 기둥은 목표 홀 중심(`컷아웃 중심 + 세로 위치 + 홀 자리`)에 창을 그대로 둡니다. 펼친 카드·
  서랍처럼 기둥보다 큰 몸통만 예전처럼 화면 안에 가둡니다.
- **수정 2 — 대신 글자를 위·아래 칸에 맞춤**: `CutoutPlacement.verticalRoom()` 이 목표 홀 중심에서
  화면 끝까지를 `위칸`·`아래칸`(px)으로 나누고, 서비스가 `IslandUiState.holeRoomAboveDp/BelowDp` 로
  내려 줍니다. Compose 는 `VerticalPill.verticalFit()` 으로 **위칸 = 앱 이름 줄 수**, **아래칸 = 제목
  → 보낸 사람 순서**로 담아, 자리가 모자라면 보조 줄을 먼저 포기하고 제목을 `⋮` 로 줄입니다(한 줄도
  안 들어가면 그리지 않음). 각 칸에는 `heightIn(max = 칸)` + `clipToBounds()` 안전장치를 두었습니다.
- 결과: 알림·음악·내비·앨범 어떤 모드든 기둥 전체가 화면 안에 들어가고, 30dp 홀(과 하얀 가이드 원)은
  `IDLE` 과 **똑같은 화면 Y** 에 남습니다. 화면이 낮은 멀티윈도우에서도 같습니다.
- 단위 테스트 `VerticalHolePinTest`: 긴 알림(제목 8줄+부제 4줄)에서도 홀 화면 Y 가 `IDLE` 과 같고
  목표값과 일치하며, v1.5.3 방식(`pinHole = false`)이면 실제로 홀이 위로 밀렸다는 것까지 함께 검증합니다.

### 위치 보정 슬라이더를 직접 그려 터치를 확실히 잡음 + 1dp 미세 조절 버튼
- **증상(계속)**: "조절하려고 하면 조절바 자체가 안움직이고" — v1.5.3 의 `draft` 수정으로도 실기기에서
  막대가 움직이지 않았습니다.
- **수정**: Material3 `Slider` 를 쓰지 않고 설정 화면 전용 **자체 트랙**(`DragSlider`)을 그립니다.
  `pointerInput` + `awaitEachGesture` 로 **누르는 즉시** 그 자리 값을 잡고(`down.consume()`) 이후 모든
  이동 이벤트를 소비하므로, 바깥 `verticalScroll` 이 터치 슬롭 경쟁에서 먼저 가로챌 틈이 없습니다.
  누르기만 해도 값이 옮겨 가고, 끄는 동안에는 `draft` 소수 그대로 따라갑니다.
- **미세 조절 칩**: 모든 `SliderRow` 아래에 `-5 / -1 / +1 / +5` 칩(배율 슬라이더는 `-0.1 / -0.01 /
  +0.01 / +0.1`)을 두었습니다 — 슬라이더가 어떤 이유로든 안 먹혀도 버튼으로 1dp씩 확실히 맞출 수 있습니다.
  계산은 `StepAdjust`(순수 함수) 하나로 모아 칩과 드래그가 같은 규칙(범위 클램프 + 1dp/0.01 단위 반올림)을
  씁니다(`StepAdjustTest`).
- 같은 정수로 저장되는 미세한 움직임에는 `IslandPrefs` 를 다시 쓰지 않아 드래그 중 버벅임도 줄였습니다.

## v1.5.3 변경

### 슬라이더 막대가 움직이지 않던 문제 (Compose 정수 반올림 고정)
- **증상**: "돌린다음 카메라 홀 위치 맞추는건 안되는데 조절하는 칸이 생기긴 했는데 움직이질 않아" —
  설정 `화면별 위치 보정` 의 슬라이더 막대 자체가 손가락으로 끌어도 움직이지 않았습니다.
- **원인**: Material3(1.3.0) `Slider(value, onValueChange)` 는 `onValueChange` 를 넘기면 자기 값을
  부모가 돌려 주는 호이스팅 `value` 로만 갱신합니다(`SliderState.dispatchRawDelta` 가 새 값을
  `state.value` 와 비교해 다를 때만 `onValueChange` 를 부릅시다). 그런데 `SliderRow` 는 `Int→Float`
  값(예: `profile.yOffsetDp.toFloat()`)을 넣고 `onValueChange` 에서 `roundToInt()` 로 저장해,
  좁은 범위(−40~+40dp)에서는 드래그 중 0.3f → 0 처럼 정수가 그대로인 구간에서 상태가 바뀌지 않아
  Compose 가 다음 프레임에 엄지를 원래 자리로 끌어당겼습니다.
- **수정**: `SliderRow` 에 드래그 중 손가락을 따라가는 **소수 그대로의 `draft`** 를 두고
  (`remember(dragging, value)` 로 외부 값·각도 전환·기본값 복원 시에만 동기화), 이제 막대는 어떤
  슬라이더든 부드럽게 움직입니다. `0°` 의 모든 슬라이더도 같은 `SliderRow` 라 함께 개선됩니다.
- `MainActivity.onMainRotationProfileChange → IslandPrefs.setMainRotationProfile → commit → flow`
  배선과 `observeSettings()` 의 `uiState`·`applyWindowPosition` 갱신은 정상임을 확인했습니다.

### 커버 화면 가로모드(90°/270°) 위치·카메라 홀 보정 (v1.5.3)
- `IslandSettings` 에 `coverRotation90`·`coverRotation270` (`RotationProfile`)을 추가하고
  `IslandPrefs.setCoverRotationProfile()` 로 키 `cover_rot{90,270}_{y,edge,gap}` 에 따로 저장합니다
  (`CoverRotationKeys`, 메인 화면 키와 분리).
- `IslandOverlayService.activeRotationProfile()` 이 이제 `!isMainScreen` 에서도 `coverRotationProfileFor(displayRotation)`
  을 반환하고, `rotationGapOffsetDp()` 도 가로모드이면 커버·메인 모두 적용됩니다. 커버 화면 가로의
  실제 컷아웃 중심(`cutoutRect.centerY`)에 `세로 위치(Y)`·`카메라 홀 자리` 를, 화면 변에서의 들임
  거리에 `가장자리 여백` 을 더해 살짝 어긋난 카메라 홀을 맞춥니다.
- 설정 `화면별 위치 보정` 의 `📱 커버 (접힘)` 에도 `0° 세로 | 90° 왼쪽 | 270° 오른쪽` 칩과
  같은 세 슬라이더(`RotationProfileEditor`)·`이 각도 기본값으로` 를 띄웁니다.
- 함께: `MainActivity` 의 현재 메인/커버 판정을 `screenWidthDp >= 600` 에서 **짧은 변 >= 600**으로
  고쳐 서비스 `computeScreen()` 과 같은 기준으로 맞췄습니다 — 커버 화면을 가로로 돌리면(폭 ~1008dp)
  설정 헤더가 `메인 화면` 으로 잘못 보이던 문제도 사라집니다.

### `카메라 홀 자리` 가 실제로 홀을 움직이지 않던 상쇄 버그
- **원인**: `VerticalIslandPill` 의 `holeShiftDp` 로 기둥 안 빈 자리가 움직이면 측정된 `gapCenterYPx`
  가 그만큼 커지는데, `verticalPlacement(cutoutCenterYPx - gapCenterYPx)` 가 창 Y 를 반대로 당겨
  홀의 실제 화면 좌표는 제자리에 머물렀습니다(기둥 몸통만 잘린 방향으로 길어짐).
- **수정**: `CutoutPlacement.verticalHoleCenterYPx(baseCenterYPx, yOffsetPx, gapOffsetPx)` 를 두고
  세로 기둥의 목표 홀 중심에 `세로 위치(Y)` 와 `카메라 홀 자리` 를 함께 더합니다. `targetLayout()`
  이 이 값으로 `verticalPlacement()` 를 부릅니다. 양수면 홀 위 빈 자리가 생겨 홀과 아래 내용이
  내려가고, 음수면 창이 위로 올라가 홀과 위 내용이 올라갑니다 — 양쪽 모두 홀이 화면에서 즉시 움직입니다
  (`verticalPillHoleShiftPx()` 로 검증). `IslandPrefs` 를 바꾸면 `observeSettings()` 가 `uiState` 와
  창을 즉시 다시 잡습니다.

### 하얀색 카메라 홀 가이드 원
- `IslandSettings.showHoleGuide`(기본 OFF) 토글을 설정 `화면별 위치 보정` 에 두고,
  `IslandPrefs.guidePreview` 는 저장하지 않는 임시 상태로 `MainActivity` 가 ON_RESUME 에 켜고
  ON_PAUSE·종료에 끕니다 — **설정 화면이 열려 있는 동안에는 자동으로** 가이드 원이 보입니다.
- 가로 알약: 접힌 알약 몸통 안 `(폭/2 − gapShift, 높이/2)` 30dp 홀 자리에 **`Color.White` 2dp stroke**
  원(`30dp × scale` 지름). 세로 기둥: 30dp 홀 자리 Box 안 같은 원. 펼친 카드·앱 서랍에서는 숨습니다.
- 설정 미리보기(`previewUi`)에도 같은 값이 내려가 설정 화면에서 바로 확인됩니다.

### 검증
- 단위 테스트 **231개 통과** (기존 224 + 신규 7: `IslandSettingsTest` +4, `CutoutPlacementTest` +3).
  커버 90°/270° 값 갈림·키 분리·회전 프로필 선택, 가이드 원 토글 기본 OFF, `카메라 홀 자리` 양수·음수·
  0 에서 홀의 실제 화면 Y 가 `기준 + 세로 위치 + 홀 자리` 와 정확히 같은지(상쇄 없음), 커버 90°/270°
  보정이 컷아웃 중심에 그대로 더해지는지를 고정했습니다.
- `lintDebug` **0 errors**(10 warnings), `assembleDebug` 성공, `apksigner verify` 통과.
- `downloads/fold-dynamic-island-v1.5.3.apk` (versionCode 30, 10,530,735 bytes) — v1.5.2 와 같은 debug 서명 키
  (SHA-256 `45887948f1b87275cc2c2d17a650c463138168d67878a663ea518e683951fd09`), 덮어쓰기 설치 가능.

## v1.5.2 변경

### 회전 각도(0° / 90° / 270°)별 위치를 따로 맞추기
- **증상/요청**: "정면기준으로 왼쪽으로 회전시 카메라홀 위치가 잘 맞는데 오른쪽으로 회전시 카메라 홀이랑
  알약이랑 위치가 잘 안 맞네 — 동그란 카메라홀 위치를 0도 90도 270도 각자 내가 셋팅 가능하게".
  v1.5.1 은 90°·270° 가 세로 `offsetX` 하나를 대칭으로 변환하고 상하 미세 조정도 **두 각도 공통**이라,
  한쪽을 맞추면 다른 쪽이 어긋날 수밖에 없었습니다.
- `RotationProfile(yOffsetDp, edgeOffsetDp, gapOffsetDp)` 를 추가하고 `IslandSettings.mainRotation90`·
  `mainRotation270` 에 **두 각도를 완전히 따로** 저장합니다(`IslandPrefs`, 키 `main_rot90_*`·
  `main_rot270_*`). 0°(세로)는 기존 `ScreenProfile` 의 X·Y·홀 위치를 그대로 씁니다.
  - **세로 위치(Y)** −200~+200dp: 세로 기둥 전체를 위/아래로. v1.5.1 의 `offsetX → 높이` 자동 변환은
    기본 기준으로 유지한 채 그 위에 더합니다.
  - **가장자리 여백(좌우)** −40~+40dp: 기둥을 화면 변에서 안쪽(+)·바깥쪽(−)으로. 확장 카드가 컷아웃을
    피해 들이는 여백 위에 더해집니다(`CutoutPlacement.pillarInsetPx`).
  - **카메라 홀 자리** −40~+40dp: 홀을 기둥 안에서 위/아래로 옮깁니다(홀은 그 자리에 남고 기둥 몸통이
    움직임 — `VerticalIslandPill(holeShiftDp)`). 가로 알약에서는 홀을 좌우로 옮깁니다.
- `IslandOverlayService.targetLayout()` 이 `IslandPrefs.settings.rotationProfileFor(displayRotation)` 으로
  **지금 회전에 맞는 값**만 적용합니다(커버 화면은 실제 컷아웃을 그대로 따르므로 보정 0).
  `DisplayManager` 리스너로 90°↔270° 가 바뀌면 `refreshCutout()` 이 새 각도의 값으로 바로 바꿉니다.
- 설정 `화면별 위치 보정` → `📖 메인 (펼침)` 에 **`0° 세로` | `90° 왼쪽` | `270° 오른쪽`** 칩을 두고,
  고른 각도의 슬라이더 세 개와 `이 각도 기본값으로` 버튼을 보여 줍니다. 헤더에 `지금: 메인 화면 · 270°`
  처럼 지금 돌아가 있는 각도를 표시하고, 설정을 열 때 그 각도가 미리 골라집니다.
  슬라이더는 움직이는 즉시 `IslandPrefs.flow` → `observeSettings()` 로 오버레이에 반영됩니다.
- v1.5.1 의 `가로모드 UDC 상하 조정`(각도 공통) 키는 지우지 않고, 각도별 키가 아직 없을 때
  **두 각도의 Y 기본값으로 물려받습니다** — 업데이트 직후 v1.5.1 에서 맞춰 둔 위치가 그대로 유지됩니다.

### 검증
- 단위 테스트 **224개 통과** (기존 216 + 신규 8: `IslandSettingsTest` +5, `CutoutPlacementTest` +3).
  90°/270° 프로필이 서로 섞이지 않는지, 0°/180° 는 보정 없음인지, 저장 키가 각도·항목별로 다른지,
  범위 클램프, 각도별 상하 값이 따로 더해지는지, 가장자리 여백이 안쪽/바깥쪽(음수)으로 동작하는지를
  고정했습니다.
- `lintDebug` **0 errors**(10 warnings), `assembleDebug` 성공, `apksigner verify` 통과.
- `downloads/fold-dynamic-island-v1.5.2.apk` (versionCode 29) — v1.5.1 과 같은 debug 서명 키
  (SHA-256 `45887948f1b87275cc2c2d17a650c463138168d67878a663ea518e683951fd09`), 덮어쓰기 설치 가능.

## v1.5.1 변경

### UDC 회전 방향 자동 추적
- **증상**: 메인 화면을 가로로 돌려도 v1.5.0 의 고정 폴백(`LEFT`/`RIGHT`)만 써서, 폰을 반대 방향으로
  돌리면 알약이 실제 UDC 카메라 쪽을 따라가지 못했습니다.
- `MainLandscapeFallback` 에 **`FOLLOW_ROTATION`**(기본값)을 추가하고 `LEFT`/`RIGHT`/`TOP` 은 그대로 둡니다.
- `CutoutPlacement.effectiveSide(..., rotation)` — 지금 디스플레이의 `Surface.ROTATION_*` 을 받아
  `ROTATION_90` → 왼쪽, `ROTATION_270` → 오른쪽, 그 외(`ROTATION_0`/`180`) → 왼쪽으로 폴백합니다.
  실제 컷아웃 사각형이 잡히면 예전처럼 그 변이 우선입니다.
- `IslandOverlayService` 에 `DisplayManager.DisplayListener` 를 등록·해제합니다. 가로 상태에서 폰을
  180° 뒤집으면(`ROTATION_90`↔`ROTATION_270`) 화면 비율이 그대로라 `onConfigurationChanged` 가 오지
  않는데, `onDisplayChanged` 에서 회전 값이 달라지면 즉시 `refreshCutout()` + 창 재배치를 합니다
  (2초 tick 은 8초 주기라 즉시성 보완용).
- 설정: `메인 화면 가로모드 위치 (UDC)` 맨 앞에 **`🔄 회전 따라 자동(기본)`** 추가.

### 세로에서 맞춘 위치를 가로 높이로 자동 변환 (+ 상하 미세 조정)
- 갤럭시 Z 폴드 메인 화면 UDC 는 세로 정방향에서 화면 가운데가 아니라 오른쪽(기본 X +74dp)에 있어,
  사용자가 `offsetX` 로 맞춰 둡니다. 가로모드 UDC 세로 기둥의 기준 높이를 이제
  `CutoutPlacement.fallbackCenterYPx(height, portraitOffsetXPx, rotation, adjustPx)` 로 계산합니다.
  - `ROTATION_90`: 세로의 오른쪽(+)이 화면 **위**로 감 → `h/2 − offsetX`
  - `ROTATION_270`: 세로의 오른쪽(+)이 화면 **아래**로 감 → `h/2 + offsetX`
- 설정 `가로모드 UDC 상하 조정` 슬라이더(−200~+200dp, 기본 0 = 자동 맞춤)로 그 위에 더할 수 있습니다.
  양수가 화면 아래, 음수가 위입니다(90°/270° 공통). 창이 화면 밖으로 넘치지 않게 기존 `verticalPlacement()`
  가둠이 그대로 적용됩니다.

### 검증
- 단위 테스트 **216개 통과** (기존 207 + 신규 9: `CutoutPlacementTest` +7, `IslandSettingsTest` +2).
  회전 90°/270° 방향, 0/180° 폴백, 90°·270° 대칭성, 자동 변환 + 미세 조정 합산, 범위 클램프,
  최대 이동에서도 화면 안에 들어오는지를 고정했습니다.
- `lintDebug` **0 errors**(10 warnings), `assembleDebug` 성공, `apksigner verify` 통과.
- `downloads/fold-dynamic-island-v1.5.1.apk` (versionCode 28) — v1.5.0 과 같은 debug 서명 키
  (SHA-256 `45887948f1b87275cc2c2d17a650c463138168d67878a663ea518e683951fd09`), 덮어쓰기 설치 가능.

## v1.5.0 변경

### 메인 화면 가로모드 지원 (UDC 폴백 포함)
- `CutoutPlacement.effectiveSide()` — 컷아웃이 잡히면 그 변을, 펼친 메인 화면 가로모드에서 컷아웃이
  없으면(UDC) 설정의 `mainLandscapeFallback`(기본 `LEFT`)을 기준 변으로 삼습니다. `TOP` 은
  `NONE` 으로 두어 기존 상단 가로 알약 배치를 그대로 씁니다.
- `CutoutPlacement.orientationFor()` — `isMainScreen` 제약을 풀어 메인 화면 가로에서도 옆면 세로 기둥
  (`VERTICAL`)을 씁니다. `IslandView` 의 `verticalMode` 에서도 메인 화면 차단을 제거했습니다.
- 폴백 세로 기둥은 컷아웃 사각형이 없으므로 화면 세로 가운데(`fallbackCenterYPx`)를 기준으로 앉고,
  `verticalPlacement()` 이 확장 카드·앱 서랍 높이까지 화면 안으로 가둡니다. `windowRect()`·
  `isWindowInsideDisplay()` 로 경계를 단위 테스트로 검증합니다.
- 설정: `메인 화면 가로모드 위치 (UDC)` — 왼쪽 세로 / 오른쪽 세로 / 위쪽 가로.

### 전체화면(게임·영상) 자동 숨김
- 설정 `전체화면에서 자동 숨김` 스위치(기본 ON).
- `IslandAccessibilityService` — `TYPE_WINDOW_STATE_CHANGED` 의 **패키지 이름만** 읽어 포그라운드 앱을
  추적(`OverlayAutoHide.ForegroundAppTracker`)하고, 창 전환 순간의 상태바 인셋 숨김 여부를 힌트로 보냅니다.
  시스템 UI·권한 창·키보드처럼 앱이 아닌 창은 추적하지 않고 유예 신호만 보냅니다.
- `IslandOverlayService` — `WindowManager.currentWindowMetrics.windowInsets` 로 상태바 숨김을 읽어
  `OverlayAutoHide.decide()` 로 판단합니다. 400ms 이상 이어질 때만 숨기고, 해제되면 즉시 다시 붙입니다.
  숨길 때는 창을 WindowManager 에서 내려 터치를 막지 않으며, 시스템 팝업 직후 900ms 유예·자체 앱
  서랍/확장 카드/메모 입력 중에는 숨기지 않는 방어 로직이 있습니다.

### 제외 앱 자동 숨김 목록
- 설정 `제외 앱 (실행 중 자동 숨김)` — 설치된 앱 목록(이름·패키지명 검색)을 불러와 체크박스로 여러 개
  선택·저장(`IslandPrefs.excludedPackages`).
- 제외 목록의 앱이 포그라운드면 즉시 숨기고, 홈·다른 앱으로 전환하면 즉시 복원합니다.
  자체 앱(`com.example.foldisland`)·시스템 UI 전환은 오작동 방지로 걸러 냅니다.

### 검증
- 단위 테스트 **207개 통과** (기존 182 + 신규 25: `OverlayAutoHideTest` 15, `CutoutPlacementTest` +7,
  `IslandSettingsTest` +3). `lintDebug` **0 errors**.
- `downloads/fold-dynamic-island-v1.5.0.apk` (versionCode 27) — v1.4.2 와 같은 debug 서명 키
  (SHA-256 `45887948f1b87275cc2c2d17a650c463138168d67878a663ea518e683951fd09`), 덮어쓰기 설치 가능.

## v1.4.2 변경

### 재부팅(부팅·앱 업데이트) 후 아일랜드 자동 실행
- **증상**: 폰을 재부팅하면 다이나믹 아일랜드가 다시 뜨지 않고 사라져 있었습니다. 오버레이 서비스는
  `START_STICKY` 지만 프로세스가 재부팅과 함께 죽으면 다시 살릴 주체가 없었습니다(부팅 리시버 없음).
- **구현**
  - `AndroidManifest.xml` — `RECEIVE_BOOT_COMPLETED` 권한과 `IslandBootReceiver` 등록
    (`BOOT_COMPLETED`, 삼성 `QUICKBOOT_POWERON`, `MY_PACKAGE_REPLACED`, 내부 재시도 액션).
  - `IslandBootReceiver.kt` — 부팅·업데이트 방송을 받아 `IslandAutoStart.request()` 로 넘깁니다.
  - `AutoStartPolicy.kt`(순수 함수) — `enabled`(사용자가 켜 둔 상태) + `canShowOverlay` + `!serviceRunning`
    일 때만 시작. **앱에서 직접 끄면 `IslandPrefs` 에 `enabled=false` 가 남아 재부팅해도 켜지지 않고**,
    첫 설치 직후(기본값 `false`)에도 저절로 뜨지 않습니다.
  - `IslandNotificationListener.onListenerConnected()` · `IslandAccessibilityService.onServiceConnected()` —
    부팅 뒤 시스템이 두 서비스를 자동으로 다시 붙여 줄 때도 같은 규칙으로 오버레이 서비스를 깨웁니다.
    `IslandOverlayService.isRunning()` 으로 **중복 시작을 막습니다**.
  - Android 14·15 는 `BOOT_COMPLETED` 리시버에서 일부 포그라운드 서비스 타입의 시작을 막습니다
    (`specialUse` 는 허용 목록). 제조사 빌드에서 `ForegroundServiceStartNotAllowedException` 이 나도
    크래시하지 않도록 `try-catch` 로 잡고 `AlarmManager` 로 20·40·60초 **3회 재시도**합니다.
    `startForeground()` 자체가 막히는 경우에도 프로세스를 죽이지 않고 서비스만 내립니다.
- 단위 테스트 `AutoStartPolicyTest`(+12) — 부팅·빠른 부팅·업데이트 액션 판별, 꺼 둔 상태·권한 없음·
  중복 실행 시 시작하지 않음, 재시도 간격·횟수 상한. **전체 182개 통과.**

## v1.4.1 변경

### 앱 서랍을 알림 카드와 **완전히 같은 몸통**으로 통합 (위아래 튐·잔상 제거)
- **증상**: v1.4.0 을 설치해 보니 "무지개는 이쁘다. 그런데 앱서랍 튕김 잔상은 엄청 심해 이전과 다르지 않아."
  — v1.3.9·v1.4.0 두 번의 수정(스프링 통일·창 재배치 제거·감쇠비 1.0)으로도 그대로였습니다.
- **원인 (구조 자체)**
  - 서랍은 알약 **아래 별도 패널**이었습니다(`AnimatedVisibility(visible = drawerOpen,
    enter = expandVertically, exit = shrinkVertically)`). 그래서 알약은 `animateDpAsState` 로, 패널은
    `expandVertically` 로 **두 개의 서로 다른 애니메이션이 겹쳐** 같은 창을 밀고 당겼습니다.
  - `expandVertically` 는 매 프레임 **자기 높이를 고정 제약으로 다시 재는** 방식이라 패널 내용까지
    매 프레임 다시 배치됐고, 알약 높이에 더해진 만큼 `WRAP_CONTENT` 창(서피스)의 높이를 또 한 번
    흔들었습니다 — 이것이 "위아래로 튀고 잔상이 남는" 모습이었습니다.
  - 정상 동작하는 알림 카드는 **알약 몸통 `Box` 하나**가 `targetWidth`·`targetHeight`·`targetRadius`
    로 자라고, 그 안에서 내용만 `fadeIn(220, delay 80)`/`fadeOut(80)` 으로 바뀝니다.
- **수정 (`ui/IslandView.kt`, `ui/IslandMotion.kt`)**
  - 알약 아래 패널과 `expandVertically`/`shrinkVertically`·서랍 전용 스프링을 **모두 삭제**했습니다.
    이제 `drawerOpen` 일 때도 **알약 몸통 그 자체**가 서랍 크기로 자랍니다(폭 `drawerFullWidthDp`,
    높이 = 다 열린 내용의 실제 높이, 곡률 22dp) — 카드와 **똑같은 `spring(0.78/380)`** 입니다.
  - 몸통 안에서 `CollapsedPillContent` ↔ `DrawerContent`(앱 서랍·상용구/메모 탭)가 카드처럼
    **80ms 늦게 220ms 동안** 나타나고 **80ms 만에** 빠집니다. 검은 몸통은 늘 불투명합니다.
  - 서랍 내용 높이는 열 때 `onGloballyPositioned` 로 **한 번 재서** 그 값까지 자랍니다. 재기 전
    프레임에는 알약 높이에 머물다가 이어서 자라므로 튀는 프레임이 없습니다
    (`IslandMotion.drawerBodyHeightDp`).
  - 서랍 내용은 **다 열린 폭으로 한 번만** 배치하고(`requiredWidth`) `wrapContentSize(unbounded)` 로
    재서, 몸통이 자라는 동안 아이콘·탭이 줄바꿈되거나 가운데로 모였다 퍼지지 않습니다 — 몸통 밖은
    몸통의 둥근 클립이 잘라 내므로 위에서 아래로 '걷히듯' 열립니다.
  - 위쪽에는 알약이 있던 자리(카메라 홀)만큼 여백을 두어 내용이 펀치홀과 겹치지 않습니다(알림 카드와
    같은 규칙). 이제 화면 모양은 v1.4.0 과 같고, 움직이는 주체만 하나입니다.
  - 접힌 알약 내용은 몸통이 커지는 동안에도 **알약 높이**로 위쪽 가운데에 남습니다(시계·배터리가
    흘러내리지 않음). 서랍이 열리면 ✕·탭만 남고, 서랍이 열린 상태의 빈 곳 탭으로는 닫히지 않습니다.
  - 가로 회전(옆면 세로 기둥)에서도 서랍은 카드와 같은 확장 경로를 탑니다(기둥 → 가로 카드).
  - 무지개 테두리·분리형 미니 원·상용구/메모·전자 앨범은 그대로입니다(서랍·카드에서는 테두리가 숨음).
- 단위 테스트 `IslandMotionTest`(+2) — 서랍 몸통 높이 규칙과 "서랍도 알약·카드와 같은 스프링 하나"를
  고정. **전체 170개 통과.**

## v1.4.0 변경

### 1) 무지개 테두리 빛 — 새 알림 펄스 + 음악 회전 (`ui/RainbowBorder.kt`, `ui/RainbowRim.kt`)
- **요청**: "알림이 오면 무지개색 빛이 알약 주위를 한 바퀴 돌고, 음악 재생 중엔 계속 돌아줬으면 좋겠어."
- **펄스**: 새 알림이 도착하면 [PULSE_HOLD_MS]=2.9초 동안 가득 찬 밝기로 돌고, 이어서 0.9초 동안
  smoothstep 으로 꺼집니다(합계 **3.8초**, 요청한 3.5~4초 안). 알림이 연달아 오면
  `RainbowBorder.nextPulseAt` 이 시작 시각을 **반드시 더 큰 값**으로 새로 잡아 타이머가 리셋됩니다
  (같은 밀리초에 두 알림이 와도 Compose 가 새 펄스로 인식).
- **음악**: `mode == MUSIC && isPlaying` 일 때만 둘레를 계속 돕니다(3.2초에 한 바퀴).
  일시정지·종료되면 밝기가 0.8초 동안 0 으로 가고, 그동안 회전 속도도 100%→35% 로 느려져
  "멈추며 사라지는" 느낌을 냅니다(`musicTurnSpeed`).
- **시각 품질**: 둘레를 **캡슐(둥근 사각형) 스트로크** 세 겹으로 그립니다 — 심 1.2dp(α 0.92),
  글로우 2.6dp(α 0.26), 번짐 5dp(α 0.12). 모두 알약 **안쪽에만** 그려 창 밖으로 나가지 않고,
  콘텐츠·30dp 카메라 홀과 겹치지 않습니다. 색은 위치마다 색상환을 돌린 sweep 그라데이션이라
  **이음매 없이** 회전하고(0과 1의 색이 같음), 펄스는 그 위에 흰빛을 45% 섞은 **혜성 꼬리**를 하나 더 얹어
  회전하는 빛의 머리가 보입니다. 카드·앱 서랍이 펼쳐지면 즉시 숨고(`RainbowBorder.collapsed`),
  가로 회전의 **옆면 세로 기둥**도 폭의 절반을 반지름으로 한 캡슐이라 같은 빛이 그대로 돕니다.
- **설정**: `🌈 알림 무지개 테두리` / `🎵 음악 무지개 테두리` 스위치를 더했습니다(기본 모두 ON,
  `IslandPrefs.rainbowNotification`·`rainbowMusic`). 설정 미리보기에서 알림 장면을 켜면
  미리보기 알약에도 펄스가 한 번 돌아 바로 확인할 수 있습니다.
- 순수 로직은 `RainbowBorder` 한 곳에 모아(시간·조건·색상환·혜성 모양) 단위 테스트로 고정했습니다
  — `RainbowBorderTest`(21) + 설정 기본값 `IslandSettingsTest`(+2).

### 2) **실기기 피드백**: 앱 서랍이 위아래로 튀고 잔상이 남던 문제 (`ui/IslandView.kt`, `ui/IslandMotion.kt`, `IslandOverlayService.kt`)
- **증상**: v1.3.9 를 설치해 보니 "위아래로 엄청 튀어 부자연스럽고 잔상도 많이 생겨".
- **원인 (알림 카드와 대조해 세 가지를 찾았습니다)**
  1. **창을 매 프레임 다시 잡았습니다** — 서랍 지표를 알려 주는 `LaunchedEffect` 가 키에 **스프링으로
     변하는 `drawerWidth`** 를 넣고 있어 프레임마다 다시 돌았고, 서비스의 `onIslandMetrics` 가
     `settleWindowSize()` → `applyWindowPosition()` → `WindowManager.updateViewLayout()` 까지
     프레임마다 불렀습니다. 게다가 여는 순간의 `applyWindowPosition(animated = true)` 가
     **값이 같아도** 260ms 동안 프레임마다 `updateViewLayout` 을 불렀습니다. 알림 카드는 목표값
     (`targetWidth`·`targetHeight`)만 알려 주어 애니메이션 중에 창을 **한 번도** 건드리지 않습니다.
  2. **서랍 몸통까지 페이드했습니다** — `AnimatedVisibility` 의 `fadeIn/fadeOut` 이 검은 몸통까지
     투명하게 만들어, 열고 닫는 동안 반투명한 검은 상자가 뒤 화면을 비쳤습니다(카드는 몸통이 늘 불투명).
  3. **높이 스프링이 튀었습니다** — 카드용 `spring(0.78, 380)` 은 끝에서 2% 가량 최종값을 넘겼다
     돌아옵니다. 높이 230dp 짜리 서랍에서는 그 오버슈트가 **창(서피스) 높이까지** 함께 늘렸다 줄여
     위아래 튐·잔상으로 보였습니다.
- **수정**
  - 창에 알려 주는 폭을 **목표 폭**(`drawerWindowWidth` = 다 열린 폭 또는 알약 폭)으로 바꿔, 자라는
    동안 `LaunchedEffect` 가 다시 돌지 않게 했습니다.
  - `applyWindowPosition` 이 **바뀐 것이 없으면 `updateViewLayout` 을 부르지 않고**,
    옮길 거리가 없으면 260ms 애니메이터도 만들지 않습니다 → 열고 닫는 동안 창 호출 0회.
  - 서랍 몸통(검은 배경·테두리)은 페이드 없이 **크기만** 스프링으로 바뀌고, 내용(탭·아이콘·목록)만
    카드처럼 80ms 늦게 220ms 동안 나타나 80ms 만에 빠집니다(`drawerContentAlpha`).
  - 서랍의 높이·폭·곡률 스프링을 **감쇠비 1.0(임계 감쇠)** 으로 바꿔 최종 크기를 넘지 않게 했습니다
    (`IslandMotion.DRAWER_SPRING_DAMPING_RATIO`). 카드·알약은 종전 0.78 그대로입니다.
- 단위 테스트 `IslandMotionTest`(+2) — 창 상자가 중간값이 아니라 목표 폭을 쓰는지, 서랍 스프링이
  넘치지 않는지 고정. **전체 170개 통과.**

## v1.3.9 변경

### 앱 서랍 열기·닫기를 알림 카드와 **똑같은** 애니메이션으로 (`ui/IslandMotion.kt`, `ui/IslandView.kt`)
- **요청**: "앱서랍 열때 애니메이션 일반 알림 열고 닫을때랑 똑같이 해줘. 뭔가 부자연스러워."
- **원인 (네 가지가 겹쳐 있었습니다)**
  1. **폭이 0ms 만에 튀었습니다** — 서랍은 288dp 고정 폭이라 열리는 프레임에 `WRAP_CONTENT` 창이
     알약 폭(~150dp)에서 288dp 로 한 번에 넓어졌고, 창이 화면 가운데 정렬이라 알약도 좌우로 밀렸습니다.
  2. **창과 알약이 따로 움직였습니다** — 여는 순간 창 보정값을 `gapShift → 0` 으로 바꿔 창은
     260ms `ValueAnimator`(Decelerate)로 미끄러지는 동안 알약은 Compose `offset` 으로 즉시
     `gapShift` 만큼 튀었습니다(두 애니메이션이 겹쳐 흔들림).
  3. **곡선이 달랐습니다** — 카드는 `spring(0.78, 380)` + 내용 `fadeIn(220, delay 80)` 인데
     서랍은 `expandVertically(tween(190))`·`shrinkVertically(tween(150))`·`fadeIn(tween(140))` 이었습니다.
  4. **가로(위쪽 컷아웃)에서 창 폭을 서랍 폭으로 몰랐습니다** — 창 왼쪽을 컷아웃 중심에 맞추는
     배치라 열리는 순간 알약이 오른쪽으로 `(서랍폭-알약폭)/2` 만큼 튀었습니다.
- **수정**
  - `IslandMotion` 한 곳에 스프링(0.78/380)·페이드(220/80/80ms)·서랍 치수를 모으고, 알약·카드·서랍이
    **같은 값**을 쓰게 했습니다.
  - 서랍 폭은 **알약 폭에서 출발**해(`animateDpAsState` + 같은 스프링) 다 열린 폭(최대 288dp)까지
    자라고, 접힐 때는 같은 스프링으로 알약 폭까지 줄어듭니다 → 창 폭이 한 프레임에 튀지 않습니다.
  - 서랍 높이도 같은 스프링(`expandVertically/shrinkVertically(spring 0.78/380)`), 내용은 카드처럼
    **80ms 늦게 220ms 동안** 나타나고 80ms 만에 빠집니다. 모서리 곡률도 알약 곡률↔22dp 로 오갑니다.
  - 서랍은 **알약과 같은 중심**을 써서 좌우로 함께 자라고, 창 보정값은 닫혀 있을 때와 **같은 값**을
    유지합니다(알약이 한 픽셀도 움직이지 않음). 알약을 화면 가장자리로 옮겨 둔 경우에는 남은 자리에
    맞춰 서랍 폭을 줄여 화면 밖으로 나가지 않게 합니다(`IslandMotion.drawerFullWidthDp`).
  - 창(오버레이)에 알려 주는 내용 폭에 서랍 폭을 포함해(`IslandMotion.drawerBox`) 가로모드 위쪽
    컷아웃에서도 창이 알약 홀에 계속 앉습니다.
  - 내용은 다 열린 폭으로 **한 번만** 배치하고 바깥 폭만 잘라 보여 주므로(`requiredWidth`),
    자라는 중에 탭·아이콘이 다시 줄바꿈되지 않습니다.
- 단위 테스트 `IslandMotionTest`(13) 추가 — 총 144개 통과.

## v1.3.7 변경

### 1) 가로로만 길게 — `가로 길이` 슬라이더 (`IslandPrefs.kt`, `ui/IslandWidth.kt`, `ui/IslandView.kt`, `ui/MainScreen.kt`)
- **증상**: `알약 크기(Scale)` 는 가로·세로·글자를 한꺼번에 키워서, 메인 화면 알약을 가로로만
  길게 만들 수 없었습니다.
- **수정**: `ScreenProfile.widthScale`(0.70~1.80, 커버 기본 `1.00`, **메인 기본 `1.25`**)을 더하고
  `idleWidthDp`·`compactWidthDp` 의 **가로 폭에만** 곱했습니다. 높이(32/30/36dp)·글자·아이콘·
  모서리 곡률은 예전처럼 `scale` 만 따르므로 두께는 그대로이고 가로만 늘어납니다.
  - 배치는 양 끝 `Spacer(weight(1f))` 가 남는 폭을 나눠 가지므로 홀 자리(30dp)와 글자 위치가
    흐트러지지 않고, 화면 폭(양옆 4/8dp)을 넘으면 거기서 멈춥니다.
  - 저장 키: `cover_width_scale`, `main_width_scale` (커버/메인 독립, 화면을 바꿔도 각자 유지).

### 2) 카메라 홀 위치 미세 조정 (`IslandWidth.kt`, `ui/IslandView.kt`, `IslandOverlayService.kt`)
- **요청**: 카메라 홀(알약 안 30dp 빈 자리)이 실제 카메라와 어긋날 때 직접 좌우로 옮길 수 있게.
- **수정**: `ScreenProfile.cameraGapOffsetDp`(−40~+40dp)를 더했습니다. 양수면 홀이 알약 안에서
  오른쪽으로, 음수면 왼쪽으로 갑니다.
  - Idle·Compact 모두 `홀 앞(2d)` / `홀 뒤(2|d|)` 에 빈 자리를 넣어 홀 중심을 정확히 `d` 만큼 옮기고,
    같은 만큼 알약 폭을 늘려 반대쪽 시계·배터리가 잘리지 않게 했습니다(`gapHoleSpacerDp`).
  - `gapOffsetDp`/`gapShiftDp` 가 `−d` 만큼 창을 옮기므로 홀은 **실제 카메라 위에 그대로** 앉고
    알약 몸통(시계·날씨·배터리)이 좌우로 움직입니다. 기존 `X`(창 전체 이동)와는 별개입니다.
  - 저장 키: `cover_gap_x`, `main_gap_x`.

### 3) 설정 UI·초기화
- `화면별 위치 보정` 카드에 `가로 길이 (Width)` `0.70×~1.80×` 와 `카메라 홀 위치` `−40~+40dp`
  슬라이더를 추가하고, 값(예: `1.25×`, `오른쪽 +12 dp`)을 바로 보여 줍니다.
- `기본값으로 되돌리기` 는 `ScreenProfile.COVER_DEFAULT`/`MAIN_DEFAULT` 로 X·Y·크기·가로 길이·
  홀 위치를 모두 되돌립니다. 저장값이 범위를 벗어나도 `clampWidthScale`·`clampCameraGapOffsetDp`
  로 잘라 알약이 깨지지 않습니다.

### 검증
- 단위 테스트 **114개**(기존 100 + `IslandWidthTest` 8 + `IslandSettingsTest` 6) 전부 통과.
- `./gradlew clean testDebugUnitTest lintDebug assembleDebug` 성공(lint 오류 0), `apksigner verify` 통과.
- `versionCode = 21`, `versionName = "1.3.7"`.

## v1.3.6 변경

### 1) 옆면 글자가 90° 누워 읽기 어렵던 문제 (`ui/IslandView.kt`, `ui/VerticalPill.kt`)
- **증상**: 커버 화면을 가로로 돌리면 세로 알약의 글자가 옆으로 누워 있어(`신한투자`·`11:08` 이
  90° 회전) 고개를 기울여야 읽혔습니다. 폭은 32dp 로 날씬했지만 가독성이 나빴습니다.
- **수정**: 90° 회전(`graphicsLayer { rotationZ }`, `ui/RotatedPill.kt`)을 **완전히 걷어내고**,
  글자를 세운 채 **한 글자씩 위에서 아래로** 쌓는 정방향 세로쓰기(상소문식)로 바꿨습니다.
  - 폭은 **34dp(Idle) / 36dp(Compact)** — v1.3.5 의 날씬함을 그대로 유지해 카톡 사이드바를 덜 가립니다.
  - 시각은 `11` 위 / `08` 아래 두 줄, 날씨 `7°`·배터리 `61%`(충전 ⚡)는 각 한 줄.
  - 앱 이름·알림 제목은 1글자 1줄, 6글자(Compact 8글자)를 넘으면 세로 말줄임 `⋮`.

### 2) 세로쓰기 문자열 변환을 순수 함수로 (`ui/VerticalPill.kt`)
- `toVerticalLines(text, maxChars)` — 공백·줄바꿈은 줄을 차지하지 않고, 이모지(ZWJ 결합·피부색·
  변형 선택자·국기·키캡)는 한 덩어리로 유지하며, 넘치면 마지막 줄을 `⋮` 로 바꿉니다.
- `clockLines(clock)` — `11:08` → `["11", "08"]`(타이머 `04:32` 도 같은 규칙).
- `maxTextCharsForHeight(...)` — 화면 높이·고정 높이로 쌓을 수 있는 줄 수를 계산해 낮은 화면에서
  기둥이 화면을 넘지 않게 합니다. `graphemes(text)` 로 글자 덩어리 분해도 따로 검증합니다.

### 3) 유지한 정책
- 메인 화면(`isMainScreen`)은 가로로 돌려도 가로 알약 그대로, 설정의 `가로모드 아일랜드` ON/OFF 토글
  (`IslandPrefs.landscapeIsland`) 유지.
- 탭/꾹 누르기로 여는 확장 카드·앱 서랍·상용구/메모·전자 앨범은 **정방향 가로 글씨**로 화면 안쪽에 펼쳐짐.

### 검증
- 단위 테스트 100개(기존 92 + `VerticalPillTest` 15 − `RotatedPillTest` 7) 전부 통과.
- `versionCode = 20`, `versionName = "1.3.6"`.

## v1.3.5 변경

### 1) 메인 화면에서는 가로 모드 세로 알약을 쓰지 않습니다 (`ui/CutoutPlacement.kt`, `IslandOverlayService.kt`)
- **증상**: 펼친 메인 화면을 가로로 돌리면 세로 알약으로 바뀌어 상단 알약 자리가 비었습니다.
- **수정**: 방향 판정에 `isMainScreen` 을 넣어, 메인 화면은 컷아웃이 옆면에 잡혀도 항상 `HORIZONTAL` 입니다.
  세로 알약은 **커버 화면(`!isMainScreen`)에서만** 동작합니다.

### 2) `가로모드 아일랜드` ON/OFF 스위치 (`IslandPrefs.kt`, `ui/MainScreen.kt`)
- 설정의 `아일랜드 표시` 카드에 스위치를 추가했습니다(기본 **ON**). 끄면 가로로 돌려도 가로 알약 그대로입니다.
- 값은 `SharedPreferences`(`landscape_island`)에 저장되고, 바꾸면 오버레이가 `IslandPrefs.flow` 로 받아
  `refreshCutout()` 으로 즉시 다시 판정합니다.

### 3) 글자까지 90° 돌려 32dp 로 (`ui/RotatedPill.kt`, `ui/IslandView.kt`)
- **증상**: v1.3.4 기둥은 글자를 정방향으로 쌓아 폭이 58~68dp — 카톡 사이드바 등 옆면 UI 를 많이 가렸습니다.
- **수정**: 가로 알약을 `Layout` + `graphicsLayer { rotationZ = ±90f }` 로 통째로 돌려 세워, 폭은
  가로 알약 높이 그대로 **32dp**(Compact 36dp), 길이는 가로 알약 폭이 되게 했습니다.
- 회전 결과가 상자를 꼭 채우도록 회전 전 내용을 `(폭-길이)/2` 만큼 옮겨 놓습니다(`RotatedPill.contentOffsetPx`).
- 카메라 홀은 회전 전 가로 위치를 세로 위치로 환산해 컷아웃 중심에 맞춥니다(Idle 의 좌우 내용 폭 차이도 반영).
- 화면이 너무 낮아 회전 알약이 내용을 담지 못하면 v1.3.4 쌓기형으로 자동 대체합니다(`RotatedPill.canRotate`).

### 검증
- 단위 테스트 100개(기존 89 + `RotatedPillTest` 7 + `IslandSettingsTest` 2 + `CutoutPlacementTest` 2) 전부 통과.
- `versionCode = 19`, `versionName = "1.3.5"`.

## v1.3.4 변경

### 화면을 가로로 돌리면 카메라 홀 위치를 못 따라가던 문제 (`ui/CutoutPlacement.kt`, `IslandOverlayService.kt`)
- **증상**: 세로에서는 30dp 홀이 실제 카메라 홀에 맞았지만, 가로로 돌리면 커버 화면의 홀이 화면
  **옆면**으로 가면서 알약은 상단 중앙에 그대로 남아 홀과 어긋났습니다.
- **원인**: 화면 크기·접힘/펼침만 따라갔고 컷아웃 위치를 읽지 않았습니다. 알약도 항상 가로 모양 하나뿐이었습니다.
- **수정**: `displayCutout.boundingRects` 로 컷아웃을 읽어 `TOP/LEFT/RIGHT/BOTTOM` 을 판정하는
  순수 클래스 `CutoutPlacement` 를 만들고, 회전(`onConfigurationChanged`)·창 인셋 변경·2초 주기로 다시 읽습니다.
  가로 + 위쪽 홀이면 알약의 홀 중심을 컷아웃 중심에 맞추고, 옆면 홀이면 **세로 기둥**(`VerticalPill`)으로 그립니다.

### 옆면 세로 기둥 (`ui/VerticalPill.kt`, `ui/IslandView.kt`)
- 글씨를 돌리지 않고 **정방향**으로 30dp 홀 위아래에 시계·날씨·배터리(평소) / 아이콘·제목·시간(카드)을 쌓습니다.
- 평소 폭 58dp, 카드가 있으면 68dp (배율 반영, 화면 폭 클램프). '12:59'·'⚡100%' 가 잘리지 않는 폭을 단위 테스트로 고정했습니다.
- 홀 중심은 Compose 가 실제로 잰 값(px)을 `IslandMetrics` 로 돌려주어 컷아웃 중심 높이에 맞춥니다.
- 확장 카드·앱 서랍은 컷아웃 깊이 + 6dp 만큼 화면 안쪽으로 들여 펼칩니다(창 `gravity` 를 START/END 로 바꿔 처리).

### 검증
- 단위 테스트 89개(기존 64 + `CutoutPlacementTest` 17 + `VerticalPillTest` 8) 전부 통과.
- `versionCode = 18`, `versionName = "1.3.4"`.

## v1.3.2 변경

### 평소(Idle) 알약이 248~256dp 로 너무 길고, 가운데에 검은 빈 공간이 크던 문제 (`ui/IslandView.kt`, `ui/IslandWidth.kt`)
- **증상**: 평소 알약이 `[ 0:34   🖼️ ☁️8° ⚡80% ]` 처럼 248~256dp 로 고정돼 있어, 시각과 날씨·배터리 사이
  (카메라 홀 양옆)에 검은 빈 공간이 크게 남았습니다.
- **원인**: Idle 폭을 상태 조합별 상수(200 / 248 / 256 / 226 / 274 / 282dp)로 고정하고, 좌우를 `weight(1f)` 로
  반씩 나눠 내용을 **바깥 끝**에 붙였습니다. 글자 폭과 무관한 값이라 짧은 내용에서도 알약이 넓었습니다.
- **수정**: Idle 폭을 **실제로 그릴 글자를 글꼴 그대로 잰 폭**(`rememberTextMeasurer`) + 카메라 홀 30dp +
  좌우 여백 16dp×2 + 여유 2dp 로 계산합니다(`IslandWidth.idleWidthDp`). 좌우 내용을 바깥이 아니라
  **홀 양옆에 붙여**(`Arrangement.End` / `Arrangement.Start`) 빈 공간을 없앴습니다.
  날씨 없음 ~117dp · 날씨 ~151dp · 충전 ~164dp · 썸네일 포함 ~187dp (기존 248dp 대비 25% 짧아짐).

### 카메라 홀 자리가 알약 가운데가 아니게 된 문제 (`IslandOverlayService.targetXFor()`)
- **원인**: 홀은 알약 가운데 30dp 이므로, 좌우 내용 폭이 다르면 홀이 알약 중심에서 `(왼-오른)/2` 만큼 벗어납니다.
- **수정**: Compose 가 `onIslandMetrics(width, gapShift)` 로 알려 준 보정값만큼 창 X 를 옮겨(`x = offsetX + gapShift`)
  홀이 실제 카메라 홀에 앉게 했습니다. 화면별 X 보정값은 그대로 유지됩니다.
  꾹 누른 앱 서랍이 열려도 창은 알약 홀 자리에 그대로 있고 서랍 폭만큼만 넓어집니다(알약은 제자리 — v1.3.9).

### 알림 내용 길이에 따른 동적 폭과 부드러운 확장·축소 (`ui/IslandWidth.compactWidthDp`)
- Compact 폭을 292dp 고정에서 **240(짧은 내용) ~ 296dp(긴 알림·곡 제목)** 로 바꾸고,
  알약 폭 애니메이션을 `spring(dampingRatio 0.62, StiffnessMediumLow)` → **`spring(0.78, 380)`** 으로 조정했습니다.
  알림을 확인·삭제(`CLOSE`)하면 평소 폭으로 스스로 줄어듭니다.

### 알약이 작아져도 오버레이 창(터치 영역)이 넓게 남던 문제 (`OverlayWindowPolicy.kt`, `IslandOverlayService.onIslandMetrics()`)
- 창은 원래도 `WRAP_CONTENT` 라 알약과 같은 크기였지만, 폭·위치를 다시 계산하는 시점이 없어
  줄어든 뒤에도 한 프레임 늦게(또는 기기별로 오래) 넓은 터치 영역이 남을 수 있었습니다.
- **수정**: 알약이 알려 준 목표 폭으로 **커질 때는 즉시**, **줄어들 때는 애니메이션이 끝난 뒤(≈320ms)**
  `updateViewLayout` 으로 창 크기·위치를 다시 확정합니다. 알약 바깥 투명 영역이 없어집니다(투명 여백 0).

### 검증
- 단위 테스트 `IslandWidthTest` 12개(내용 폭 합, 최대 자리수 잘림 없음, 화면 폭/배율 클램프, 홀 정렬 부호,
  240→296dp 단조 증가) + `OverlayWindowPolicyTest` 4개.
- `versionCode = 16`, `versionName = "1.3.2"`.

## v1.3.1 변경

### 전자 앨범 ✕·닫기 뒤에도 알약이 `전자 앨범 17 / 20` 으로 남던 문제 (`IslandOverlayService.kt`, `IslandRepository.kt`)
- **증상**: 확장된 전자 앨범에서 `✕`·`닫기` 를 누르면 큰 사진 창은 접히는데, 알약은 계속
  `전자 앨범 17 / 20` 카드를 보여 주었습니다.
- **원인**: 닫기 동작은 `IslandAction.CLOSE` 로 들어와 `albumActive` 를 내렸지만, 알림·음악·타이머 카드가
  함께 떠 있으면 `refreshIsland()` 가 앨범을 **스와이프 카드**로 목록에 다시 넣고, `IslandRepository` 의
  선택 키(`selectedKey = "album"`)가 그대로라 앨범 카드가 계속 현재 카드로 남았습니다.
- **수정**: `IslandOverlayService.closeCurrentAndReturn()` 이 `albumActive` 또는 현재 카드가 `ALBUM` 이면
  `dismissAlbum()` 으로 처리하고, 새로 만든 `IslandRepository.selectAside("album")` 로 **닫은 앨범이 아닌
  이웃 카드**로 시선을 옮깁니다. 남는 카드가 없으면 목록이 비어 IDLE 알약이 됩니다.
- `IslandAction.CLOSE` 분기를 `closeCurrentAndReturn()` 으로 모아 다른 카드 닫기 동작은 그대로 두었습니다.
- 단위 테스트 `IslandRepositoryTest` 6개(앨범 뒤/앞 카드로 이동, 앨범 하나뿐일 때, 없는 키, 닫은 뒤 스와이프 복귀).
- `versionCode = 15`, `versionName = "1.3.1"`.

## v1.3.0 변경

### 1) 전자 앨범 `✕` 버튼이 잘 안 눌리던 문제 (`ui/IslandView.kt`)
- **증상**: 확장된 전자 앨범에서 오른쪽 위 `✕` 를 눌러도 닫히기보다 사진이 넘어가거나, 살짝 빗나가면 아무 일도 없었습니다.
- **원인**: `✕` 터치 영역이 `26dp × scale` 로 작고 `top = 8dp`, `end = 8dp` 로 둥근 모서리에 붙어 있었습니다. 빗나간 탭은 아래의 좌/우 사진 넘김 탭 영역으로 떨어졌습니다.
- **수정**: 터치 영역을 **40dp**(보이는 원 30dp)로 키우고 `zIndex(2f)` 로 올렸으며, 상단 줄 여백을 `top 10dp / end 10dp` 로 넓혔습니다.
  상단 바 여백을 누를 때 사진이 넘어가지 않도록 상단 줄이 탭을 직접 받습니다.
  사진 가운데 짧은 탭 = 닫기, 아래 `닫기` 칩도 추가했습니다.

### 2) 상용구 원터치 복사 + 빠른 메모 (`SnippetStore.kt`, `ui/IslandView.kt`, `IslandOverlayService.kt`, `ui/MainScreen.kt`)
- 꾹 누른 패널 위쪽에 `앱 서랍` | `상용구·메모` 탭 → 한 번 탭으로 전환, 마지막 탭 기억.
- 상용구 탭 = `ClipboardManager` 로 즉시 복사 + `복사됨!` 토스트 + 패널 닫힘.
- ＋ 새 메모는 **메모 입력창을 열어 작성할 때만** `FLAG_NOT_FOCUSABLE` 을 풀고 `SOFT_INPUT_STATE_ALWAYS_VISIBLE` 로 키보드를 올립니다.
  저장·취소·패널 닫힘에서 즉시 원래 플래그로 복구합니다.
- 설정 앱에 `상용구 · 빠른 메모` 카드(추가·수정·삭제, 메모 복사·삭제) 추가. 예시 상용구 3개를 처음 한 번만 시드합니다.
- 단위 테스트 `SnippetStoreTest` 추가(저장·정렬·정규화·코덱 왕복).

## v1.2.2 변경

### 1) 알림을 눌러도 해당 알림·이벤트 화면으로 가지 않고 앱 첫 화면만 열리던 문제 (`IslandView.kt`, `IslandNotificationListener.kt`, `IslandOverlayService.kt`)
- **증상**: “알림이 와서 누르면 연결이 되질 않음. 앱열기가 있으나 앱만 열릴뿐 해당 이벤트나 알림 부분으로 이동되질 않음.”
- **원인 1 — 버튼이 `contentIntent` 를 안 탔습니다**: 알림 카드 본문과 `앱 열기 ↗`(헤더 칩·하단 버튼), LIVE 카드가
  `IslandAction.OPEN_PACKAGE` 를 불러 `packageManager.getLaunchIntentForPackage()`(런처 인텐트)로
  **앱 첫 화면**만 열었습니다. 알림이 가리키는 채팅·이벤트 화면은 `notification.contentIntent` 에 있는데 쓰지 않았습니다.
  → 알림 카드는 `OPEN_NOTIFICATION`, LIVE 카드는 새 `OPEN_LIVE` 로 바꿔 그 알림의 `contentIntent` 를 통해
  해당 화면으로 직행하게 했습니다(본문 탭·헤더 `앱 열기 ↗`·하단 `앱 열기 ↗` 전부).
- **원인 2 — Android 14 백그라운드 액티비티 실행(BAL) 제한**: 오버레이 서비스는 ‘백그라운드 앱’이라
  `PendingIntent.send()` 가 알림 화면 실행을 막을 수 있고, 그러면 런처 인텐트 폴백(앱 첫 화면)으로 빠집니다.
  → `IslandNotificationGateway.sendPending()` 이 API 34+ 에서
  `ActivityOptions.makeBasic().setPendingIntentBackgroundActivityStartMode(MODE_BACKGROUND_ACTIVITY_START_ALLOWED)`
  번들을 실어 `PendingIntent.send(context, 0, fillIn, null, null, null, options)` 로 보냅니다. (API 33 이하는 기존 방식)
  읽음·확인 액션과 원터치 답장도 같은 경로를 탑니다.
- **열기 직후 정리 순서**: 예전에는 `openContent()` 직후 바로 `dismiss()` 로 상태바 알림까지 지웠습니다.
  이제 **열기에 성공했을 때만**, 400ms 뒤에 카드·상태바 알림을 정리합니다(`dismissAfterOpen`).
  열지 못하면 카드를 남기고 `알림을 열 수 없습니다` 를 보여 줘 다시 누를 수 있습니다.
  LIVE 카드는 진행 중 알림이라 상태바에서 지우지 않고 아일랜드 카드만 내립니다.

### 2) 사용자가 닫지 않았는데 아일랜드에서 알림이 사라지던 문제 (`IslandOverlayService.kt`, `IslandBridge.kt`, `IslandNotificationListener.kt`)
- **증상**: “알림이 내가 지우거나 닫지 않아도 사라짐. 왼쪽 상단을 위에서 아래로 쓸어내리면 알림이 뜨는데
  그쪽은 그대로 남아 있으나 다이나믹 아일랜드에는 남아 있지 않음.”
- **원인**: `NOTIFICATION_WINDOW_MS = 60_000L` — 받은 지 60초가 지나면 상태바에 그대로 있어도 목록에서 내렸습니다.
- **수정**: 60초 자동 만료를 없앴습니다. 일반 알림 카드는 **상태바에서 사라지거나**(`onNotificationRemoved`),
  사용자가 아일랜드에서 닫기·열기·답장으로 정리할 때까지 계속 남습니다(최대 `IslandBridge.MAX_RECENT = 5` 장).
- **리스너 재연결 동기화**: `onListenerConnected()` 에서 `activeNotifications` 를 읽어 상태바에 남아 있던 알림을
  목록에 채웁니다(`IslandBridge.syncNotifications`, 최신순·중복 키 제외). 이때 채운 항목은 `fromSync = true` 라
  ‘새 알림’으로 보지 않아 **전자 앨범·앱 서랍을 접거나 보던 카드를 빼앗지 않습니다**(`AlertKeyTracker` 와 조화).
- 새 알림과 동기화가 같은 판정 규칙을 쓰도록 `NotificationCardFilter` 로 분리했습니다(진행 중·묶음 요약·진행률·빈 알림 제외).

### 검증
- 단위 테스트 15개 통과(`AlertKeyTrackerTest` 6, `IslandBridgeSyncTest` 4, `NotificationCardFilterTest` 5).
- `lintDebug` 0 errors(14 warnings), `assembleDebug` 성공, `apksigner verify` 통과.
- `versionCode = 13`, `versionName = "1.2.2"`.

## v1.2.1 변경

### 전자 앨범이 저절로 접히던 문제 수정 (`IslandOverlayService.kt`, `AlertKeyTracker.kt`)
- **증상**: 전자 앨범을 확장해 보는 동안, 새 알림이 없는데도 앨범이 혼자 접혀 Idle 알약으로 돌아갔습니다.
- **원인**: ‘새 알림인지’를 `IslandRepository.items.none { it.key == key }` 로 판단했습니다. 그런데 앨범을 보는
  동안에는 `IslandRepository` 에 `ALBUM` 카드 **한 장만** 들어 있습니다(`refreshIsland()` 의 앨범 분기).
  그래서 (1) 이미 있던 알림이 내용만 갱신되어 다시 올라오거나, (2) 다른 알림이 지워지기만 해도
  `none { … } == true` 가 되어 `leaveAlbumForAlert()` 가 불렸습니다. 알림 접근 서비스는 이런 갱신·삭제도
  매번 `IslandBridge` 로 흘려보내므로, 알림이 잦은 앱을 쓰는 동안 앨범이 계속 접혔습니다.
  같은 이유로 **앱 서랍**도 새 알림 없이 닫힐 수 있었습니다.
- **수정**
  - `AlertKeyTracker` 로 **지금까지 본 알림 키·LIVE 키**를 기억하고, **처음 보는 키가 생겼을 때만**
    앨범·서랍을 닫고 그 카드로 넘어갑니다. 같은 키의 내용 갱신은 새 알림이 아니고, 목록에서 사라진 키는
    잊었다가 다시 뜨면 그때는 새 알림으로 봅니다. 서비스가 켜질 때 이미 떠 있던 알림도 ‘처음부터 아는 키’ 입니다.
  - 내비·배달 LIVE 도 같은 규칙이라, 진행 상황이 갱신될 때마다 접히지 않고 **새 LIVE 가 시작될 때만** 접힙니다.
  - 미디어는 **곡이 실제로 바뀔 때만**(패키지+곡+가수 변경) 앨범을 닫습니다. 재생/일시정지, 앨범아트·재생 위치
    갱신, 세션이 잠깐 사라지는 것(스냅샷 null)으로는 접히지 않습니다.
  - 타이머 시작·충전 연결·블루투스 연결 팝업은 지금처럼 새 알림으로 보고 접습니다.
  - 회귀 테스트 6개(`app/src/test/.../AlertKeyTrackerTest.kt`) 추가.
- 테스트: `./gradlew testDebugUnitTest` 6/6 통과, `lintDebug` 0 errors 14 warnings, `assembleDebug` 성공.
- `versionCode = 12`, `versionName = "1.2.1"`.

## v1.2.0 변경

### 1) 꾹 누르기 → 앱 서랍 (최대 5개) (`AppDrawer.kt`, `ui/IslandView.kt`, `ui/MainScreen.kt`)
- 알약을 **길게 누르면**(`Modifier.combinedClickable(onLongClick = …)`) 알약 아래로 앱 서랍 패널이 펼쳐지고,
  등록한 앱 4~5개의 **실제 앱 아이콘 + 이름**이 한 줄로 나옵니다. (짧게 누르면 지금까지처럼 확장/축소)
- 앱을 누르면 `packageManager.getLaunchIntentForPackage(pkg)` + `FLAG_ACTIVITY_NEW_TASK` 로 **즉시 실행**되고
  알약은 컴팩트로 접히며 서랍도 닫힙니다. 서랍 헤더의 `✕` 로 닫을 수도 있습니다.
- `AndroidManifest.xml` 에 `<queries><intent> MAIN / LAUNCHER </intent></queries>` 를 추가해
  Android 11+ 에서도 설치된 런처 앱 목록을 정상 조회합니다.
- 앱 **`앱 서랍 바로가기`** 카드에서 설치된 앱 검색 다이얼로그로 추가·삭제할 수 있고(최대 5개),
  최초 실행에는 전화 → 메시지 → 카메라 → 브라우저 → 설정 순서로 설치된 앱을 자동 매칭합니다.
  (흔한 앱으로 빈자리를 채운 뒤, 그래도 남으면 설치된 앱 이름 순서로 채웁니다.)

### 2) 전자 앨범 (사진 등록 · 확장 보기 · 10초 슬라이드) (`AlbumStore.kt`, `ui/IslandView.kt`)
- 앱 **`전자 앨범`** 카드의 `사진 추가` 로 갤러리에서 여러 장(`PickMultipleVisualMedia`)을 고르면,
  **긴 변 1080px 이하 JPEG** 로 줄여 `filesDir/album/` 에 영구 저장합니다. (갤러리 URI 권한이 만료돼도 유지,
  EXIF 회전 반영, 최대 30장) 썸네일에서 개별 삭제할 수 있습니다.
- 사진이 있으면 평상시 Idle 알약의 **오른쪽(카메라 홀 30dp를 피한 자리)에 작은 미니 썸네일**이 앉고,
  다른 카드가 떠 있을 때는 **스와이프 카드** `전자 앨범 n / m` 으로도 만날 수 있습니다.
- 썸네일을 누르면 **확장 크기(376 × 242dp) 안에서 사진이 둥근 모서리로 꽉 차게** 열립니다.
  이 상태에서는 자동 접힘이 꺼져 계속 유지되고, **10초마다** 다음 사진으로 부드럽게 넘어갑니다.
  좌우 스와이프·좌/우 탭으로 직접 넘기고, `n / m` 표시·하단 점·`✕` 닫기 버튼을 제공합니다.
- **새 알림이 들어오면 전자 앨범은 자동으로 꺼집니다**: 알림 접근 서비스의 새 알림, 내비·배달 LIVE 갱신,
  미디어 곡/재생 상태 변경, 타이머 시작, 충전 연결, 블루투스 연결 팝업. (`leaveAlbumForAlert()`)
  → v1.2.1 에서 그중 **처음 보는 알림·LIVE 키, 실제 곡 변경**만 해당하도록 고쳤습니다(아래 v1.2.1 항목).
- `versionCode = 11`, `versionName = "1.2.0"`.

## v1.1.2 변경

### 1) 충전 중에 기온이 `1...` 로 잘리던 문제 수정 (`ui/IslandView.kt`)
- 문제: 커버 화면 스크린샷(`9:32` · 무음 · 와이파이 꺼짐 · (중앙 홀) · `☁️ 1... ⚡ 88%`)처럼 충전 번개가 배터리 앞에 붙는 순간
  오른쪽 칸(75dp)이 모자라 기온이 말줄임(`1...`)으로 잘렸습니다. 필요한 폭은 기온 33 + 간격 5 +
  번개·배터리 35 ≈ 73dp, 영하 두 자릿수 + `100%` 면 약 86dp 였습니다.
- Idle 폭 확장: 날씨 있음 **204 → 248dp**(좌 97 + 홀 30 + 우 97 + 패딩 24), 충전 중 **256dp**(좌우 101dp),
  날씨 없음 **172 → 200dp**(좌우 73dp). 가운데 30dp 카메라 홀을 비우는 구조와 `weight(1f)` 좌우 배치는
  그대로라, 폭이 커져도 양쪽으로 똑같이 늘어나 **홀 중심은 항상 알약 정중앙**입니다.
- 날씨 글자는 `weight(1f)` 상자 + `Ellipsis` 대신 제 너비대로 먼저 그립니다
  (`maxLines = 1`, `softWrap = false`, `overflow = TextOverflow.Clip`). 날씨·배터리 간격은 5 → 6dp.
- 화면이 좁거나 배율(`scale`)을 키워도 화면 밖으로 넘치지 않도록 Idle 폭만 `screenWidthDp - 16` 으로 제한합니다.
- `CompactStatusContent`(음악·알림·타이머·충전)는 오른쪽 칸이 120dp 로 원래 여유가 있어 그대로 두었습니다.
  충전 번개가 붙어도 곡 제목·보낸 사람·배터리가 겹치지 않습니다.
- `versionCode = 10`, `versionName = "1.1.2"`.

## v1.1.1 변경

### 1) 평상시(Idle) 알약도 가운데 30dp 카메라 홀을 비웁니다 (`ui/IslandView.kt`)
- 문제: v1.1.0 의 Idle 알약은 왼쪽에 `시각 + 날씨 + 아이콘` 을 한꺼번에 몰고 `Spacer(weight)` 하나만 둬서,
  날씨가 알약 정중앙(카메라 홀 자리)까지 지나갔습니다. 날씨를 피해 X 를 옮기면
  반대로 음악·문자·앱 알림(`CompactStatusContent`, 고정 30dp 빈자리)이 카메라에 가려졌습니다.
- `IdleStatusCompact` 를 `CompactStatusContent` 와 **똑같은 구조**로 바꿨습니다.
  `[왼쪽 weight(1f): 시각 + 진동/무음·Wi-Fi 꺼짐·비행기 아이콘] — [가운데 30dp 비움] — [오른쪽 weight(1f), End 정렬: 날씨 + 배터리 %]`
- Idle 폭: 날씨가 있으면 **204dp**(좌 75 + 홀 30 + 우 75 + 패딩 24), 없으면 **172dp**(좌 59 + 홀 30 + 우 59 + 패딩 24).
  좌우 `weight` 가 같아 폭이 달라져도 홀 중심은 항상 알약 정중앙입니다.
- 영하 두 자릿수(`-12°`) + `100%` 처럼 길어져도 홀 쪽으로 넘치지 않도록, 날씨는 오른쪽 영역의 남는 폭 안에서만 그리고
  넘치면 말줄임으로 줄입니다.
- 결과: Idle·음악·문자·앱 알림·내비·타이머 **모든 상태에서 정중앙 30dp 카메라 홀 위치가 일치**합니다.
- `versionCode = 9`, `versionName = "1.1.1"`.

## v1.1.0 변경

### 1) 현재 날씨·기온 (`WeatherMonitor.kt`)
- `LocationManager` 로 마지막 위치를 읽고(`ACCESS_COARSE_LOCATION`), 권한이 없거나 위치를 못 읽으면
  **동탄 기본 좌표(37.1634, 127.1133)** 로 조회합니다. 마지막 위치가 하루 이상 지났으면 역시 기본 좌표입니다.
- **Open-Meteo 무료 API**(`current=temperature_2m,weather_code`)를 코루틴 IO 에서 호출하고 **30분 캐시**합니다.
  실패해도 앱은 그대로 돌고, 직전 값이 없으면 날씨 없이 시계만 보입니다.
- `SystemStatus` 에 `temperatureC` / `weatherCode` (+ `weatherGlyph`, `weatherLabel`, `weatherPlace`)를 추가해
  Idle·Compact·Expanded 헤더가 같은 값을 함께 씁니다.
- Idle 알약: `[18:48 🌧️7°] — (카메라 홀) — [86%]`, 날씨가 있으면 폭을 **176dp** 로 조금 넓혔습니다.
- 앱 **권한 설정** 에 **`위치 (현재 동네 날씨용)`** 버튼을 추가했습니다. (허용 안 해도 동작)

### 2) 내비·배달 실시간 진행 (`LiveActivityParser.kt`, `IslandNotificationListener.kt`)
- 주요 패키지(티맵 `com.skt.tmap.ku`, 카카오내비 `com.locnall.KimGiSa`, 네이버 지도 `com.nhn.android.nmap`,
  배민 `com.sampleapp`, 쿠팡이츠 `com.coupang.mobile.eats`, Uber Eats `com.ubercab.eats` 등)와
  `CATEGORY_NAVIGATION`, 그리고 진행 중 알림 + 안내/배달 단어를 LIVE 카드로 파싱합니다.
- 음악(MediaSession)과 **별도 칸**이라 노래를 들으면서 내비를 켜도 서로 사라지지 않고 스와이프로 오갑니다.
- Compact: 왼쪽 `[🧭/🛵 + 앱명]`, 가운데 30dp 홀, 오른쪽 `[남은시간 + 목적지]`.
- Expanded: 큰 아이콘 + 제목 + 상세 안내 + 진행률 바(`EXTRA_PROGRESS`) + `앱 열기 ↗`.
- 닫으면 그 카드만 내려가고, 해당 앱 알림이 사라지면 자동으로 정리됩니다.

### 3) 블루투스 이어폰·워치 연결 팝업 (`BluetoothMonitor.kt`)
- `BLUETOOTH_CONNECT`(API 31+) · `BLUETOOTH`(API 30 이하) 선언 + 앱 **권한 설정** 에 `블루투스 기기` 버튼.
- `ACTION_ACL_CONNECTED` 로 연결을 감지해 **5초간** 최상단에 카드를 띄웠다가 원래 카드로 돌아갑니다.
- `BATTERY_LEVEL_CHANGED`(`EXTRA_BATTERY_LEVEL`)로 배터리 %를 갱신합니다.
- 기기 종류는 이름으로 추정합니다(이어폰 🎧 / 워치 ⌚ / 스피커 🔊). 차량(🚗)은 팝업을 띄우지 않습니다.
- 권한이 없으면 `SecurityException` 을 조용히 넘기고 앱은 계속 동작합니다.

### 4) 좌우 스와이프 전환 & 알림 빠른 답장
- `IslandRepository` 에 `activeItems` / `activeIndex` 를 두고, 선택은 **키**로 기억합니다.
  새 알림이 오면 그 카드로, 사용자가 밀면 이웃 카드로 이동합니다.
- Compact·Expanded 모두 `detectHorizontalDragGestures` 로 좌우 스와이프(26dp 임계). 카드가 2개 이상이면
  작은 점 표시(컴팩트는 카메라 홀에 가리지 않도록 왼쪽 아래, 확장은 하단 가운데).
- 알림의 `Notification.Action` 을 `PendingIntent` + `RemoteInput` 여부까지 캐시하고,
  - `읽음`/`확인` 같은 일반 액션 → `PendingIntent.send()` 후 알림 제거
  - `답장`(`RemoteInput`) → 오버레이 창은 키보드를 띄울 수 없으므로 **원터치 칩**(`응` `잠시만요` `확인했어요` `알겠어요`)을
    누르면 `RemoteInput` 에 결과를 담아 `PendingIntent.send()` 로 즉시 전송하고 `"응" 전송됨` 피드백을 보여 줍니다.
- 기존 `앱 열기 ↗` 버튼은 모든 카드에서 유지됩니다.

### 5) 테스트·버전
- `상태 테스트` 카드에 `내비`, `배달`, `답장 알림`, `블루투스` 시뮬레이션을 추가하고 여러 개를 동시에 켤 수 있게 했습니다.
- `versionCode = 8`, `versionName = "1.1.0"`.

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
- **내비·배달 LIVE 파싱은 알림 문구에 기대는 부분이 있습니다.** 앱이 보내는 제목·본문에 남은 시간(`12분`)이나
  목적지가 들어 있으면 그대로 보여 주고, 없으면 앱명·제목만 나옵니다. 패키지는 `LiveActivityParser` 의
  세 목록(내비/배달/호출)에 추가하면 바로 인식됩니다.
- **날씨**는 위치 권한이 없으면 동탄 기준입니다. Open-Meteo 는 API 키가 필요 없고 30분에 한 번만 호출합니다.
- **블루투스 배터리 %** 는 기기가 `BATTERY_LEVEL_CHANGED` 를 보내는 경우에만 표시됩니다(갤럭시 버즈·워치는 대부분 지원).
- **원터치 답장**은 알림이 `RemoteInput`(빠른 답장)을 제공할 때만 칩이 나옵니다. 자유 입력이 막힌 앱은 버튼만 동작합니다.
- 앱을 강제 종료하면 포그라운드 서비스도 함께 종료됩니다. 재부팅 후에는 앱을 한 번 열면
  (아일랜드 ON 상태라면) 서비스가 다시 시작됩니다.
- 이 프로젝트의 APK 는 디버그 서명입니다. 스토어 배포용이 아니라 개인 설치용입니다.
