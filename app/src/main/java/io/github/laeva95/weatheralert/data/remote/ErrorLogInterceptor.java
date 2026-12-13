package io.github.laeva95.weatheralert.data.remote;

import android.util.Log;

import androidx.annotation.NonNull;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/**
 * 실패한 응답을 로그에 남긴다. X-Request-Id로 서버 로그에서 같은 요청을 찾을 수 있다.
 * 토큰과 비밀번호가 남지 않도록 헤더와 본문은 찍지 않는다.
 */
public final class ErrorLogInterceptor implements Interceptor {

    private static final String TAG = "Api";

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request request = chain.request();
        String target = request.method() + " " + request.url().encodedPath();
        try {
            Response response = chain.proceed(request);
            if (!response.isSuccessful()) {
                Log.w(TAG, target + " → " + response.code()
                        + " requestId=" + response.header("X-Request-Id"));
            }
            return response;
        } catch (IOException e) {
            Log.w(TAG, target + " → " + e);
            throw e;
        }
    }
}
