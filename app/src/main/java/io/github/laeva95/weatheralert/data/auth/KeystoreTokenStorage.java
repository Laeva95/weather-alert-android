package io.github.laeva95.weatheralert.data.auth;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * 토큰을 AES-GCM으로 암호화해서 SharedPreferences에 저장한다.
 *
 * <p>암호화 키는 Android Keystore 안에서 만들어지고 밖으로 꺼낼 수 없다.
 * 그래서 저장 파일이 유출되어도 이 기기의 이 앱이 아니면 풀 수 없다.
 *
 * <p>저장 형식: Base64(IV 12바이트 + 암호문). 두 토큰을 한 값으로 묶어, 하나만 바뀐 상태가 생기지 않게 한다.
 */
public final class KeystoreTokenStorage implements TokenStorage {

    private static final String TAG = "TokenStorage";
    private static final String KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "weather_alert_token_key";
    private static final String PREFS_NAME = "auth_tokens";
    private static final String PREF_TOKENS = "tokens";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    /** JWT와 Refresh Token에는 줄바꿈이 들어가지 않는다. */
    private static final String SEPARATOR = "\n";

    private final SharedPreferences prefs;

    public KeystoreTokenStorage(@NonNull Context context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    @Nullable
    @Override
    public TokenPair load() {
        String saved = prefs.getString(PREF_TOKENS, null);
        if (saved == null) {
            return null;
        }
        try {
            String[] tokens = decrypt(saved).split(SEPARATOR, 2);
            if (tokens.length == 2) {
                return new TokenPair(tokens[0], tokens[1]);
            }
        } catch (GeneralSecurityException | IOException | RuntimeException e) {
            // 키가 사라졌거나 값이 손상된 경우. 복구할 수 없으므로 다시 로그인하게 한다.
            Log.w(TAG, "저장된 토큰을 읽을 수 없어 지웁니다.", e);
        }
        clear();
        return null;
    }

    @Override
    public void save(@NonNull TokenPair tokens) {
        String encrypted;
        try {
            encrypted = encrypt(tokens.accessToken + SEPARATOR + tokens.refreshToken);
        } catch (GeneralSecurityException | IOException | RuntimeException e) {
            // 암호화할 수 없으면 평문으로 저장하지 않는다. 앱을 끄기 전까지만 로그인이 유지된다.
            Log.e(TAG, "토큰을 암호화할 수 없어 저장하지 않습니다.", e);
            clear();
            return;
        }
        // Refresh Token은 한 번 쓰면 바뀌므로 새 값을 잃으면 로그인이 풀린다.
        // 그래서 나중에 쓰는 apply() 대신 바로 쓰는 commit()을 사용한다.
        if (!prefs.edit().putString(PREF_TOKENS, encrypted).commit()) {
            Log.e(TAG, "토큰 저장 실패");
        }
    }

    @Override
    public void clear() {
        if (!prefs.edit().remove(PREF_TOKENS).commit()) {
            Log.e(TAG, "토큰 삭제 실패");
        }
    }

    private static String encrypt(String plain) throws GeneralSecurityException, IOException {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey()); // IV는 매번 새로 만들어진다
        byte[] iv = cipher.getIV();
        byte[] encrypted = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
        byte[] joined = Arrays.copyOf(iv, iv.length + encrypted.length);
        System.arraycopy(encrypted, 0, joined, iv.length, encrypted.length);
        return Base64.encodeToString(joined, Base64.NO_WRAP);
    }

    private static String decrypt(String saved) throws GeneralSecurityException, IOException {
        byte[] joined = Base64.decode(saved, Base64.NO_WRAP);
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), new GCMParameterSpec(TAG_BITS, joined, 0, IV_BYTES));
        return new String(cipher.doFinal(joined, IV_BYTES, joined.length - IV_BYTES), StandardCharsets.UTF_8);
    }

    private static SecretKey getOrCreateKey() throws GeneralSecurityException, IOException {
        KeyStore keyStore = KeyStore.getInstance(KEYSTORE);
        keyStore.load(null);
        SecretKey existing = (SecretKey) keyStore.getKey(KEY_ALIAS, null);
        if (existing != null) {
            return existing;
        }
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE);
        generator.init(new KeyGenParameterSpec.Builder(KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build());
        return generator.generateKey();
    }
}
