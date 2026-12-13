package io.github.laeva95.weatheralert.data.remote;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import io.github.laeva95.weatheralert.data.remote.dto.EnabledRequest;
import io.github.laeva95.weatheralert.data.remote.dto.NotificationChannel;
import io.github.laeva95.weatheralert.data.remote.dto.SubscriptionRequest;
import io.github.laeva95.weatheralert.data.remote.dto.SubscriptionResponse;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.time.LocalTime;

import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import mockwebserver3.RecordedRequest;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/** 서버 문서의 예시와 같은 JSON을 보내고 해석하는지 확인한다. */
public class SubscriptionApiTest {

    private static final String RESPONSE = "{\"id\":5,\"regionId\":1,\"regionName\":\"서울특별시 종로구\","
            + "\"notifyTime\":\"07:00:00\",\"rainProbabilityThreshold\":60,\"minTempBelow\":null,"
            + "\"maxTempAbove\":null,\"channel\":\"LOG\",\"enabled\":true,\"lastSentDate\":null}";

    private final MockWebServer server = new MockWebServer();
    private SubscriptionApi api;

    @Before
    public void setUp() throws IOException {
        server.start();
        server.enqueue(new MockResponse.Builder().code(200).body(RESPONSE).build());
        api = new Retrofit.Builder().baseUrl(server.url("/"))
                .addConverterFactory(GsonConverterFactory.create(GsonFactory.create())).build()
                .create(SubscriptionApi.class);
    }

    @After
    public void tearDown() {
        server.close();
    }

    @Test
    public void 시각은_문자열로_보내고_쓰지_않는_조건은_빼고_보낸다() throws Exception {
        SubscriptionResponse response = api.create(new SubscriptionRequest(1, LocalTime.of(7, 0), 60, null, null,
                NotificationChannel.LOG)).execute().body();

        assertEquals("{\"regionId\":1,\"notifyTime\":\"07:00\",\"rainProbabilityThreshold\":60,\"channel\":\"LOG\"}",
                server.takeRequest().getBody().utf8());
        assertEquals(5, response.id);
        assertEquals(LocalTime.of(7, 0), response.notifyTime);
        assertNull(response.minTempBelow);
        assertEquals(NotificationChannel.LOG, response.channel);
        assertTrue(response.enabled);
    }

    @Test
    public void 켜기_끄기는_원하는_상태를_보낸다() throws Exception {
        api.changeEnabled(5, new EnabledRequest(false)).execute();

        RecordedRequest request = server.takeRequest();
        assertEquals("PATCH", request.getMethod());
        assertEquals("/api/v1/subscriptions/5/enabled", request.getTarget());
        assertEquals("{\"enabled\":false}", request.getBody().utf8());
    }
}
