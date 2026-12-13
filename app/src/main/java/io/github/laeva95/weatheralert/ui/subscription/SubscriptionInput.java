package io.github.laeva95.weatheralert.ui.subscription;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import io.github.laeva95.weatheralert.R;
import io.github.laeva95.weatheralert.data.remote.dto.NotificationChannel;
import io.github.laeva95.weatheralert.data.remote.dto.SubscriptionRequest;
import io.github.laeva95.weatheralert.data.remote.dto.SubscriptionResponse;

import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 등록/수정 화면에 입력 중인 값. ViewModel이 들고 있어서 화면이 회전해도 남는다.
 * 조건 칸은 "-"처럼 입력하는 중인 글자도 있을 수 있어 숫자가 아니라 글자로 둔다. 빈칸은 조건을 쓰지 않는다는 뜻이다.
 */
final class SubscriptionInput {

    @Nullable
    Long regionId;
    @NonNull
    LocalTime notifyTime = LocalTime.of(7, 0);
    @NonNull
    String rainProbability = "";
    @NonNull
    String minTemp = "";
    @NonNull
    String maxTemp = "";
    @Nullable
    NotificationChannel channel;

    static SubscriptionInput from(@NonNull SubscriptionResponse subscription) {
        SubscriptionInput input = new SubscriptionInput();
        input.regionId = subscription.regionId;
        input.notifyTime = subscription.notifyTime;
        input.rainProbability = text(subscription.rainProbabilityThreshold);
        input.minTemp = text(subscription.minTempBelow);
        input.maxTemp = text(subscription.maxTempAbove);
        input.channel = subscription.channel;
        return input;
    }

    /** 서버와 같은 규칙으로 확인한다. 칸 이름도 서버의 errors와 같게 쓴다. */
    @NonNull
    Map<String, Integer> validate() {
        Map<String, Integer> errors = new HashMap<>();
        if (regionId == null) {
            errors.put("regionId", R.string.input_region_required);
        }
        if (!isEmptyOrBetween(rainProbability, 0, 100)) {
            errors.put("rainProbabilityThreshold", R.string.input_rain_probability_range);
        }
        if (!isEmptyOrBetween(minTemp, -50, 50)) {
            errors.put("minTempBelow", R.string.input_temperature_range);
        }
        if (!isEmptyOrBetween(maxTemp, -50, 50)) {
            errors.put("maxTempAbove", R.string.input_temperature_range);
        }
        if (rainProbability.isEmpty() && minTemp.isEmpty() && maxTemp.isEmpty()) {
            errors.put("anyConditionPresent", R.string.error_subscription_condition_required);
        }
        if (channel == null) {
            errors.put("channel", R.string.input_channel_required);
        }
        return errors;
    }

    /** {@link #validate()}에 오류가 없을 때만 부른다. */
    @NonNull
    SubscriptionRequest toRequest() {
        return new SubscriptionRequest(regionId, notifyTime, number(rainProbability), number(minTemp),
                number(maxTemp), channel);
    }

    private static boolean isEmptyOrBetween(String text, int min, int max) {
        if (text.isEmpty()) {
            return true;
        }
        Integer value = number(text);
        return value != null && value >= min && value <= max;
    }

    @Nullable
    private static Integer number(String text) {
        try {
            return Integer.valueOf(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String text(@Nullable Integer value) {
        return value == null ? "" : value.toString();
    }
}
