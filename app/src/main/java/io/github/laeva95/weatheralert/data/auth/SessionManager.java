package io.github.laeva95.weatheralert.data.auth;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

/**
 * 현재 로그인 토큰과 상태를 관리하는 유일한 곳.
 *
 * <p>화면 스레드와 네트워크 스레드가 함께 쓰므로 바꾸는 메서드는 모두 synchronized다.
 * {@link #replace}와 {@link #expire}는 "토큰이 아직 그대로일 때만" 바꾼다. 재발급하는 동안
 * 사용자가 로그아웃하거나 다시 로그인했다면, 늦게 도착한 결과가 새 상태를 덮어쓰면 안 되기 때문이다.
 */
public final class SessionManager {

    private final TokenStorage storage;
    private final MutableLiveData<SessionState> state;
    private volatile TokenPair tokens;

    public SessionManager(@NonNull TokenStorage storage) {
        this.storage = storage;
        tokens = storage.load();
        // 첫 화면을 정할 때 바로 읽을 수 있도록 초깃값은 생성자로 넣는다 (postValue는 조금 뒤에 반영된다).
        state = new MutableLiveData<>(tokens == null ? SessionState.LOGGED_OUT : SessionState.LOGGED_IN);
    }

    /** 현재 토큰. 로그인하지 않았으면 null */
    @Nullable
    public TokenPair getTokens() {
        return tokens;
    }

    @NonNull
    public LiveData<SessionState> getState() {
        return state;
    }

    public synchronized void login(@NonNull TokenPair newTokens) {
        tokens = newTokens;
        storage.save(newTokens);
        state.postValue(SessionState.LOGGED_IN);
    }

    /** 토큰을 지우고, 서버에 폐기를 요청할 수 있도록 지운 토큰을 돌려준다. */
    @Nullable
    public synchronized TokenPair logout() {
        TokenPair old = tokens;
        tokens = null;
        storage.clear();
        state.postValue(SessionState.LOGGED_OUT);
        return old;
    }

    /** 재발급 결과 저장. 그사이 토큰이 바뀌었으면 아무것도 하지 않고 false */
    synchronized boolean replace(@NonNull TokenPair expected, @NonNull TokenPair newTokens) {
        if (tokens != expected) {
            return false;
        }
        tokens = newTokens;
        storage.save(newTokens);
        return true;
    }

    /** 더는 쓸 수 없는 토큰을 지운다. 그사이 토큰이 바뀌었으면 아무것도 하지 않는다. */
    synchronized void expire(@NonNull TokenPair expected) {
        if (tokens != expected) {
            return;
        }
        tokens = null;
        storage.clear();
        state.postValue(SessionState.EXPIRED);
    }
}
