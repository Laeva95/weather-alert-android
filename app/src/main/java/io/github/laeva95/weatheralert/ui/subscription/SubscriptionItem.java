package io.github.laeva95.weatheralert.ui.subscription;

import androidx.annotation.NonNull;

import io.github.laeva95.weatheralert.data.remote.dto.SubscriptionResponse;

/** 목록의 한 줄: 알림과, 서버의 응답을 기다리는 중인지 */
public final class SubscriptionItem {

    @NonNull
    public final SubscriptionResponse subscription;
    /** 켜기/끄기나 삭제 요청을 보내고 기다리는 중. 그동안 이 줄의 버튼을 막는다. */
    public final boolean busy;

    SubscriptionItem(@NonNull SubscriptionResponse subscription, boolean busy) {
        this.subscription = subscription;
        this.busy = busy;
    }
}
