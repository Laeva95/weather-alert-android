# 날씨 기반 알림 서비스 (weather-alert) - 안드로이드 앱 "날씨 알림"

지역과 조건(강수확률, 최저기온, 최고기온)을 등록하면, 정한 시각에 기상청 단기예보를 확인해
조건에 하나라도 맞을 때 알려 주는 서비스입니다.
이 저장소는 **안드로이드 앱**입니다. 직접 만든 Spring Boot 서버의 REST API를 사용합니다.

| 구분 | 주소 |
|---|---|
| 실제 서버 | https://myweather-test.duckdns.org |
| 서버 저장소 | [weather-alert-server](https://github.com/Laeva95/weather-alert-server) (Java 21, Spring Boot 4.1) |

> 학습용 프로젝트입니다. 단계별 계획은 [docs/PLAN.md](docs/PLAN.md), 개발 규칙은 [CLAUDE.md](CLAUDE.md)에 있습니다.

## 기능

| 화면 | 할 수 있는 일 |
|---|---|
| 로그인 / 회원가입 | 칸별 입력 오류 안내, 앱을 다시 켜도 로그인 유지 |
| 날씨 | 현재 위치의 날씨를 먼저 보여 줌, 전국 시·군·구 256곳에서 선택, 좌우로 밀어 날짜 이동, 하루 요약과 시간별 예보 |
| 내 알림 | 지역, 시각, 조건, 알림 방법을 등록·수정·삭제, 켜기/끄기, 이메일 인증 안내 |
| 발송 이력 | 보낸 알림의 성공/실패와 이유 (최근 30일). 최신순 목록, 스크롤하면 이어서 불러오기, 당겨서 새로 고침 |
| 앱 푸시 | 정한 시각에 조건이 맞으면 휴대폰 알림으로 받기. 누르면 그 지역과 날짜의 날씨가 열림 |

현재 위치는 휴대폰 안에서 가까운 지역을 찾는 데만 쓰고, 서버로 보내거나 저장하지 않습니다.

## 알림 규칙

알림을 확인하고 보내는 일은 서버가 합니다. 앱을 쓸 때 알아 둘 것만 적었습니다.

- 강수확률 이상 / 최저기온 이하 / 최고기온 이상 중 하나라도 맞으면 보냅니다.
- 알림 시각이 12시 전이면 오늘(남은 시간 기준), 12시부터는 내일 예보로 확인합니다.
- 알림마다 하루 한 번만 처리합니다. 조건에 맞지 않은 날은 보내지 않고 이력도 남지 않습니다.
- 알림 방법은 앱 푸시(새 알림의 기본값), 이메일(인증한 회원만), 기록만 남기기(개발용)입니다.

늦은 발송, 묶음 발송 같은 자세한 규칙은 [서버 README의 알림 규칙](https://github.com/Laeva95/weather-alert-server#알림-규칙)에 있습니다.

## 기술

- Java 17, Android 8.0(API 26) 이상
- XML + ViewBinding, Material 3
- MVVM: ViewModel + LiveData, Repository
- Retrofit + OkHttp + Gson
- Firebase Cloud Messaging (Firebase Installation ID 방식)
- JUnit 4, MockWebServer, Espresso

## 실행 방법

안드로이드 스튜디오와 에뮬레이터, Firebase 프로젝트(무료)가 필요합니다.

1. [Firebase 콘솔](https://console.firebase.google.com)에서 패키지 이름 `io.github.laeva95.weatheralert`로 안드로이드 앱을 등록하고, 받은 `google-services.json`을 `app` 폴더에 넣습니다. 이 파일이 없으면 빌드되지 않습니다.
2. PC에서 [서버](https://github.com/Laeva95/weather-alert-server#실행-방법)를 8080 포트로 켭니다. 푸시까지 받으려면 서버에 같은 Firebase 프로젝트의 서비스 계정 키를 설정합니다.
3. 안드로이드 스튜디오에서 이 폴더를 열고 **Sync**가 끝나기를 기다립니다.
4. 에뮬레이터를 고르고 ▶(Run)을 누릅니다.
5. 처음 실행할 때 "로컬 네트워크" 권한을 물으면 허용합니다. (Android 17 이상, debug 빌드만)

| 빌드 | 연결하는 서버 | http |
|---|---|---|
| debug | `http://10.0.2.2:8080` (에뮬레이터에서 본 내 PC) | 이 주소만 허용 |
| release | `https://myweather-test.duckdns.org` | 모두 차단 |

주소는 `app/build.gradle.kts`의 `BASE_URL`에서 바꿉니다.

**"서버에 연결할 수 없습니다"가 나오면** 서버가 8080으로 켜져 있는지 먼저 확인합니다.
켜져 있는데도 한참 기다린 뒤 나온다면, 에뮬레이터의 앱 설정에서 로컬 네트워크 권한을 확인합니다.

## 구조

```mermaid
flowchart LR
    F[Fragment<br/>화면] --> V[ViewModel<br/>화면 상태]
    V --> R[Repository<br/>데이터 창구]
    R --> A[Retrofit API]
    A --> O[OkHttp<br/>토큰 추가, 자동 재발급]
    O --> S[(서버)]
    V -. LiveData .-> F
```

```
io.github.laeva95.weatheralert
├── data
│   ├── remote        # API 인터페이스, 요청/응답 객체
│   ├── auth          # 토큰 저장, 헤더 추가, 재발급
│   ├── location      # 현재 위치 찾기, 가장 가까운 지역 계산
│   ├── error         # 서버 오류 → 화면 문구
│   └── repository    # 화면이 쓰는 데이터 창구
├── push              # FCM 등록, 푸시 받기, 알림 표시
└── ui
    ├── auth          # 로그인, 회원가입
    ├── region        # 지역 선택 창 (시/도 → 시/군/구)
    ├── weather       # 날씨
    ├── subscription  # 내 알림
    └── history       # 발송 이력
```

## 로그인 유지

- Access Token이 만료되면(401) 재발급을 받아 원래 요청을 다시 보냅니다. 사용자는 알아채지 못합니다.
- Refresh Token은 한 번 쓰면 바뀌므로, 요청 여러 개가 동시에 실패해도 재발급은 한 번만 합니다.
- 토큰은 Android Keystore의 키로 암호화해 저장하고, 백업과 로그에 남기지 않습니다.

## 앱 푸시

```mermaid
sequenceDiagram
    participant 앱
    participant FCM
    participant 서버
    앱->>FCM: 로그인한 뒤 등록
    FCM-->>앱: 이 기기의 ID (FID)
    앱->>서버: POST /api/v1/devices
    Note over 서버: 정한 시각에 조건 확인
    서버->>FCM: FID로 발송
    FCM-->>앱: 알림 표시
```

- 로그아웃하면 서버와 FCM 양쪽에서 기기를 해제합니다.
- 알림 권한을 거부해도 앱은 그대로 쓸 수 있습니다. 알림 등록 화면에서 설정으로 바로 갈 수 있습니다.
- 에뮬레이터에서 받으려면 Google Play가 포함된 이미지를 씁니다.

## 테스트

```powershell
.\gradlew.bat testDebugUnitTest
```

```powershell
.\gradlew.bat connectedDebugAndroidTest
```

첫 번째는 PC에서, 두 번째는 켜져 있는 에뮬레이터에서 실행됩니다. 둘 다 서버가 필요 없습니다.

## 휴대폰에 설치하기 (release)

debug 빌드의 `10.0.2.2`는 에뮬레이터에서만 통하는 주소라, 휴대폰에는 release 빌드를 설치합니다.
release APK는 서명해야 설치할 수 있습니다.

1. 안드로이드 스튜디오 메뉴에서 **Build → Generate Signed App Bundle or APK → APK**를 고릅니다.
2. **Create new...**로 서명 키를 만듭니다. 이미 있으면 그 키를 고릅니다.
3. **release**를 골라 만든 APK를 휴대폰에 옮겨 설치합니다.

- **서명 키 파일과 비밀번호는 프로젝트 폴더 밖에 따로 보관합니다.** 잃어버리면 이미 설치한 앱을 업데이트할 수 없습니다.
- `.jks`, `.keystore` 파일은 커밋되지 않게 `.gitignore`에 넣어 두었습니다.
- 다시 배포할 때는 `app/build.gradle.kts`의 `versionCode`를 1씩 올립니다.

## 문서

- [docs/PLAN.md](docs/PLAN.md): 단계별 계획, 정한 것과 이유
- [CLAUDE.md](CLAUDE.md): 구조 원칙, 인증·오류 처리·테스트 규칙
- [서버 README](https://github.com/Laeva95/weather-alert-server#readme): 서버 기능, 실행과 배포 방법
- [API 요약](https://github.com/Laeva95/weather-alert-server/blob/main/docs/api-for-android.md): 앱이 쓰는 API, 오류 코드, 호출 제한
