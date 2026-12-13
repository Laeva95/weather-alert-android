package io.github.laeva95.weatheralert.data.location;

/** 위도와 경도. 사용자의 위치이므로 저장하거나 로그에 남기지 않는다. */
public final class Coordinates {

    public final double latitude;
    public final double longitude;

    public Coordinates(double latitude, double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
    }
}
