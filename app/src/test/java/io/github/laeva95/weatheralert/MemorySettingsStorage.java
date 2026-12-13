package io.github.laeva95.weatheralert;

import io.github.laeva95.weatheralert.data.repository.SettingsStorage;

/** 테스트용: 메모리에만 저장 */
public class MemorySettingsStorage implements SettingsStorage {

    public Long regionId;

    @Override
    public Long getRegionId() {
        return regionId;
    }

    @Override
    public void setRegionId(long regionId) {
        this.regionId = regionId;
    }
}
