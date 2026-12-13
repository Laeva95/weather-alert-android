package io.github.laeva95.weatheralert.data.auth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/** Android Keystore는 기기에만 있으므로 암호화 저장은 기기에서 확인한다. */
@RunWith(AndroidJUnit4.class)
public class KeystoreTokenStorageTest {

    private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
    private final SharedPreferences prefs = context.getSharedPreferences("auth_tokens", Context.MODE_PRIVATE);

    @Before
    @After
    public void clear() {
        prefs.edit().clear().commit();
    }

    @Test
    public void savesAndLoadsWithNewInstance() {
        new KeystoreTokenStorage(context).save(new TokenPair("access.jwt", "refresh"));

        TokenPair loaded = new KeystoreTokenStorage(context).load();

        assertEquals("access.jwt", loaded.accessToken);
        assertEquals("refresh", loaded.refreshToken);
    }

    @Test
    public void storedValueIsEncryptedAndDifferentEveryTime() {
        KeystoreTokenStorage storage = new KeystoreTokenStorage(context);
        storage.save(new TokenPair("access.jwt", "refresh"));
        String first = prefs.getString("tokens", "");
        storage.save(new TokenPair("access.jwt", "refresh"));
        String second = prefs.getString("tokens", "");

        assertFalse(prefs.getAll().toString().contains("access.jwt"));
        assertNotEquals(first, second);
    }

    @Test
    public void damagedValueIsRemovedInsteadOfCrashing() {
        KeystoreTokenStorage storage = new KeystoreTokenStorage(context);
        for (String damaged : new String[] {"", "AAAA", "base64 아님", "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"}) {
            prefs.edit().putString("tokens", damaged).commit();

            assertNull(storage.load());
            assertFalse(prefs.contains("tokens"));
        }
    }

    @Test
    public void clearRemovesTokens() {
        KeystoreTokenStorage storage = new KeystoreTokenStorage(context);
        storage.save(new TokenPair("access.jwt", "refresh"));
        storage.clear();

        assertNull(storage.load());
    }
}
