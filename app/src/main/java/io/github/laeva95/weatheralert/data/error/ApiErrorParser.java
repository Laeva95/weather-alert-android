package io.github.laeva95.weatheralert.data.error;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.stream.MalformedJsonException;

import io.github.laeva95.weatheralert.data.remote.dto.ProblemDetailResponse;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.util.LinkedHashMap;
import java.util.Map;

import okhttp3.ResponseBody;
import retrofit2.Response;

/** 실패한 응답이나 예외를 {@link ApiError}로 바꾼다. 어떤 입력에도 예외를 던지지 않는다. */
public final class ApiErrorParser {

    private final Gson gson;

    public ApiErrorParser(@NonNull Gson gson) {
        this.gson = gson;
    }

    /** 서버가 4xx, 5xx로 응답한 경우 */
    @NonNull
    public ApiError parse(@NonNull Response<?> response) {
        String body = null;
        try (ResponseBody errorBody = response.errorBody()) {
            body = errorBody == null ? null : errorBody.string();
        } catch (IOException ignored) {
            // 본문을 못 읽어도 상태 코드로 판단한다.
        }
        return parse(response.code(), body, response.headers().get("Retry-After"));
    }

    @NonNull
    public ApiError parse(int status, @Nullable String body, @Nullable String retryAfter) {
        ProblemDetailResponse problem = readProblem(body);
        if (problem == null || problem.code == null) {
            // 우리 서버가 만든 응답이 아니다 (예: 서버가 꺼져 있을 때 프록시가 보내는 HTML)
            return ApiError.of(status >= 500 ? ErrorCode.INTERNAL_ERROR : ErrorCode.UNKNOWN);
        }
        return new ApiError(ErrorCode.from(problem.code), problem.detail, fieldErrors(problem),
                parseSeconds(retryAfter), problem.existingSubscriptionId);
    }

    /** 응답을 받지 못했거나 해석하지 못한 경우 */
    @NonNull
    public ApiError parse(@NonNull Throwable error) {
        if (error instanceof ApiErrorException) {
            return ((ApiErrorException) error).error;
        }
        // MalformedJsonException은 IOException이지만 네트워크 문제가 아니다.
        if (error instanceof MalformedJsonException) {
            return ApiError.of(ErrorCode.UNKNOWN);
        }
        // 연결/읽기 시간 초과(SocketTimeoutException)는 InterruptedIOException의 하위 타입이다.
        if (error instanceof InterruptedIOException) {
            return ApiError.of(ErrorCode.TIMEOUT);
        }
        return ApiError.of(error instanceof IOException ? ErrorCode.NETWORK : ErrorCode.UNKNOWN);
    }

    @Nullable
    private ProblemDetailResponse readProblem(@Nullable String body) {
        if (body == null) {
            return null;
        }
        try {
            return gson.fromJson(body, ProblemDetailResponse.class);
        } catch (JsonParseException e) {
            return null;
        }
    }

    private static Map<String, String> fieldErrors(ProblemDetailResponse problem) {
        if (problem.errors == null) {
            return Map.of();
        }
        Map<String, String> result = new LinkedHashMap<>();
        for (ProblemDetailResponse.FieldError error : problem.errors) {
            if (error != null && error.field != null && error.message != null) {
                // 한 칸에 오류가 여러 개면 첫 번째만 보여 준다.
                result.putIfAbsent(error.field, error.message);
            }
        }
        return result;
    }

    @Nullable
    private static Long parseSeconds(@Nullable String retryAfter) {
        if (retryAfter == null) {
            return null;
        }
        try {
            return Long.valueOf(retryAfter.trim());
        } catch (NumberFormatException e) {
            return null; // 초가 아니라 날짜 형식으로 온 경우
        }
    }
}
