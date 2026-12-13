# 날씨 알림 안드로이드 앱 (weather-alert/android)

`../server`(Spring Boot)의 REST API를 쓰는 안드로이드 앱입니다. **학습용 프로젝트**입니다.
단계별 계획, 화면 목록, 진행 상황은 `docs/PLAN.md`에 있습니다.

## 1. 작업 규칙 (Claude Code가 반드시 지킬 것)

- **모든 설명은 한국어로** 한다. 코드 주석과 화면 문구도 한국어로 쓴다.
- **단계 단위로 작업한다.** `docs/PLAN.md`의 현재 단계만 진행하고, 다음 단계는 사용자가 요청할 때 시작한다.
- 단계를 시작할 때 무엇을 어떤 파일에 만들지 짧게 보여 준 뒤 구현한다.
- 단계가 끝나면 다음 두 가지를 알려 준다.
  1. **요약**: 무엇을 만들었고, 왜 그렇게 설계했는지, 새로 나온 개념
  2. **확인 방법**: 사용자가 직접 실행하고 눌러 볼 순서와 기대 결과
- Notion에 붙여넣을 정리는 단계마다 주지 않는다. **7단계가 끝날 때 앱 개발 전체를 한 번에** 마크다운 코드 블록 하나로 준다.
- 끝내기 전에 `.\gradlew.bat testDebugUnitTest assembleDebug`를 통과시키고, `docs/PLAN.md`의 진행 상황을 고친다.
- **커밋은 하되 push는 하지 않는다.** push는 사용자가 직접 한다.
- 커밋 메시지는 한국어, `feat: ...`, `fix: ...`, `test: ...`, `docs: ...`, `chore: ...` 형식.
- **`../server`의 코드는 수정하지 않는다.** 서버 변경이 필요하면 `docs/PLAN.md`의 "서버에 요청할 것"에 적고 사용자에게 알린다.
- 비밀번호, 토큰, 서명 키, Firebase 서비스 계정 키는 코드, 로그, 커밋에 넣지 않는다.
- 라이브러리를 추가할 때는 이유를 한 줄로 설명하고, 버전은 `gradle/libs.versions.toml`에서 관리한다.

## 2. 기술 스택

| 구분 | 선택 |
|---|---|
| 언어 | Java 17 문법 (Kotlin 사용 안 함. 빌드 스크립트만 Kotlin DSL) |
| SDK | minSdk 26, targetSdk/compileSdk 37 |
| 화면 | XML + ViewBinding, Material 3, 단일 Activity + Fragment + Navigation |
| 구조 | MVVM: ViewModel + LiveData, Repository |
| 네트워크 | Retrofit + OkHttp + Gson |
| 푸시 | FCM (firebase-messaging), Firebase Installation ID(FID) 방식 |
| 날짜 | `java.time` (minSdk 26이라 그대로 사용 가능) |
| 테스트 | JUnit 4, MockWebServer |

## 3. 서버 주소

| 빌드 | 주소 | http |
|---|---|---|
| debug | `http://10.0.2.2:8080` (에뮬레이터에서 본 내 PC) | `10.0.2.2`만 허용 |
| release | `https://myweather-test.duckdns.org` | 전부 차단 |

- 주소는 `app/build.gradle.kts`의 `BuildConfig.BASE_URL` 한 곳에만 둔다. Retrofit 규칙에 따라 `/`로 끝난다.
- **Android 17 이상 에뮬레이터**에서는 `10.0.2.2` 연결에 "로컬 네트워크" 권한이 필요하다. 권한은 debug에만 선언하고 앱 시작 때 요청한다. 거부하면 오류 메시지 없이 **연결 시간 초과**가 나므로, 서버가 켜져 있는데 시간 초과면 이 권한부터 확인한다.
- http 허용은 `app/src/debug/res/xml/network_security_config.xml`에만 둔다. `src/main`의 같은 이름 파일은 차단 상태를 유지한다.

## 4. 구조 원칙

```
io.github.laeva95.weatheralert
├── data
│   ├── remote        # Retrofit API 인터페이스, 요청/응답 DTO
│   ├── auth          # 토큰 저장, 헤더 추가(Interceptor), 재발급(Authenticator)
│   ├── location      # 현재 위치 찾기, 가장 가까운 지역 계산
│   ├── error         # ProblemDetail → 사용자 메시지
│   └── repository    # 화면이 쓰는 데이터 창구
├── push              # FCM 등록, 푸시 받기, 알림 표시
└── ui
    ├── auth          # 로그인, 회원가입
    ├── region        # 지역 선택 창 (시/도 → 시/군/구)
    ├── weather       # 날씨
    ├── subscription  # 내 알림 목록, 등록/수정
    └── history       # 발송 이력
```

1. 방향은 **Fragment → ViewModel → Repository → Retrofit API** 한 방향이다. Fragment가 API를 직접 부르지 않는다.
2. ViewModel은 `View`, `Fragment`, `Activity`를 참조하지 않는다. 화면 상태는 LiveData로 내보낸다.
3. 성공/실패/로딩은 공통 결과 타입 `Resource<T>`로 전달한다. Retrofit 호출은 `ApiExecutor`를 거친다.
4. 앱에 하나만 필요한 객체(API, Repository 등)는 `AppContainer`에서 만들어 연결한다. 별도 DI 라이브러리는 쓰지 않는다.
5. 로그인 상태는 `SessionManager`의 LiveData(`SessionState`) 하나로 판단한다. 토큰도 여기서만 바꾼다.
6. 로그인 전후의 화면 전환은 `MainActivity`만 한다. 각 화면은 로그인/로그아웃 뒤의 이동을 처리하지 않는다.
7. ViewModel은 `ViewModels.get(...)`으로 만든다. 화면 id와 하단 탭 메뉴 id는 같아야 한다 (`nav_graph.xml`, `bottom_nav.xml`).
8. 색은 직접 쓰지 않고 테마의 역할(`?attr/colorPrimary` 등)로 쓴다. 문구는 `strings.xml`에 둔다.
9. 서버에서 불러오는 화면은 `view_load_state.xml`과 `LoadState`로 로딩/오류/다시 시도를 똑같이 보여 준다.
10. 조건(지역 등)을 바꿔 다시 불러오는 ViewModel은 늦게 도착한 이전 응답을 버린다 (`WeatherViewModel`의 `loadId`).
11. 입력 화면의 오류는 `FormErrors`로 보여 준다. 칸 이름은 서버 `errors`의 `field`와 같게 쓴다.
12. 하단 탭은 `bottom_nav.xml`에 있는 화면에서만 보인다. 탭에서 더 들어간 화면은 뒤로 가기 화살표를 쓴다.
13. 나눠서 불러오는 목록은 `HistoryViewModel`의 방식을 따른다. 다음 페이지가 실패하면 목록은 두고 맨 아래 줄에만 오류를 보여 주며, 스크롤만으로 다시 요청하지 않는다.
14. 지역은 `RegionPickerDialog` 하나로 고른다. 여는 화면이 `Host`를 구현한다. 저장은 항상 `id`로 하고, 화면에는 `fullName`을 쓴다 (이름은 행정구역 개편으로 바뀔 수 있다).
15. 날씨 화면이 보여 줄 지역의 우선순위는 누른 알림 → 직접 고른 지역 → 현재 위치 → 마지막에 보던 지역이다. `WeatherViewModel`에서만 정하고, 바꾸면 `WeatherViewModelTest`에 경우를 추가한다.
16. 위치는 대략적인 위치 권한만 쓴다. 좌표는 휴대폰 안에서 가까운 지역을 찾는 데만 쓰고 서버로 보내거나, 저장하거나, 로그에 남기지 않는다.

## 5. 인증 규칙

- API 명세는 `../server/docs/api-for-android.md`를 기준으로 한다.
- Refresh Token은 **한 번 쓰면 바뀐다**. 재발급은 잠금을 걸어 동시에 한 번만 하고, 응답의 새 토큰 두 개를 모두 저장한다.
- 재발급이 401이면 토큰을 지우고 로그인 화면으로 보낸다. 네트워크 오류, 429, 5xx는 **로그아웃시키지 않는다**.
- 재발급 요청은 재발급용 Authenticator가 없는 별도 OkHttpClient로 보낸다 (무한 반복 방지).
- 토큰은 Android Keystore 키로 암호화해서 저장하고, 백업 대상에서 제외한다.
- 토큰과 비밀번호는 로그에 남기지 않는다.

## 6. 푸시 규칙

- `app/google-services.json`이 있어야 빌드된다. 커밋하지 않는다 (공개 저장소).
- **등록 토큰(`getToken`, `onNewToken`)은 쓰지 않는다.** 지원 중단되었고 서버도 FID로만 보낸다.
- 서버 등록은 `DeviceRepository` 한 곳에서만 한다. 흐름은 항상 `register()` → FCM → `onRegistered(FID)` → `POST /api/v1/devices`다.
- 로그아웃은 기기 해제(최대 3초) → 토큰 삭제 → 서버에 토큰 폐기 순서다. 해제가 실패해도 로그아웃한다.
- `FirebaseMessaging`은 `FirebasePushRegistration`에서 배경 스레드로만 부른다. 화면 스레드에서 부르면 앱이 종료될 수 있다.
- 알림 채널 id `weather_alert`는 서버와 약속한 값이다. 채널의 중요도와 소리는 한 번 만들면 코드로 바꿀 수 없다.
- 푸시 `data`의 `regionId`, `forecastDate`는 서버와 약속한 이름이다. `WeatherTarget`에서만 읽는다. 날짜까지 불러온 뒤에 열었다고 처리해야, 로그인이 풀렸을 때 다시 로그인한 뒤 이어서 열 수 있다.
- 직접 만드는 알림의 `PendingIntent`는 알림마다 번호를 다르게 한다. 같으면 나중 알림이 앞 알림의 지역을 연다.
- FID는 로그에 남기지 않는다.

## 7. 오류 처리 규칙

- `detail` 문장이 아니라 **`code`로 분기**한다. 모르는 code는 `detail`을 보여 주고, 그것도 없으면 기본 문구를 쓴다.
- `INVALID_INPUT`의 `errors`는 해당 입력칸 아래에 표시한다.
- 429는 `Retry-After` 헤더의 초를 안내한다.
- 오류 로그에는 응답의 `X-Request-Id`를 남긴다.

## 8. 테스트

| 종류 | 명령 | 필요한 것 |
|---|---|---|
| 단위 테스트 | `.\gradlew.bat testDebugUnitTest` | 없음 (가짜 서버 사용) |
| 기기 테스트 | `.\gradlew.bat connectedDebugAndroidTest` | 에뮬레이터 |
| 실제 서버 연결 | 기기 테스트 명령 뒤에 `"-Pandroid.testInstrumentationRunnerArguments.liveServer=true"` | 에뮬레이터 + PC 서버(8080). **서버 DB에 테스트 회원이 생긴다** |

**확인 범위는 변경 크기에 맞춘다.** 에뮬레이터 확인이 작업 시간의 대부분을 차지하기 때문이다.

| 변경 | 확인할 것 |
|---|---|
| 문구, 색, 문서 | 단위 테스트와 빌드 |
| 화면 하나 | 위 + 바뀐 화면만 에뮬레이터에서 한 번. 기기 테스트는 관련된 클래스만 |
| 로그인, 푸시, 라이브러리, 여러 화면 | 위 + 전체 기기 테스트 + 관련 흐름을 에뮬레이터에서 직접 확인 |
| 휴대폰에 설치할 APK를 만들기 전 | 마지막 전체 확인 뒤에 바뀐 것이 있으면 전체 기기 테스트를 한 번 |

- 기기 테스트를 클래스 하나만 돌릴 때: 명령 뒤에 `"-Pandroid.testInstrumentationRunnerArguments.class=io.github.laeva95.weatheralert.ScreenSwitchTest"`
- 같은 테스트를 이유 없이 반복하지 않는다. 가끔 실패하는 테스트는 원인을 찾을 때만 다시 돌린다.
- 생략한 확인은 끝날 때 사용자에게 알려 준다. 사용자가 범위를 정해 주면 그것을 따른다.
- 아래의 항목별 규칙은 이 표보다 우선한다.

- 인증 흐름을 바꾸면 `AuthFlowTest`(동시 재발급, 로그아웃 경합 등)에 경우를 추가한다.
- 기기 등록과 해제를 바꾸면 `DeviceRegistrationTest`에 경우를 추가한다. 가짜 FCM을 쓰므로, FCM을 부르는 코드를 바꾸면 **로그인한 채로 앱을 두 번 이상 켜 보고** 실제 푸시도 받아 본다.
- ViewModel 테스트는 `FakeCall`로 응답 순서를 직접 정한다 (늦게 온 응답, 연달아 누르기 등).
- 화면 기기 테스트(`ScreenSwitchTest`)는 서버에 닿지 않는 `AppContainer`로 바꿔 끼워 실행한다. 켜 둔 서버와 저장된 로그인에 영향을 주지 않기 위해서다.
- release 설정이나 라이브러리를 바꾸면 서명한 release APK를 설치해 직접 실행해 본다. 빌드가 성공해도 실행할 때 종료될 수 있다 (`docs/PLAN.md`의 R8 항목).
- 에뮬레이터가 여러 개 켜져 있으면 `ANDROID_SERIAL` 환경 변수로 대상을 정한다. 정하지 않으면 모든 기기에서 실행된다.
