package io.github.laeva95.weatheralert.data.remote;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import io.github.laeva95.weatheralert.data.remote.dto.HistoryResponse;
import io.github.laeva95.weatheralert.data.remote.dto.NotificationChannel;
import io.github.laeva95.weatheralert.data.remote.dto.PageResponse;

import org.junit.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/** 서버와 같은 모양의 JSON을 해석하는지 확인한다. */
public class HistoryApiTest {

    private static final String RESPONSE = "{\"content\":["
            + "{\"id\":9,\"subscriptionId\":5,\"regionName\":\"서울특별시 종로구\",\"forecastDate\":\"2026-12-14\","
            + "\"channel\":\"EMAIL\",\"message\":\"제목\\n본문\",\"success\":false,\"failReason\":\"연결 실패\","
            + "\"test\":false,\"sentAt\":\"2026-12-13T16:01:00.123456\",\"bundleSize\":2},"
            + "{\"id\":8,\"subscriptionId\":5,\"regionName\":\"서울특별시 종로구\",\"forecastDate\":null,"
            + "\"channel\":\"NEW_CHANNEL\",\"message\":\"본문\",\"success\":true,\"failReason\":null,"
            + "\"test\":true,\"sentAt\":\"2026-12-13T07:00:00\",\"bundleSize\":1}],"
            + "\"page\":1,\"size\":20,\"totalElements\":42,\"hasNext\":true}";

    @Test
    public void 페이지를_요청하고_이력을_해석한다() throws Exception {
        try (MockWebServer server = new MockWebServer()) {
            server.start();
            server.enqueue(new MockResponse.Builder().code(200).body(RESPONSE).build());
            HistoryApi api = new Retrofit.Builder().baseUrl(server.url("/"))
                    .addConverterFactory(GsonConverterFactory.create(GsonFactory.create())).build()
                    .create(HistoryApi.class);

            PageResponse<HistoryResponse> page = api.list(1, 20).execute().body();

            assertEquals("/api/v1/notifications?page=1&size=20", server.takeRequest().getTarget());
            assertTrue(page.hasNext);
            HistoryResponse failed = page.content.get(0);
            assertEquals(9, failed.id);
            assertEquals(LocalDate.of(2026, 12, 14), failed.forecastDate);
            assertEquals(NotificationChannel.EMAIL, failed.channel);
            assertEquals("제목\n본문", failed.message);
            assertFalse(failed.success);
            assertEquals("연결 실패", failed.failReason);
            assertEquals(LocalDateTime.of(2026, 12, 13, 16, 1, 0, 123_456_000), failed.sentAt);
            assertEquals(2, failed.bundleSize);

            // 앱이 모르는 알림 방법이 와도 나머지는 보여 준다
            assertNull(page.content.get(1).channel);
            assertTrue(page.content.get(1).test);
        }
    }
}
