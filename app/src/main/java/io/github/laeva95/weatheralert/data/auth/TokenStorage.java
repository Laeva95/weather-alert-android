package io.github.laeva95.weatheralert.data.auth;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** 토큰을 기기에 저장하는 방법. 테스트에서는 메모리 구현으로 바꿔 끼운다. */
public interface TokenStorage {

    /** 저장된 토큰. 없거나 읽을 수 없으면 null */
    @Nullable
    TokenPair load();

    void save(@NonNull TokenPair tokens);

    void clear();
}
