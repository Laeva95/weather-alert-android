package io.github.laeva95.weatheralert.data.location;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.time.Duration;

/** 휴대폰의 현재 위치. 테스트에서는 가짜로 바꾼다. */
public interface LocationSource {

    interface Callback {
        /** 화면 스레드에서 한 번만 불린다. 시간 안에 찾지 못했으면 null */
        void onFound(@Nullable Coordinates coordinates);
    }

    /** 사용자가 위치 권한을 허용했는지 */
    boolean isAllowed();

    /** 휴대폰의 위치 기능이 켜져 있는지 */
    boolean isTurnedOn();

    /** 권한이 없거나 위치 기능이 꺼져 있으면 곧바로 null을 준다. */
    void find(@NonNull Duration timeout, @NonNull Callback callback);
}
