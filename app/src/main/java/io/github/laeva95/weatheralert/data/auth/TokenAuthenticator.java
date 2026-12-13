package io.github.laeva95.weatheralert.data.auth;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import io.github.laeva95.weatheralert.data.error.ApiErrorException;
import io.github.laeva95.weatheralert.data.error.ApiErrorParser;
import io.github.laeva95.weatheralert.data.error.ErrorCode;
import io.github.laeva95.weatheralert.data.remote.AuthApi;
import io.github.laeva95.weatheralert.data.remote.dto.RefreshTokenRequest;
import io.github.laeva95.weatheralert.data.remote.dto.TokenResponse;

import java.io.IOException;

import okhttp3.Authenticator;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.Route;

/**
 * 401 응답을 받으면 OkHttp가 부른다. 다시 보낼 요청을 돌려주면 재시도하고, null이면 401을 그대로 화면에 넘긴다.
 *
 * <p>Refresh Token은 한 번 쓰면 바뀌므로 재발급은 동시에 한 번만 해야 한다. synchronized로 한 줄로 세우고,
 * 기다렸던 요청은 이미 바뀐 새 토큰으로 재시도한다.
 */
public final class TokenAuthenticator implements Authenticator {

    /** 오류 본문은 짧다. 비정상적으로 큰 응답을 메모리에 다 올리지 않도록 제한한다. */
    private static final long MAX_ERROR_BODY_BYTES = 64 * 1024;

    private final SessionManager session;
    private final AuthApi authApi;
    private final ApiErrorParser errorParser;

    /** @param authApi 이 Authenticator가 붙지 않은 OkHttpClient로 만든 것이어야 한다 (재발급의 401이 또 재발급을 부르지 않게) */
    public TokenAuthenticator(@NonNull SessionManager session, @NonNull AuthApi authApi,
                              @NonNull ApiErrorParser errorParser) {
        this.session = session;
        this.authApi = authApi;
        this.errorParser = errorParser;
    }

    @Nullable
    @Override
    public synchronized Request authenticate(@Nullable Route route, @NonNull Response response) throws IOException {
        TokenPair current = session.getTokens();
        if (current == null) {
            return null; // 로그인하지 않았거나 그사이 로그아웃됨
        }
        boolean alreadyRetried = response.priorResponse() != null;
        boolean sentCurrentToken = AuthInterceptor.bearer(current)
                .equals(response.request().header(AuthInterceptor.AUTHORIZATION));
        if (!sentCurrentToken) {
            // 기다리는 동안 다른 요청이 재발급을 끝냈다. 새 토큰으로 다시 보내기만 하면 된다.
            return alreadyRetried ? null : AuthInterceptor.withToken(response.request(), current);
        }

        ErrorCode code = errorCode(response);
        if (code == ErrorCode.UNAUTHORIZED || code == ErrorCode.INVALID_TOKEN) {
            session.expire(current); // 재발급으로 해결되지 않는 토큰
            return null;
        }
        if (code != ErrorCode.TOKEN_EXPIRED || alreadyRetried) {
            return null; // 방금 받은 토큰도 만료라면 반복하지 않는다
        }
        TokenPair refreshed = refresh(current);
        return refreshed == null ? null : AuthInterceptor.withToken(response.request(), refreshed);
    }

    /**
     * @return 새 토큰. 로그인이 풀렸으면 null
     * @throws IOException 네트워크 오류나 429, 5xx. 로그인은 유지하고 원래 요청만 이 오류로 실패한다.
     */
    @Nullable
    private TokenPair refresh(TokenPair current) throws IOException {
        retrofit2.Response<TokenResponse> response;
        try {
            response = authApi.refresh(new RefreshTokenRequest(current.refreshToken)).execute();
        } catch (RuntimeException e) {
            // 응답이 깨진 JSON인 경우. OkHttp 안에서 RuntimeException이 나가면 앱이 종료되므로 바꿔서 던진다.
            throw new IOException("재발급 응답을 해석할 수 없습니다.", e);
        }
        if (response.code() == 401) {
            session.expire(current);
            return null;
        }
        if (!response.isSuccessful()) {
            throw new ApiErrorException(errorParser.parse(response));
        }
        TokenResponse body = response.body();
        if (body == null || body.accessToken == null || body.refreshToken == null) {
            throw new IOException("재발급 응답에 토큰이 없습니다.");
        }
        TokenPair refreshed = new TokenPair(body.accessToken, body.refreshToken);
        // 재발급하는 동안 로그아웃했다면 저장하지 않고, 원래 요청도 다시 보내지 않는다.
        return session.replace(current, refreshed) ? refreshed : null;
    }

    private ErrorCode errorCode(Response response) throws IOException {
        // peekBody: 본문을 복사해서 읽는다. 원본은 화면 쪽에서 다시 읽을 수 있어야 한다.
        String body = response.peekBody(MAX_ERROR_BODY_BYTES).string();
        return errorParser.parse(response.code(), body, null).code;
    }
}
