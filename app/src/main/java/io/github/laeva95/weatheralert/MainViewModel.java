package io.github.laeva95.weatheralert;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import io.github.laeva95.weatheralert.data.auth.SessionState;
import io.github.laeva95.weatheralert.data.repository.AuthRepository;
import io.github.laeva95.weatheralert.data.repository.DeviceRepository;

/** 앱 전체에 걸친 상태: 로그인 여부, 로그아웃, 푸시 기기 등록 */
public class MainViewModel extends ViewModel {

    private final AuthRepository authRepository;
    private final DeviceRepository deviceRepository;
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
