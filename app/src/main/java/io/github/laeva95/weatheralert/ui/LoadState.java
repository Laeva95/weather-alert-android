package io.github.laeva95.weatheralert.ui;

import android.view.View;

import androidx.annotation.NonNull;

import io.github.laeva95.weatheralert.data.Resource;
import io.github.laeva95.weatheralert.databinding.ViewLoadStateBinding;

/** 불러오는 중이면 진행 표시, 실패하면 문구와 "다시 시도"를 보여 주고, 성공했을 때만 내용을 보인다. */
public final class LoadState {

    private final ViewLoadStateBinding state;
    private final View content;

    public LoadState(@NonNull ViewLoadStateBinding state, @NonNull View content, @NonNull Runnable retry) {
        this.state = state;
        this.content = content;
        state.retry.setOnClickListener(v -> retry.run());
    }

    public void show(@NonNull Resource<?> resource) {
        boolean failed = resource.status == Resource.Status.ERROR;
        state.progress.setVisibility(visibleIf(resource.status == Resource.Status.LOADING));
        state.message.setVisibility(visibleIf(failed));
        state.retry.setVisibility(visibleIf(failed));
        content.setVisibility(resource.status == Resource.Status.SUCCESS ? View.VISIBLE : View.INVISIBLE);
        if (resource.error != null) {
            state.message.setText(resource.error.toMessage(state.message.getResources()));
        }
    }

    private static int visibleIf(boolean condition) {
        return condition ? View.VISIBLE : View.GONE;
    }
}
