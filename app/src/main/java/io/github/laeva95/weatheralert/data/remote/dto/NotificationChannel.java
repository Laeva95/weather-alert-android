package io.github.laeva95.weatheralert.data.remote.dto;

/** 알림을 보내는 방법. PUSH는 서버에서 아직 쓸 수 없어 화면에 보이지 않는다. */
public enum NotificationChannel {
    LOG, EMAIL, PUSH
}
