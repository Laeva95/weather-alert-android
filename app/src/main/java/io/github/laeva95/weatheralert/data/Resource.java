package io.github.laeva95.weatheralert.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import io.github.laeva95.weatheralert.data.error.ApiError;

/** 화면에 전달하는 요청 상태: 불러오는 중, 성공(data), 실패(error) */
public final class Resource<T> {

    public enum Status { LOADING, SUCCESS, ERROR }

    @NonNull
    public final Status status;
    /** 성공했을 때의 값. 본문이 없는 API는 성공해도 null이다. */
    @Nullable
    public final T data;
    /** 실패했을 때만 있다. */
    @Nullable
    public final ApiError error;

    private Resource(@NonNull Status status, @Nullable T data, @Nullable ApiError error) {
        this.status = status;
        this.data = data;
        this.error = error;
    }

    @NonNull
    public static <T> Resource<T> loading() {
        return new Resource<>(Status.LOADING, null, null);
    }

    @NonNull
    public static <T> Resource<T> success(@Nullable T data) {
        return new Resource<>(Status.SUCCESS, data, null);
    }

    @NonNull
    public static <T> Resource<T> error(@NonNull ApiError error) {
        return new Resource<>(Status.ERROR, null, error);
    }
}
