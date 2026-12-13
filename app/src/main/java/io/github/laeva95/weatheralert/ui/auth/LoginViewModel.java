package io.github.laeva95.weatheralert.ui.auth;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;

import io.github.laeva95.weatheralert.R;
import io.github.laeva95.weatheralert.data.Resource;
import io.github.laeva95.weatheralert.data.auth.SessionState;
import io.github.laeva95.weatheralert.data.repository.AuthRepository;

import java.util.HashMap;
import java.util.Map;

/** 로그인 화면의 상태. 성공하면 로그인 상태가 바뀌고, 화면 이동은 MainActivity가 한다. */
public class LoginViewModel extends ViewModel {

    private final AuthRepository authRepository;
    private final MutableLiveData<Map<String, Integer>> inputErrors = new MutableLiveData<>();
    private final MutableLiveData<Resource<Void>> result = new MutableLiveData<>();
    private final LiveData<Boolean> sessionExpired;

    public LoginViewModel(@NonNull AuthRepository authRepository) {
        this.authRepository = authRepository;
        sessionExpired = Transformations.map(authRepository.getSessionState(), s -> s == SessionState.EXPIRED);
    }

    /** 앱에서 확인한 입력 오류: 칸 이름 → 문구 리소스 */
    @NonNull
    public LiveData<Map<String, Integer>> getInputErrors() {
        return inputErrors;
    }

    @NonNull
    public LiveData<Resource<Void>> getResult() {
        return result;
    }

    /** 사용하던 중에 로그인이 풀려서 이 화면으로 왔는지 */
    @NonNull
    public LiveData<Boolean> isSessionExpired() {
        return sessionExpired;
    }

    public void login(@NonNull String rawEmail, @NonNull String password) {
        if (isLoading()) {
            return; // 버튼을 빠르게 두 번 눌러도 한 번만 보낸다
        }
        String email = rawEmail.trim();
        Map<String, Integer> errors = new HashMap<>();
        if (email.isEmpty()) {
            errors.put("email", R.string.input_email_required);
        }
        if (password.trim().isEmpty()) {
            errors.put("password", R.string.input_password_required);
        }
        inputErrors.setValue(errors);
        if (!errors.isEmpty()) {
            return;
        }
        result.setValue(Resource.loading());
        authRepository.login(email, password, result::setValue);
    }

    private boolean isLoading() {
        Resource<Void> current = result.getValue();
        return current != null && current.status == Resource.Status.LOADING;
    }
}
