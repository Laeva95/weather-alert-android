package io.github.laeva95.weatheralert;

import com.google.gson.JsonParser;

import java.util.concurrent.atomic.AtomicInteger;

import mockwebserver3.Dispatcher;
import mockwebserver3.MockResponse;
import mockwebserver3.RecordedRequest;

/**
 * 실제 서버의 토큰 규칙을 흉내 낸다: Access Token은 최신 것만 유효, Refresh Token은 한 번 쓰면 바뀐다.
 * n번째 토큰은 access-n, refresh-n이다.
 */
class FakeServer extends Dispatcher {

    static final String MEMBER = "{\"id\":1,\"email\":\"me@example.com\",\"nickname\":\"나\","
            + "\"role\":\"USER\",\"createdAt\":\"2026-12-11T09:00:00\",\"emailVerified\":false}";

    final AtomicInteger refreshCalls = new AtomicInteger();
    final AtomicInteger memberCalls = new AtomicInteger();
    final AtomicInteger logoutCalls = new AtomicInteger();
    /** 서버가 인정하는 토큰 번호 */
    volatile int generation = 1;
    /** 값이 있으면 재발급 요청에 이 응답을 보낸다. */
    volatile MockResponse refreshOverride;
    /** 값이 있으면 내 정보 요청에 이 응답을 보낸다. */
    volatile MockResponse memberOverride;
    /** 재발급 응답을 보내기 직전에 실행 */
    volatile Runnable beforeRefreshResponse = () -> { };
    /** 값이 있으면 로그인 요청에 이 응답을 보낸다. */
    volatile MockResponse loginOverride;
    /** 값이 있으면 회원가입 요청에 이 응답을 보낸다. */
    volatile MockResponse signupOverride;
    final AtomicInteger signupCalls = new AtomicInteger();
    final AtomicInteger loginCalls = new AtomicInteger();
    volatile String lastAuthorizationOnAuthApi;

    @Override
    public MockResponse dispatch(RecordedRequest request) throws InterruptedException {
        String authorization = request.getHeaders().get("Authorization");
        if (request.getTarget().startsWith("/api/v1/auth/")) {
            lastAuthorizationOnAuthApi = authorization;
        }
        switch (request.getTarget()) {
            case "/api/v1/auth/signup":
                signupCalls.incrementAndGet();
                return signupOverride != null ? signupOverride : json(201, MEMBER);
            case "/api/v1/auth/login":
                loginCalls.incrementAndGet();
                if (loginOverride != null) {
                    return loginOverride;
                }
                return request.getBody().utf8().contains("\"password123\"")
                        ? json(200, tokens(generation))
                        : problem(401, "INVALID_CREDENTIALS");
            case "/api/v1/auth/refresh":
                return refresh(request);
            case "/api/v1/auth/logout":
                logoutCalls.incrementAndGet();
                return new MockResponse.Builder().code(204).build();
            case "/api/v1/members/me":
                memberCalls.incrementAndGet();
                if (memberOverride != null) {
                    return memberOverride;
                }
                if (authorization == null) {
                    return problem(401, "UNAUTHORIZED");
                }
                return authorization.equals("Bearer access-" + generation)
                        ? json(200, MEMBER)
                        : problem(401, "TOKEN_EXPIRED");
            default:
                return problem(404, "NOT_FOUND");
        }
    }

    private synchronized MockResponse refresh(RecordedRequest request) throws InterruptedException {
        refreshCalls.incrementAndGet();
        MockResponse response = refreshOverride;
        if (response == null) {
            String token = JsonParser.parseString(request.getBody().utf8())
                    .getAsJsonObject().get("refreshToken").getAsString();
            if (token.equals("refresh-" + (generation - 1))) {
                response = json(200, tokens(generation));
            } else {
                response = problem(401, "INVALID_REFRESH_TOKEN");
            }
            Thread.sleep(100); // 동시에 온 다른 요청이 기다리게 한다
        }
        beforeRefreshResponse.run();
        return response;
    }

    static String tokens(int n) {
        return "{\"tokenType\":\"Bearer\",\"accessToken\":\"access-" + n + "\","
                + "\"accessTokenExpiresAt\":\"2026-12-11T00:30:00Z\",\"refreshToken\":\"refresh-" + n + "\","
                + "\"refreshTokenExpiresAt\":\"2026-12-25T00:00:00Z\"}";
    }

    static MockResponse problem(int status, String code) {
        return json(status, "{\"status\":" + status + ",\"detail\":\"설명\",\"code\":\"" + code + "\"}");
    }

    static MockResponse json(int status, String body) {
        return new MockResponse.Builder().code(status)
                .addHeader("Content-Type", "application/json").body(body).build();
    }
}
