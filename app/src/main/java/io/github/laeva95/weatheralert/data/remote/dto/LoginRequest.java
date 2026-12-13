package io.github.laeva95.weatheralert.data.remote.dto;

/** 로그인 요청 */
public final class LoginRequest {

    public final String email;
    public final String password;

    public LoginRequest(String email, String password) {
        this.email = email;
        this.password = password;
    }
}
