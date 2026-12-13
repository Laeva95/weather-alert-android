package io.github.laeva95.weatheralert.data.auth;

import androidx.annotation.NonNull;

/** Access Token과 Refresh Token 한 쌍. 항상 함께 바뀐다. */
public final class TokenPair {

    @NonNull
    public final String accessToken;
    @NonNull
    public final String refreshToken;

    public TokenPair(@NonNull String accessToken, @NonNull String refreshToken) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
    }

    /** 실수로 로그에 찍혀도 토큰이 보이지 않게 한다. */
    @NonNull
    @Override
    public String toString() {
        return "TokenPair(가림)";
    }
}
