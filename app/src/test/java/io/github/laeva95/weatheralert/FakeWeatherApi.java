package io.github.laeva95.weatheralert;

import io.github.laeva95.weatheralert.data.remote.WeatherApi;
import io.github.laeva95.weatheralert.data.remote.dto.ForecastResponse;
import io.github.laeva95.weatheralert.data.remote.dto.RegionResponse;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;

/** 요청을 모아 두기만 한다. 테스트가 원하는 순서로 응답을 보낸다. */
public class FakeWeatherApi implements WeatherApi {

    public final List<FakeCall<List<RegionResponse>>> regionCalls = new ArrayList<>();
    public final List<FakeCall<List<LocalDate>>> dateCalls = new ArrayList<>();
    public final List<FakeCall<ForecastResponse>> forecastCalls = new ArrayList<>();

    @Override
    public Call<List<RegionResponse>> regions() {
        return FakeCall.addTo(regionCalls, 0, null);
    }

    @Override
    public Call<List<LocalDate>> dates(long regionId) {
        return FakeCall.addTo(dateCalls, regionId, null);
    }

    @Override
    public Call<ForecastResponse> forecast(long regionId, LocalDate date) {
        return FakeCall.addTo(forecastCalls, regionId, date);
    }
}
