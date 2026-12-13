package io.github.laeva95.weatheralert.ui.subscription;

import android.content.res.Resources;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import io.github.laeva95.weatheralert.R;
import io.github.laeva95.weatheralert.data.remote.dto.NotificationChannel;
import io.github.laeva95.weatheralert.data.remote.dto.SubscriptionResponse;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 알림 값을 화면에 보여 줄 글자로 바꾼다. */
public final class SubscriptionText {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("a h:mm", Locale.KOREAN);

    private SubscriptionText() {
    }

    /** "오전 7:00" */
    @NonNull
    static String time(@NonNull LocalTime time) {
        return TIME.format(time);
    }

    /** 서버 규칙: 12시 전이면 오늘, 12시부터는 내일 예보로 판정한다. */
    @StringRes
    static int forecastDay(@NonNull LocalTime time) {
        return time.isBefore(LocalTime.NOON) ? R.string.forecast_today : R.string.forecast_tomorrow;
    }

    @StringRes
    public static int channel(@Nullable NotificationChannel channel) {
        if (channel == null) {
            return R.string.channel_unknown;
        }
        switch (channel) {
            case LOG:
                return R.string.channel_log;
            case EMAIL:
                return R.string.channel_email;
            default:
                return R.string.channel_push;
        }
    }

    /** "강수확률 60% 이상 또는 최저기온 0℃ 이하" */
    @NonNull
    static String conditions(@NonNull Resources res, @NonNull SubscriptionResponse subscription) {
        List<String> texts = new ArrayList<>();
        if (subscription.rainProbabilityThreshold != null) {
            texts.add(res.getString(R.string.condition_rain, subscription.rainProbabilityThreshold));
        }
        if (subscription.minTempBelow != null) {
            texts.add(res.getString(R.string.condition_min_temp, subscription.minTempBelow));
        }
        if (subscription.maxTempAbove != null) {
            texts.add(res.getString(R.string.condition_max_temp, subscription.maxTempAbove));
        }
        return String.join(res.getString(R.string.condition_or), texts);
    }
}
