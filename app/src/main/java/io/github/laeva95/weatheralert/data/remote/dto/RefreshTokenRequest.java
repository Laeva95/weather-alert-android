package io.github.laeva95.weatheralert.data.remote.dto;

/** 재발급, 로그아웃 요청 */
public final class RefreshTokenRequest {

    public final String refreshToken;

    public RefreshTokenRequest(String refreshToken) {
        this.refreshToken = refreshToken;
    }
}
