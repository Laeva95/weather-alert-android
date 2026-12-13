package io.github.laeva95.weatheralert.data.error;

import androidx.annotation.NonNull;

import java.io.IOException;

/**
 * 이미 해석한 오류를 OkHttp 안에서 밖으로 전달할 때 쓴다.
 * OkHttp는 IOException만 호출한 쪽으로 넘겨주므로 IOException을 상속한다.
 */
public final class ApiErrorException extends IOException {

    @NonNull
    public final ApiError error;

    public ApiErrorException(@NonNull ApiError error) {
        super("API 오류: " + error.code);
        this.error = error;
    }
}
