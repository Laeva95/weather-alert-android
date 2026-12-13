package io.github.laeva95.weatheralert;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.LiveData;

import io.github.laeva95.weatheralert.data.Resource;
import io.github.laeva95.weatheralert.data.auth.SessionState;
import io.github.laeva95.weatheralert.data.error.ErrorCode;
import io.github.laeva95.weatheralert.ui.auth.LoginViewModel;
import io.github.laeva95.weatheralert.ui.auth.SignupViewModel;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import mockwebserver3.MockWebServer;

/** 로그인, 회원가입 화면의 상태 변화를 화면 없이 확인한다. */
public class AuthViewModelTest {

    @Rule
    public final InstantTaskExecutorRule liveDataRule = new InstantTaskExecutorRule();

    private final FakeServer server = new FakeServer();
    private final MockWebServer webServer = new MockWebServer();
    private AppContainer app;
    private LoginViewModel login;
    private SignupViewModel signup;

    @Before
    public void setUp() throws IOException {
        webServer.setDispatcher(server);
        webServer.start();
        app = new AppContainer(webServer.url("/").toString(), new MemoryTokenStorage(), new MemorySettingsStorage(),
                new FakePushRegistration(), new FakeLocationSource());
        login = new LoginViewModel(app.authRepository);
        signup = new SignupViewModel(app.authRepository);
    }

    @After
    public void tearDown() {
        webServer.close();
    }

    @Test
    public void 로그인_빈칸은_서버에_보내지_않고_칸별로_알린다() {
        login.login("  ", "");

        assertEquals(Set.of("email", "password"), login.getInputErrors().getValue().keySet());
        assertNull(login.getResult().getValue());
        assertEquals(0, server.loginCalls.get());
    }

    @Test
    public void 로그인에_성공하면_로그인_상태가_된다() throws Exception {
        login.login(" me@example.com ", "password123");

        assertEquals(Resource.Status.SUCCESS, finished(login.getResult()).status);
        assertEquals(SessionState.LOGGED_IN, state());
    }

    @Test
    public void 로그인에_실패하면_오류를_보여_주고_다시_시도할_수_있다() throws Exception {
        login.login("me@example.com", "wrong-password");
        assertEquals(ErrorCode.INVALID_CREDENTIALS, finished(login.getResult()).error.code);
        assertEquals(SessionState.LOGGED_OUT, state());

        login.login("me@example.com", "password123");
        assertEquals(Resource.Status.SUCCESS, finished(login.getResult()).status);
    }

    @Test
    public void 버튼을_연달아_눌러도_한_번만_보낸다() throws Exception {
        login.login("me@example.com", "password123");
        login.login("me@example.com", "password123");
        finished(login.getResult());

        assertEquals(1, server.loginCalls.get());
    }

    @Test
    public void 가입_입력값은_서버와_같은_범위로_확인한다() {
        signup.signup("이메일", "1234567", "다름", "나");
        Map<String, Integer> errors = signup.getInputErrors().getValue();
        assertEquals(Integer.valueOf(R.string.input_email_invalid), errors.get("email"));
        assertEquals(Integer.valueOf(R.string.input_password_length), errors.get("password"));
        assertEquals(Integer.valueOf(R.string.input_password_mismatch), errors.get("passwordConfirm"));
        assertEquals(Integer.valueOf(R.string.input_nickname_length), errors.get("nickname"));
        assertEquals(0, server.signupCalls.get());
    }

    @Test
    public void 가입하면_로그인까지_된다() throws Exception {
        signup.signup("me@example.com", "password123", "password123", "나나");

        assertTrue(finished(signup.getResult()).data);
        assertTrue(signup.getInputErrors().getValue().isEmpty());
        assertEquals(SessionState.LOGGED_IN, state());
    }

    @Test
    public void 이미_가입된_이메일이면_로그인을_시도하지_않는다() throws Exception {
        server.signupOverride = FakeServer.problem(409, "DUPLICATE_EMAIL");

        signup.signup("me@example.com", "password123", "password123", "나나");

        assertEquals(ErrorCode.DUPLICATE_EMAIL, finished(signup.getResult()).error.code);
        assertEquals(0, server.loginCalls.get());
    }

    @Test
    public void 가입만_되고_로그인에_실패하면_로그인_화면으로_보낸다() throws Exception {
        server.loginOverride = FakeServer.problem(429, "TOO_MANY_REQUESTS");

        signup.signup("me@example.com", "password123", "password123", "나나");

        Resource<Boolean> result = finished(signup.getResult());
        assertEquals(Resource.Status.SUCCESS, result.status);
        assertFalse(result.data);
        assertEquals(SessionState.LOGGED_OUT, state());
    }

    private SessionState state() {
        return app.session.getState().getValue();
    }

    /** 서버 응답이 올 때까지 기다렸다가 마지막 결과를 돌려준다. */
    private static <T> Resource<T> finished(LiveData<Resource<T>> liveData) throws Exception {
        CompletableFuture<Resource<T>> done = new CompletableFuture<>();
        liveData.observeForever(result -> {
            if (result.status != Resource.Status.LOADING) {
                done.complete(result);
            }
        });
        return done.get(10, TimeUnit.SECONDS);
    }
}
