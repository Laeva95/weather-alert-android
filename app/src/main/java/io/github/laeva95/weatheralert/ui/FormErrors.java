package io.github.laeva95.weatheralert.ui;

import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.google.android.material.textfield.TextInputLayout;

import io.github.laeva95.weatheralert.data.Resource;
import io.github.laeva95.weatheralert.data.error.ApiError;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 입력 오류를 해당 칸 아래에, 나머지 오류를 버튼 위에 보여 준다. 입력 화면들이 함께 쓴다. */
public final class FormErrors {

    /** 서버의 칸 이름(ProblemDetail errors의 field) → 화면의 입력칸 */
    private final Map<String, TextInputLayout> fields;
    private final TextView general;

    public FormErrors(@NonNull Map<String, TextInputLayout> fields, @NonNull TextView general) {
        this.fields = fields;
        this.general = general;
    }

    /** 앱에서 확인한 입력 오류. 맞는 칸이 없는 오류(예: "조건을 하나 이상")는 버튼 위에 보여 준다. */
    public void showInputErrors(@NonNull Map<String, Integer> errors) {
        fields.forEach((name, layout) -> {
            Integer message = errors.get(name);
            setError(layout, message == null ? null : layout.getContext().getString(message));
        });
        List<String> others = new ArrayList<>();
        errors.forEach((name, message) -> {
            if (!fields.containsKey(name)) {
                others.add(general.getContext().getString(message));
            }
        });
        showGeneral(others.isEmpty() ? null : String.join("\n", others));
    }

    /** 서버의 응답. 실패가 아니면 버튼 위의 오류를 숨긴다. */
    public void showResult(@NonNull Resource<?> result) {
        ApiError error = result.error;
        if (error == null) {
            showGeneral(null);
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
        showGeneral(shownInField ? null : error.toMessage(general.getResources()));
    }

    private void showGeneral(String message) {
        general.setText(message);
        general.setVisibility(message == null ? View.GONE : View.VISIBLE);
    }

    private static void setError(TextInputLayout layout, String message) {
        layout.setError(message);
        layout.setErrorEnabled(message != null); // false면 오류용 빈자리도 없앤다
    }
}
