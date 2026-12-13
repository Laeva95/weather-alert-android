package io.github.laeva95.weatheralert.ui.weather;

import static org.junit.Assert.assertEquals;

import io.github.laeva95.weatheralert.R;
import io.github.laeva95.weatheralert.data.remote.dto.PrecipitationType;
import io.github.laeva95.weatheralert.data.remote.dto.SkyCondition;

import org.junit.Test;

import java.time.LocalDate;
import java.time.LocalTime;

public class WeatherTextTest {

    @Test
    public void 비가_오면_하늘_상태보다_먼저_보여_준다() {
        assertEquals(R.string.weather_rain, WeatherText.condition(PrecipitationType.RAIN, SkyCondition.CLOUDY));
        assertEquals(R.string.weather_cloudy, WeatherText.condition(PrecipitationType.NONE, SkyCondition.CLOUDY));
        assertEquals(R.string.weather_clear, WeatherText.condition(PrecipitationType.UNKNOWN, SkyCondition.CLEAR));
    }

    @Test
    public void 값이_없거나_모르는_값이어도_멈추지_않는다() {
        assertEquals(R.string.weather_unknown, WeatherText.condition(null, null));
        assertEquals("-", WeatherText.icon(null, null, null));
        assertEquals("-", WeatherText.temperature(null));
        assertEquals("-", WeatherText.percent(null));
        for (PrecipitationType type : PrecipitationType.values()) {
            for (SkyCondition sky : SkyCondition.values()) {
                WeatherText.condition(type, sky);
                WeatherText.icon(type, sky, LocalTime.NOON);
            }
        }
    }

    @Test
    public void 맑은_밤에는_달을_보여_준다() {
        assertEquals("🌙", WeatherText.icon(PrecipitationType.NONE, SkyCondition.CLEAR, LocalTime.of(22, 0)));
        assertEquals("☀️", WeatherText.icon(PrecipitationType.NONE, SkyCondition.CLEAR, LocalTime.of(12, 0)));
        assertEquals("☀️", WeatherText.icon(PrecipitationType.NONE, SkyCondition.CLEAR, null));
    }

    @Test
    public void 기온은_필요할_때만_소수점을_보여_준다() {
        assertEquals("8°", WeatherText.temperature(8.0));
        assertEquals("-0.5°", WeatherText.temperature(-0.5));
        assertEquals("0°", WeatherText.temperature(-0.04));
    }

    @Test
    public void 가까운_날짜는_오늘_내일_모레로_부른다() {
        LocalDate today = LocalDate.of(2026, 12, 31);
        assertEquals("1월 1일 (금)", WeatherText.date(today.plusDays(1)));
        assertEquals(R.string.day_today, WeatherText.relativeDay(today, today));
        assertEquals(R.string.day_tomorrow, WeatherText.relativeDay(today.plusDays(1), today));
        assertEquals(R.string.day_after_tomorrow, WeatherText.relativeDay(today.plusDays(2), today));
        assertEquals(0, WeatherText.relativeDay(today.plusDays(3), today));
    }
}
