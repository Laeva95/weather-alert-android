package io.github.laeva95.weatheralert.data.repository;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** SharedPreferences(이름-값 저장 파일)에 설정을 저장한다. */
public final class PreferenceSettingsStorage implements SettingsStorage {

    private static final String KEY_REGION_ID = "regionId";

    private final SharedPreferences prefs;

    public PreferenceSettingsStorage(@NonNull Context context) {
        prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }

    @Nullable
    @Override
    public Long getRegionId() {
        return prefs.contains(KEY_REGION_ID) ? prefs.getLong(KEY_REGION_ID, 0) : null;
    }

    @Override
    public void setRegionId(long regionId) {
        prefs.edit().putLong(KEY_REGION_ID, regionId).apply();
    }
}
