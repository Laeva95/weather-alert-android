package io.github.laeva95.weatheralert.data.remote.dto;

import androidx.annotation.NonNull;

/** 지역 응답 중 앱이 쓰는 값 */
public final class RegionResponse {

    public final long id;
    public final String fullName;

    public RegionResponse(long id, String fullName) {
        this.id = id;
        this.fullName = fullName;
    }

    /** 선택 목록에 보이는 이름 */
    @NonNull
    @Override
    public String toString() {
        return fullName;
    }
}
