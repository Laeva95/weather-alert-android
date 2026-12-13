package io.github.laeva95.weatheralert.data.error;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import com.google.gson.stream.MalformedJsonException;

import org.junit.Test;

import java.net.ConnectException;
import java.net.SocketTimeoutException;

public class ApiErrorParserTest {

    private final ApiErrorParser parser = new ApiErrorParser(new Gson());

    @Test
    public void 서버_code와_추가_정보를_읽는다() {
        ApiError error = parser.parse(409, "{\"status\":409,\"detail\":\"이미 있습니다.\","
                + "\"code\":\"DUPLICATE_SUBSCRIPTION\",\"existingSubscriptionId\":3}", null);

        assertEquals(ErrorCode.DUPLICATE_SUBSCRIPTION, error.code);
        assertEquals(Long.valueOf(3), error.existingSubscriptionId);
    }

    @Test
    public void 입력값_오류는_칸별로_나누고_같은_칸은_첫_번째만_쓴다() {
        ApiError error = parser.parse(400, "{\"code\":\"INVALID_INPUT\",\"errors\":["
                + "{\"field\":\"email\",\"message\":\"이메일 형식\"},"
                + "{\"field\":\"email\",\"message\":\"두 번째\"},"
                + "{\"field\":\"anyConditionPresent\",\"message\":\"조건 필요\"}]}", null);

        assertEquals(ErrorCode.INVALID_INPUT, error.code);
        assertEquals(2, error.fieldErrors.size());
        assertEquals("이메일 형식", error.fieldErrors.get("email"));
        assertEquals("조건 필요", error.fieldErrors.get("anyConditionPresent"));
    }

    @Test
    public void 호출_제한은_기다릴_초를_읽는다() {
        String body = "{\"code\":\"TOO_MANY_REQUESTS\"}";

        assertEquals(Long.valueOf(6), parser.parse(429, body, "6").retryAfterSeconds);
        assertNull(parser.parse(429, body, "Wed, 21 Oct 2026 07:28:00 GMT").retryAfterSeconds);
    }

    @Test
    public void 모르는_code는_UNKNOWN이고_서버_설명을_보관한다() {
        ApiError error = parser.parse(400, "{\"code\":\"NEW_CODE\",\"detail\":\"새 오류 설명\"}", null);

        assertEquals(ErrorCode.UNKNOWN, error.code);
        assertEquals("새 오류 설명", error.detail);
    }

    @Test
    public void ProblemDetail이_아닌_응답도_처리한다() {
        assertEquals(ErrorCode.INTERNAL_ERROR, parser.parse(502, "<html>Bad Gateway</html>", null).code);
        assertEquals(ErrorCode.INTERNAL_ERROR, parser.parse(503, "", null).code);
        assertEquals(ErrorCode.UNKNOWN, parser.parse(400, null, null).code);
        assertEquals(ErrorCode.UNKNOWN, parser.parse(404, "[1,2]", null).code);
        assertTrue(parser.parse(502, "\"text\"", null).fieldErrors.isEmpty());
    }

    @Test
    public void 예외를_종류별로_나눈다() {
        assertEquals(ErrorCode.TIMEOUT, parser.parse(new SocketTimeoutException()).code);
        assertEquals(ErrorCode.NETWORK, parser.parse(new ConnectException()).code);
        assertEquals(ErrorCode.UNKNOWN, parser.parse(new MalformedJsonException("깨진 JSON")).code);
        assertEquals(ErrorCode.UNKNOWN, parser.parse(new IllegalStateException()).code);
        ApiError original = ApiError.of(ErrorCode.TOO_MANY_REQUESTS);
        assertEquals(original, parser.parse(new ApiErrorException(original)));
    }
}
