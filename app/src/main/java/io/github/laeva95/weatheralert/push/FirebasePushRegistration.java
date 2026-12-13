package io.github.laeva95.weatheralert.push;

import android.util.Log;

import com.google.firebase.messaging.FirebaseMessaging;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Firebase를 쓰는 실제 구현. 인터넷이 끊겼거나 구글 플레이 서비스가 없으면 실패하지만, 앱의 다른 기능에는 영향이 없다.
 *
 * <p>모두 배경 스레드에서 부른다. 이미 등록된 상태에서 setAutoInitEnabled(true)를 화면 스레드에서 부르면
 * FCM이 예외를 던져 앱이 종료된다(firebase-messaging 26.0.3에서 확인). 스레드가 하나라서 등록과 해제의 순서도 지켜진다.
 */
public final class FirebasePushRegistration implements PushRegistration {

    private static final String TAG = "Push";

    private final Executor background = Executors.newSingleThreadExecutor();

    @Override
    public void register() {
        background.execute(() -> {
            FirebaseMessaging messaging = FirebaseMessaging.getInstance();
            // 로그인해 있는 동안은 FCM이 등록을 최신으로 유지하고, FID가 바뀌면 알려 주게 한다.
            messaging.setAutoInitEnabled(true);
            messaging.register().addOnFailureListener(e -> Log.w(TAG, "FCM 등록 실패", e));
        });
    }

    @Override
    public void unregister() {
        background.execute(() -> {
            FirebaseMessaging messaging = FirebaseMessaging.getInstance();
            messaging.setAutoInitEnabled(false); // 끄지 않으면 다음에 앱을 켤 때 다시 등록된다
            messaging.unregister().addOnFailureListener(e -> Log.w(TAG, "FCM 등록 해제 실패", e));
        });
    }
}
