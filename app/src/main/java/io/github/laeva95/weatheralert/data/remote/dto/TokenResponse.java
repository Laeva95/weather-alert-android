package io.github.laeva95.weatheralert.data.remote.dto;

/** 로그인, 재발급 응답. 만료 시각도 오지만 쓰지 않는다 (만료는 서버의 401로 판단). */
public final class TokenResponse {

    public final String accessToken;
    public final String refreshToken;

    public TokenResponse(String accessToken, String refreshToken) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
    }
}
