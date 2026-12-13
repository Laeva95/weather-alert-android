package io.github.laeva95.weatheralert.push;

import android.annotation.SuppressLint;

import androidx.annotation.NonNull;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import io.github.laeva95.weatheralert.WeatherAlertApp;

import java.util.UUID;

/** FCM이 부르는 곳. 화면이 없어도 실행될 수 있다. */
// lint가 찾는 onNewToken은 지원 중단된 토큰 방식의 메서드다. FID 방식에서는 onRegistered가 그 일을 한다.
@SuppressLint("MissingFirebaseInstanceTokenRefresh")
public class PushMessagingService extends FirebaseMessagingService {

    /**
     * FCM 등록이 끝났거나 이 기기의 ID(FID)가 바뀌었을 때 불린다. 같은 값으로 여러 번 불릴 수 있다.
     * FID를 알면 이 기기를 가리킬 수 있으므로 로그에 남기지 않는다.
     */
    @Override
    public void onRegistered(@NonNull String installationId) {
        ((WeatherAlertApp) getApplication()).getContainer().deviceRepository.onRegistered(installationId);
    }

    /** 앱이 화면에 떠 있을 때만 불린다. 화면에 없으면 시스템이 알림을 직접 표시한다. */
    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        RemoteMessage.Notification notification = message.getNotification();
        if (notification == null) {
            return;
        }
        String id = message.getMessageId() != null ? message.getMessageId() : UUID.randomUUID().toString();
        PushNotifications.show(this, id, notification.getTitle(), notification.getBody(), message.getData());
    }
}
