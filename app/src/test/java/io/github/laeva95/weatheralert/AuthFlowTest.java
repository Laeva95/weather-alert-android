package io.github.laeva95.weatheralert;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import io.github.laeva95.weatheralert.data.Resource;
import io.github.laeva95.weatheralert.data.auth.SessionState;
import io.github.laeva95.weatheralert.data.auth.TokenPair;
import io.github.laeva95.weatheralert.data.error.ApiErrorException;
import io.github.laeva95.weatheralert.data.error.ErrorCode;
import io.github.laeva95.weatheralert.data.remote.dto.MemberResponse;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import retrofit2.Response;

/** 앱과 같은 구성(AppContainer)을 가짜 서버에 연결해서 로그인부터 재발급까지 확인한다. */
public class AuthFlowTest {

    @Rule
    public final InstantTaskExecutorRule liveDataRule = new InstantTaskExecutorRule();

    private final FakeServer server = new FakeServer();
    private final MockWebServer webServer = new MockWebServer();
    private final MemoryTokenStorage storage = new MemoryTokenStorage();
    private AppContainer app;

    @Before
    public void setUp() throws IOException {
        webServer.setDispatcher(server);
        webServer.start();
        storage.saved = new TokenPair("access-1", "refresh-1");
        app = new AppContainer(webServer.url("/").toString(), storage, new MemorySettingsStorage(),
                new FakePushRegistration(), new FakeLocationSource());
    }

    @After
    public void tearDown() {
        webServer.close();
    }

    // ---- 헤더 ----

    @Test
    public void 로그인했으면_토큰을_붙여_보낸다() throws IOException {
        Response<MemberResponse> response = app.memberApi.me().execute();

        assertEquals("me@example.com", response.body().email);
        assertEquals(0, server.refreshCalls.get());
    }

    @Test
    public void 인증_API에는_토큰을_붙이지_않는다() throws Exception {
        login("password123");

        assertNull(server.lastAuthorizationOnAuthApi);
    }

    // ---- 재발급 ----

    @Test
    public void 만료되면_재발급하고_새_토큰으로_다시_요청한다() throws IOException {
        server.generation = 2;

        Response<MemberResponse> response = app.memberApi.me().execute();

        assertEquals(200, response.code());
        assertEquals(1, server.refreshCalls.get());
        assertEquals(2, server.memberCalls.get());
        assertEquals("access-2", storage.saved.accessToken);
        assertEquals("refresh-2", storage.saved.refreshToken);
        assertEquals(SessionState.LOGGED_IN, state());
    }

    @Test
    public void 동시에_여러_요청이_만료되어도_재발급은_한_번만_한다() throws Exception {
        server.generation = 2;
        ExecutorService pool = Executors.newFixedThreadPool(8);
        List<Future<Integer>> results = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            results.add(pool.submit(() -> app.memberApi.me().execute().code()));
        }
        for (Future<Integer> result : results) {
            assertEquals(Integer.valueOf(200), result.get(10, TimeUnit.SECONDS));
        }
        pool.shutdown();

        assertEquals(1, server.refreshCalls.get());
        assertEquals(SessionState.LOGGED_IN, state());
    }

    @Test
    public void 재발급이_401이면_토큰을_지우고_만료_상태가_된다() throws IOException {
        server.generation = 5; // refresh-1은 이미 쓸 수 없는 토큰

        Response<MemberResponse> response = app.memberApi.me().execute();

        assertEquals(401, response.code());
        assertNotNull("화면이 읽을 오류 본문이 남아 있어야 한다", response.errorBody());
        assertTrue(response.errorBody().string().contains("TOKEN_EXPIRED"));
        assertNull(storage.saved);
        assertEquals(SessionState.EXPIRED, state());
    }

    @Test
    public void 재발급이_호출_제한에_걸리면_로그인은_유지하고_그_오류를_전달한다() {
        server.generation = 2;
        server.refreshOverride = new MockResponse.Builder().code(429).addHeader("Retry-After", "6")
                .body("{\"code\":\"TOO_MANY_REQUESTS\"}").build();

        ApiErrorException e = assertThrows(ApiErrorException.class, () -> app.memberApi.me().execute());

        assertEquals(ErrorCode.TOO_MANY_REQUESTS, e.error.code);
        assertEquals(Long.valueOf(6), e.error.retryAfterSeconds);
        assertStillLoggedIn();
    }

    @Test
    public void 재발급_중_서버_오류나_깨진_응답이면_로그인은_유지한다() {
        server.generation = 2;

        server.refreshOverride = new MockResponse.Builder().code(502).body("<html>").build();
        assertThrows(IOException.class, () -> app.memberApi.me().execute());
        assertStillLoggedIn();

        server.refreshOverride = FakeServer.json(200, "깨진 응답");
        assertThrows(IOException.class, () -> app.memberApi.me().execute());
        assertStillLoggedIn();

        server.refreshOverride = FakeServer.json(200, "{}");
        assertThrows(IOException.class, () -> app.memberApi.me().execute());
        assertStillLoggedIn();
    }

    @Test
    public void 위조된_토큰이면_재발급하지_않고_로그인이_풀린다() throws IOException {
        server.memberOverride = FakeServer.problem(401, "INVALID_TOKEN");

        assertEquals(401, app.memberApi.me().execute().code());

        assertEquals(0, server.refreshCalls.get());
        assertNull(storage.saved);
        assertEquals(SessionState.EXPIRED, state());
    }

    @Test
    public void 새_토큰도_만료라고_하면_반복하지_않는다() throws IOException {
        server.generation = 2;
        server.memberOverride = FakeServer.problem(401, "TOKEN_EXPIRED");

        assertEquals(401, app.memberApi.me().execute().code());

        assertEquals(1, server.refreshCalls.get());
        assertEquals(2, server.memberCalls.get());
    }

    @Test
    public void 재발급하는_동안_로그아웃하면_다시_로그인되지_않는다() throws IOException {
        server.generation = 2;
        server.beforeRefreshResponse = () -> app.session.logout();

        assertEquals(401, app.memberApi.me().execute().code());

        assertEquals("토큰 없이 다시 보내지 않는다", 1, server.memberCalls.get());
        assertNull(storage.saved);
        assertEquals(SessionState.LOGGED_OUT, state());
    }

    // ---- 로그인, 로그아웃 ----

    @Test
    public void 로그인하면_토큰을_저장한다() throws Exception {
        app.session.logout();
        server.generation = 7;

        Resource<Void> result = login("password123");

        assertEquals(Resource.Status.SUCCESS, result.status);
        assertEquals("access-7", storage.saved.accessToken);
        assertEquals(SessionState.LOGGED_IN, state());
    }

    @Test
    public void 비밀번호가_틀리면_저장하지_않는다() throws Exception {
        app.session.logout();

        Resource<Void> result = login("wrong");

        assertEquals(ErrorCode.INVALID_CREDENTIALS, result.error.code);
        assertNull(storage.saved);
        assertEquals(SessionState.LOGGED_OUT, state());
    }

    @Test
    public void 로그아웃은_서버에_연결할_수_없어도_된다() {
        webServer.close();

        app.authRepository.logout();

        assertNull(storage.saved);
        assertEquals(SessionState.LOGGED_OUT, state());
    }

    @Test
    public void 앱을_다시_켜도_저장된_토큰으로_로그인_상태다() {
        assertEquals(SessionState.LOGGED_IN, state());
        storage.saved = null;
        assertEquals(SessionState.LOGGED_OUT,
                new AppContainer(webServer.url("/").toString(), storage, new MemorySettingsStorage(),
                        new FakePushRegistration(), new FakeLocationSource()).session.getState().getValue());
    }

    @Test
    public void 토큰은_문자열로_찍어도_보이지_않는다() {
        assertFalse(storage.saved.toString().contains("access-1"));
    }

    private Resource<Void> login(String password) throws Exception {
        CompletableFuture<Resource<Void>> result = new CompletableFuture<>();
        app.authRepository.login("me@example.com", password, result::complete);
        return result.get(10, TimeUnit.SECONDS);
    }

    private SessionState state() {
        return app.session.getState().getValue();
    }

    private void assertStillLoggedIn() {
        assertEquals("refresh-1", storage.saved.refreshToken);
        assertEquals(SessionState.LOGGED_IN, state());
    }
}
