package io.github.laeva95.weatheralert.data.remote.dto;

/** 강수 형태. 앱이 모르는 값이 오면 Gson이 null로 바꾼다. */
public enum PrecipitationType {
    NONE, RAIN, RAIN_SNOW, SNOW, SHOWER, DRIZZLE, DRIZZLE_SNOW, SNOW_FLURRY, UNKNOWN
}
