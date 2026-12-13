# 개발 계획

## 화면 목록

| # | 화면 | 주요 기능 | 사용 API |
|---|---|---|---|
| 1 | 로그인 | 이메일/비밀번호 입력. 이미 로그인했으면 건너뜀 | `POST auth/login` |
| 2 | 회원가입 | 칸별 오류 표시, 가입 후 자동 로그인 | `POST auth/signup` |
| 3 | 날씨 (탭 1) | 지역 선택, 좌우로 날짜 이동, 하루 요약, 시간별 예보 | `GET regions`, `forecasts`, `forecasts/dates` |
| 4 | 내 알림 목록 (탭 2) | 켜기/끄기, 삭제, 등록·수정으로 이동 | `GET/PATCH/DELETE subscriptions` |
| 5 | 알림 등록/수정 | 지역, 시각, 조건 3개, 채널. 이메일 미인증 안내와 인증 메일 재발송 | `POST/PUT subscriptions`, `members/me` |
| 6 | 발송 이력 (탭 3) | 최신순, 스크롤하면 다음 페이지 | `GET notifications` |

로그아웃은 메인 화면 상단 메뉴에 둔다.

## 단계

| 단계 | 내용 | 상태 |
|---|---|---|
| 1 | 준비: git, CLAUDE.md, debug/release 서버 주소, http 제한 | 완료 |
| 2 | 네트워크·인증 기반: Retrofit, 토큰 암호화 저장, 401 자동 재발급, 오류 메시지 변환, 단위 테스트 | 완료 |
| 3 | 로그인/회원가입, 메인 틀(하단 탭), 로그아웃 | 완료 |
| 4 | 날씨 | |
| 5 | 내 알림 목록/등록/수정 | |
| 6 | 발송 이력 | |
| 7 | 마무리: release 빌드 점검, README | |

이번 범위에서 제외: FCM 푸시 (`PUSH` 채널은 화면에 표시하지 않음)

## 정한 것

- **로그인해야 앱을 쓸 수 있다.** 서버의 날씨 API는 로그인 없이도 되지만, 첫 버전은 흐름을 단순하게 둔다.
- **debug에서만 로컬 네트워크 권한을 요청한다.** Android 17 + targetSdk 37에서는 에뮬레이터의 `10.0.2.2`도 이 권한이 없으면 연결되지 않는다 (API 37 에뮬레이터에서 확인).
- **토큰은 Android Keystore로 직접 암호화한다.** 서버 문서가 예로 든 EncryptedSharedPreferences는 지원 중단(deprecated)되었다.

## 서버에 요청할 것

서버 코드는 여기서 고치지 않는다. 아래는 모두 앱 개발을 막지 않는다.

| # | 내용 | 이유 |
|---|---|---|
| 1 | `docs/api-for-android.md`에 `regions`, `forecasts`, `forecasts/dates` 응답 예시와 `sky`, `precipitationType` 값 목록 추가 | 지금은 서버 코드를 봐야 알 수 있다 |
| 2 | 같은 문서의 EncryptedSharedPreferences 안내를 Android Keystore 기준으로 수정 | 지원 중단된 라이브러리 |
| 3 | (선택) 방금 교체된 Refresh Token을 짧은 시간(예: 30초) 동안 한 번 더 받아 주는 유예 | 서버가 토큰을 교체한 직후 인터넷이 끊겨 앱이 응답을 못 받으면, 앱에는 이미 쓴 토큰만 남아 로그인이 풀린다. 앱만으로는 막을 수 없다. 드문 경우이고, 유예를 두면 탈취 감지는 조금 약해진다 |
