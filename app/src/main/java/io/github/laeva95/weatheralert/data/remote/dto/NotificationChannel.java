package io.github.laeva95.weatheralert.data.remote.dto;

/** 알림을 보내는 방법. PUSH는 회원이 로그인해 둔 모든 기기의 앱으로 보낸다. */
public enum NotificationChannel {
    LOG, EMAIL, PUSH
}
