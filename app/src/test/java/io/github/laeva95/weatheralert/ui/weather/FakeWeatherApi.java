package io.github.laeva95.weatheralert.ui.weather;

import io.github.laeva95.weatheralert.data.remote.WeatherApi;
import io.github.laeva95.weatheralert.data.remote.dto.ForecastResponse;
import io.github.laeva95.weatheralert.data.remote.dto.RegionResponse;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import okhttp3.Request;
import okio.Timeout;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** 요청을 모아 두기만 한다. 테스트가 원하는 순서로 응답을 보낸다. */
class FakeWeatherApi implements WeatherApi {

    final List<FakeCall<List<RegionResponse>>> regionCalls = new ArrayList<>();
    final List<FakeCall<List<LocalDate>>> dateCalls = new ArrayList<>();
    final List<FakeCall<ForecastResponse>> forecastCalls = new ArrayList<>();

    @Override
    public Call<List<RegionResponse>> regions() {
        return add(regionCalls, new FakeCall<>(0, null));
    }

    @Override
    public Call<List<LocalDate>> dates(long regionId) {
        return add(dateCalls, new FakeCall<>(regionId, null));
    }

    @Override
    public Call<ForecastResponse> forecast(long regionId, LocalDate date) {
        return add(forecastCalls, new FakeCall<>(regionId, date));
    }

    private static <T> FakeCall<T> add(List<FakeCall<T>> calls, FakeCall<T> call) {
        calls.add(call);
        return call;
    }

    static final class FakeCall<T> implements Call<T> {

        final long regionId;
        final LocalDate date;
        private Callback<T> callback;

        FakeCall(long regionId, LocalDate date) {
            this.regionId = regionId;
            this.date = date;
        }

        void succeed(T body) {
            callback.onResponse(this, Response.success(body));
        }

        void failToConnect() {
            callback.onFailure(this, new IOException("연결 실패"));
        }

        @Override
        public void enqueue(Callback<T> callback) {
            this.callback = callback;
        }

        @Override
        public Response<T> execute() {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean isExecuted() {
            return callback != null;
        }

        @Override
        public void cancel() {
        }

        @Override
        public boolean isCanceled() {
            return false;
        }

        @Override
        public Call<T> clone() {
            throw new UnsupportedOperationException();
        }

        @Override
        public Request request() {
            throw new UnsupportedOperationException();
        }

        @Override
        public Timeout timeout() {
            return Timeout.NONE;
        }
    }
}
