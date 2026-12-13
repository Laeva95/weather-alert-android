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
    private final DeviceRepository devices;
    private final ApiExecutor executor;
    private boolean loggingOut;

    public AuthRepository(@NonNull AuthApi authApi, @NonNull SessionManager session,
                          @NonNull DeviceRepository devices, @NonNull ApiExecutor executor) {
        this.authApi = authApi;
        this.session = session;
        this.devices = devices;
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
                devices.register();
                callback.onResult(Resource.success(null));
            } else {
                callback.onResult(Resource.error(result.error));
            }
        });
    }

    /**
     * 푸시 기기를 해제하고, 기기의 토큰을 지운 뒤, 서버에 토큰 폐기를 요청한다.
     *
     * <p>기기 해제에는 로그인 토큰이 필요해서 먼저 한다. 인터넷이 끊겨 있어도 로그아웃은 되어야 하므로
     * 해제는 짧게만 기다리고 실패해도 넘어간다. 토큰 폐기 응답은 기다리지 않는다.
     */
    public void logout() {
        if (loggingOut) {
            return; // 해제를 기다리는 동안 다시 누름
        }
        loggingOut = true;
        devices.unregister(() -> {
            loggingOut = false;
            TokenPair old = session.logout();
            if (old != null) {
                executor.execute(authApi.logout(new RefreshTokenRequest(old.refreshToken)), result -> { });
            }
        });
    }
}
