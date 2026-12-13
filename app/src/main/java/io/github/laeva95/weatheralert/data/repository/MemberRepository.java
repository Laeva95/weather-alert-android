package io.github.laeva95.weatheralert.data.repository;

import androidx.annotation.NonNull;

import io.github.laeva95.weatheralert.data.remote.MemberApi;
import io.github.laeva95.weatheralert.data.remote.dto.MemberResponse;

/** 내 정보와 이메일 인증 */
public final class MemberRepository {

    private final MemberApi api;
    private final ApiExecutor executor;

    public MemberRepository(@NonNull MemberApi api, @NonNull ApiExecutor executor) {
        this.api = api;
        this.executor = executor;
    }

    public void getMe(@NonNull ResultCallback<MemberResponse> callback) {
        executor.execute(api.me(), callback);
    }

    public void resendVerificationEmail(@NonNull ResultCallback<Void> callback) {
        executor.execute(api.resendVerificationEmail(), callback);
    }
}
