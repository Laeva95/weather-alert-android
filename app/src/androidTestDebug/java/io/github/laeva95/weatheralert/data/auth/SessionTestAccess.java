package io.github.laeva95.weatheralert.data.auth;

/** 화면 테스트에서 "사용 중에 로그인이 풀린" 상황을 만들기 위한 통로 */
public final class SessionTestAccess {

    private SessionTestAccess() {
    }

    public static void expire(SessionManager session) {
        session.expire(session.getTokens());
    }
}
