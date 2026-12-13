package io.github.laeva95.weatheralert.data.remote;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import io.github.laeva95.weatheralert.data.remote.dto.ForecastResponse;
import io.github.laeva95.weatheralert.data.remote.dto.PrecipitationType;
import io.github.laeva95.weatheralert.data.remote.dto.RegionResponse;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/** 요청 주소와, 실제 서버 응답을 그대로 본뜬 JSON의 해석을 확인한다. */
public class WeatherApiTest {

    private final MockWebServer server = new MockWebServer();
    private WeatherApi api;

    @Before
    public void setUp() throws IOException {
        server.start();
        api = new Retrofit.Builder().baseUrl(server.url("/"))
                .addConverterFactory(GsonConverterFactory.create(GsonFactory.create())).build()
                .create(WeatherApi.class);
    }

    @After
    public void tearDown() {
        server.close();
    }

    @Test
    public void 날짜와_지역_목록을_해석한다() throws Exception {
        respond("[\"2026-12-13\",\"2026-12-14\"]");
        assertEquals(List.of(LocalDate.of(2026, 12, 13), LocalDate.of(2026, 12, 14)), api.dates(1).execute().body());
        assertEquals("/api/v1/forecasts/dates?regionId=1", server.takeRequest().getTarget());

        respond("[{\"id\":1,\"sido\":\"서울특별시\",\"sigungu\":\"종로구\",\"fullName\":\"서울특별시 종로구\",\"nx\":60}]");
        RegionResponse region = api.regions().execute().body().get(0);
        assertEquals(1, region.id);
        assertEquals("서울특별시", region.sido);
        assertEquals("종로구", region.sigungu);
        assertEquals("서울특별시 종로구", region.fullName);
    }

    @Test
    public void 예보를_해석하고_없거나_모르는_값은_null로_둔다() throws Exception {
        respond("{\"regionId\":1,\"date\":\"2026-12-13\",\"baseDateTime\":\"2026-12-13T14:00:00\","
                + "\"minTemperature\":null,\"maxTemperature\":8.0,\"maxPrecipitationProbability\":30,"
                + "\"precipitationType\":\"NONE\",\"sky\":\"FOGGY\",\"hourly\":[{\"time\":\"15:00:00\","
                + "\"temperature\":7.5,\"precipitationType\":\"RAIN\",\"humidity\":80}]}");

        ForecastResponse forecast = api.forecast(1, LocalDate.of(2026, 12, 13)).execute().body();

        assertEquals("/api/v1/forecasts?regionId=1&date=2026-12-13", server.takeRequest().getTarget());
        assertEquals(LocalDateTime.of(2026, 12, 13, 14, 0), forecast.baseDateTime);
        assertNull(forecast.minTemperature);
        assertNull(forecast.sky);
        assertEquals(LocalTime.of(15, 0), forecast.hourly.get(0).time);
        assertEquals(PrecipitationType.RAIN, forecast.hourly.get(0).precipitationType);
        assertNull(forecast.hourly.get(0).windSpeed);
    }

    private void respond(String json) {
        server.enqueue(new MockResponse.Builder().code(200).body(json).build());
    }
}
