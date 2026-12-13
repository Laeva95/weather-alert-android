package io.github.laeva95.weatheralert.data.remote;

import io.github.laeva95.weatheralert.data.remote.dto.MemberResponse;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.POST;

/** 내 정보. 로그인이 필요하다. */
public interface MemberApi {

    @GET("api/v1/members/me")
    Call<MemberResponse> me();

    @POST("api/v1/members/me/verification-email")
    Call<Void> resendVerificationEmail();
}
