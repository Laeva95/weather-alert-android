package io.github.laeva95.weatheralert.data.auth;

/** 로그인 상태. 화면은 이 값을 보고 로그인 화면과 메인 화면을 오간다. */
public enum SessionState {
    LOGGED_IN,
    /** 로그인한 적이 없거나 직접 로그아웃함 */
    LOGGED_OUT,
    /** 토큰이 더는 유효하지 않아 로그인이 풀림 (안내 문구가 필요) */
    EXPIRED
}
