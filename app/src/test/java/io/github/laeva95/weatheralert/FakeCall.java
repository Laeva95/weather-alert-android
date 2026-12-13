package io.github.laeva95.weatheralert;

import java.io.IOException;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.ResponseBody;
import okio.Timeout;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** 응답을 바로 보내지 않는 가짜 요청. 테스트가 원하는 순서와 내용으로 응답한다. */
public final class FakeCall<T> implements Call<T> {

    /** 요청에 담긴 값 (확인용). 날씨 API는 지역 id, 알림 API는 알림 id, 이력 API는 페이지 번호 */
    public final long id;
    /** 날짜나 요청 본문. 없으면 null */
    public final Object argument;
    private Callback<T> callback;

    private FakeCall(long id, Object argument) {
        this.id = id;
        this.argument = argument;
    }

    /** 요청을 만들어 목록에 모아 둔다. */
    public static <T> FakeCall<T> addTo(List<FakeCall<T>> calls, long id, Object argument) {
        FakeCall<T> call = new FakeCall<>(id, argument);
        calls.add(call);
        return call;
    }

    public void succeed(T body) {
        callback.onResponse(this, Response.success(body));
    }

    /** 서버가 오류 코드로 답한 경우 */
    public void fail(int status, String code) {
        callback.onResponse(this, Response.error(status,
                ResponseBody.create("{\"code\":\"" + code + "\"}", MediaType.get("application/problem+json"))));
    }

    public void failToConnect() {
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
