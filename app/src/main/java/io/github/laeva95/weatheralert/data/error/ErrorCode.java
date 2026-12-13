package io.github.laeva95.weatheralert.data.error;

import androidx.annotation.StringRes;

import io.github.laeva95.weatheralert.R;

/** 서버의 code와 앱에서만 생기는 오류. 각각 사용자에게 보여 줄 문장을 가진다. */
public enum ErrorCode {

    // 공통
    INVALID_INPUT(R.string.error_invalid_input),
    NOT_FOUND(R.string.error_not_found),
    METHOD_NOT_ALLOWED(R.string.error_unknown),
    INTERNAL_ERROR(R.string.error_internal),
    TOO_MANY_REQUESTS(R.string.error_too_many_requests),

    // 인증
    UNAUTHORIZED(R.string.error_login_required),
    INVALID_TOKEN(R.string.error_login_required),
    TOKEN_EXPIRED(R.string.error_session_expired),
    INVALID_REFRESH_TOKEN(R.string.error_session_expired),
    INVALID_CREDENTIALS(R.string.error_invalid_credentials),
    ACCESS_DENIED(R.string.error_access_denied),

    // 회원
    DUPLICATE_EMAIL(R.string.error_duplicate_email),
    MEMBER_NOT_FOUND(R.string.error_member_not_found),
    EMAIL_NOT_VERIFIED(R.string.error_email_not_verified),
    EMAIL_ALREADY_VERIFIED(R.string.error_email_already_verified),
    VERIFICATION_EMAIL_TOO_FREQUENT(R.string.error_verification_email_too_frequent),
    VERIFICATION_EMAIL_SEND_FAILED(R.string.error_verification_email_send_failed),

    // 알림
    SUBSCRIPTION_NOT_FOUND(R.string.error_subscription_not_found),
    SUBSCRIPTION_CONDITION_REQUIRED(R.string.error_subscription_condition_required),
    CHANNEL_NOT_SUPPORTED(R.string.error_channel_not_supported),
    DUPLICATE_SUBSCRIPTION(R.string.error_duplicate_subscription),

    // 지역, 예보
    REGION_NOT_FOUND(R.string.error_region_not_found),
    FORECAST_NOT_AVAILABLE(R.string.error_forecast_not_available),
    WEATHER_API_UNAVAILABLE(R.string.error_weather_unavailable),

    // 앱에서만 생기는 오류 (서버 응답을 받지 못함)
    NETWORK(R.string.error_network),
    TIMEOUT(R.string.error_timeout),

    // 앱이 모르는 code이거나 응답을 해석할 수 없음
    UNKNOWN(R.string.error_unknown);

    @StringRes
    public final int messageRes;

    ErrorCode(@StringRes int messageRes) {
        this.messageRes = messageRes;
    }

    /** 서버에 새 code가 생겨도 앱이 죽지 않도록 모르는 값은 UNKNOWN으로 바꾼다. */
    static ErrorCode from(String code) {
        for (ErrorCode value : values()) {
            if (value.name().equals(code)) {
                return value;
            }
        }
        return UNKNOWN;
    }
}
