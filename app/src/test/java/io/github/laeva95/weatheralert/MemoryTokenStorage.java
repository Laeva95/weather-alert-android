package io.github.laeva95.weatheralert;

import io.github.laeva95.weatheralert.data.auth.TokenPair;
import io.github.laeva95.weatheralert.data.auth.TokenStorage;

/** 테스트용: 암호화 없이 메모리에만 저장 */
class MemoryTokenStorage implements TokenStorage {

    volatile TokenPair saved;

    @Override
    public TokenPair load() {
        return saved;
    }

    @Override
    public void save(TokenPair tokens) {
        saved = tokens;
    }

    @Override
    public void clear() {
        saved = null;
    }
}
