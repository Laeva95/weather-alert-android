package io.github.laeva95.weatheralert.ui;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelStoreOwner;

import io.github.laeva95.weatheralert.AppContainer;
import io.github.laeva95.weatheralert.WeatherAlertApp;

import java.util.function.Function;

/** ViewModel을 만들 때 {@link AppContainer}에서 필요한 객체를 꺼내 생성자에 넣어 준다. */
public final class ViewModels {

    private ViewModels() {
    }

    /**
     * 이미 있으면 그대로 돌려주고, 없을 때만 creator로 만든다. 그래서 화면이 회전해도 같은 ViewModel을 쓴다.
     *
     * @param owner ViewModel의 수명을 정하는 화면 (Activity 또는 Fragment)
     */
    @NonNull
    public static <T extends ViewModel> T get(@NonNull ViewModelStoreOwner owner, @NonNull Context context,
                                              @NonNull Class<T> type, @NonNull Function<AppContainer, T> creator) {
        AppContainer container = ((WeatherAlertApp) context.getApplicationContext()).getContainer();
        return new ViewModelProvider(owner, new ViewModelProvider.Factory() {
            @NonNull
            @Override
            public <V extends ViewModel> V create(@NonNull Class<V> modelClass) {
                return modelClass.cast(creator.apply(container));
            }
        }).get(type);
    }
}
