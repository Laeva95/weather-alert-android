package io.github.laeva95.weatheralert;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;

import io.github.laeva95.weatheralert.push.PushNotifications;

/** 앱이 시작될 때 가장 먼저 만들어진다. 화면은 여기서 {@link AppContainer}를 꺼내 쓴다. */
public class WeatherAlertApp extends Application {

    private AppContainer container;

    @Override
    public void onCreate() {
        super.onCreate();
        container = new AppContainer(this);
        PushNotifications.createChannel(this);
    }

    /** 기기 테스트에서 서버 주소와 저장소를 바꿔 끼울 때만 쓴다. */
    @VisibleForTesting
    void setContainer(@NonNull AppContainer container) {
        this.container = container;
    }

    public AppContainer getContainer() {
        return container;
    }
}
