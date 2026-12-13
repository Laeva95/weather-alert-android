package io.github.laeva95.weatheralert.push;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import io.github.laeva95.weatheralert.MainActivity;
import io.github.laeva95.weatheralert.R;

import java.util.Map;

/** 휴대폰에 보이는 알림: 채널 만들기, 켜져 있는지 확인, 직접 표시 */
public final class PushNotifications {

    private PushNotifications() {
    }

    /**
     * 알림 채널(휴대폰 설정에 보이는 알림 종류)을 만든다. 이미 있으면 사용자가 바꾼 설정을 그대로 두므로
     * 앱을 켤 때마다 불러도 된다. 채널이 없으면 서버가 보낸 알림이 다른 이름의 채널로 표시된다.
     */
    public static void createChannel(@NonNull Context context) {
        NotificationChannel channel = new NotificationChannel(context.getString(R.string.push_channel_id),
                context.getString(R.string.push_channel_name), NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription(context.getString(R.string.push_channel_description));
        NotificationManagerCompat.from(context).createNotificationChannel(channel);
    }

    /** 푸시가 오면 보이는지. 권한을 거부했거나, 휴대폰 설정에서 앱이나 채널의 알림을 끄면 false */
    public static boolean areVisible(@NonNull Context context) {
        NotificationManagerCompat manager = NotificationManagerCompat.from(context);
        NotificationChannel channel = manager.getNotificationChannel(context.getString(R.string.push_channel_id));
        return manager.areNotificationsEnabled()
                && (channel == null || channel.getImportance() != NotificationManager.IMPORTANCE_NONE);
    }

    /**
     * @param id   알림마다 다른 값. 같은 값이면 앞의 알림을 덮어쓴다.
     * @param data 알림을 눌렀을 때 열 화면을 정하는 값
     */
    static void show(@NonNull Context context, @NonNull String id, @Nullable String title, @Nullable String body,
                     @NonNull Map<String, String> data) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        Notification notification = new NotificationCompat.Builder(context, context.getString(R.string.push_channel_id))
                .setSmallIcon(R.drawable.ic_stat_weather)
                .setColor(ContextCompat.getColor(context, R.color.primary))
                .setContentTitle(title)
                .setContentText(body)
                // 본문이 여러 줄이다. 알림을 펼치면 모두 보인다.
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(openApp(context, id, data))
                .setAutoCancel(true)
                .build();
        NotificationManagerCompat.from(context).notify(id, 0, notification);
    }

    /** 시스템이 대신 표시한 알림과 똑같이, 앱을 열면서 data를 하나씩 담아 준다. */
    private static PendingIntent openApp(Context context, String id, Map<String, String> data) {
        Intent intent = new Intent(context, MainActivity.class)
                .setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        data.forEach(intent::putExtra);
        // 번호가 같으면 담은 값이 달라도 같은 것으로 보아, 나중 알림이 앞 알림의 지역을 열게 된다.
        return PendingIntent.getActivity(context, id.hashCode(), intent, PendingIntent.FLAG_IMMUTABLE);
    }
}
