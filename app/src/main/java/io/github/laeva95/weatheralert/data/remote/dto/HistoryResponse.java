package io.github.laeva95.weatheralert.data.remote.dto;

import androidx.annotation.Nullable;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 발송 이력 하나. 한번 만들어지면 바뀌지 않는다. */
public final class HistoryResponse {

    public long id;
    public String regionName;
    /** 어느 날짜의 예보로 판정했는지 */
    @Nullable
    public LocalDate forecastDate;
    /** 실제로 사용한 방법. 앱이 모르는 방법이면 null */
    @Nullable
    public NotificationChannel channel;
    public String message;
    public boolean success;
    @Nullable
    public String failReason;
    /** 웹의 "지금 테스트 발송"으로 보낸 것인지 */
    public boolean test;
    public LocalDateTime sentAt;
    /** 한 통으로 묶여 나간 알림 수 (1이면 단독) */
    public int bundleSize;
}
