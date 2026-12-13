package io.github.laeva95.weatheralert.data.remote.dto;

import androidx.annotation.Nullable;

import java.time.LocalTime;

/** 알림 등록/수정 요청. null인 조건은 사용하지 않는다는 뜻이다 (수정할 때는 지워진다). */
public final class SubscriptionRequest {

    public final long regionId;
    public final LocalTime notifyTime;
    @Nullable
    public final Integer rainProbabilityThreshold;
    @Nullable
    public final Integer minTempBelow;
    @Nullable
    public final Integer maxTempAbove;
    public final NotificationChannel channel;

    public SubscriptionRequest(long regionId, LocalTime notifyTime, @Nullable Integer rainProbabilityThreshold,
                               @Nullable Integer minTempBelow, @Nullable Integer maxTempAbove,
                               NotificationChannel channel) {
        this.regionId = regionId;
        this.notifyTime = notifyTime;
        this.rainProbabilityThreshold = rainProbabilityThreshold;
        this.minTempBelow = minTempBelow;
        this.maxTempAbove = maxTempAbove;
        this.channel = channel;
    }
}
