package io.github.laeva95.weatheralert.push;

/** 이 기기를 FCM에 등록하고 해제하는 방법. 테스트에서는 가짜 구현으로 바꿔 끼운다. */
public interface PushRegistration {

    /** 등록을 요청한다. 끝나면 {@link PushMessagingService#onRegistered}가 불린다. */
    void register();

    /** 이 기기로 오는 푸시를 끊는다. */
    void unregister();
}
