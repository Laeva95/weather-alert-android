package io.github.laeva95.weatheralert.data.remote.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/** 하루 예보. 기상청 자료에 값이 없으면 null일 수 있다. */
public final class ForecastResponse {

    public LocalDate date;
    /** 기상청 발표 시각 */
    public LocalDateTime baseDateTime;
    public Double minTemperature;
    public Double maxTemperature;
    /** 하루 중 최대 강수확률(%) */
    public Integer maxPrecipitationProbability;
    public PrecipitationType precipitationType;
    public SkyCondition sky;
    /** 시간별 예보. 먼 날짜는 3시간 간격일 수 있다. */
    public List<Hour> hourly;

    public static final class Hour {
        public LocalTime time;
        public Double temperature;
        public Integer precipitationProbability;
        public PrecipitationType precipitationType;
        public SkyCondition sky;
        /** 강수량 문구 (예: "강수없음", "1mm 미만") */
        public String precipitation;
        public Integer humidity;
        public Double windSpeed;
    }
}
