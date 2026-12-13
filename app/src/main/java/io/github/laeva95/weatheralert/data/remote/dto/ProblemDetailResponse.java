package io.github.laeva95.weatheralert.data.remote.dto;

import java.util.List;

/** 서버 오류 응답(ProblemDetail, RFC 9457) 중 앱이 쓰는 값. 없는 값은 null이다. */
public final class ProblemDetailResponse {

    public String detail;
    public String code;
    /** INVALID_INPUT일 때 칸별 오류 */
    public List<FieldError> errors;
    /** DUPLICATE_SUBSCRIPTION일 때 이미 있는 알림의 id */
    public Long existingSubscriptionId;

    public static final class FieldError {
        public String field;
        public String message;
    }
}
