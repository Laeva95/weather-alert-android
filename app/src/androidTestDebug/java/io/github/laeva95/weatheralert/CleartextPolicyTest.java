package io.github.laeva95.weatheralert;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.security.NetworkSecurityPolicy;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

/** debug 빌드에서 http가 내 PC 주소에만 허용되는지 기기에서 확인한다. */
@RunWith(AndroidJUnit4.class)
public class CleartextPolicyTest {

    private final NetworkSecurityPolicy policy = NetworkSecurityPolicy.getInstance();

    @Test
    public void allowsHttpToHostPc() {
        assertTrue(policy.isCleartextTrafficPermitted("10.0.2.2"));
    }

    @Test
    public void blocksHttpToOtherHosts() {
        assertFalse(policy.isCleartextTrafficPermitted("myweather-test.duckdns.org"));
        assertFalse(policy.isCleartextTrafficPermitted("example.com"));
    }
}
