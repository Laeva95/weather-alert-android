package io.github.laeva95.weatheralert;

import io.github.laeva95.weatheralert.push.PushRegistration;

/** 테스트용: FCM 없이, 테스트가 정한 때에 FID를 알려 준다. */
class FakePushRegistration implements PushRegistration {

    volatile int registerCalls;
    volatile int unregisterCalls;

    @Override
    public void register() {
        registerCalls++;
    }

    @Override
    public void unregister() {
        unregisterCalls++;
    }
}
