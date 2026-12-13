package io.github.laeva95.weatheralert;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import io.github.laeva95.weatheralert.data.Resource;
import io.github.laeva95.weatheralert.data.auth.SessionState;
import io.github.laeva95.weatheralert.data.auth.TokenPair;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;

/** 푸시 기기 등록과 해제를 앱과 같은 구성(AppContainer)으로 가짜 서버에 연결해서 확인한다. */
public class DeviceRegistrationTest {

    private static final String FID = "cH4nG3-m3_FID";

    @Rule
    public final InstantTaskExecutorRule liveDataRule = new InstantTaskExecutorRule();

    private final FakeServer server = new FakeServer();
    private final MockWebServer webServer = new MockWebServer();
    private final MemoryTokenStorage storage = new MemoryTokenStorage();
    private final MemorySettingsStorage settings = new MemorySettingsStorage();
    private final FakePushRegistration push = new FakePushRegistration();
    private AppContainer app;

    @Before
    public void setUp() throws IOException {
        webServer.setDispatcher(server);
        webServer.start();
        storage.saved = new TokenPair("access-1", "refresh-1");
        app = new AppContainer(webServer.url("/").toString(), storage, settings, push, new FakeLocationSource());
    }

    @After
    public void tearDown() {
        webServer.close();
    }

    // ---- 등록 ----

    @Test
    public void 로그인하면_FCM에_등록하고_받은_FID를_서버에_보낸다() throws Exception {
        app.session.logout();
        CompletableFuture<Resource<Void>> login = new CompletableFuture<>();
        app.authRepository.login("me@example.com", "password123", login::complete);
        login.get(10, TimeUnit.SECONDS);
        assertEquals(1, push.registerCalls);

        app.deviceRepository.onRegistered(FID);

        waitUntil(() -> server.devices.contains(FID));
        assertEquals(FID, settings.installationId);
    }

    @Test
    public void 로그인한_상태로_앱을_켜면_한_번_등록한다() {
        app.deviceRepository.sync();
        assertEquals(1, push.registerCalls);
        registered();

        app.deviceRepository.sync(); // 다른 앱에 갔다가 돌아옴
        assertEquals("이미 등록했으면 다시 하지 않는다", 1, push.registerCalls);
    }

    @Test
    public void 로그인하지_않았으면_등록하지_않는다() {
        app.session.logout();

        app.deviceRepository.sync();
        app.deviceRepository.onRegistered(FID);

        assertEquals(0, push.registerCalls);
        assertNull(settings.installationId);
        assertEquals(List.of(), server.deviceCalls);
    }

    @Test
    public void FID가_바뀌면_새_값을_보낸다() {
        registered();

        app.deviceRepository.onRegistered("new-fid");

        waitUntil(() -> server.devices.contains("new-fid"));
        assertEquals("new-fid", settings.installationId);
    }

    @Test
    public void 서버_등록에_실패하면_앱으로_돌아올_때_다시_시도한다() {
        server.deviceOverride = FakeServer.problem(500, "INTERNAL_ERROR");
        app.deviceRepository.onRegistered(FID);
        waitUntil(() -> server.deviceCalls.size() == 1);

        app.deviceRepository.sync();

        assertEquals(1, push.registerCalls);
        assertEquals("로그인은 유지한다", SessionState.LOGGED_IN, state());
    }

    // ---- 로그아웃 ----

    @Test
    public void 로그아웃_상태로_앱을_열면_못_끝낸_FCM_해제를_다시_한다() {
        registered();
        webServer.close();
        app.authRepository.logout();
        waitUntil(() -> state() == SessionState.LOGGED_OUT);

        app.deviceRepository.sync();

        assertEquals(2, push.unregisterCalls);
        assertEquals(0, push.registerCalls);
    }

    @Test
    public void 로그인이_저절로_풀렸을_때는_푸시를_끊지_않는다() throws IOException {
        registered();
        server.memberOverride = FakeServer.problem(401, "INVALID_TOKEN");
        app.memberApi.me().execute();
        assertEquals(SessionState.EXPIRED, state());

        app.deviceRepository.sync();

        assertEquals(0, push.unregisterCalls);
        assertEquals(FID, settings.installationId);
    }

    @Test
    public void 로그아웃하면_토큰을_지우기_전에_기기를_해제한다() {
        registered();
        boolean[] hadTokens = new boolean[1];
        server.beforeUnregisterResponse = () -> hadTokens[0] = storage.saved != null;

        app.authRepository.logout();

        waitUntil(() -> server.logoutCalls.get() == 1);
        assertEquals("DELETE /api/v1/devices/" + FID, server.deviceCalls.get(1));
        assertTrue("해제할 때는 아직 로그인해 있다", hadTokens[0]);
        assertEquals(Set.of(), server.devices);
        assertEquals(1, push.unregisterCalls);
        assertNull(settings.installationId);
        assertLoggedOut();
    }

    @Test
    public void 토큰이_만료되어도_재발급해서_기기를_해제한_뒤_로그아웃한다() {
        registered();
        server.generation = 2;

        app.authRepository.logout();

        waitUntil(() -> server.logoutCalls.get() == 1);
        assertEquals(1, server.refreshCalls.get());
        assertEquals(Set.of(), server.devices);
        assertLoggedOut();
    }

    @Test
    public void 기기_해제에_실패해도_로그아웃한다() {
        registered();
        server.deviceOverride = FakeServer.problem(500, "INTERNAL_ERROR");

        app.authRepository.logout();

        waitUntil(() -> server.logoutCalls.get() == 1);
        assertEquals("서버가 몰라도 이 기기로는 오지 않게 한다", 1, push.unregisterCalls);
        assertLoggedOut();
    }

    @Test
    public void 연결할_수_없어도_로그아웃한다() {
        registered();
        webServer.close();

        app.authRepository.logout();

        waitUntil(() -> state() == SessionState.LOGGED_OUT);
        assertLoggedOut();
    }

    @Test
    public void 서버가_응답하지_않아도_오래_기다리지_않고_로그아웃한다() {
        registered();
        server.deviceOverride = new MockResponse.Builder().code(204).headersDelay(20, TimeUnit.SECONDS).build();
        long start = System.nanoTime();

        app.authRepository.logout();

        waitUntil(() -> state() == SessionState.LOGGED_OUT);
        assertTrue(TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - start) < 5);
        assertLoggedOut();
    }

    @Test
    public void 로그아웃을_연달아_눌러도_한_번만_해제한다() {
        registered();
        server.deviceOverride = new MockResponse.Builder().code(204).headersDelay(300, TimeUnit.MILLISECONDS).build();

        app.authRepository.logout();
        app.authRepository.logout();

        waitUntil(() -> server.logoutCalls.get() == 1);
        assertEquals("등록 한 번, 해제 한 번", 2, server.deviceCalls.size());
        assertEquals(1, push.unregisterCalls);
    }

    @Test
    public void 해제하는_동안_늦게_온_FCM_응답이_기기를_다시_등록하지_않는다() {
        registered();
        server.beforeUnregisterResponse = () -> app.deviceRepository.onRegistered(FID);

        app.authRepository.logout();

        waitUntil(() -> server.logoutCalls.get() == 1);
        assertEquals(Set.of(), server.devices);
        assertNull(settings.installationId);
    }

    @Test
    public void 로그아웃한_뒤_다시_로그인하면_다시_등록한다() throws Exception {
        registered();
        app.authRepository.logout();
        waitUntil(() -> server.logoutCalls.get() == 1);

        CompletableFuture<Resource<Void>> login = new CompletableFuture<>();
        app.authRepository.login("me@example.com", "password123", login::complete);
        login.get(10, TimeUnit.SECONDS);
        app.deviceRepository.onRegistered(FID);

        waitUntil(() -> server.devices.contains(FID));
        assertNotNull(settings.installationId);
    }

    /** 앱을 켜고 서버 등록까지 끝난 상태로 만든다. */
    private void registered() {
        app.deviceRepository.onRegistered(FID);
        waitUntil(() -> {
            int before = push.registerCalls;
            app.deviceRepository.sync(); // 등록이 끝났으면 FCM을 부르지 않는다
            boolean done = push.registerCalls == before;
            push.registerCalls = before;
            return done;
        });
    }

    private SessionState state() {
        return app.session.getState().getValue();
    }

    private void assertLoggedOut() {
        assertNull(storage.saved);
        assertEquals(SessionState.LOGGED_OUT, state());
    }

    private static void waitUntil(BooleanSupplier condition) {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (!condition.getAsBoolean()) {
            assertTrue("10초 안에 끝나지 않음", System.nanoTime() < deadline);
            try {
                Thread.sleep(10);
            } catch (InterruptedException e) {
                throw new AssertionError(e);
            }
        }
    }
}
