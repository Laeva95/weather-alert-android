package io.github.laeva95.weatheralert;

import android.app.Application;

/** 앱이 시작될 때 가장 먼저 만들어진다. 화면은 여기서 {@link AppContainer}를 꺼내 쓴다. */
public class WeatherAlertApp extends Application {

    private AppContainer container;

    @Override
    public void onCreate() {
        super.onCreate();
        container = new AppContainer(this);
    }

    public AppContainer getContainer() {
        return container;
    }
}
