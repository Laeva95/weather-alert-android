package io.github.laeva95.weatheralert;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assume.assumeTrue;

import android.Manifest;
import android.app.Instrumentation;
import android.os.Build;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import io.github.laeva95.weatheralert.data.Resource;
import io.github.laeva95.weatheralert.data.auth.TokenPair;
import io.github.laeva95.weatheralert.data.error.ApiError;
import io.github.laeva95.weatheralert.data.error.ErrorCode;
import io.github.laeva95.weatheralert.data.remote.dto.MemberResponse;
import io.github.laeva95.weatheralert.data.repository.ResultCallback;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * PC에서 실행 중인 실제 서버(10.0.2.2:8080)와 연결해 보는 테스트.
 * <b>서버 DB에 테스트 회원이 하나 생기므로</b> 평소에는 건너뛰고, 아래처럼 켰을 때만 실행한다.
 * <pre>
 * .\gradlew.bat connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.liveServer=true"
 * </pre>
 */
@RunWith(AndroidJUnit4.class)
public class LiveServerTest {

    private AppContainer app;

    @Before
    public void setUp() {
        assumeTrue("true".equals(InstrumentationRegistry.getArguments().getString("liveServer")));
        Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN) {
            instrumentation.getUiAutomation().grantRuntimePermission(
                    instrumentation.getTargetContext().getPackageName(), Manifest.permission.ACCESS_LOCAL_NETWORK);
        }
        app = new AppContainer(instrumentation.getTargetContext());
        app.session.logout();
    }

    @Test
    public void signupLoginRefreshLogout() throws Exception {
        String email = "android-test-" + System.currentTimeMillis() + "@example.com";
        String password = "test-" + System.nanoTime();

        // 회원가입: 입력값 오류 → 성공 → 중복
        ApiError invalid = this.<MemberResponse>call(c -> app.authRepository.signup("이메일 아님", "1", "나", c)).error;
        assertEquals(ErrorCode.INVALID_INPUT, invalid.code);
        assertEquals(3, invalid.fieldErrors.size());
        Resource<MemberResponse> signup = call(c -> app.authRepository.signup(email, password, "테스트", c));
        assertEquals(Resource.Status.SUCCESS, signup.status);
        assertEquals(ErrorCode.DUPLICATE_EMAIL,
                this.<MemberResponse>call(c -> app.authRepository.signup(email, password, "테스트", c)).error.code);

        // 로그인: 틀린 비밀번호 → 성공
        assertEquals(ErrorCode.INVALID_CREDENTIALS,
                this.<Void>call(c -> app.authRepository.login(email, "wrong-password", c)).error.code);
        assertEquals(Resource.Status.SUCCESS, this.<Void>call(c -> app.authRepository.login(email, password, c)).status);

        // 토큰이 필요한 API
        MemberResponse me = app.memberApi.me().execute().body();
        assertEquals(email, me.email);
        assertEquals("테스트", me.nickname);
        assertFalse(me.emailVerified);

        // 만료 후 자동 재발급. 서버의 Access Token 유효 시간을 짧게 켰을 때만 확인한다.
        String expirySeconds = InstrumentationRegistry.getArguments().getString("accessTokenSeconds");
        if (expirySeconds != null) {
            TokenPair before = app.session.getTokens();
            Thread.sleep((Long.parseLong(expirySeconds) + 1) * 1000);
            assertEquals(200, app.memberApi.me().execute().code());
            TokenPair after = app.session.getTokens();
            assertFalse(before.accessToken.equals(after.accessToken));
            assertFalse(before.refreshToken.equals(after.refreshToken));
        }

        app.authRepository.logout();
        assertNull(app.session.getTokens());
        assertEquals(401, app.memberApi.me().execute().code());
    }

    private <T> Resource<T> call(Consumer<ResultCallback<T>> request) throws Exception {
        CompletableFuture<Resource<T>> result = new CompletableFuture<>();
        request.accept(result::complete);
        Resource<T> value = result.get(20, TimeUnit.SECONDS);
        assertNotNull(value);
        return value;
    }
}
