package io.github.laeva95.weatheralert.data.remote;

import io.github.laeva95.weatheralert.data.remote.dto.ForecastResponse;
import io.github.laeva95.weatheralert.data.remote.dto.RegionResponse;

import java.time.LocalDate;
import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

/** 지역과 예보 */
public interface WeatherApi {

    @GET("api/v1/regions")
    Call<List<RegionResponse>> regions();

    /** 하루 예보를 볼 수 있는 날짜 (빠른 순, 약 3~4일). 좌우 이동 범위로 쓴다. */
    @GET("api/v1/forecasts/dates")
    Call<List<LocalDate>> dates(@Query("regionId") long regionId);

    @GET("api/v1/forecasts")
    Call<ForecastResponse> forecast(@Query("regionId") long regionId, @Query("date") LocalDate date);
}
