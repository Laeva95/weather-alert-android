package io.github.laeva95.weatheralert.data.error;

import android.content.res.Resources;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import io.github.laeva95.weatheralert.R;

import java.util.Map;

/** 화면이 다루는 오류. 분기는 {@link #code}, 문구는 {@link #toMessage}를 쓴다. */
public final class ApiError {

    @NonNull
    public final ErrorCode code;
    /** 서버가 보낸 설명. 앱이 모르는 code일 때만 보여 준다. */
    @Nullable
    public final String detail;
    /** 입력칸 이름 → 오류 문장. INVALID_INPUT이 아니면 비어 있다. */
    @NonNull
    public final Map<String, String> fieldErrors;
    /** 429일 때 기다려야 하는 초 */
    @Nullable
    public final Long retryAfterSeconds;
    /** DUPLICATE_SUBSCRIPTION일 때 이미 있는 알림 id */
    @Nullable
    public final Long existingSubscriptionId;

    ApiError(@NonNull ErrorCode code, @Nullable String detail, @NonNull Map<String, String> fieldErrors,
             @Nullable Long retryAfterSeconds, @Nullable Long existingSubscriptionId) {
        this.code = code;
        this.detail = detail;
        this.fieldErrors = fieldErrors;
        this.retryAfterSeconds = retryAfterSeconds;
        this.existingSubscriptionId = existingSubscriptionId;
    }

    static ApiError of(ErrorCode code) {
        return new ApiError(code, null, Map.of(), null, null);
    }

    /** 사용자에게 보여 줄 문장 */
    @NonNull
    public String toMessage(@NonNull Resources resources) {
        if (code == ErrorCode.TOO_MANY_REQUESTS && retryAfterSeconds != null) {
            return resources.getString(R.string.error_too_many_requests_seconds, retryAfterSeconds);
        }
        if (code == ErrorCode.UNKNOWN && detail != null && !detail.isEmpty()) {
            return detail;
        }
        return resources.getString(code.messageRes);
    }
}
