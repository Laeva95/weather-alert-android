package io.github.laeva95.weatheralert.ui.auth;

import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.google.android.material.textfield.TextInputLayout;

import io.github.laeva95.weatheralert.data.Resource;
import io.github.laeva95.weatheralert.data.error.ApiError;

import java.util.Map;

/** 입력 오류를 해당 칸 아래에, 나머지 오류를 버튼 위에 보여 준다. 로그인과 회원가입이 함께 쓴다. */
final class FormErrors {

    /** 서버의 칸 이름(ProblemDetail errors의 field) → 화면의 입력칸 */
    private final Map<String, TextInputLayout> fields;
    private final TextView general;

    FormErrors(@NonNull Map<String, TextInputLayout> fields, @NonNull TextView general) {
        this.fields = fields;
        this.general = general;
    }

    void showInputErrors(@NonNull Map<String, Integer> errors) {
        fields.forEach((name, layout) -> {
            Integer message = errors.get(name);
            setError(layout, message == null ? null : layout.getContext().getString(message));
        });
    }

    /** 실패가 아니면 버튼 위의 오류를 숨긴다. */
    void showResult(@NonNull Resource<?> result) {
        ApiError error = result.error;
        if (error == null) {
            general.setVisibility(View.GONE);
            return;
        }
        boolean shownInField = false;
        for (Map.Entry<String, String> entry : error.fieldErrors.entrySet()) {
            TextInputLayout layout = fields.get(entry.getKey());
            if (layout != null) {
                setError(layout, entry.getValue());
                shownInField = true;
            }
        }
        general.setVisibility(shownInField ? View.GONE : View.VISIBLE);
        general.setText(error.toMessage(general.getResources()));
    }

    private static void setError(TextInputLayout layout, String message) {
        layout.setError(message);
        layout.setErrorEnabled(message != null); // false면 오류용 빈자리도 없앤다
    }
}
