package io.github.laeva95.weatheralert.ui.auth;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import io.github.laeva95.weatheralert.R;

import java.util.regex.Pattern;

/**
 * 서버에 보내기 전에 확인하는 입력 규칙 (서버 SignupRequest와 같은 범위).
 * 빨리 알려 주기 위한 것이고, 최종 판단은 서버가 한다. 문제가 없으면 null을 돌려준다.
 */
final class InputRules {

    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+");

    private InputRules() {
    }

    @Nullable
    @StringRes
    static Integer email(String email) {
        if (email.isEmpty()) {
            return R.string.input_email_required;
        }
        return EMAIL.matcher(email).matches() && email.length() <= 100 ? null : R.string.input_email_invalid;
    }

    @Nullable
    @StringRes
    static Integer newPassword(String password) {
        if (password.trim().isEmpty()) {
            return R.string.input_password_required;
        }
        return password.length() >= 8 && password.length() <= 64 ? null : R.string.input_password_length;
    }

    @Nullable
    @StringRes
    static Integer nickname(String nickname) {
        return nickname.length() >= 2 && nickname.length() <= 20 ? null : R.string.input_nickname_length;
    }
}
