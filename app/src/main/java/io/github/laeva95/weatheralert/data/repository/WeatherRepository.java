package io.github.laeva95.weatheralert.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import io.github.laeva95.weatheralert.data.remote.WeatherApi;
import io.github.laeva95.weatheralert.data.remote.dto.ForecastResponse;
import io.github.laeva95.weatheralert.data.remote.dto.RegionResponse;

import java.time.LocalDate;
import java.util.List;

/** 지역 목록, 예보, 마지막에 고른 지역. 예보 캐시는 서버가 하므로 앱에서는 저장하지 않는다. */
public final class WeatherRepository {

    private final WeatherApi weatherApi;
    private final ApiExecutor executor;
    private final SettingsStorage settings;

    public WeatherRepository(@NonNull WeatherApi weatherApi, @NonNull ApiExecutor executor,
                             @NonNull SettingsStorage settings) {
        this.weatherApi = weatherApi;
        this.executor = executor;
        this.settings = settings;
    }

    public void getRegions(@NonNull ResultCallback<List<RegionResponse>> callback) {
        executor.execute(weatherApi.regions(), callback);
    }

    public void getDates(long regionId, @NonNull ResultCallback<List<LocalDate>> callback) {
        executor.execute(weatherApi.dates(regionId), callback);
    }

    public void getForecast(long regionId, @NonNull LocalDate date,
                            @NonNull ResultCallback<ForecastResponse> callback) {
        executor.execute(weatherApi.forecast(regionId, date), callback);
    }

    @Nullable
    public Long getLastRegionId() {
        return settings.getRegionId();
    }

    public void saveLastRegionId(long regionId) {
        settings.setRegionId(regionId);
    }
}
