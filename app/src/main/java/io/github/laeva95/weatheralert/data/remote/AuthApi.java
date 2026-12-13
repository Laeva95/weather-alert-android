package io.github.laeva95.weatheralert.data.remote;

import io.github.laeva95.weatheralert.data.remote.dto.LoginRequest;
import io.github.laeva95.weatheralert.data.remote.dto.MemberResponse;
import io.github.laeva95.weatheralert.data.remote.dto.RefreshTokenRequest;
import io.github.laeva95.weatheralert.data.remote.dto.SignupRequest;
import io.github.laeva95.weatheralert.data.remote.dto.TokenResponse;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

/** 회원가입, 로그인, 재발급, 로그아웃. Access Token 없이 호출한다. */
public interface AuthApi {

    @POST("api/v1/auth/signup")
    Call<MemberResponse> signup(@Body SignupRequest request);

    @POST("api/v1/auth/login")
    Call<TokenResponse> login(@Body LoginRequest request);

    @POST("api/v1/auth/refresh")
    Call<TokenResponse> refresh(@Body RefreshTokenRequest request);

    @POST("api/v1/auth/logout")
    Call<Void> logout(@Body RefreshTokenRequest request);
}
