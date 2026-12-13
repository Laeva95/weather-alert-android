package io.github.laeva95.weatheralert.ui.weather;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import io.github.laeva95.weatheralert.R;
import io.github.laeva95.weatheralert.data.remote.dto.PrecipitationType;
import io.github.laeva95.weatheralert.data.remote.dto.SkyCondition;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/** 예보 값을 화면에 보여 줄 글자로 바꾼다. 비나 눈이 오면 하늘 상태보다 먼저 보여 준다. */
final class WeatherText {

    /** 값이 없을 때 */
    static final String NONE = "-";

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("M월 d일 (E)", Locale.KOREAN);

    private WeatherText() {
    }

    @StringRes
    static int condition(@Nullable PrecipitationType precipitation, @Nullable SkyCondition sky) {
        if (hasPrecipitation(precipitation)) {
            switch (precipitation) {
                case RAIN:
                    return R.string.weather_rain;
                case RAIN_SNOW:
                    return R.string.weather_rain_snow;
                case SNOW:
                    return R.string.weather_snow;
                case SHOWER:
                    return R.string.weather_shower;
                case DRIZZLE:
                    return R.string.weather_drizzle;
                case DRIZZLE_SNOW:
                    return R.string.weather_drizzle_snow;
                default:
                    return R.string.weather_snow_flurry;
            }
        }
        if (sky == null) {
            return R.string.weather_unknown;
        }
        switch (sky) {
            case CLEAR:
                return R.string.weather_clear;
            case MOSTLY_CLOUDY:
                return R.string.weather_mostly_cloudy;
            case CLOUDY:
                return R.string.weather_cloudy;
            default:
                return R.string.weather_unknown;
        }
    }

    /** @param time 밤이면 해 대신 달을 보여 준다. 하루 전체 요약이면 null */
    @NonNull
    static String icon(@Nullable PrecipitationType precipitation, @Nullable SkyCondition sky,
                       @Nullable LocalTime time) {
        if (hasPrecipitation(precipitation)) {
            switch (precipitation) {
                case RAIN_SNOW:
                case DRIZZLE_SNOW:
                    return "🌨️";
                case SNOW:
                case SNOW_FLURRY:
                    return "❄️";
                case SHOWER:
                    return "🌦️";
                default:
                    return "🌧️";
            }
        }
        boolean night = time != null && (time.getHour() < 6 || time.getHour() >= 19);
        if (sky == SkyCondition.CLEAR) {
            return night ? "🌙" : "☀️";
        }
        if (sky == SkyCondition.MOSTLY_CLOUDY) {
            return night ? "☁️" : "⛅";
        }
        return sky == SkyCondition.CLOUDY ? "☁️" : NONE;
    }

    /** 8.0 → "8°", -0.5 → "-0.5°" */
    @NonNull
    static String temperature(@Nullable Double value) {
        if (value == null) {
            return NONE;
        }
        double rounded = Math.round(value * 10) / 10.0 + 0.0; // + 0.0: "-0"으로 보이지 않게
        return new DecimalFormat("0.#", DecimalFormatSymbols.getInstance(Locale.ROOT)).format(rounded) + "°";
    }

    @NonNull
    static String percent(@Nullable Integer value) {
        return value == null ? NONE : value + "%";
    }

    /** "12월 13일 (일)" */
    @NonNull
    static String date(@NonNull LocalDate date) {
        return DATE.format(date);
    }

    /** 오늘, 내일, 모레. 그 밖의 날은 0 */
    @StringRes
    static int relativeDay(@NonNull LocalDate date, @NonNull LocalDate today) {
        long days = ChronoUnit.DAYS.between(today, date);
        if (days == 0) {
            return R.string.day_today;
        }
        if (days == 1) {
            return R.string.day_tomorrow;
        }
        return days == 2 ? R.string.day_after_tomorrow : 0;
    }

    private static boolean hasPrecipitation(@Nullable PrecipitationType type) {
        return type != null && type != PrecipitationType.NONE && type != PrecipitationType.UNKNOWN;
    }
}
