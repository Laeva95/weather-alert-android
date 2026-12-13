package io.github.laeva95.weatheralert.ui.weather;

import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/** 알림을 눌렀을 때 열 지역과 날짜. 서버가 푸시의 data에 넣어 보내고, 알림을 누르면 Intent로 전달된다. */
public final class WeatherTarget {

    /** 서버와 약속한 이름 (../server/docs/api-for-android.md의 "서버가 보내는 푸시") */
    static final String REGION_ID = "regionId";
    static final String FORECAST_DATE = "forecastDate";

    final long regionId;
    final LocalDate date;

    WeatherTarget(long regionId, @NonNull LocalDate date) {
        this.regionId = regionId;
        this.date = date;
    }

    /** 홈 화면의 아이콘으로 열었거나 값이 잘못되었으면 null. 그때는 평소처럼 앱만 연다. */
    @Nullable
    public static WeatherTarget from(@NonNull Intent intent) {
        return parse(intent.getStringExtra(REGION_ID), intent.getStringExtra(FORECAST_DATE));
    }

    @Nullable
    static WeatherTarget parse(@Nullable String regionId, @Nullable String date) {
        if (regionId == null || date == null) {
            return null;
        }
        try {
            return new WeatherTarget(Long.parseLong(regionId), LocalDate.parse(date));
        } catch (NumberFormatException | DateTimeParseException e) {
            return null;
        }
    }
}
