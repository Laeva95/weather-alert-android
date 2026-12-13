package io.github.laeva95.weatheralert.data.remote.dto;

/** 알림 켜기/끄기. 뒤집으라는 요청이 아니라 원하는 상태를 보낸다. */
public final class EnabledRequest {

    public final boolean enabled;

    public EnabledRequest(boolean enabled) {
        this.enabled = enabled;
    }
}
