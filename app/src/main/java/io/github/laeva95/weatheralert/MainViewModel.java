package io.github.laeva95.weatheralert;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import io.github.laeva95.weatheralert.data.auth.SessionState;
import io.github.laeva95.weatheralert.data.repository.AuthRepository;
import io.github.laeva95.weatheralert.data.repository.DeviceRepository;
import io.github.laeva95.weatheralert.ui.weather.WeatherTarget;

/** 앱 전체에 걸친 상태: 로그인 여부, 로그아웃, 푸시 기기 등록, 누른 알림 */
public class MainViewModel extends ViewModel {

    private final AuthRepository authRepository;
    private final DeviceRepository deviceRepository;
    /** 알림을 눌러 열어야 하는 날씨. 아직 보여 주지 못한 동안만 값이 있다. */
    private final MutableLiveData<WeatherTarget> weatherTarget = new MutableLiveData<>();
    private boolean weatherTabPending;
    private boolean localNetworkPermissionAsked;
    private boolean notificationPermissionAsked;

    public MainViewModel(@NonNull AuthRepository authRepository, @NonNull DeviceRepository deviceRepository) {
        this.authRepository = authRepository;
        this.deviceRepository = deviceRepository;
    }

    @NonNull
    public LiveData<SessionState> getSessionState() {
        return authRepository.getSessionState();
    }

    public void logout() {
        authRepository.logout();
    }

    /** 앱 화면이 보일 때마다 부른다. 푸시 기기 등록이나 해제가 덜 끝났으면 다시 한다. */
    public void syncDevice() {
        deviceRepository.sync();
    }

    /** 로그인이 풀려 있으면 값을 갖고 있다가 로그인한 뒤에 연다. */
    public void openWeather(@NonNull WeatherTarget target) {
        weatherTabPending = true;
        weatherTarget.setValue(target);
    }

    /** 날씨 탭으로 옮길 차례인지. 알림을 누를 때마다 한 번만 true라서, 화면이 회전해도 보던 탭을 바꾸지 않는다. */
    public boolean takeWeatherTabTurn() {
        boolean turn = weatherTabPending;
        weatherTabPending = false;
        return turn;
    }

    @NonNull
    public LiveData<WeatherTarget> getWeatherTarget() {
        return weatherTarget;
    }

    /** 날씨 화면이 target을 보여 준 뒤에 부른다. 그사이 다른 알림을 눌렀다면 그 값은 남겨 둔다. */
    public void onWeatherShown(@Nullable WeatherTarget target) {
        if (target != null && target == weatherTarget.getValue()) {
            weatherTarget.setValue(null);
        }
    }

    /** debug의 로컬 네트워크 권한을 물어볼 차례인지. 앱을 켠 뒤 한 번만 true이고, 화면이 회전해도 다시 묻지 않는다. */
    public boolean takeLocalNetworkPermissionTurn() {
        boolean first = !localNetworkPermissionAsked;
        localNetworkPermissionAsked = true;
        return first;
    }

    /** 알림 권한을 물어볼 차례인지. 위와 같다. */
    public boolean takeNotificationPermissionTurn() {
        boolean first = !notificationPermissionAsked;
        notificationPermissionAsked = true;
        return first;
    }
}
