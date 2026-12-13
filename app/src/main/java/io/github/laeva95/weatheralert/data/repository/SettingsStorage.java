package io.github.laeva95.weatheralert.data.repository;

import androidx.annotation.Nullable;

/** 기기에 기억해 두는 앱 설정. 비밀이 아니므로 암호화하지 않는다. */
public interface SettingsStorage {

    /** 마지막에 고른 지역. 고른 적이 없으면 null */
    @Nullable
    Long getRegionId();

    void setRegionId(long regionId);

    /** 서버에 등록한 이 기기의 FID. 로그아웃할 때 해제하는 데 쓴다. 없으면 null */
    @Nullable
    String getInstallationId();

    void setInstallationId(@Nullable String installationId);
}
