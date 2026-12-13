package io.github.laeva95.weatheralert.data.remote;

import io.github.laeva95.weatheralert.data.remote.dto.DeviceRequest;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.POST;
import retrofit2.http.Path;

/** 푸시를 받을 기기 등록과 해제. 로그인이 필요하다. */
public interface DeviceApi {

    /** 같은 기기를 다시 보내면 갱신만 하므로 여러 번 불러도 된다. */
    @POST("api/v1/devices")
    Call<Void> register(@Body DeviceRequest request);

    /** 등록하지 않은 기기여도 성공한다. */
    @DELETE("api/v1/devices/{installationId}")
    Call<Void> unregister(@Path("installationId") String installationId);
}
