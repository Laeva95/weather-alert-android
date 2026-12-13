package io.github.laeva95.weatheralert.data.auth;

import androidx.annotation.NonNull;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/** 로그인했으면 모든 요청에 Authorization 헤더를 붙인다. */
public final class AuthInterceptor implements Interceptor {

    static final String AUTHORIZATION = "Authorization";

    private final SessionManager session;

    public AuthInterceptor(@NonNull SessionManager session) {
        this.session = session;
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        TokenPair tokens = session.getTokens();
        if (tokens == null) {
            return chain.proceed(chain.request());
        }
        return chain.proceed(withToken(chain.request(), tokens));
    }

    static Request withToken(Request request, TokenPair tokens) {
        return request.newBuilder().header(AUTHORIZATION, bearer(tokens)).build();
    }

    static String bearer(TokenPair tokens) {
        return "Bearer " + tokens.accessToken;
    }
}
