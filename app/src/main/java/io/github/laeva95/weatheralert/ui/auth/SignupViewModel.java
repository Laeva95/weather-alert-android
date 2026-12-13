package io.github.laeva95.weatheralert.ui.auth;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import io.github.laeva95.weatheralert.R;
import io.github.laeva95.weatheralert.data.Resource;
import io.github.laeva95.weatheralert.data.repository.AuthRepository;

import java.util.HashMap;
import java.util.Map;

/** 회원가입 화면의 상태. 가입에 성공하면 이어서 로그인까지 한다. */
public class SignupViewModel extends ViewModel {

    private final AuthRepository authRepository;
    private final MutableLiveData<Map<String, Integer>> inputErrors = new MutableLiveData<>();
    private final MutableLiveData<Resource<Boolean>> result = new MutableLiveData<>();

    public SignupViewModel(@NonNull AuthRepository authRepository) {
        this.authRepository = authRepository;
    }

    /** 앱에서 확인한 입력 오류: 칸 이름 → 문구 리소스 */
    @NonNull
    public LiveData<Map<String, Integer>> getInputErrors() {
        return inputErrors;
    }

    /**
     * 성공 값이 true면 로그인까지 됐다. false면 가입은 됐지만 자동 로그인에 실패했으므로 로그인 화면으로 보낸다.
     * (여기서 다시 가입하면 "이미 가입된 이메일"이 되기 때문)
     */
    @NonNull
    public LiveData<Resource<Boolean>> getResult() {
        return result;
    }

    public void signup(@NonNull String rawEmail, @NonNull String password, @NonNull String passwordConfirm,
                       @NonNull String rawNickname) {
        if (isLoading()) {
            return;
        }
        String email = rawEmail.trim();
        String nickname = rawNickname.trim();
        Map<String, Integer> errors = new HashMap<>();
        putIfInvalid(errors, "email", InputRules.email(email));
        putIfInvalid(errors, "password", InputRules.newPassword(password));
        putIfInvalid(errors, "nickname", InputRules.nickname(nickname));
        if (!password.equals(passwordConfirm)) {
            errors.put("passwordConfirm", R.string.input_password_mismatch);
        }
        inputErrors.setValue(errors);
        if (!errors.isEmpty()) {
            return;
        }
        result.setValue(Resource.loading());
        authRepository.signup(email, password, nickname, signup -> {
            if (signup.status == Resource.Status.SUCCESS) {
                authRepository.login(email, password, login ->
                        result.setValue(Resource.success(login.status == Resource.Status.SUCCESS)));
            } else {
                result.setValue(Resource.error(signup.error));
            }
        });
    }

    private static void putIfInvalid(Map<String, Integer> errors, String field, Integer message) {
        if (message != null) {
            errors.put(field, message);
        }
    }

    private boolean isLoading() {
        Resource<Boolean> current = result.getValue();
        return current != null && current.status == Resource.Status.LOADING;
    }
}
