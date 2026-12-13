package io.github.laeva95.weatheralert.data.remote.dto;

/** 회원 정보 응답 중 앱이 쓰는 값 */
public final class MemberResponse {

    public final long id;
    public final String email;
    public final String nickname;
    public final boolean emailVerified;

    public MemberResponse(long id, String email, String nickname, boolean emailVerified) {
        this.id = id;
        this.email = email;
        this.nickname = nickname;
        this.emailVerified = emailVerified;
    }
}
