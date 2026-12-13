package io.github.laeva95.weatheralert.data.remote.dto;

/** 회원가입 요청 */
public final class SignupRequest {

    public final String email;
    public final String password;
    public final String nickname;

    public SignupRequest(String email, String password, String nickname) {
        this.email = email;
        this.password = password;
        this.nickname = nickname;
    }
}
