package io.github.laeva95.weatheralert.data.repository;

import androidx.annotation.NonNull;

import io.github.laeva95.weatheralert.data.Resource;
import io.github.laeva95.weatheralert.data.error.ApiErrorParser;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Retrofit 호출을 백그라운드로 실행하고 결과를 {@link Resource}로 바꾼다. 모든 Repository가 함께 쓴다. */
public final class ApiExecutor {

    private final ApiErrorParser errorParser;

    public ApiExecutor(@NonNull ApiErrorParser errorParser) {
        this.errorParser = errorParser;
    }

    public <T> void execute(@NonNull Call<T> call, @NonNull ResultCallback<T> callback) {
        call.enqueue(new Callback<T>() {
            @Override
            public void onResponse(@NonNull Call<T> call, @NonNull Response<T> response) {
                callback.onResult(response.isSuccessful()
                        ? Resource.success(response.body())
                        : Resource.error(errorParser.parse(response)));
            }

            @Override
            public void onFailure(@NonNull Call<T> call, @NonNull Throwable error) {
                callback.onResult(Resource.error(errorParser.parse(error)));
            }
        });
    }
}
