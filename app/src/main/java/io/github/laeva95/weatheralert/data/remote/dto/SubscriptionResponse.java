package io.github.laeva95.weatheralert.data.remote.dto;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.time.LocalTime;
import java.util.Objects;

/** 알림 하나. 목록에서 바뀐 줄만 다시 그리려고 값이 같은지 비교할 수 있게 한다. */
public final class SubscriptionResponse {

    public final long id;
    public final long regionId;
    public final String regionName;
    public final LocalTime notifyTime;
    /** 강수확률이 이 값(%) 이상이면 알림. 조건을 쓰지 않으면 null */
    @Nullable
    public final Integer rainProbabilityThreshold;
    /** 최저기온이 이 값 이하이면 알림 */
    @Nullable
    public final Integer minTempBelow;
    /** 최고기온이 이 값 이상이면 알림 */
    @Nullable
    public final Integer maxTempAbove;
    /** 앱이 모르는 방법이면 null */
    @Nullable
    public final NotificationChannel channel;
    public final boolean enabled;

    public SubscriptionResponse(long id, long regionId, String regionName, LocalTime notifyTime,
                                @Nullable Integer rainProbabilityThreshold, @Nullable Integer minTempBelow,
                                @Nullable Integer maxTempAbove, @Nullable NotificationChannel channel,
                                boolean enabled) {
        this.id = id;
        this.regionId = regionId;
        this.regionName = regionName;
        this.notifyTime = notifyTime;
        this.rainProbabilityThreshold = rainProbabilityThreshold;
        this.minTempBelow = minTempBelow;
        this.maxTempAbove = maxTempAbove;
        this.channel = channel;
        this.enabled = enabled;
    }

    /** 켜짐 상태만 다른 새 값 */
    @NonNull
    public SubscriptionResponse withEnabled(boolean newEnabled) {
        return new SubscriptionResponse(id, regionId, regionName, notifyTime, rainProbabilityThreshold,
                minTempBelow, maxTempAbove, channel, newEnabled);
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof SubscriptionResponse)) {
            return false;
        }
        SubscriptionResponse that = (SubscriptionResponse) other;
        return id == that.id && regionId == that.regionId && enabled == that.enabled && channel == that.channel
                && Objects.equals(regionName, that.regionName)
                && Objects.equals(notifyTime, that.notifyTime)
                && Objects.equals(rainProbabilityThreshold, that.rainProbabilityThreshold)
                && Objects.equals(minTempBelow, that.minTempBelow)
                && Objects.equals(maxTempAbove, that.maxTempAbove);
    }

    @Override
    public int hashCode() {
        return Long.hashCode(id);
    }
}
