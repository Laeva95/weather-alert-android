package io.github.laeva95.weatheralert.data.repository;

import androidx.annotation.NonNull;

import io.github.laeva95.weatheralert.data.Resource;

/** Repository가 결과를 돌려주는 통로. 앱에서는 화면(메인) 스레드에서 한 번 불린다. */
public interface ResultCallback<T> {

    void onResult(@NonNull Resource<T> result);
}
