package io.github.laeva95.weatheralert.data.remote.dto;

/** 푸시를 받을 기기. installationId는 Firebase Installation ID(FID) */
public final class DeviceRequest {

    public final String installationId;
    public final String platform = "ANDROID";

    public DeviceRequest(String installationId) {
        this.installationId = installationId;
    }
}
