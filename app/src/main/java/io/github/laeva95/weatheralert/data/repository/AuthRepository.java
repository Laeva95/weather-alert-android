package io.github.laeva95.weatheralert.data.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import io.github.laeva95.weatheralert.data.Resource;
import io.github.laeva95.weatheralert.data.auth.SessionManager;
import io.github.laeva95.weatheralert.data.auth.SessionState;
import io.github.laeva95.weatheralert.data.auth.TokenPair;
import io.github.laeva95.weatheralert.data.remote.AuthApi;
import io.github.laeva95.weatheralert.data.remote.dto.LoginRequest;
import io.github.laeva95.weatheralert.data.remote.dto.MemberResponse;
import io.github.laeva95.weatheralert.data.remote.dto.RefreshTokenRequest;
import io.github.laeva95.weatheralert.data.remote.dto.SignupRequest;
import io.github.laeva95.weatheralert.data.remote.dto.TokenResponse;

/** 회원가입, 로그인, 로그아웃 */
public final class AuthRepository {

    private final AuthApi authApi;
    private final SessionManager session;
    private final ApiExecutor executor;

    public AuthRepository(@NonNull AuthApi authApi, @NonNull SessionManager session, @NonNull ApiExecutor executor) {
        this.authApi = authApi;
        this.session = session;
        this.executor = executor;
    }

    @NonNull
    public LiveData<SessionState> getSessionState() {
        return session.getState();
    }

    public void signup(@NonNull String email, @NonNull String password, @NonNull String nickname,
                       @NonNull ResultCallback<MemberResponse> callback) {
        executor.execute(authApi.signup(new SignupRequest(email, password, nickname)), callback);
    }

    /** 성공하면 토큰을 저장한다. 토큰은 화면에 넘기지 않는다. */
    public void login(@NonNull String email, @NonNull String password, @NonNull ResultCallback<Void> callback) {
        executor.execute(authApi.login(new LoginRequest(email, password)), result -> {
            if (result.status == Resource.Status.SUCCESS) {
                TokenResponse tokens = result.data;
                session.login(new TokenPair(tokens.accessToken, tokens.refreshToken));
                callback.onResult(Resource.success(null));
            } else {
                callback.onResult(Resource.error(result.error));
            }
        });
    }

    /**
     * 기기의 토큰을 먼저 지우고 서버에 폐기를 요청한다.
     * 인터넷이 끊겨 있어도 로그아웃은 되어야 하므로 서버 응답은 기다리지 않는다.
     */
    public void logout() {
        TokenPair old = session.logout();
        if (old != null) {
            executor.execute(authApi.logout(new RefreshTokenRequest(old.refreshToken)), result -> { });
        }
    }
}
