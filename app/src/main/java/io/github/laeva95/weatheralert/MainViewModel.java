package io.github.laeva95.weatheralert;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import io.github.laeva95.weatheralert.data.auth.SessionState;
import io.github.laeva95.weatheralert.data.repository.AuthRepository;

/** 앱 전체에 걸친 상태: 로그인 여부, 로그아웃 */
public class MainViewModel extends ViewModel {

    private final AuthRepository authRepository;

    public MainViewModel(@NonNull AuthRepository authRepository) {
        this.authRepository = authRepository;
    }

    @NonNull
    public LiveData<SessionState> getSessionState() {
        return authRepository.getSessionState();
    }

    public void logout() {
        authRepository.logout();
    }
}
