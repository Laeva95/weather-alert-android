package io.github.laeva95.weatheralert.data.remote;

import io.github.laeva95.weatheralert.data.remote.dto.EnabledRequest;
import io.github.laeva95.weatheralert.data.remote.dto.SubscriptionRequest;
import io.github.laeva95.weatheralert.data.remote.dto.SubscriptionResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;

/** 내 알림. 로그인이 필요하다. */
public interface SubscriptionApi {

    /** 알림 시각 순 */
    @GET("api/v1/subscriptions")
    Call<List<SubscriptionResponse>> list();

    @GET("api/v1/subscriptions/{id}")
    Call<SubscriptionResponse> get(@Path("id") long id);

    @POST("api/v1/subscriptions")
    Call<SubscriptionResponse> create(@Body SubscriptionRequest request);

    @PUT("api/v1/subscriptions/{id}")
    Call<SubscriptionResponse> update(@Path("id") long id, @Body SubscriptionRequest request);

    @PATCH("api/v1/subscriptions/{id}/enabled")
    Call<SubscriptionResponse> changeEnabled(@Path("id") long id, @Body EnabledRequest request);

    @DELETE("api/v1/subscriptions/{id}")
    Call<Void> delete(@Path("id") long id);
}
